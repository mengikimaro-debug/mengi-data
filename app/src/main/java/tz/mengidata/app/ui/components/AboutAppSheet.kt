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
                                    "Injini ya uchambuzi wa data zote, kasi & ulinzi wa daftari",
                                    "Full-data business analyzer, speed & ledger security"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    val highlights = listOf(
                        tr(language, "v10.22.0 · Toleo jipya la VaultLedger (Full Luxury Edition): mwonekano wa dhahabu na satin, animations za spring katika mfumo mzima, na uboreshaji wa Wallet, Ankara, Bili na Miamala", "v10.22.0 · VaultLedger Full Luxury Edition release: champagne-gold & satin surfaces, choreographed spring animations app-wide, and unified Wallet, Invoice, Bill & Ledger precision"),
                        tr(language, "v10.21.0 · Maboresho kamili ya muonekano wa Luxury: mandhari yenye mwanga wa dhahabu (Champagne Gold), kadi za satin zenye mng'ao wa juu, vitufe vya chaguo vilivyochongwa, na animations laini za kuhama kati ya skrini", "v10.21.0 · Unmistakable Full Luxury redesign: ambient champagne-gold & crimson backdrop, satin gradient cards, gold-trimmed option pills, floating dock, and choreographed screen & dialog spring transitions"),
                        tr(language, "v10.20.0 · Mwonekano kamili wa Luxury kwa kila skrini, kadi, dirisha na kitufe (option pills zenye mng'ao wa juu, mguso wa spring, haptics na animations laini katika mfumo mzima)", "v10.20.0 · Full Luxury architecture across every screen, card, dialog, and option control (specular top-edge surfaces, weighted spring animations, tactile haptics, and smooth motion app-wide)"),
                        tr(language, "v10.19.0 · Rekodi za zamani kwenye Ledger, Bili na Wallet sasa zimewekwa katika muundo mdogo (minimize) kwa chaguo-msingi ili kuweka orodha safi, huku bili ambazo hazijalipwa zikibaki wazi na za zamani zikifunguliwa kwa mguso mmoja", "v10.19.0 · Older entries across Ledger, Bills, and Wallet lists are now cleanly minimized by default while keeping today's items and unpaid bills visible, with one-tap expand/collapse"),
                        tr(language, "v10.18.0 · Wallet sasa inatofautisha Cash Mkononi (Taslimu) na Akaunti za Simu/Benki (ukitoa Cash inapunguza Simu/Benki na kuongeza Cash), Ankara zimeongeza vipimo vya Qty (Meter, cm, kg, roll, n.k.), na orodha ya Depends imefanywa ndogo (minimize)", "v10.18.0 · Wallet now clearly separates physical Cash on Hand from Mobile & Bank accounts (Cash Out decreases Mobile/Bank and increases Cash), Invoices add Qty units (Meter, cm, kg, roll, etc.), and the Depends list is minimized by default"),
                        tr(language, "v10.17.0 · Utambuzi wa Ankara (Vifaa vya Mteja vs Labour Charge): pesa ya vifaa vya mteja haiingizwi Wallet na Labour Charge pekee ndiyo inaingia Wallet; pia Mfuko wa Fee ulioboreshwa kwa SMS zote za makato", "v10.17.0 · Smart Invoice Split (Client Materials vs Labour Charge): customer material funds stay out of Wallet while only Labour Charge enters Wallet, plus upgraded Network Fee SMS detection"),
                        tr(language, "v10.16.0 · Injini ya Data Zote & Ushauri sasa inatoa pointi za hatua na tag za moja kwa moja (Shida & Kipi Kipunguzwe) kwa kila eneo la biashara", "v10.16.0 · Full-Data Engine & Advice now highlights exact problem tags (Issue & Cut Target) plus clear bulleted action points across every business domain"),
                        tr(language, "v10.15.0 · Mwonekano mpya na fonti kali za Afya ya Biashara & Injini ya Data Zote (mpangilio safi usiojibana, usomaji mwepesi, na kadi za ushauri zilizonyooka)", "v10.15.0 · Refreshed Business Health & Full-Data Advisor UI and crisp typography (uncluttered hierarchy, clear Normal/Bold contrast, and clean diagnostic cards)"),
                        tr(language, "v10.14.0 · Toleo safi la Android lenye injini kamili ya Afya ya Biashara (Kinachokula pesa nyingi, Wapi inapotea, Hatari ya bili zilizochelewa & Nini kifanyike sasa)", "v10.14.0 · Pure Android release with full Business Health Diagnostic Engine (Top Cash Drain, Money Leaks, Overdue Risk & What To Do Next advice)"),
                        tr(language, "v10.13.0 · Mwongozo wa haraka wa Afya ya Biashara kwenye Dashibodi & Menyu (Kinachokula pesa zaidi, Wapi inapotea, na Nini kifanyike sasa)", "v10.13.0 · Android Phone Business Health quick diagnosis on Dashboard & Menu (Top Cash Drain, Money Leaks, and What To Do Next actions)"),
                        tr(language, "v10.12.0 · Injini kamili ya Afya ya Biashara inayochambua data zote za mfumo (Mapato, Matumizi, Wallet/SMS, Ankara, Bili, Akiba & Usalama) na kutoa ushauri wa moja kwa moja", "v10.12.0 · Full All-Data Business Health Analyzer & Advisory Engine auditing every app module (Revenue, Leaks, Wallet/SMS, Invoices, Bills, Savings & Security) with actionable guidance"),
                        tr(language, "v10.11.0 · Mpangilio mpya wa Bento kwa skrini zote (simu & tablet) · Namba zinazolingana (tnum) & vitufe vyenye mguso wa 48dp", "v10.11.0 · Full Bento & adaptive layout upgrade (mobile & tablet) · Tabular digit alignment & 48dp touch targets"),
                        tr(language, "v10.10.0 · Mpangilio wa madirisha (pop-view) · Mfumo wa Window ulioboreshwa", "v10.10.0 · Unified pop-view dialogs · Streamlined window-first layout"),
                        tr(language, "v10.8.0 · Mtambo wa Android & Windows x64 uliosawazishwa · Kadi za uchambuzi mpya", "v10.8.0 · Unified Android & Windows x64 engine · Enhanced telemetry cards"),
                        tr(language, "v10.5.0 · Rangi za tahadhari matumizi yakiwa makubwa · Arifa kwanza bila auto-add", "v10.5.0 · Dynamic spending-alert colors · Notify-first protection (no silent auto-add)"),
                        tr(language, "v10.4.0 · Afya ya Biashara mpya: Radar ya mhimili 3, daraja la herufi (A+–D) & kadi za Bento", "v10.4.0 · Redesigned Business Health: Live 3-axis radar, letter grade (A+–D) & Bento telemetry"),
                        tr(language, "v10.3.0 · Animation za kipekee (Android & Windows) · Ledger mpya & fonti kali", "v10.3.0 · Signature animations (Android & Windows) · Upgraded Ledger & crisp fonts"),
                        tr(language, "v10.2.0 · Afya ya Biashara mpya · Maandishi mafupi · Windows x64", "v10.2.0 · New Business Health dial · Cleaner copy · Windows x64"),
                        tr(language, "v10.1.0 · Dark Mode: Jet Black 60% · Smoke Grey 30% · Jet Grey 10%", "v10.1.0 · Dark Mode: 60% Jet Black · 30% Smoke Grey · 10% Jet Grey"),
                        tr(language, "v10.0.0 · Kila mwezi unajitegemea · Room v10 · Utambuzi SMS", "v10.0.0 · Strict monthly isolation · Room v10 · Live SMS detection"),
                        tr(language, "v9.8 · Uwiano wa Dashibodi & Wallet · Afya ya Biashara", "v9.8 · Unified Dashboard & Wallet · Business Health gauge"),
                        tr(language, "v9.7 · Pop-view za Wallet · Hesabu halisi ya fedha", "v9.7 · Wallet pop-views · Real cashflow ledger"),
                        tr(language, "v9.6 · Mwonekano wa Matte · Update imara", "v9.6 · Matte UI · Hardened updater"),
                        tr(language, "v9.5 · Rangi kwa kila aikoni · Bill Bar mpya", "v9.5 · Unique icon colors · Redesigned Bill Bar"),
                        tr(language, "v9.4 · Light Mode mpya · Fonti kali", "v9.4 · Refreshed Light Mode · Crisp typography"),
                        tr(language, "v9.1 · Viwango halisi vya Lipa Namba & Ada", "v9.1 · Exact Lipa Namba tariffs & custom fee"),
                        tr(language, "v9.0 · Backup ya nyuma · Uninstall Guard", "v9.0 · Background WAL backup · Uninstall Guard"),
                        tr(language, "v8.1 · Ulinzi wa data · Urejeshaji wa rekodi", "v8.1 · Anti-shrink backup · Multi-table recovery")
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
