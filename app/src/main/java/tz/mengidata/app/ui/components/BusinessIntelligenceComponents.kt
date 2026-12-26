package tz.mengidata.app.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalFireDepartment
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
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
    val accentInk: Color,
    val softBg: Color,
    val borderColor: Color
)

private fun healthEmeraldTone(isDark: Boolean): HealthTone = HealthTone(
    accentInk = if (isDark) Color(0xFF4ADE9B) else Color(0xFF0E7A55),
    softBg = if (isDark) Color(0xFF141C18) else Color(0xFFEAF7F1),
    borderColor = if (isDark) Color(0xFF284237) else Color(0xFFBEE3D2)
)

private fun healthNeutralActiveTone(isDark: Boolean): HealthTone = HealthTone(
    accentInk = if (isDark) Color(0xFFE8E8EC) else Color(0xFF161C2B),
    softBg = if (isDark) Color(0xFF242428) else Color(0xFFEBEFF6),
    borderColor = if (isDark) Color(0xFF3A3A40) else Color(0xFFCFD8E6)
)

private fun healthAmberTone(isDark: Boolean): HealthTone = HealthTone(
    accentInk = if (isDark) Color(0xFFE8B968) else Color(0xFFA6620C),
    softBg = if (isDark) Color(0xFF201C14) else Color(0xFFFCF3E3),
    borderColor = if (isDark) Color(0xFF423826) else Color(0xFFE8D1A3)
)

private fun healthCrimsonTone(isDark: Boolean): HealthTone = HealthTone(
    accentInk = if (isDark) Color(0xFFF26D85) else Color(0xFFB82940),
    softBg = if (isDark) Color(0xFF221518) else Color(0xFFFCECEF),
    borderColor = if (isDark) Color(0xFF46282F) else Color(0xFFEBC3CB)
)

private fun healthMutedTone(isDark: Boolean): HealthTone = HealthTone(
    accentInk = if (isDark) Color(0xFF9A9AA2) else Color(0xFF5A6478),
    softBg = if (isDark) Color(0xFF202024) else Color(0xFFEDF1F7),
    borderColor = if (isDark) Color(0xFF323236) else Color(0xFFD5DCE8)
)

