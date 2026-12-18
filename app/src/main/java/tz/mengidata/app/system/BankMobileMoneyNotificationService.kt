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

/**
 * Native Android NotificationListenerService that listens strictly on-device for incoming
 * Bank & Mobile Money SMS/App notifications (M-Pesa, Mixx/Tigo Pesa, Airtel Money, HaloPesa,
 * CRDB, NMB, NBC, Stanbic, Absa, Equity, Exim, DTB, KCB, Azania, etc.) and extracts the
 * live reported account balance into [AccountBalanceVault].
 *
 * Requires ZERO SMS permissions — fully controlled by the user via Android Notification Access.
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

            val title = buildString {
                extras.getCharSequence(Notification.EXTRA_TITLE)?.let { append(it) }
                extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.let {
                    if (isNotEmpty()) append(' ')
                    append(it)
                }
            }.trim()

            val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
            val normalText = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
            val textLines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
                ?.joinToString(" ") { it?.toString().orEmpty() }
                .orEmpty()

            val body = listOf(bigText, normalText, textLines)
                .filter { it.isNotBlank() }
                .distinct()
                .joinToString("\n")
                .trim()

            if (body.isBlank()) return

            val parsed = AccountAlertParser.parseAlert(
                senderOrTitle = title,
                body = body,
                packageName = pkg
            ) ?: return

            AccountBalanceVault.upsertFromAlert(
                context = applicationContext,
                parsed = parsed,
                sourceLabel = "auto_notification",
                nowMillis = sbn.postTime.takeIf { it > 0L } ?: System.currentTimeMillis()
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
