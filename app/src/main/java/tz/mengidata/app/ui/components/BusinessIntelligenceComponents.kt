package tz.mengidata.app.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tz.mengidata.app.data.accounting.AutoAccountingEngine
import tz.mengidata.app.data.accounting.BusinessHealthReport
import tz.mengidata.app.data.accounting.BusinessInsight
import tz.mengidata.app.data.accounting.HealthGrade
import tz.mengidata.app.data.accounting.InsightSeverity
import tz.mengidata.app.data.accounting.PartyDirectoryEngine
import tz.mengidata.app.data.accounting.PartyRole
import tz.mengidata.app.data.accounting.PartySummary
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.i18n.tr
import tz.mengidata.app.system.LocalDevicePerformance
import tz.mengidata.app.ui.theme.LocalMengiColors
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private data class HealthTone(
    val badgeBg: Color,
    val accentInk: Color,
    val softBg: Color
) {
    val onBadge: Color
        get() = if (badgeBg.luminance() > 0.42f) Color(0xFF0A0F1A) else Color.White
}

private fun healthEmeraldTone(isDark: Boolean): HealthTone = HealthTone(
    badgeBg = if (isDark) Color(0xFF1F7A59) else Color(0xFF047857),
    accentInk = if (isDark) Color(0xFF6EE7B7) else Color(0xFF047857),
    softBg = if (isDark) Color(0xFF132920) else Color(0xFFE7F8F1)
)

private fun healthBlueTone(isDark: Boolean): HealthTone = HealthTone(
    badgeBg = if (isDark) Color(0xFF2563EB) else Color(0xFF1D4ED8),
    accentInk = if (isDark) Color(0xFF82B8FF) else Color(0xFF1D4ED8),
    softBg = if (isDark) Color(0xFF132136) else Color(0xFFEAF2FF)
)

private fun healthAmberTone(isDark: Boolean): HealthTone = HealthTone(
    badgeBg = if (isDark) Color(0xFFB4781F) else Color(0xFFB45309),
    accentInk = if (isDark) Color(0xFFF3C978) else Color(0xFFB45309),
    softBg = if (isDark) Color(0xFF2A2112) else Color(0xFFFEF4DE)
)

private fun healthCrimsonTone(isDark: Boolean): HealthTone = HealthTone(
    badgeBg = if (isDark) Color(0xFFA82C46) else Color(0xFFBE123C),
    accentInk = if (isDark) Color(0xFFFF96A8) else Color(0xFFBE123C),
    softBg = if (isDark) Color(0xFF2D151B) else Color(0xFFFDECEF)
)

