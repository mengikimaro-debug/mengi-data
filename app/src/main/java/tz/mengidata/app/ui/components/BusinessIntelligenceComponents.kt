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
    val animSpecFloat = if (!perf.enableChartAnimations || perf.animationScale <= 0.01f) {
        snap<Float>()
    } else {
        tween(durationMillis = perf.scaledDuration(680), easing = FastOutSlowInEasing)
    }
    val animSpecInt = if (!perf.enableChartAnimations || perf.animationScale <= 0.01f) {
        snap<Int>()
    } else {
        tween(durationMillis = perf.scaledDuration(680), easing = FastOutSlowInEasing)
    }
    val animatedProgress by animateFloatAsState(
        targetValue = (report.score / 100f).coerceIn(0f, 1f),
        animationSpec = animSpecFloat,
        label = "health_gauge"
    )
    val animatedScore by animateIntAsState(
        targetValue = report.score,
        animationSpec = animSpecInt,
        label = "health_score_int"
    )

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

    var insightsExpanded by remember { mutableStateOf(false) }

    MengiCard(
        modifier = modifier.testTag("business_health_card"),
        contentPadding = 18.dp
    ) {
        // 1. Minimal Executive Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(gradeTone.accentInk)
                )
                Text(
                    text = tr(language, "Afya ya Biashara", "Business Health"),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 16.sp,
                        lineHeight = 20.sp,
                        letterSpacing = (-0.2).sp
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "0–100",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.5.sp,
                    letterSpacing = 0.4.sp,
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(10.dp))

        // 2. Centered Architectural Precision Tick-Arc Dial
        val trackColor = if (isDark) Color(0xFF2A2A2E) else Color(0xFFE3E8F1)
        val unlitTickColor = if (isDark) Color(0xFF2F2F34) else Color(0xFFD5DCE8)
        val beadCoreColor = MaterialTheme.colorScheme.surface
        val activeArcColor = gradeTone.accentInk

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Canvas(
                modifier = Modifier
                    .width(244.dp)
                    .height(148.dp)
            ) {
                val startAngle = 172f
                val totalSweep = 196f
                val cx = size.width / 2f
                val cy = size.height * 0.80f
                val radius = size.width * 0.375f
                val strokePx = 10.dp.toPx()
                val arcSize = Size(radius * 2f, radius * 2f)
                val arcTopLeft = Offset(cx - radius, cy - radius)

                // Outer precision chronograph ticks (37 notches)
                val tickCount = 36
                val tickInner = radius + strokePx * 0.5f + 5.5.dp.toPx()
                for (i in 0..tickCount) {
                    val frac = i.toFloat() / tickCount.toFloat()
                    val isMajor = i % 9 == 0
                    val tickOuter = tickInner + if (isMajor) 7.dp.toPx() else 4.dp.toPx()
                    val angleRad = (startAngle + totalSweep * frac) * (PI / 180.0)
                    val cosA = cos(angleRad).toFloat()
                    val sinA = sin(angleRad).toFloat()
                    val isLit = frac <= animatedProgress && animatedProgress > 0.005f
                    drawLine(
                        color = if (isLit) activeArcColor.copy(alpha = if (isMajor) 0.95f else 0.72f) else unlitTickColor,
                        start = Offset(cx + tickInner * cosA, cy + tickInner * sinA),
                        end = Offset(cx + tickOuter * cosA, cy + tickOuter * sinA),
                        strokeWidth = if (isMajor) 2.dp.toPx() else 1.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Base neutral track arc
                drawArc(
                    color = trackColor,
                    startAngle = startAngle,
                    sweepAngle = totalSweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )

                val sweep = totalSweep * animatedProgress
                if (sweep > 0.6f) {
                    // Subtle ambient halo behind active arc
                    drawArc(
                        color = activeArcColor.copy(alpha = if (isDark) 0.14f else 0.11f),
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx + 6.dp.toPx(), cap = StrokeCap.Round)
                    )
                    // Sharp active progress arc
                    drawArc(
                        color = activeArcColor,
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                    // Precision endpoint bead
                    val endAngleRad = (startAngle + sweep) * (PI / 180.0)
                    val bx = cx + radius * cos(endAngleRad).toFloat()
                    val by = cy + radius * sin(endAngleRad).toFloat()
                    drawCircle(
                        color = activeArcColor,
                        radius = 7.dp.toPx(),
                        center = Offset(bx, by)
                    )
                    drawCircle(
                        color = beadCoreColor,
                        radius = 3.dp.toPx(),
                        center = Offset(bx, by)
                    )
                }
            }

            // Centered Score Display + Status Pill nestled cleanly inside the arch
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "$animatedScore",
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 48.sp,
                            lineHeight = 48.sp,
                            letterSpacing = (-1.6).sp,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "/100",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 13.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 7.dp)
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = gradeTone.softBg,
                    border = BorderStroke(1.dp, gradeTone.borderColor)
                ) {
                    Text(
                        text = gradeBadgeText,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.sp,
                            letterSpacing = 0.2.sp
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = gradeTone.accentInk,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 5.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // 3. Single Hairline-Divided 3-Column Metric Strip (Zero Nested Boxes)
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

        val runwayStr = String.format(Locale.US, "%.1f%s", report.cashRunwayMonths, tr(language, "m", "m"))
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

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, colors.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max)
                    .padding(vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HealthMetricColumn(
                    label = tr(language, "Faida", "Margin"),
                    value = marginStr,
                    status = marginStatus,
                    accent = marginTone.accentInk,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight(0.72f)
                        .background(colors.cardBorder)
                )
                HealthMetricColumn(
                    label = tr(language, "Makusanyo", "Collected"),
                    value = collectStr,
                    status = collectStatus,
                    accent = collectTone.accentInk,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight(0.72f)
                        .background(colors.cardBorder)
                )
                HealthMetricColumn(
                    label = tr(language, "Uhimilivu", "Runway"),
                    value = runwayStr,
                    status = runwayStatus,
                    accent = runwayTone.accentInk,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 4. Compact Neutral Risk Badges (Only surfaced when overdue/budget alerts exist)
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

        // 5. Minimal Accent-Bar Insights List (Flat, Hairline-Separated)
        if (report.insights.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = colors.cardBorder, thickness = 1.dp)
            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr(language, "USHAURI", "INSIGHTS"),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        letterSpacing = 0.9.sp
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${report.insights.size}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.5.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(8.dp))

            val visibleInsights = if (insightsExpanded || report.insights.size <= 2) {
                report.insights
            } else {
                report.insights.take(2)
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                visibleInsights.forEachIndexed { idx, insight ->
                    InsightRowItem(insight = insight, language = language)
                    if (idx < visibleInsights.lastIndex) {
                        HorizontalDivider(
                            color = colors.cardBorder.copy(alpha = 0.65f),
                            thickness = 0.75.dp,
                            modifier = Modifier.padding(start = 13.dp)
                        )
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
    }
}

@Composable
private fun HealthMetricColumn(
    label: String,
    value: String,
    status: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 17.5.sp,
                lineHeight = 21.sp,
                letterSpacing = (-0.4).sp,
                fontFeatureSettings = "tnum"
            ),
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(5.5.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Text(
                text = status,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                softWrap = false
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
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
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
    language: AppLanguage
) {
    val isDark = LocalMengiColors.current.isDark
    val tone = when (insight.severity) {
        InsightSeverity.POSITIVE -> healthEmeraldTone(isDark)
        InsightSeverity.INFO -> healthNeutralActiveTone(isDark)
        InsightSeverity.WARNING -> healthAmberTone(isDark)
        InsightSeverity.ACTION -> healthCrimsonTone(isDark)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(tone.accentInk)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = insight.title(language),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 13.5.sp,
                    lineHeight = 18.sp
                ),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = insight.detail(language),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    lineHeight = 16.5.sp
                ),
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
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
