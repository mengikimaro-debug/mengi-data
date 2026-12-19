package tz.mengidata.app.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Copyright
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import tz.mengidata.app.BuildConfig
import tz.mengidata.app.R
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.tr
import tz.mengidata.app.security.CopyrightIntegrityReport
import tz.mengidata.app.security.CopyrightVault
import tz.mengidata.app.ui.theme.LocalMengiColors

private const val FOUNDER_NAME = "Mr Reg Kimaro"
private const val FOUNDER_PHONE_DISPLAY = "+255 675 160 551"
private const val FOUNDER_PHONE_E164 = "+255675160551"
private const val FOUNDER_WHATSAPP_URL = "https://wa.me/255675160551"

/**
 * Matte Android 17 "About App" bottom sheet triggered from the slide drawer below Settings,
 * explaining how Mengidata works from start to finish and presenting Founder contact details
 * with direct WhatsApp and Call actions.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutAppSheet(
    language: AppLanguage,
    copyrightIntegrity: CopyrightIntegrityReport = CopyrightIntegrityReport(),
    onCopyCopyrightCertificate: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = LocalMengiColors.current
    val context = LocalContext.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = OneUiSheetShape,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        dragHandle = { ReUiSheetDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 6.dp)
                .testTag("about_app_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr(language, "Kuhusu App", "About App"),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("about_app_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = tr(language, "Funga", "Close"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Clean Theme-Adaptive Brand Header Card
            MengiCard(
                contentPadding = 18.dp
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, colors.cardBorder),
                        modifier = Modifier.size(52.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.mengidata_oneui_icon_1795525888393),
                            contentDescription = "VaultLedger",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "VaultLedger",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = ReUiButtonShape
                            ) {
                                Text(
                                    text = "v${BuildConfig.VERSION_NAME}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(
                            text = tr(
                                language,
                                "Mfumo Kamili wa Fedha, Wallet & Biashara · Toleo ${BuildConfig.VERSION_NAME}",
                                "Complete Ledger, Wallet & Business Suite · Release ${BuildConfig.VERSION_NAME}"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // What's New in v5.0 System Highlights Card
            MengiCard(
                modifier = Modifier.testTag("about_whats_new_card"),
                contentPadding = 16.dp
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr(
                                    language,
                                    "Maboresho ya Mfumo v${BuildConfig.VERSION_NAME}",
                                    "What's New in v${BuildConfig.VERSION_NAME}"
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = tr(
                                    language,
                                    "Uboreshaji kamili wa mfumo mzima na kasi ya programu",
                                    "Full-system financial, visual, and performance upgrade"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    val highlights = listOf(
                        tr(
                            language,
                            "Toleo Jipya v10.1.0 Dark Mode Mpya (60% Jet Black · 30% Smoke Grey · 10% Jet Grey): Mpangilio mpya wa Dark Mode unaofanana na layout ya Light Mode ukiwa na background ya Jet Black, kadi za Smoke Grey zilizoinuka wazi zenye kivuli na mipaka ya Jet Grey bila rangi ya bluu",
                            "New Version v10.1.0 Upgraded Dark Mode (60% Jet Black · 30% Smoke Grey · 10% Jet Grey): Pure neutral Dark Mode mirroring Light Mode's crisp layered layout with Jet Black canvas, elevated Smoke Grey cards with subtle shadows, and sharp Jet Grey borders"
                        ),
                        tr(
                            language,
                            "Toleo la v10.0.0 Uboreshaji Kamili wa Mfumo Mzima: Kila mwezi unajitegemea kwa 100% kwenye Wallet, Dashibodi, Akiba, Bili, Ankara, Afya ya Biashara, na Utafutaji bila hesabu za mwezi mwingine kuingiliana; utambuzi wa moja kwa moja wa salio za Benki na Mitandao ya Simu (MessagingStyle SMS + kuzuia marudio); hifadhidata ya Room v10 na dashibodi safi zisizo na marudio",
                            "v10.0.0 Full-System Upgrade: 100% strict single-month independence across Wallet, Dashboard, Savings, Bills, Invoices, Business Health, and Global Search; upgraded live Bank & Mobile Money detection (Android 13–16 MessagingStyle SMS + duplicate suppression); Room v10 indexed database engine and decluttered dashboards"
                        ),
                        tr(
                            language,
                            "Toleo la v9.8 Uwiano wa 100% Kati ya Dashibodi na Wallet & Afya ya Biashara Mpya: Dashibodi na Wallet zinatumia chanzo kimoja halisi cha hesabu kwa kipindi kilichochaguliwa pamoja na muonekano mpya wa Afya ya Biashara wenye kipimo cha mduara (Arc Gauge)",
                            "v9.8 Unified Dashboard & Wallet Accounting & Redesigned Business Health: Dashboard and Wallet share one exact single source of truth across every period alongside a precision arc gauge for Business Health"
                        ),
                        tr(
                            language,
                            "Toleo la v9.7 Mwonekano Mpya wa Dashboard Zote (70% Smoke Grey + 30% Cherry Red), Uchambuzi Halisi wa Fedha & Pop-View ya Wallet: Dashboard zote 9 sasa zina muundo mmoja wa kisasa na fonti zinazoonekana wazi bila kuathiri rangi za kurasa zingine; hesabu halisi za kiasi kilichoingia na kutoka kwenye Wallet na bar zote (pamoja na kutoa pesa kujumuisha salio la Wallet ya mfumo mzima); pop-view za haraka za Depends na Spend kwenye Wallet, pamoja na mpangilio nadhifu wa Bill Bar",
                            "v9.7 Executive 70% Smoke Grey + 30% Cherry Red Dashboards, Real Cashflow Accounting & Wallet Pop-Views: Upgraded all 9 dashboards into a cohesive high-contrast executive layout while keeping non-dashboard screens clean; accurate Real Money In/Out analysis across Wallet and all summary bars (including cross-channel system wallet cash-out coverage); floating pop-view dialogs for Depends and Spend in Wallet, plus a cleaner high-legibility Bill Bar"
                        ),
                        tr(
                            language,
                            "Toleo la v9.6 Rangi Tulivu (Matte) Bila Mng'ao, Mfumo Imara wa Update & Utafutaji wa Pop-View: Rangi zote za mng'ao, neon na shimmer zimeondolewa kwa muonekano tulivu unaosomeka vizuri; mfumo wa update umeongezewa ulinzi wa muda (timeout), ugunduzi wa kukwama (stall recovery) na kisakinishi cha moja kwa moja ili usikwame tena; utafutaji mpya wa pop-view, aikoni za ada za mitandao, na kufuta muamala wa kutoa pesa hurudisha salio kwenye Wallet",
                            "v9.6 Pure Matte Palette, Anti-Stuck Updater & Pop-View Search: Removed all neon glows, halos, and specular shimmers for a calm matte aesthetic; hardened the update engine with strict timeouts, stall detection & auto-fallback, and direct installer recovery so updates never get stuck; plus floating pop-view search, network fee operator icons, and full Wallet reversal when deleting cash-out history"
                        ),
                        tr(
                            language,
                            "Toleo la v9.5 Rangi ya Kipekee kwa Kila Aikoni & Mpangilio Mpya wa Bili: Kila kundi na kila aikoni kati ya 185 sasa ina rangi yake binafsi isiyojirudia, bar ya makundi iliyopanuliwa yenye rangi 76, pamoja na muundo mpya nadhifu wa Bill Bar (miezi, vichupo vya Nyumbani vs Binafsi, utafutaji, hali za bili na vichujio vya makundi) wenye fonti kali zinazoonekana wazi",
                            "v9.5 Unique Color per Icon & Redesigned Bill Bar: Every category and all 185 icons now have their own distinct non-repeating color alongside an expanded 76-color Category Bar, plus a completely redesigned Bill Bar (month pills, Household vs Personal switcher, comparison overview, and unified search/status/category control bar) with crisp bold typography"
                        ),
                        tr(
                            language,
                            "Toleo la v9.4 Light Mode Mpya & Fonti Kali Zinazoonekana Vizuri: Marekebisho kamili ya fonti kwenye app yote ili vichwa, salio, lebo na vitufe vionekane kwa unene na uwazi halisi (Bold/SemiBold), pamoja na muonekano mpya wa Light Mode (Porcelain & Snow White) wenye kadi nyeupe safi, mipaka yenye utofauti wa juu, rangi ang'avu za mapato/matumizi na dock ya chini inayosomeka kwa urahisi",
                            "v9.4 Redesigned Light Mode & Razor-Sharp Typography: Fixed app-wide bold/semibold font rendering so headings, balances, labels, and buttons stand out crisply, paired with a fresh Porcelain & Snow White Light Mode featuring pure white elevated cards, high-contrast borders, vivid semantic colors, and a high-contrast floating navigation dock"
                        ),
                        tr(
                            language,
                            "Toleo la v9.3 Muonekano Asili wa One UI 8.5 & Android 17: Tumerudisha kikamilifu muonekano wa awali uliopendwa — Jet Black Matte (Giza), Smoke Grey tulivu, mwangaza mwembamba wa Cherry Red unaoteleza robo duara, dock ya kuelea ya capsule na vichupo laini",
                            "v9.3 Restored Signature One UI 8.5 & Android 17 Design: Full return of the beloved visual identity — Jet Black Matte (Dark), calm Smoke Grey chrome, serene quarter-circle Cherry Red ambient edge, floating capsule dock, and expressive Outfit typography"
                        ),
                        tr(
                            language,
                            "Toleo la v9.1 Hesabu Halisi & Lipa Namba Sahihi: Usahihi kamili wa hesabu za Pesa Iliyoingia na Iliyotoka (ukiondoa marudio ya transfer/akiba/malipo ya ndani), viwango halisi vya Tanzania vya Lipa Namba (BURE TSh 0 kwa malipo ya bidhaa na ada rasmi za Wakala kwa kutoa pesa), na kitufe cha 'Weka Ada Halisi' cha kuandika ada halisi kutoka SMS",
                            "v9.1 Exact Money In/Out & True Lipa Namba Tariffs: 100% accurate Money In/Out ledger totals (preventing double-counting from internal transfers, savings & deposits), true Tanzania Lipa Namba tariffs (FREE TZS 0 merchant payments and official Wakala cash-out rates), plus a 'Custom Fee' field to enter exact SMS/agent fees"
                        ),
                        tr(
                            language,
                            "Toleo la v9.0 Full System Upgrade: Backup ya nyuma isiyokatizwa hata ukifunga app haraka, afya ya mfumo ya moja kwa moja (live), vidhibiti kamili vya Ulinzi wa Kuondoa App (Device Admin + Interceptor) na All Files Access moja kwa moja kwenye Mipangilio, pamoja na ukaguzi wa toleo jipya kwa mguso 1",
                            "v9.0 Full System Upgrade: Non-cancellable process-level background WAL flush & vault backup, live synchronized System Health telemetry, complete in-Settings Uninstall Guard & All Files Access controls, and 1-tap update check from the System Control Center"
                        ),
                        tr(
                            language,
                            "Toleo la v8.2 Hifadhi ya Ndani ya App & Chaguo la Uninstall: Wakati wa kuondoa app, mfumo unakuuliza wazi kama unafuta app pekee huku data zikibaki salama au unafuta app na data zote kabisa, pamoja na chaguo rasmi la Android 'Keep app data'",
                            "v8.2 Dedicated App Storage & Uninstall Choice: Uninstalling now explicitly asks whether to keep all data safely or wipe both app and backups permanently, backed by Android's native 'Keep app data' prompt"
                        ),
                        tr(
                            language,
                            "Toleo la v8.1 Zero-Loss Vault & Motion Upgrade: Ulinzi kamili wa data kuzuia backup tupu/ndogo kufuta rekodi zako, urejeshaji wa kiotomatiki wa miamala, bili, ankara, akiba na pending zote kutoka historia ya simu bila kufuta rekodi mpya, animation laini za mfumo mzima, na Light Mode ya White Milk 60% yenye Neon Cherry Red",
                            "v8.1 Zero-Loss Vault & Motion Upgrade: Full anti-shrink backup shield preventing empty or smaller snapshots from overwriting your data, automatic multi-table recovery (transactions, bills, invoices, savings & pending) from phone backup history without clobbering live entries, upgraded app-wide animations, and 60% White Milk Light Mode with Neon Cherry Red edge glow"
                        ),
                        tr(
                            language,
                            "Udhibiti Kamili wa Bili (Binafsi vs Nyumbani): Chagua na ubadilishe kwa urahisi kati ya Bili Binafsi na Bili ya Nyumbani wakati wa kuongeza au kuhariri bili bila kulazimishwa na mfumo",
                            "Full Bill Scope Control (Personal vs Household): Explicitly choose or edit whether any bill is Personal or Household without forced auto-routing"
                        ),
                        tr(
                            language,
                            "Kituo cha Mfumo v8: Uboreshaji kamili wa hatua 5 (Cache, Urejeshaji Salio & Akiba, SQLite WAL, Backup ya Simu & RAM) pamoja na uthibitisho wa papo hapo, na Settings fupi safi bila marudio",
                            "v8 System Center: Deep 5-stage System Optimizer (Cache, Ledger & Savings Recovery, SQLite WAL, Phone Backup & RAM) with instant verification banner, interactive Auto/Eco/Balanced/High performance modes, and streamlined clutter-free Settings"
                        ),
                        tr(
                            language,
                            "Akiba Endelevu & Bili nadhifu: Rekodi zote za Akiba za miezi iliyopita zinahifadhiwa na kurejeshwa kiotomatiki hadi lengo litimie; kadi mpya za Bili ya Nyumbani na Bili Binafsi zenye urefu sawa na maandishi angavu",
                            "Continuous Akiba & Upgraded Bills: Past months' savings records auto-recover and stay intact until goal completion, plus equal-height Household & Personal Bill switcher/cards with sharp, readable typography"
                        ),
                        tr(
                            language,
                            "Neon Tulivu ya Robo Duara: Mwangaza mwembamba sana wa Cherry Red unaoteleza taratibu (sekunde 20) kutoka kushoto juu na kufifia kulia chini",
                            "Slow Serene Quarter-Circle Neon: Ultra-thin Cherry Red ambient filament drifting serenely (20s) from top-left to vanish at bottom-right"
                        ),
                        tr(
                            language,
                            "Hesabu Halisi Kiotomatiki: Kiliingia, Kimetumika na Kimebaki (Salio) vinafuata 100% miamala uliyoiweka kwa shilingi halisi bila makato ya kimyakimya au takwimu za uongo",
                            "Exact Auto-Accounting: Money In, Total Spent, and Remaining Balance strictly follow 100% of your recorded transactions down to the exact shilling with zero silent fees or fabricated stats"
                        ),
                        tr(
                            language,
                            "Muonekano wa Jet Black Matte: Background halisi ya kawaida ya Jet Black safi bila 3D, ikipambwa na Smoke Grey tulivu na mwangaza mwembamba sana wa Cherry Red",
                            "Jet Black Matte Design: Clean true Jet Black default background with flat matte Smoke Grey surfaces and serene ultra-thin Cherry Red edge backlight"
                        ),
                        tr(
                            language,
                            "Ulinzi wa Uthabiti (Stability Shield): Ukurasa wa Akiba (Savings) na animation/Canvas zote zimeimarishwa kuzuia app kujifunga kwenye simu yoyote",
                            "Stability Shield: Hardened Savings screen, progress shimmers & Canvas backdrops across every screen for crash-free smoothness"
                        ),
                        tr(
                            language,
                            "Kituo cha Mfumo (Settings Control Center) chenye afya ya mfumo 0–100, hali ya ulinzi/hifadhi na kitufe cha kuboresha mfumo & kukagua salio papo hapo",
                            "New Settings System Control Center with live 0–100 health score, security/backup/engine status, and 1-tap Optimize & Ledger Verification"
                        ),
                        tr(
                            language,
                            "Utafutaji & Amri za Haraka (Global Command Palette) unaotafuta hadi njia za malipo (M-Pesa/Tigo Pesa) na kuruka kwenda ukurasa wowote kwa mguso 1",
                            "Upgraded Global Search & Quick Commands supporting payment-channel search (M-Pesa/Tigo Pesa) and 1-tap module jumping"
                        ),
                        tr(
                            language,
                            "Salio Halisi la Akaunti za Wallet, Ankara zilizolipwa kama Nyaraka za Kumbukumbu (PDF) na Labour Charge kuingia moja kwa moja Wallet",
                            "Exact Wallet Account Balance Reconciliation, permanent Paid Invoice PDF archive, and direct-to-Wallet Labour Charge recognition"
                        ),
                        tr(
                            language,
                            "Dashboard Quick Hub (Miamala, Bili, Akiba, Excel), kipimo cha Afya ya Biashara chenye mwendo na baa za maendeleo zinazojijaza laini mfumo mzima",
                            "Dashboard Quick Command Grid, animated Business Health gauge, and smooth metric progress bars across every module"
                        )
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        highlights.forEach { itemText ->
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = colors.income,
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(15.dp)
                                )
                                Text(
                                    text = itemText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Founder & Direct Support Card (Mr Reg Kimaro + WhatsApp & Call)
            MengiCard(
                modifier = Modifier.testTag("about_founder_card"),
                contentPadding = 16.dp
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr(language, "FOUNDER BY", "FOUNDER BY"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = FOUNDER_NAME,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "$FOUNDER_PHONE_DISPLAY · WhatsApp / Call",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            val waIntent = Intent(Intent.ACTION_VIEW, Uri.parse(FOUNDER_WHATSAPP_URL))
                            runCatching { context.startActivity(waIntent) }
                        },
                        shape = ReUiButtonShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.income,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("about_founder_whatsapp_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Chat,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "WhatsApp",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    FilledTonalButton(
                        onClick = {
                            val callIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$FOUNDER_PHONE_E164"))
                            runCatching { context.startActivity(callIntent) }
                        },
                        shape = ReUiButtonShape,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("about_founder_call_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Call,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = tr(language, "Piga Simu", "Call"),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Official Copyright & Anti-Cloning Intellectual Property Card
            MengiCard(
                modifier = Modifier.testTag("about_copyright_card"),
                contentPadding = 16.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.incomeSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Copyright,
                            contentDescription = null,
                            tint = colors.income,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr(language, "HATIMILIKI & HAKI MILIKI", "COPYRIGHT & INTELLECTUAL PROPERTY"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.income
                        )
                        Text(
                            text = "© ${CopyrightVault.COPYRIGHT_YEARS} ${CopyrightVault.APP_BRAND}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${tr(language, "Mmiliki", "Owner")}: ${CopyrightVault.COPYRIGHT_HOLDER}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(
                        text = if (copyrightIntegrity.isAuthentic) {
                            tr(language, "Halisi", "Authentic")
                        } else {
                            tr(language, "Onyo", "Alert")
                        },
                        containerColor = if (copyrightIntegrity.isAuthentic) colors.incomeSoft else colors.expenseSoft,
                        contentColor = if (copyrightIntegrity.isAuthentic) colors.income else colors.expense
                    )
                }

                Spacer(Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.subtleSurface,
                    border = BorderStroke(1.dp, colors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${tr(language, "Kitambulisho Halisi", "Package ID")}: ${copyrightIntegrity.installedPackageId}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (copyrightIntegrity.ownershipSeal.isNotBlank()) {
                            Text(
                                text = "${tr(language, "Muhuri wa Umiliki", "Ownership Seal")}: ${copyrightIntegrity.ownershipSeal}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${tr(language, "Cheti cha Saini", "Cert SHA-256")}: ${copyrightIntegrity.signingCertShort}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                OutlinedButton(
                    onClick = onCopyCopyrightCertificate,
                    shape = ReUiButtonShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("about_copy_copyright_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = tr(language, "Nakili Hati ya Hatimiliki", "Copy Copyright Certificate"),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
        }
    }
}