private fun healthNeutralTone(isDark: Boolean): HealthTone = HealthTone(
    badgeBg = if (isDark) Color(0xFF3E3E46) else Color(0xFF475569),
    accentInk = if (isDark) Color(0xFFC4C6D2) else Color(0xFF475569),
    softBg = if (isDark) Color(0xFF202127) else Color(0xFFEEF2F7)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BusinessHealthScoreCard(
    report: BusinessHealthReport,
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    val colors = LocalMengiColors.current
    val isDark = colors.isDark
    val perf = LocalDevicePerformance.current
    val isEmptyLedger = report.score == 0 && report.insights.any { it.id == "empty_ledger" }
    val animatedProgress by animateFloatAsState(
        targetValue = (report.score / 100f).coerceIn(0f, 1f),
        animationSpec = if (!perf.enableChartAnimations || perf.animationScale <= 0.01f) {
            snap()
        } else {
            tween(durationMillis = perf.scaledDuration(620), easing = FastOutSlowInEasing)
        },
        label = "health_gauge"
    )
    val animatedScore by animateIntAsState(
        targetValue = report.score,
        animationSpec = if (!perf.enableChartAnimations || perf.animationScale <= 0.01f) {
            snap()
        } else {
            tween(durationMillis = perf.scaledDuration(620), easing = FastOutSlowInEasing)
        },
        label = "health_score_int"
    )

    val gradeTone: HealthTone
    val gradeIcon: ImageVector
    val verdictHeadline: String
    val verdictDetail: String
    val activeZoneIndex: Int

    if (isEmptyLedger) {
        gradeTone = healthBlueTone(isDark)
        gradeIcon = Icons.Rounded.AutoAwesome
        verdictHeadline = tr(language, "Tayari kuanza kupima", "Ready to measure")
        verdictDetail = tr(
            language,
            "Ongeza muamala wako wa kwanza ili kuona afya halisi ya biashara yako.",
            "Record your first entry to unlock your live business health score."
        )
        activeZoneIndex = -1
    } else {
        when (report.grade) {
            HealthGrade.EXCELLENT -> {
                gradeTone = healthEmeraldTone(isDark)
                gradeIcon = Icons.Rounded.Verified
                verdictHeadline = tr(language, "Biashara iko imara sana!", "Business is thriving!")
                verdictDetail = tr(
                    language,
                    "Faida, akiba na mzunguko wa fedha viko katika kiwango bora.",
                    "Profit margin, cash reserve, and flow are in great shape."
                )
                activeZoneIndex = 3
            }
            HealthGrade.GOOD -> {
                gradeTone = healthBlueTone(isDark)
                gradeIcon = Icons.Rounded.ThumbUp
                verdictHeadline = tr(language, "Biashara inaenda vizuri", "Business is healthy")
                verdictDetail = tr(
                    language,
                    "Mwenendo ni mzuri — endelea kudhibiti matumizi na ukusanyaji.",
                    "Steady performance — keep tracking expenses and collections."
                )
                activeZoneIndex = 2
            }
            HealthGrade.CAUTION -> {
                gradeTone = healthAmberTone(isDark)
                gradeIcon = Icons.Rounded.WarningAmber
                verdictHeadline = tr(language, "Inahitaji uangalizi", "Needs close watch")
                verdictDetail = tr(
                    language,
                    "Punguza matumizi yasiyo ya lazima na fuatilia bili au madai.",
                    "Tighten spending and stay ahead of bills or overdue invoices."
                )
                activeZoneIndex = 1
            }
            HealthGrade.CRITICAL -> {
                gradeTone = healthCrimsonTone(isDark)
                gradeIcon = Icons.Rounded.ErrorOutline
                verdictHeadline = tr(language, "Chukua hatua sasa", "Action needed now")
                verdictDetail = tr(
                    language,
                    "Matumizi au bili zimelemea mapato — kagua ushauri hapa chini.",
                    "Outflows or overdue items are pressuring cash — review tips below."
                )
                activeZoneIndex = 0
            }
        }
    }

    var insightsExpanded by remember { mutableStateOf(false) }

    MengiCard(
        modifier = modifier.testTag("business_health_card"),
        contentPadding = 18.dp
    ) {
        // 1. Clean Minimal Executive Header + Tonal Status Capsule
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = CircleShape,
                    color = gradeTone.softBg,
                    border = BorderStroke(1.dp, gradeTone.accentInk.copy(alpha = if (isDark) 0.30f else 0.22f)),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.AutoGraph,
                            contentDescription = null,
                            tint = gradeTone.accentInk,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = tr(language, "Afya ya Biashara", "Business Health"),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 17.sp,
                            lineHeight = 21.sp
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = tr(language, "Tathmini ya moja kwa moja", "Live financial pulse"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            Surface(
                shape = CircleShape,
                color = gradeTone.softBg,
                border = BorderStroke(1.dp, gradeTone.accentInk.copy(alpha = if (isDark) 0.34f else 0.24f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(gradeTone.accentInk)
                    )
                    Text(
                        text = if (isEmptyLedger) tr(language, "Mpya", "New") else report.grade.label(language),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = gradeTone.accentInk,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // 2. Recessed Score Showcase: 240-Degree Precision Arc Gauge + Verdict + Slim 4-Zone Meter
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, colors.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // 240-degree precision open-arc gauge
                    Box(
                        modifier = Modifier.size(110.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val trackColor = if (isDark) Color(0xFF282A32) else Color(0xFFE2E8F2)
                        val arcColor = gradeTone.accentInk
                        val tipInner = if (isDark) Color(0xFF101216) else Color.White
                        Canvas(modifier = Modifier.size(110.dp)) {
                            val startAngle = 150f
                            val totalSweep = 240f
                            val strokePx = 9.5.dp.toPx()
                            val pad = strokePx / 2f + 2.dp.toPx()
                            val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)

                            // Subtle inner precision guide ring
                            drawArc(
                                color = trackColor.copy(alpha = 0.50f),
                                startAngle = startAngle,
                                sweepAngle = totalSweep,
                                useCenter = false,
                                topLeft = Offset(pad + 9.dp.toPx(), pad + 9.dp.toPx()),
                                size = Size(
                                    (arcSize.width - 18.dp.toPx()).coerceAtLeast(1f),
                                    (arcSize.height - 18.dp.toPx()).coerceAtLeast(1f)
                                ),
                                style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round)
                            )

                            // Base track arc
                            drawArc(
                                color = trackColor,
                                startAngle = startAngle,
                                sweepAngle = totalSweep,
                                useCenter = false,
                                topLeft = Offset(pad, pad),
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )

                            val sweep = totalSweep * animatedProgress
                            if (sweep > 0.5f) {
                                // Soft ambient outer ring
                                drawArc(
                                    color = arcColor.copy(alpha = if (isDark) 0.22f else 0.16f),
                                    startAngle = startAngle,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    topLeft = Offset(pad, pad),
                                    size = arcSize,
                                    style = Stroke(width = strokePx + 5.dp.toPx(), cap = StrokeCap.Round)
                                )
                                // Crisp active progress arc
                                drawArc(
                                    color = arcColor,
                                    startAngle = startAngle,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    topLeft = Offset(pad, pad),
                                    size = arcSize,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                )
                                // Crisp endpoint bead
                                val endAngleRad = (startAngle + sweep) * (PI / 180.0)
                                val radius = arcSize.width / 2f
                                val cx = size.width / 2f + (radius * cos(endAngleRad)).toFloat()
                                val cy = size.height / 2f + (radius * sin(endAngleRad)).toFloat()
                                drawCircle(
                                    color = arcColor,
                                    radius = strokePx * 0.58f,
                                    center = Offset(cx, cy)
                                )
                                drawCircle(
                                    color = tipInner,
                                    radius = strokePx * 0.26f,
                                    center = Offset(cx, cy)
                                )
                            }
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = "$animatedScore",
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontSize = 31.sp,
                                    lineHeight = 33.sp,
                                    letterSpacing = (-0.8).sp
                                ),
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "/ 100",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.5.sp,
                                    lineHeight = 13.sp
                                ),
                                fontWeight = FontWeight.Bold,
                                color = gradeTone.accentInk
                            )
                        }
                    }

                    // Instant Plain-Language Verdict
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = gradeIcon,
                                contentDescription = null,
                                tint = gradeTone.accentInk,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = verdictHeadline,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 16.sp,
                                    lineHeight = 20.sp
                                ),
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = verdictDetail,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 13.sp,
                                lineHeight = 18.sp
                            ),
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Slim 4-Zone Scale Bar (Clean Minimal Alignment)
                val zones = listOf(
                    Triple(tr(language, "Hatari", "Low"), healthCrimsonTone(isDark), 0),
                    Triple(tr(language, "Angalizo", "Fair"), healthAmberTone(isDark), 1),
                    Triple(tr(language, "Nzuri", "Good"), healthBlueTone(isDark), 2),
                    Triple(tr(language, "Imara", "Great"), healthEmeraldTone(isDark), 3)
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        zones.forEach { (_, zTone, zIdx) ->
                            val isReached = activeZoneIndex >= zIdx
                            val isCurrent = activeZoneIndex == zIdx
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(if (isCurrent) 7.dp else 5.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isCurrent -> zTone.accentInk
                                            isReached -> zTone.accentInk.copy(alpha = if (isDark) 0.45f else 0.38f)
                                            else -> if (isDark) Color(0xFF2C2E36) else Color(0xFFDCE3EE)
                                        }
                                    )
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        zones.forEach { (zLabel, zTone, zIdx) ->
                            val isCurrent = activeZoneIndex == zIdx
                            Text(
                                text = zLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                                fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (isCurrent) zTone.accentInk else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // 3. Balanced 3-Column Executive KPI Grid (Scannable in one glance)
        val marginStr = String.format(Locale.US, "%.0f%%", report.profitMarginPct)
        val marginTone = when {
            isEmptyLedger -> healthNeutralTone(isDark)
            report.profitMarginPct >= 20.0 -> healthEmeraldTone(isDark)
            report.profitMarginPct >= 0.0 -> healthBlueTone(isDark)
            else -> healthCrimsonTone(isDark)
        }
        val marginStatus = when {
            isEmptyLedger -> tr(language, "Subiri", "Pending")
            report.profitMarginPct >= 20.0 -> tr(language, "Faida kubwa", "Strong")
            report.profitMarginPct >= 0.0 -> tr(language, "Kuna faida", "Positive")
            else -> tr(language, "Hasara", "Loss")
        }

        val momDelta = report.incomeMoMDeltaPct
        val momStr = if (momDelta == null) {
            "—"
        } else {
            val sign = if (momDelta >= 0) "+" else ""
            "$sign${momDelta.roundToInt()}%"
        }
        val momTone = when {
            momDelta == null -> healthNeutralTone(isDark)
            momDelta > 0 -> healthEmeraldTone(isDark)
            momDelta < 0 -> healthCrimsonTone(isDark)
            else -> healthBlueTone(isDark)
        }
        val momIcon = when {
            momDelta == null -> Icons.Rounded.Timeline
            momDelta >= 0 -> Icons.AutoMirrored.Rounded.TrendingUp
            else -> Icons.AutoMirrored.Rounded.TrendingDown
        }
        val momStatus = when {
            momDelta == null -> tr(language, "Mwezi 1", "Month 1")
            momDelta > 0 -> tr(language, "Inapanda", "Growing")
            momDelta < 0 -> tr(language, "Imeshuka", "Declining")
            else -> tr(language, "Imetulia", "Steady")
        }

        val runwayStr = String.format(Locale.US, "%.1f %s", report.cashRunwayMonths, tr(language, "m", "mo"))
        val runwayTone = when {
            isEmptyLedger -> healthNeutralTone(isDark)
            report.cashRunwayMonths >= 3.0 -> healthEmeraldTone(isDark)
            report.cashRunwayMonths >= 1.0 -> healthBlueTone(isDark)
            else -> healthAmberTone(isDark)
        }
        val runwayStatus = when {
            isEmptyLedger -> tr(language, "Subiri", "Pending")
            report.cashRunwayMonths >= 3.0 -> tr(language, "Salama", "Safe")
            report.cashRunwayMonths >= 1.0 -> tr(language, "Wastani", "Fair")
            else -> tr(language, "Ongeza", "Low")
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HealthKpiMiniCard(
                title = tr(language, "Faida", "Margin"),
                value = marginStr,
                statusText = marginStatus,
                icon = Icons.Rounded.AccountBalanceWallet,
                tone = marginTone,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            HealthKpiMiniCard(
                title = tr(language, "Mwenendo", "Trend"),
                value = momStr,
                statusText = momStatus,
                icon = momIcon,
                tone = momTone,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            HealthKpiMiniCard(
                title = tr(language, "Uhimilivu", "Runway"),
                value = runwayStr,
                statusText = runwayStatus,
                icon = Icons.Rounded.Shield,
                tone = runwayTone,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }

        // 4. Compact Risk Chips (Surfaced only when overdue bills/invoices or budget alerts exist)
        val hasAlerts = report.overdueBillsCount > 0 || report.overdueInvoicesCount > 0 || report.budgetAlertsCount > 0
        if (hasAlerts) {
            Spacer(Modifier.height(10.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (report.overdueBillsCount > 0) {
                    HealthAlertChip(
                        text = tr(
                            language,
                            "Bili zilizochelewa: ${report.overdueBillsCount}",
                            "Overdue bills: ${report.overdueBillsCount}"
                        ),
                        tone = healthCrimsonTone(isDark)
                    )
                }
                if (report.overdueInvoicesCount > 0) {
                    HealthAlertChip(
                        text = tr(
                            language,
                            "Ankara zilizochelewa: ${report.overdueInvoicesCount}",
                            "Overdue invoices: ${report.overdueInvoicesCount}"
                        ),
                        tone = healthAmberTone(isDark)
                    )
                }
                if (report.budgetAlertsCount > 0) {
                    HealthAlertChip(
                        text = tr(
                            language,
                            "Bajeti zilizozidi: ${report.budgetAlertsCount}",
                            "Over budget: ${report.budgetAlertsCount}"
                        ),
                        tone = healthAmberTone(isDark)
                    )
                }
            }
        }

        // 5. Clean Grouped Insights Panel (Single sleek container + Expandable overflow)
        if (report.insights.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr(language, "Ushauri wa Haraka", "Actionable Insights"),
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.5.sp),
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        text = "${report.insights.size}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            val visibleInsights = if (insightsExpanded || report.insights.size <= 2) {
                report.insights
            } else {
                report.insights.take(2)
            }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, colors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    visibleInsights.forEachIndexed { idx, insight ->
                        InsightRowItem(insight = insight, language = language)
                        if (idx < visibleInsights.lastIndex) {
                            HorizontalDivider(
                                color = colors.cardBorder.copy(alpha = 0.72f),
                                thickness = 0.8.dp,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            )
                        }
                    }
                }
            }
            if (report.insights.size > 2) {
                val hiddenCount = report.insights.size - 2
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TextButton(
                        onClick = { insightsExpanded = !insightsExpanded },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("business_health_toggle_insights_btn")
                    ) {
                        Text(
                            text = if (insightsExpanded) {
                                tr(language, "Funga ushauri", "Show less")
                            } else {
                                tr(language, "Onyesha ushauri zaidi (+$hiddenCount)", "Show $hiddenCount more insights")
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = if (insightsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HealthKpiMiniCard(
    title: String,
    value: String,
    statusText: String,
    icon: ImageVector,
    tone: HealthTone,
    modifier: Modifier = Modifier
) {
    val colors = LocalMengiColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colors.cardBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tone.accentInk,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 17.sp,
                    lineHeight = 20.sp,
                    letterSpacing = (-0.3).sp
                ),
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(tone.accentInk)
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    fontWeight = FontWeight.Bold,
                    color = tone.accentInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HealthAlertChip(
    text: String,
    tone: HealthTone
) {
    val isDark = LocalMengiColors.current.isDark
    Surface(
        shape = CircleShape,
        color = tone.softBg,
        border = BorderStroke(0.9.dp, tone.accentInk.copy(alpha = if (isDark) 0.38f else 0.28f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = tone.accentInk,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                fontWeight = FontWeight.Bold,
                color = tone.accentInk,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun InsightRowItem(
    insight: BusinessInsight,
    language: AppLanguage
) {
    val isDark = LocalMengiColors.current.isDark
    val (icon, tone) = when (insight.severity) {
        InsightSeverity.POSITIVE -> Icons.Rounded.CheckCircle to healthEmeraldTone(isDark)
        InsightSeverity.INFO -> Icons.Rounded.Info to healthBlueTone(isDark)
        InsightSeverity.WARNING -> Icons.Rounded.WarningAmber to healthAmberTone(isDark)
        InsightSeverity.ACTION -> Icons.Rounded.NotificationsActive to healthCrimsonTone(isDark)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = tone.softBg,
            border = BorderStroke(0.9.dp, tone.accentInk.copy(alpha = if (isDark) 0.30f else 0.20f)),
            modifier = Modifier.size(34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tone.accentInk,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = insight.title(language),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 14.sp,
                    lineHeight = 19.sp
                ),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = insight.detail(language),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.5.sp,
                    lineHeight = 17.5.sp
                ),
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Universal Name Recognition Bar shared across Transactions, Bills, Savings, Invoices,
 * and Smart Auto-Entry. Suggests EVERY real name saved in any module and automatically
 * recognizes user-saved Household Bill names.
 */
@Composable
fun RecognizedNameSuggestionsBar(
    query: String,
    knownParties: List<PartySummary>,
    language: AppLanguage,
    onSelectParty: (PartySummary) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMengiColors.current
    val suggestions = remember(query, knownParties) {
        PartyDirectoryEngine.suggestParties(query, knownParties, limit = 10)
    }
    val matched = remember(query, knownParties) {
        PartyDirectoryEngine.matchParty(query, knownParties)
    }
    val learnedHouseholdNames = remember(knownParties) {
        PartyDirectoryEngine.householdNames(knownParties)
    }
    val trimmedQuery = query.trim()

    if (suggestions.isEmpty() && trimmedQuery.isBlank()) return

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (suggestions.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                suggestions.forEach { party ->
                    val isSelected = trimmedQuery.equals(party.name, ignoreCase = true)
                    val chipIcon = when (party.role) {
                        PartyRole.HOUSEHOLD -> Icons.Rounded.Home
                        PartyRole.SAVINGS -> Icons.Rounded.Savings
                        else -> Icons.Rounded.Person
                    }
                    val chipLabel = if (party.role == PartyRole.HOUSEHOLD) {
                        tr(language, "${party.name} · Nyumbani", "${party.name} · Household")
                    } else {
                        party.name
                    }
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectParty(party) },
                        shape = CircleShape,
                        leadingIcon = {
                            Icon(
                                imageVector = chipIcon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(chipLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.testTag(
                            "name_suggestion_${party.name.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), "_")}"
                        )
                    )
                }
            }
        }

        if (trimmedQuery.isNotBlank()) {
            val isHousehold = matched?.role == PartyRole.HOUSEHOLD ||
                AutoAccountingEngine.isHouseholdParty(trimmedQuery, learnedHouseholdNames)
            val (bannerBg, bannerBorder, bannerInk, bannerIcon, bannerText) = when {
                isHousehold -> {
                    val c = bucketVisualColors(tz.mengidata.app.data.accounting.AutoBucket.HOUSEHOLD_BILL)
                    Tuple5(
                        c.softBg,
                        c.border,
                        c.ink,
                        Icons.Rounded.Home,
                        tr(
                            language,
                            "$trimmedQuery · Bili ya Nyumbani",
                            "$trimmedQuery · Household Bill"
                        )
                    )
                }
                matched != null -> {
                    val modules = matched.modulesLabel(language)
                    val suffix = if (modules.isNotBlank()) " · $modules" else ""
                    Tuple5(
                        colors.incomeSoft,
                        colors.income,
                        colors.income,
                        Icons.Rounded.CheckCircle,
                        "${matched.name} (${matched.role.label(language)}$suffix)"
                    )
                }
                else -> {
                    Tuple5(
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.onPrimaryContainer,
                        Icons.Rounded.AutoAwesome,
                        tr(language, "Jina jipya: $trimmedQuery", "New name: $trimmedQuery")
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = bannerBg,
                border = BorderStroke(0.85.dp, bannerBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("name_recognition_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = bannerIcon,
                        contentDescription = null,
                        tint = bannerInk,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = bannerText,
                        style = MaterialTheme.typography.bodySmall,
                        color = bannerInk,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

private data class Tuple5<A, B, C, D, E>(
    val a: A,
    val b: B,
    val c: C,
    val d: D,
    val e: E
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PartyDirectorySheet(
    parties: List<PartySummary>,
    businessName: String,
    currency: String,
    language: AppLanguage,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalMengiColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("all") }

    val filtered = remember(parties, query, filter) {
        val q = query.trim().lowercase(Locale.ROOT)
        parties.filter { p ->
            val roleOk = when (filter) {
                "household" -> p.role == PartyRole.HOUSEHOLD || p.role == PartyRole.OWNER_BILLS
                "customers" -> p.role == PartyRole.CUSTOMER || p.role == PartyRole.BOTH
                "vendors" -> p.role == PartyRole.VENDOR || p.role == PartyRole.BOTH
                "savings" -> p.role == PartyRole.SAVINGS || p.savingsCount > 0
                "owing" -> p.unpaidReceivables > 0.005 || p.unpaidBills > 0.005
                else -> true
            }
            val searchOk = q.isEmpty() ||
                p.name.lowercase(Locale.ROOT).contains(q) ||
                p.phone.lowercase(Locale.ROOT).contains(q) ||
                p.email.lowercase(Locale.ROOT).contains(q) ||
                p.modulesLabel(language).lowercase(Locale.ROOT).contains(q)
            roleOk && searchOk
        }
    }

    val totalOwed = remember(parties) { parties.sumOf { it.unpaidReceivables } }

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
                .fillMaxHeight(0.88f)
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr(language, "Daftari la Majina na Wateja", "Names & Contacts Directory"),
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = tr(
                            language,
                            "Majina ${parties.size} · Madai: ${FormatUtils.formatCompactMoney(totalOwed, currency)}",
                            "${parties.size} names · Receivables: ${FormatUtils.formatCompactMoney(totalOwed, currency)}"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            ModernSearchBar(
                value = query,
                onValueChange = { query = it },
                placeholder = tr(language, "Tafuta jina, simu au barua pepe...", "Search name, phone or email..."),
                inputTestTag = "crm_search_input",
                clearContentDescription = tr(language, "Futa utafutaji", "Clear search"),
                matchCount = filtered.size
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "all" to tr(language, "Wote", "All"),
                    "household" to tr(language, "Nyumbani na Bili", "Household & Bills"),
                    "customers" to tr(language, "Wateja", "Customers"),
                    "vendors" to tr(language, "Wadau", "Vendors"),
                    "savings" to tr(language, "Akiba", "Savings"),
                    "owing" to tr(language, "Wenye Madai", "Owing")
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = filter == key,
                        onClick = { filter = key },
                        shape = CircleShape,
                        label = { Text(label) }
                    )
                }
            }

            if (filtered.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Rounded.Groups,
                    title = tr(language, "Hakuna jina lililopatikana", "No names found")
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.name.lowercase(Locale.ROOT) }) { party ->
                        MengiCard(contentPadding = 14.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                val badgeBg = when {
                                    party.role == PartyRole.HOUSEHOLD -> colors.incomeSoft
                                    party.role == PartyRole.SAVINGS -> colors.savingsSoft
                                    party.unpaidReceivables > 0.0 -> colors.warningSoft
                                    else -> MaterialTheme.colorScheme.primaryContainer
                                }
                                val badgeFg = when {
                                    party.role == PartyRole.HOUSEHOLD -> colors.income
                                    party.role == PartyRole.SAVINGS -> colors.savings
                                    party.unpaidReceivables > 0.0 -> colors.warning
                                    else -> MaterialTheme.colorScheme.primary
                                }
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(badgeBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = party.name.take(2).uppercase(Locale.ROOT),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = badgeFg
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = party.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        StatusPill(
                                            text = party.role.label(language),
                                            containerColor = colors.subtleSurface,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (party.unpaidReceivables > 0.005) {
                                            StatusPill(
                                                text = "${tr(language, "Anadaiwa", "Owes")} ${FormatUtils.formatCompactMoney(party.unpaidReceivables, currency)}",
                                                containerColor = colors.warningSoft,
                                                contentColor = colors.warning
                                            )
                                        }
                                        if (party.unpaidBills > 0.005) {
                                            StatusPill(
                                                text = "${tr(language, "Bado kulipa", "To pay")} ${FormatUtils.formatCompactMoney(party.unpaidBills, currency)}",
                                                containerColor = colors.expenseSoft,
                                                contentColor = colors.expense
                                            )
                                        }
                                    }
                                    val modulesText = party.modulesLabel(language)
                                    if (modulesText.isNotBlank()) {
                                        Text(
                                            text = modulesText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (party.phone.isNotBlank()) {
                                    IconButton(
                                        onClick = {
                                            val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${party.phone}"))
                                            runCatching { context.startActivity(dial) }
                                        }
                                    ) {
                                        Icon(
                                            Icons.Rounded.Call,
                                            contentDescription = tr(language, "Piga simu", "Call"),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                if (party.unpaidReceivables > 0.005) {
                                    IconButton(
                                        onClick = {
                                            val msg = tr(
                                                language,
                                                "Habari ${party.name}, tunakukumbusha salio la ankara ${FormatUtils.formatMoney(party.unpaidReceivables, currency)} kutoka ${businessName.ifBlank { "VaultLedger" }}. Asante!",
                                                "Hello ${party.name}, friendly reminder of your outstanding invoice balance of ${FormatUtils.formatMoney(party.unpaidReceivables, currency)} with ${businessName.ifBlank { "VaultLedger" }}. Thank you!"
                                            )
                                            val send = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, msg)
                                            }
                                            runCatching { context.startActivity(Intent.createChooser(send, null)) }
                                        }
                                    ) {
                                        Icon(
                                            Icons.Rounded.Share,
                                            contentDescription = tr(language, "Tuma ukumbusho", "Send reminder"),
                                            tint = colors.warning
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${tr(language, "Mapato", "In")}: ${FormatUtils.formatCompactMoney(party.totalReceived, currency)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.income,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "${tr(language, "Malipo", "Out")}: ${FormatUtils.formatCompactMoney(party.totalPaidOut, currency)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.expense,
                                    fontWeight = FontWeight.Medium
                                )
                                if (party.savingsTotal > 0.005) {
                                    Text(
                                        text = "${tr(language, "Akiba", "Savings")}: ${FormatUtils.formatCompactMoney(party.savingsTotal, currency)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.savings,
                                        fontWeight = FontWeight.Medium
                                    )
                                } else {
                                    Text(
                                        text = "${party.totalRecordCount} ${tr(language, "rekodi", "records")}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