private fun healthLetterGrade(score: Int, isEmpty: Boolean): String = when {
    isEmpty -> "—"
    score >= 90 -> "A+"
    score >= 80 -> "A"
    score >= 70 -> "B+"
    score >= 60 -> "B"
    score >= 45 -> "C"
    else -> "D"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BusinessHealthScoreCard(
    report: BusinessHealthReport,
    language: AppLanguage,
    modifier: Modifier = Modifier,
    masked: Boolean = false,
    onNavigateModule: (String) -> Unit = {}
) {
    val colors = LocalMengiColors.current
    val isDark = colors.isDark
    val perf = LocalDevicePerformance.current
    val animationsActive = perf.enableChartAnimations && perf.animationScale > 0.01f
    val isEmptyLedger = report.score == 0 && report.insights.any { it.id == "empty_ledger" }

    val animSpecFloat = if (!animationsActive) {
        snap<Float>()
    } else {
        tween(durationMillis = perf.scaledDuration(720), easing = FastOutSlowInEasing)
    }
    val animSpecInt = if (!animationsActive) {
        snap<Int>()
    } else {
        tween(durationMillis = perf.scaledDuration(720), easing = FastOutSlowInEasing)
    }

    val targetMarginFrac = if (isEmptyLedger) 0f else (report.profitMarginPct.toFloat() / 40f).coerceIn(0f, 1f)
    val targetCollectFrac = if (isEmptyLedger) 0f else (report.collectionRatePct.toFloat() / 100f).coerceIn(0f, 1f)
    val targetRunwayFrac = if (isEmptyLedger) 0f else (report.cashRunwayMonths.toFloat() / 6f).coerceIn(0f, 1f)

    val animatedScore by animateIntAsState(
        targetValue = report.score,
        animationSpec = animSpecInt,
        label = "health_score_int"
    )
    val animMargin by animateFloatAsState(targetMarginFrac, animSpecFloat, label = "health_margin_f")
    val animCollect by animateFloatAsState(targetCollectFrac, animSpecFloat, label = "health_collect_f")
    val animRunway by animateFloatAsState(targetRunwayFrac, animSpecFloat, label = "health_runway_f")

    val gradeTone = if (isEmptyLedger) {
        healthMutedTone(isDark)
    } else {
        when (report.grade) {
            HealthGrade.EXCELLENT -> healthEmeraldTone(isDark)
            HealthGrade.GOOD -> healthNeutralActiveTone(isDark)
            HealthGrade.CAUTION -> healthAmberTone(isDark)
            HealthGrade.CRITICAL -> healthCrimsonTone(isDark)
        }
    }
    val gradeBadgeText = if (isEmptyLedger) {
        tr(language, "Tayari", "Ready")
    } else {
        report.grade.label(language)
    }
    val letterGrade = healthLetterGrade(report.score, isEmptyLedger)
    val verdictLine = if (isEmptyLedger) {
        tr(language, "Rekodi muamala kupata ramani", "Log an entry to map health")
    } else {
        when (report.grade) {
            HealthGrade.EXCELLENT -> tr(language, "Mtiririko imara na makusanyo safi", "Strong flow & steady collections")
            HealthGrade.GOOD -> tr(language, "Mwenendo mzuri — dumisha nidhamu", "Balanced pulse — stay consistent")
            HealthGrade.CAUTION -> tr(language, "Angalia gharama na madeni ya nje", "Watch burn & open receivables")
            HealthGrade.CRITICAL -> tr(language, "Inahitaji hatua za haraka sasa", "Immediate cash attention needed")
        }
    }

    val marginStr = String.format(Locale.US, "%.0f%%", report.profitMarginPct)
    val marginTone = when {
        isEmptyLedger -> healthMutedTone(isDark)
        report.profitMarginPct >= 20.0 -> healthEmeraldTone(isDark)
        report.profitMarginPct >= 0.0 -> healthNeutralActiveTone(isDark)
        else -> healthCrimsonTone(isDark)
    }
    val marginStatus = when {
        isEmptyLedger -> "—"
        report.profitMarginPct >= 20.0 -> tr(language, "Juu", "Strong")
        report.profitMarginPct >= 0.0 -> tr(language, "Wastani", "Fair")
        else -> tr(language, "Hasara", "Loss")
    }

    val collectStr = String.format(Locale.US, "%.0f%%", report.collectionRatePct)
    val collectTone = when {
        isEmptyLedger -> healthMutedTone(isDark)
        report.collectionRatePct >= 85.0 -> healthEmeraldTone(isDark)
        report.collectionRatePct >= 55.0 -> healthNeutralActiveTone(isDark)
        else -> healthAmberTone(isDark)
    }
    val collectStatus = when {
        isEmptyLedger -> "—"
        report.collectionRatePct >= 85.0 -> tr(language, "Safi", "High")
        report.collectionRatePct >= 55.0 -> tr(language, "Wastani", "Fair")
        else -> tr(language, "Chini", "Low")
    }

    val runwayStr = String.format(Locale.US, "%.1fm", report.cashRunwayMonths)
    val runwayTone = when {
        isEmptyLedger -> healthMutedTone(isDark)
        report.cashRunwayMonths >= 3.0 -> healthEmeraldTone(isDark)
        report.cashRunwayMonths >= 1.0 -> healthNeutralActiveTone(isDark)
        else -> healthAmberTone(isDark)
    }
    val runwayStatus = when {
        isEmptyLedger -> "—"
        report.cashRunwayMonths >= 3.0 -> tr(language, "Salama", "Safe")
        report.cashRunwayMonths >= 1.0 -> tr(language, "Wastani", "Fair")
        else -> tr(language, "Chini", "Low")
    }

    var insightsExpanded by remember { mutableStateOf(false) }
    var showDiagnosticsSheet by remember { mutableStateOf(false) }
    var diagnosticsInitialTab by remember { mutableStateOf(0) }

    val cardBg = MaterialTheme.colorScheme.surface
    val cardBorderColor = if (isDark) Color(0xFF323236) else Color(0xFFD5DCE8)
    val recessedTileBg = if (isDark) Color(0xFF0C0C0D) else Color(0xFFF3F6FB)
    val recessedTileBorder = if (isDark) Color(0xFF28282C) else Color(0xFFE0E6F0)
    val inactiveDotColor = if (isDark) Color(0xFF2E2E33) else Color(0xFFD7DFEC)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("business_health_card"),
        shape = RoundedCornerShape(26.dp),
        color = cardBg,
        border = BorderStroke(1.dp, cardBorderColor),
        shadowElevation = if (isDark) 0.dp else 2.dp
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Subtle architectural dot-grid + ambient wash anchored top-right behind radar
            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(26.dp))
            ) {
                if (size.width <= 1f || size.height <= 1f) return@Canvas
                // Soft ambient radial tint anchored around the radar side (upper right)
                val radarOrigin = Offset(size.width * 0.80f, size.height * 0.24f)
                val washRadius = (size.width * 0.56f).coerceAtLeast(12f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            gradeTone.accentInk.copy(alpha = if (isDark) 0.13f else 0.09f),
                            Color.Transparent
                        ),
                        center = radarOrigin,
                        radius = washRadius
                    ),
                    center = radarOrigin,
                    radius = washRadius
                )
                // Top razor accent highlight bar
                val hairlineW = (size.width * 0.36f).coerceAtLeast(24f)
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            gradeTone.accentInk.copy(alpha = if (isDark) 0.72f else 0.60f),
                            Color.Transparent
                        ),
                        startX = 24.dp.toPx(),
                        endX = 24.dp.toPx() + hairlineW
                    ),
                    start = Offset(24.dp.toPx(), 1.dp.toPx()),
                    end = Offset(24.dp.toPx() + hairlineW, 1.dp.toPx()),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                // Precision architectural micro-dot matrix on upper-right quadrant
                val step = 16.dp.toPx()
                val dotColor = if (isDark) {
                    Color.White.copy(alpha = 0.045f)
                } else {
                    Color(0xFF161C2B).copy(alpha = 0.04f)
                }
                val startX = (size.width * 0.52f)
                val maxY = (size.height * 0.52f).coerceAtMost(185.dp.toPx())
                var y = 18.dp.toPx()
                while (y < maxY) {
                    var x = startX
                    while (x < size.width - 14.dp.toPx()) {
                        drawCircle(color = dotColor, radius = 1.dp.toPx(), center = Offset(x, y))
                        x += step
                    }
                    y += step
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                // 1. TOP STAGE: Asymmetric Monumental Index (Left) + Live 3-Axis Radar Triangle (Right)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        // Crisp Engine Eyebrow with live pulsing sonar dot
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            PulsingStatusDot(
                                color = gradeTone.accentInk,
                                size = 7.dp
                            )
                            Text(
                                text = tr(language, "AFYA YA BIASHARA", "BUSINESS HEALTH"),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 11.5.sp,
                                    letterSpacing = 0.75.sp
                                ),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Balanced Tabular Score + Grade Stamp + /100
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "$animatedScore",
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontSize = 48.sp,
                                    lineHeight = 50.sp,
                                    letterSpacing = (-0.8).sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                            Column(
                                modifier = Modifier.padding(bottom = 5.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                horizontalAlignment = Alignment.Start
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = gradeTone.accentInk,
                                    border = BorderStroke(0.5.dp, gradeTone.borderColor)
                                ) {
                                    Text(
                                        text = letterGrade,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontSize = 12.sp,
                                            lineHeight = 14.sp,
                                            letterSpacing = 0.2.sp
                                        ),
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDark) Color(0xFF0A0A0B) else Color.White,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = "/100",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 12.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Readable Verdict Line
                        Text(
                            text = verdictLine,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 13.sp,
                                lineHeight = 18.sp
                            ),
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(Modifier.height(1.dp))

                        // Grade pill + optional real MoM delta pill
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = gradeTone.softBg,
                                border = BorderStroke(1.dp, gradeTone.borderColor)
                            ) {
                                Text(
                                    text = gradeBadgeText,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 11.5.sp,
                                        letterSpacing = 0.1.sp
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = gradeTone.accentInk,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp)
                                )
                            }
                            report.incomeMoMDeltaPct?.let { delta ->
                                if (delta.isFinite()) {
                                    val up = delta >= 0.0
                                    val deltaTone = if (up) healthEmeraldTone(isDark) else healthCrimsonTone(isDark)
                                    val sign = if (up) "+" else ""
                                    Surface(
                                        shape = CircleShape,
                                        color = deltaTone.softBg,
                                        border = BorderStroke(0.8.dp, deltaTone.borderColor)
                                    ) {
                                        Text(
                                            text = "$sign${String.format(Locale.US, "%.0f%%", delta)} MoM",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontSize = 11.5.sp,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            fontWeight = FontWeight.Bold,
                                            color = deltaTone.accentInk,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.width(10.dp))

                    // Signature Live 3-Axis Balance Triangle Radar
                    HealthRadarTriangle(
                        marginFrac = animMargin,
                        collectFrac = animCollect,
                        runwayFrac = animRunway,
                        accent = gradeTone.accentInk,
                        ringColor = if (isDark) Color(0xFF3A3A40) else Color(0xFFD0D8E5),
                        nodeRingColor = cardBg,
                        isDark = isDark,
                        isEmpty = isEmptyLedger,
                        animationsActive = animationsActive,
                        topLabel = tr(language, "F", "M"),
                        rightLabel = tr(language, "M", "C"),
                        leftLabel = tr(language, "U", "R")
                    )
                }

                Spacer(Modifier.height(16.dp))

                // 2. MIDDLE STAGE: 3-Column Bento Pillar Strip with 5-Dot Signal Strength Meters
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HealthBentoPillarTile(
                        label = tr(language, "FAIDA", "MARGIN"),
                        value = marginStr,
                        status = marginStatus,
                        fraction = animMargin,
                        accent = marginTone.accentInk,
                        bgColor = recessedTileBg,
                        borderColor = recessedTileBorder,
                        inactiveDotColor = inactiveDotColor,
                        modifier = Modifier.weight(1f)
                    )
                    HealthBentoPillarTile(
                        label = tr(language, "MAKUSANYO", "COLLECT"),
                        value = collectStr,
                        status = collectStatus,
                        fraction = animCollect,
                        accent = collectTone.accentInk,
                        bgColor = recessedTileBg,
                        borderColor = recessedTileBorder,
                        inactiveDotColor = inactiveDotColor,
                        modifier = Modifier.weight(1f)
                    )
                    HealthBentoPillarTile(
                        label = tr(language, "UHIMILIVU", "RUNWAY"),
                        value = runwayStr,
                        status = runwayStatus,
                        fraction = animRunway,
                        accent = runwayTone.accentInk,
                        bgColor = recessedTileBg,
                        borderColor = recessedTileBorder,
                        inactiveDotColor = inactiveDotColor,
                        modifier = Modifier.weight(1f)
                    )
                }

                // 3. Compact Risk Alert Badges (only when overdue/alerts exist)
                val hasAlerts = report.overdueBillsCount > 0 || report.overdueInvoicesCount > 0 || report.budgetAlertsCount > 0
                if (hasAlerts) {
                    Spacer(Modifier.height(12.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (report.overdueBillsCount > 0) {
                            HealthAlertChip(
                                text = tr(language, "Bili · ${report.overdueBillsCount}", "Bills · ${report.overdueBillsCount}"),
                                tone = healthCrimsonTone(isDark)
                            )
                        }
                        if (report.overdueInvoicesCount > 0) {
                            HealthAlertChip(
                                text = tr(language, "Ankara · ${report.overdueInvoicesCount}", "Invoices · ${report.overdueInvoicesCount}"),
                                tone = healthAmberTone(isDark)
                            )
                        }
                        if (report.budgetAlertsCount > 0) {
                            HealthAlertChip(
                                text = tr(language, "Bajeti · ${report.budgetAlertsCount}", "Budget · ${report.budgetAlertsCount}"),
                                tone = healthAmberTone(isDark)
                            )
                        }
                    }
                }

                // 4. Editorial Insights Feed with Semantic Icon Badges
                if (report.insights.isNotEmpty()) {
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tr(language, "USHAURI WA HARAKA", "KEY INSIGHTS"),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 11.5.sp,
                                letterSpacing = 0.75.sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            shape = CircleShape,
                            color = recessedTileBg,
                            border = BorderStroke(0.8.dp, recessedTileBorder)
                        ) {
                            Text(
                                text = "${report.insights.size}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 11.5.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    val visibleInsights = if (insightsExpanded || report.insights.size <= 2) {
                        report.insights
                    } else {
                        report.insights.take(2)
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        visibleInsights.forEach { insight ->
                            InsightRowItem(
                                insight = insight,
                                language = language,
                                tileBg = recessedTileBg,
                                tileBorder = recessedTileBorder
                            )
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
                                        tr(language, "Funga", "Less")
                                    } else {
                                        tr(language, "+$hiddenCount zaidi", "+$hiddenCount more")
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = if (insightsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // 5. Clean Full-Width Stacked Diagnostic Engine (Kinachokula pesa, Wapi inapotea, Nini kifanyike)
                val diag = report.diagnostics
                val hasLeaks = diag.leaks.isNotEmpty()
                val leakTone = if (diag.estimatedLeakTotal > 0.005 || hasLeaks) {
                    healthCrimsonTone(isDark)
                } else {
                    healthEmeraldTone(isDark)
                }
                val topEatTone = when {
                    diag.topCategorySharePct >= 50f -> healthCrimsonTone(isDark)
                    diag.topCategorySharePct >= 35f -> healthAmberTone(isDark)
                    else -> healthNeutralActiveTone(isDark)
                }
                if (diag.hasData) {
                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(
                        thickness = 0.8.dp,
                        color = recessedTileBorder
                    )
                    Spacer(Modifier.height(12.dp))

                    // Telemetry Section Header Strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tr(language, "UCHAMBUZI WA INJINI", "ENGINE DIAGNOSIS"),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 11.5.sp,
                                letterSpacing = 0.75.sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            shape = CircleShape,
                            color = recessedTileBg,
                            border = BorderStroke(0.8.dp, recessedTileBorder)
                        ) {
                            Text(
                                text = tr(
                                    language,
                                    "Rekodi ${diag.totalRecordsAnalyzed}",
                                    "${diag.totalRecordsAnalyzed} records"
                                ),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 11.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        // Row 1: Full-Width Card — What Eats Most Cash
                        val topShareFrac = (diag.topCategorySharePct / 100f).coerceIn(0f, 1f)
                        Surface(
                            onClick = {
                                diagnosticsInitialTab = 1
                                showDiagnosticsSheet = true
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("bh_card_top_drain_tile"),
                            shape = RoundedCornerShape(16.dp),
                            color = recessedTileBg,
                            border = BorderStroke(1.dp, recessedTileBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(topEatTone.softBg),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.LocalFireDepartment,
                                                contentDescription = null,
                                                tint = topEatTone.accentInk,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                        Text(
                                            text = tr(language, "KINACHOKULA PESA ZAIDI", "EATING MOST CASH"),
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontSize = 11.sp,
                                                letterSpacing = 0.45.sp
                                            ),
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        if (diag.topCategoryAmount > 0.005) {
                                            val amtStr = if (masked) "••••" else FormatUtils.formatCompactMoney(diag.topCategoryAmount, diag.currency)
                                            Surface(
                                                shape = CircleShape,
                                                color = topEatTone.softBg,
                                                border = BorderStroke(0.75.dp, topEatTone.borderColor)
                                            ) {
                                                Text(
                                                    text = "$amtStr · ${diag.topCategorySharePct.roundToInt()}%",
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontSize = 11.5.sp,
                                                        fontFeatureSettings = "tnum"
                                                    ),
                                                    fontWeight = FontWeight.Bold,
                                                    color = topEatTone.accentInk,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = diag.topCategoryLabel(language).ifBlank {
                                        diag.topPayeeName.ifBlank { tr(language, "Bado hakuna matumizi", "No expenses recorded") }
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontSize = 15.sp,
                                        lineHeight = 20.sp
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape)
                                        .background(inactiveDotColor)
                                ) {
                                    if (topShareFrac > 0.01f) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(topShareFrac.coerceAtLeast(0.05f))
                                                .height(6.dp)
                                                .clip(CircleShape)
                                                .background(topEatTone.accentInk)
                                        )
                                    }
                                }

                                if (diag.topPayeeName.isNotBlank() && diag.topPayeeAmount > 0.005) {
                                    val payeeAmt = if (masked) "••••" else FormatUtils.formatCompactMoney(diag.topPayeeAmount, diag.currency)
                                    Text(
                                        text = tr(
                                            language,
                                            "Mpokeaji / matumizi makuu: ${diag.topPayeeName} ($payeeAmt)",
                                            "Top destination: ${diag.topPayeeName} ($payeeAmt)"
                                        ),
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 12.5.sp,
                                            lineHeight = 17.sp,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Row 2: Full-Width Card — Where Money Is Leaking
                        val topLeak = diag.leaks.firstOrNull()
                        Surface(
                            onClick = {
                                diagnosticsInitialTab = 2
                                showDiagnosticsSheet = true
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("bh_card_leak_tile"),
                            shape = RoundedCornerShape(16.dp),
                            color = if (hasLeaks) leakTone.softBg else recessedTileBg,
                            border = BorderStroke(
                                1.dp,
                                if (hasLeaks) leakTone.borderColor else recessedTileBorder
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (hasLeaks) cardBg else leakTone.softBg),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (hasLeaks) Icons.Rounded.WarningAmber else Icons.Rounded.Shield,
                                                contentDescription = null,
                                                tint = leakTone.accentInk,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                        Text(
                                            text = tr(language, "WAPI PESA INAPOTEA", "WHERE MONEY LEAKS"),
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontSize = 11.sp,
                                                letterSpacing = 0.45.sp
                                            ),
                                            fontWeight = FontWeight.Bold,
                                            color = if (hasLeaks) leakTone.accentInk else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        val leakPillStr = when {
                                            diag.estimatedLeakTotal > 0.005 -> if (masked) "••••" else FormatUtils.formatCompactMoney(diag.estimatedLeakTotal, diag.currency)
                                            topLeak != null -> if (masked) "••••" else FormatUtils.formatCompactMoney(topLeak.impactAmount, diag.currency)
                                            else -> tr(language, "Shwari (0%)", "Clean (0%)")
                                        }
                                        Surface(
                                            shape = CircleShape,
                                            color = cardBg,
                                            border = BorderStroke(0.75.dp, leakTone.borderColor)
                                        ) {
                                            Text(
                                                text = leakPillStr,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontSize = 11.5.sp,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                fontWeight = FontWeight.Bold,
                                                color = leakTone.accentInk,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                            contentDescription = null,
                                            tint = leakTone.accentInk,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = topLeak?.title(language) ?: tr(
                                        language,
                                        "Hakuna upotevu wa wazi uliogunduliwa",
                                        "No unexplained spend leaks found"
                                    ),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontSize = 14.5.sp,
                                        lineHeight = 19.sp
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )

                                if (topLeak != null) {
                                    Text(
                                        text = topLeak.why(language),
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 12.5.sp,
                                            lineHeight = 17.5.sp,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        fontWeight = FontWeight.Normal,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Row 3: Full-Width Card — What To Do Next Spotlight
                        val topDirective = diag.actionPlan.firstOrNull()
                        if (topDirective != null) {
                            Surface(
                                onClick = {
                                    diagnosticsInitialTab = 3
                                    showDiagnosticsSheet = true
                                },
                                shape = RoundedCornerShape(16.dp),
                                color = gradeTone.softBg,
                                border = BorderStroke(1.dp, gradeTone.borderColor),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("bh_card_action_directive_banner")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(26.dp)
                                                    .clip(CircleShape)
                                                    .background(gradeTone.accentInk),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Bolt,
                                                    contentDescription = null,
                                                    tint = if (isDark) Color(0xFF0A0A0B) else Color.White,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                            Text(
                                                text = tr(language, "NINI KIFANYIKE SASA", "WHAT TO DO NEXT"),
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontSize = 11.sp,
                                                    letterSpacing = 0.55.sp
                                                ),
                                                fontWeight = FontWeight.Bold,
                                                color = gradeTone.accentInk,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            if (diag.potentialRecoverableAmount > 0.005) {
                                                val recStr = if (masked) "••••" else FormatUtils.formatCompactMoney(diag.potentialRecoverableAmount, diag.currency)
                                                Surface(
                                                    shape = CircleShape,
                                                    color = cardBg,
                                                    border = BorderStroke(0.8.dp, gradeTone.borderColor)
                                                ) {
                                                    Text(
                                                        text = tr(language, "Okoa ~$recStr", "Save ~$recStr"),
                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                            fontSize = 11.5.sp,
                                                            fontFeatureSettings = "tnum"
                                                        ),
                                                        fontWeight = FontWeight.Bold,
                                                        color = gradeTone.accentInk,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                contentDescription = null,
                                                tint = gradeTone.accentInk,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = topDirective.title(language),
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontSize = 14.5.sp,
                                            lineHeight = 19.sp
                                        ),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = topDirective.actionStep(language),
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 12.5.sp,
                                            lineHeight = 18.sp,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        fontWeight = FontWeight.Normal,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                } else {
                    Spacer(Modifier.height(14.dp))
                }

                Button(
                    onClick = {
                        diagnosticsInitialTab = 0
                        showDiagnosticsSheet = true
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("business_health_diagnostics_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Analytics,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = tr(
                            language,
                            "Chambua Data Zote & Pata Ushauri",
                            "Analyze All Data & Get Advice"
                        ),
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }

    if (showDiagnosticsSheet) {
        BusinessHealthDiagnosticsSheet(
            diagnostics = report.diagnostics,
            language = language,
            masked = masked,
            initialTab = diagnosticsInitialTab,
            onNavigateModule = onNavigateModule,
            onDismiss = { showDiagnosticsSheet = false }
        )
    }
}

@Composable
private fun HealthRadarTriangle(
    marginFrac: Float,
    collectFrac: Float,
    runwayFrac: Float,
    accent: Color,
    ringColor: Color,
    nodeRingColor: Color,
    isDark: Boolean,
    isEmpty: Boolean,
    animationsActive: Boolean,
    topLabel: String,
    rightLabel: String,
    leftLabel: String,
    modifier: Modifier = Modifier
) {
    val breathPhase: Float
    val sweepAngle: Float
    if (animationsActive) {
        val transition = rememberInfiniteTransition(label = "bh_radar_motion")
        val bp by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "bh_radar_breath"
        )
        val sa by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 7200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "bh_radar_sweep"
        )
        breathPhase = bp
        sweepAngle = sa
    } else {
        breathPhase = 0f
        sweepAngle = -90f
    }

    val safeM = if (marginFrac.isFinite()) marginFrac.coerceIn(0f, 1f) else 0f
    val safeC = if (collectFrac.isFinite()) collectFrac.coerceIn(0f, 1f) else 0f
    val safeR = if (runwayFrac.isFinite()) runwayFrac.coerceIn(0f, 1f) else 0f

    Box(
        modifier = modifier.size(134.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp)
        ) {
            if (size.width <= 4f || size.height <= 4f) return@Canvas
            val cx = size.width / 2f
            val cy = size.height * 0.54f
            val maxR = (size.minDimension * 0.49f).coerceAtLeast(8f)

            val anglesRad = floatArrayOf(
                (-90f * PI / 180f).toFloat(),
                (30f * PI / 180f).toFloat(),
                (150f * PI / 180f).toFloat()
            )

            fun vertex(angle: Float, scale: Float): Offset = Offset(
                x = cx + cos(angle) * maxR * scale,
                y = cy + sin(angle) * maxR * scale
            )

            // 1. Subtle ambient circular radar dial outline
            drawCircle(
                color = ringColor.copy(alpha = if (isDark) 0.25f else 0.35f),
                radius = maxR * 1.06f,
                center = Offset(cx, cy),
                style = Stroke(width = 0.8.dp.toPx())
            )

            // 2. Three concentric equilateral triangle grids
            for (level in listOf(0.36f, 0.68f, 1.0f)) {
                val triPath = Path().apply {
                    val p0 = vertex(anglesRad[0], level)
                    val p1 = vertex(anglesRad[1], level)
                    val p2 = vertex(anglesRad[2], level)
                    moveTo(p0.x, p0.y)
                    lineTo(p1.x, p1.y)
                    lineTo(p2.x, p2.y)
                    close()
                }
                drawPath(
                    path = triPath,
                    color = ringColor.copy(alpha = if (level == 1.0f) 0.90f else 0.48f),
                    style = Stroke(width = if (level == 1.0f) 1.1.dp.toPx() else 0.75.dp.toPx())
                )
            }

            // 3. Radial axis spokes
            for (a in anglesRad) {
                drawLine(
                    color = ringColor.copy(alpha = 0.55f),
                    start = Offset(cx, cy),
                    end = vertex(a, 1.0f),
                    strokeWidth = 0.8.dp.toPx()
                )
            }

            // 4. Whisper-thin rotating radar sweep hand
            if (animationsActive && !isEmpty) {
                val sweepRad = (sweepAngle * PI / 180f).toFloat()
                val sweepEnd = vertex(sweepRad, 1.0f)
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.Transparent, accent.copy(alpha = 0.40f)),
                        start = Offset(cx, cy),
                        end = sweepEnd
                    ),
                    start = Offset(cx, cy),
                    end = sweepEnd,
                    strokeWidth = 1.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // 5. Data Polygon or Empty Dashed Triangle
            if (isEmpty) {
                val dashPath = Path().apply {
                    val p0 = vertex(anglesRad[0], 0.46f)
                    val p1 = vertex(anglesRad[1], 0.46f)
                    val p2 = vertex(anglesRad[2], 0.46f)
                    moveTo(p0.x, p0.y)
                    lineTo(p1.x, p1.y)
                    lineTo(p2.x, p2.y)
                    close()
                }
                drawPath(
                    path = dashPath,
                    color = accent.copy(alpha = 0.5f),
                    style = Stroke(
                        width = 1.4.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    )
                )
                drawCircle(color = accent.copy(alpha = 0.5f), radius = 2.5.dp.toPx(), center = Offset(cx, cy))
            } else {
                val pulseBoost = if (animationsActive) (breathPhase * 0.03f) else 0f
                val v0 = vertex(anglesRad[0], (0.14f + safeM * 0.86f + pulseBoost).coerceIn(0.14f, 1.0f))
                val v1 = vertex(anglesRad[1], (0.14f + safeC * 0.86f + pulseBoost).coerceIn(0.14f, 1.0f))
                val v2 = vertex(anglesRad[2], (0.14f + safeR * 0.86f + pulseBoost).coerceIn(0.14f, 1.0f))

                val dataPath = Path().apply {
                    moveTo(v0.x, v0.y)
                    lineTo(v1.x, v1.y)
                    lineTo(v2.x, v2.y)
                    close()
                }

                // Translucent radial fill inside polygon
                drawPath(
                    path = dataPath,
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = if (isDark) 0.42f else 0.30f),
                            accent.copy(alpha = if (isDark) 0.14f else 0.10f)
                        ),
                        center = Offset(cx, cy),
                        radius = maxR
                    )
                )
                // Crisp outer polygon stroke
                drawPath(
                    path = dataPath,
                    color = accent,
                    style = Stroke(
                        width = 2.0.dp.toPx(),
                        join = StrokeJoin.Round,
                        cap = StrokeCap.Round
                    )
                )

                // Subtle sonar ring around top vertex node
                if (animationsActive) {
                    drawCircle(
                        color = accent.copy(alpha = (1f - breathPhase) * 0.38f),
                        radius = 4.5.dp.toPx() + breathPhase * 5.dp.toPx(),
                        center = v0
                    )
                }

                // Luminous vertex anchor nodes
                for (pt in listOf(v0, v1, v2)) {
                    drawCircle(color = nodeRingColor, radius = 4.6.dp.toPx(), center = pt)
                    drawCircle(color = accent, radius = 3.0.dp.toPx(), center = pt)
                }
            }
        }

        // Crisp typographic axis labels pinned cleanly outside the 3 triangle points
        Text(
            text = topLabel,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, letterSpacing = 0.3.sp),
            fontWeight = FontWeight.Bold,
            color = accent,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 0.dp)
        )
        Text(
            text = leftLabel,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, letterSpacing = 0.3.sp),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 6.dp, bottom = 5.dp)
        )
        Text(
            text = rightLabel,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, letterSpacing = 0.3.sp),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 6.dp, bottom = 5.dp)
        )
    }
}

@Composable
private fun HealthBentoPillarTile(
    label: String,
    value: String,
    status: String,
    fraction: Float,
    accent: Color,
    bgColor: Color,
    borderColor: Color,
    inactiveDotColor: Color,
    modifier: Modifier = Modifier
) {
    val safeFrac = if (fraction.isFinite()) fraction.coerceIn(0f, 1f) else 0f
    val litDots = (safeFrac * 5f).roundToInt().coerceIn(0, 5)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(20.dp)
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    letterSpacing = 0.35.sp
                ),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 19.sp,
                    lineHeight = 22.sp,
                    letterSpacing = (-0.3).sp,
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false
            )

            // 5-Dot Tactile Signal Strength Meter
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (i in 0 until 5) {
                    val active = i < litDots
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(if (active) accent else inactiveDotColor)
                    )
                }
            }

            Text(
                text = status,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 11.5.sp,
                    letterSpacing = 0.1.sp
                ),
                fontWeight = FontWeight.SemiBold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HealthAlertChip(
    text: String,
    tone: HealthTone
) {
    Surface(
        shape = CircleShape,
        color = tone.softBg,
        border = BorderStroke(1.dp, tone.borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(tone.accentInk)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp),
                fontWeight = FontWeight.Bold,
                color = tone.accentInk,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun InsightRowItem(
    insight: BusinessInsight,
    language: AppLanguage,
    tileBg: Color,
    tileBorder: Color
) {
    val isDark = LocalMengiColors.current.isDark
    val tone = when (insight.severity) {
        InsightSeverity.POSITIVE -> healthEmeraldTone(isDark)
        InsightSeverity.INFO -> healthNeutralActiveTone(isDark)
        InsightSeverity.WARNING -> healthAmberTone(isDark)
        InsightSeverity.ACTION -> healthCrimsonTone(isDark)
    }
    val icon = when (insight.severity) {
        InsightSeverity.POSITIVE -> Icons.AutoMirrored.Rounded.TrendingUp
        InsightSeverity.INFO -> Icons.Rounded.Info
        InsightSeverity.WARNING -> Icons.Rounded.WarningAmber
        InsightSeverity.ACTION -> Icons.Rounded.ErrorOutline
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = tileBg,
        border = BorderStroke(0.9.dp, tileBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tone.softBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tone.accentInk,
                    modifier = Modifier.size(17.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = insight.title(language),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 14.sp,
                        lineHeight = 19.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = insight.detail(language),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp
                    ),
                    fontWeight = FontWeight.Normal,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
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
