package tz.mengidata.app.system

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import tz.mengidata.app.data.accounting.AccountAlertParser
import tz.mengidata.app.data.accounting.AccountBalanceVault
import tz.mengidata.app.data.prefs.AppPreferences
import tz.mengidata.app.notifications.MengiNotificationManager

/**
 * Native Android NotificationListenerService that listens strictly on-device for incoming
 * Bank & Mobile Money SMS/App notifications (M-Pesa, Mixx/Tigo Pesa, Airtel Money, HaloPesa,
 * CRDB, NMB, NBC, Stanbic, Absa, Equity, Exim, DTB, KCB, Azania, etc.).
 *
 * Strictly queues newly detected items in [AccountBalanceVault.pendingAlerts] and immediately
 * fires a VaultLedger notification so ZERO amounts are ever auto-added without user approval.
 */
class BankMobileMoneyNotificationService : NotificationListenerService() {

    override fun onCreate() {
        super.onCreate()
        runCatching { AccountBalanceVault.ensureInitialized(applicationContext) }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        runCatching {
            val pkg = sbn.packageName.orEmpty()
            if (pkg.isBlank() || pkg == applicationContext.packageName) return
            val extras = sbn.notification?.extras ?: return

            val title = listOfNotNull(
                extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString(),
                extras.getCharSequence(Notification.EXTRA_TITLE)?.toString(),
                extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()
            )
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .distinct()
                .joinToString(" ")
                .trim()

            val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
            val normalText = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
            val textLines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
                ?.joinToString("\n") { it?.toString().orEmpty() }
                .orEmpty()

            // Android 13-16 MessagingStyle (Google Messages, Samsung Messages) packs SMS in EXTRA_MESSAGES
            val messagingBundles = runCatching {
                extras.getParcelableArray(Notification.EXTRA_MESSAGES, android.os.Bundle::class.java)
            }.getOrNull()
            val latestMessagingText = messagingBundles
                ?.lastOrNull()
                ?.getCharSequence("text")
                ?.toString()
                .orEmpty()
            val latestMessagingSender = messagingBundles
                ?.lastOrNull()
                ?.let { bundle ->
                    bundle.getCharSequence("sender")?.toString()
                        ?: runCatching {
                            bundle.getParcelable("sender_person", android.app.Person::class.java)?.name?.toString()
                        }.getOrNull()
                }
                .orEmpty()

            val effectiveTitle = listOf(title, latestMessagingSender)
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .distinct()
                .joinToString(" ")
                .trim()

            val cleanMessaging = latestMessagingText.trim()
            val cleanBig = bigText.trim()
            val cleanNormal = normalText.trim()
            val isSummaryNormal = Regex("""^\d+\s+(?:new\s+)?messages?$""", RegexOption.IGNORE_CASE).matches(cleanNormal)
            val lastInboxLine = textLines.lines()
                .map { it.trim() }
                .lastOrNull { it.isNotBlank() }
                .orEmpty()

            // Pick a single clean message payload so historical InboxStyle lines or duplicate
            // bigText + MessagingStyle text never get concatenated and mix balances/fees.
            val body = when {
                cleanMessaging.isNotEmpty() -> cleanMessaging
                cleanBig.isNotEmpty() -> cleanBig
                cleanNormal.isNotEmpty() && !isSummaryNormal -> cleanNormal
                lastInboxLine.isNotEmpty() -> lastInboxLine
                else -> cleanNormal
            }

            if (body.isBlank()) return

            val parsed = AccountAlertParser.parseAlert(
                senderOrTitle = effectiveTitle,
                body = body,
                packageName = pkg
            ) ?: return

            val queued = AccountBalanceVault.queueIncomingAlertForApproval(
                context = applicationContext,
                parsed = parsed,
                sourceLabel = "auto_notification",
                nowMillis = sbn.postTime.takeIf { it > 0L } ?: System.currentTimeMillis()
            ) ?: return

            val lang = runCatching { AppPreferences(applicationContext).language.value }
                .getOrDefault(tz.mengidata.app.i18n.AppLanguage.SW)
            val notifier = MengiNotificationManager(applicationContext)
            notifier.notifyIncomingNewArrival(
                alert = queued,
                currency = parsed.currency.ifBlank { "TZS" },
                language = lang
            )
        }
    }

    companion object {
        fun isListenerEnabled(context: Context): Boolean = runCatching {
            val flat = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ).orEmpty()
            if (flat.isBlank()) return false
            val target = ComponentName(context.applicationContext, BankMobileMoneyNotificationService::class.java)
            flat.split(':').any { entry ->
                val cn = ComponentName.unflattenFromString(entry.trim())
                cn != null && cn.packageName == target.packageName && cn.className == target.className
            }
        }.getOrDefault(false)

        fun buildSettingsIntent(): Intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
