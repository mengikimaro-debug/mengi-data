package tz.mengidata.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tz.mengidata.app.data.accounting.AutoBucket
import tz.mengidata.app.data.accounting.BillCategoryTab
import tz.mengidata.app.data.accounting.BillLedgerEntry
import tz.mengidata.app.data.accounting.BillsComparisonSummary
import tz.mengidata.app.data.accounting.DailyBillGroup
import tz.mengidata.app.data.accounting.HigherBillCategory
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.i18n.tr
import tz.mengidata.app.system.LocalDevicePerformance
import tz.mengidata.app.ui.theme.LocalMengiColors
import kotlin.math.roundToInt

/**
 * Matte Android 17 comparison card inside the Bills tab showing Household Bill vs
 * Personal Bill totals, daily averages, today's breakdown, and clearly highlighting
 * which category is currently higher.
 */
@Composable
fun BillsComparisonOverviewCard(
    summary: BillsComparisonSummary,
    selectedTab: BillCategoryTab,
    currency: String,
    language: AppLanguage,
    onSelectTab: (BillCategoryTab) -> Unit,
    onPayAllDueBills: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMengiColors.current
    val householdColors = bucketVisualColors(AutoBucket.HOUSEHOLD_BILL)
    val personalColors = bucketVisualColors(AutoBucket.BILL)

    val householdPct = (summary.householdShare * 100f).roundToInt().coerceIn(0, 100)
    val personalPct = (100 - householdPct).coerceIn(0, 100)

    val verdictBg: Color
    val verdictInk: Color
    val verdictIcon: ImageVector
    val verdictText: String

    when (summary.higherOverall) {
        HigherBillCategory.HOUSEHOLD -> {
            verdictBg = householdColors.softBg
            verdictInk = householdColors.ink
            verdictIcon = Icons.AutoMirrored.Rounded.TrendingUp
            verdictText = tr(
                language,
                "Bili ya Nyumbani iko juu kwa ${FormatUtils.formatMoney(summary.overallDifference, currency)} ($householdPct%)",
                "Household Bill is higher by ${FormatUtils.formatMoney(summary.overallDifference, currency)} ($householdPct%)"
            )
        }
        HigherBillCategory.PERSONAL -> {
            verdictBg = personalColors.softBg
            verdictInk = personalColors.ink
            verdictIcon = Icons.AutoMirrored.Rounded.TrendingUp
            verdictText = tr(
                language,
                "Bili Binafsi iko juu kwa ${FormatUtils.formatMoney(summary.overallDifference, currency)} ($personalPct%)",
                "Personal Bill is higher by ${FormatUtils.formatMoney(summary.overallDifference, currency)} ($personalPct%)"
            )
        }
        HigherBillCategory.EQUAL -> {
            verdictBg = MaterialTheme.colorScheme.surfaceContainerHigh
            verdictInk = MaterialTheme.colorScheme.onSurface
            verdictIcon = Icons.Rounded.SwapHoriz
            verdictText = tr(
                language,
                "Bili ya Nyumbani na Binafsi ziko sawa",
                "Household and Personal spending are equal"
            )
        }
        HigherBillCategory.NONE -> {
            verdictBg = MaterialTheme.colorScheme.surfaceContainerHigh
            verdictInk = MaterialTheme.colorScheme.onSurfaceVariant
            verdictIcon = Icons.Rounded.AutoAwesome
            verdictText = tr(
                language,
                "Ongeza bili au matumizi",
                "Add bills or expenses"
            )
        }
    }

    MengiCard(
        modifier = modifier
            .testTag("bills_comparison_card"),
        contentPadding = 16.dp
    ) {
        // Eyebrow + combined total
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val monthSuffix = if (summary.activeMonthKey.isNotBlank()) {
                " · ${FormatUtils.monthYearLabel(summary.activeMonthKey, language)}"
            } else {
                ""
            }
            Text(
                text = tr(language, "Ulinganisho$monthSuffix", "Comparison$monthSuffix"),
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (summary.combinedTotal > 0.005) {
                AnimatedMoneyText(
                    amount = summary.combinedTotal,
                    currency = currency,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 16.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Verdict pill clearly answering which category is higher
        val perf = LocalDevicePerformance.current
        val animationsActive = perf.animationScale > 0.01f
        val animVerdictBg by animateColorAsState(
            targetValue = verdictBg,
            animationSpec = if (!animationsActive) snap() else tween(220, easing = MengiMotion.StandardEasing),
            label = "bills_verdict_bg"
        )
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = animVerdictBg,
            border = BorderStroke(1.dp, verdictInk.copy(alpha = if (colors.isDark) 0.30f else 0.22f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("bills_higher_verdict")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = verdictIcon,
                    contentDescription = null,
                    tint = verdictInk,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = verdictText,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = verdictInk,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Animated 2-segment matte proportional bar
        if (summary.combinedTotal > 0.005) {
            val animHouseholdShare by animateFloatAsState(
                targetValue = summary.householdShare.coerceIn(0f, 1f),
                animationSpec = if (!animationsActive) snap() else MengiMotion.spatialSpring(),
                label = "bills_household_share"
            )
            val animPersonalShare by animateFloatAsState(
                targetValue = summary.personalShare.coerceIn(0f, 1f),
                animationSpec = if (!animationsActive) snap() else MengiMotion.spatialSpring(),
                label = "bills_personal_share"
            )
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(13.dp)
                    .clip(CircleShape)
                    .background(colors.subtleSurface),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                if (animHouseholdShare > 0.005f) {
                    Box(
                        modifier = Modifier
                            .weight(animHouseholdShare.coerceAtLeast(0.02f))
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(householdColors.dot)
                    )
                }
                if (animPersonalShare > 0.005f) {
                    Box(
                        modifier = Modifier
                            .weight(animPersonalShare.coerceAtLeast(0.02f))
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(personalColors.dot)
                    )
                }
            }

            Spacer(Modifier.height(9.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(householdColors.dot)
                    )
                    Text(
                        text = tr(language, "Nyumbani $householdPct%", "Household $householdPct%"),
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                        fontWeight = FontWeight.ExtraBold,
                        color = householdColors.ink
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text(
                        text = tr(language, "Binafsi $personalPct%", "Personal $personalPct%"),
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                        fontWeight = FontWeight.ExtraBold,
                        color = personalColors.ink
                    )
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(personalColors.dot)
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Side-by-side equal-height clickable comparison cards for Household vs Personal
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ComparisonCategoryTile(
                title = tr(language, "Bili ya Nyumbani", "Household Bill"),
                totalText = FormatUtils.formatCompactMoney(summary.householdTotal, currency),
                todayLabel = tr(language, "Leo", "Today"),
                todayValue = FormatUtils.formatCompactMoney(summary.householdTodayTotal, currency),
                avgLabel = tr(language, "Wastani", "Avg/day"),
                avgValue = FormatUtils.formatCompactMoney(summary.householdDailyAvg, currency),
                metaText = tr(
                    language,
                    "${summary.householdCount} bili · siku ${summary.householdDaysCount}",
                    "${summary.householdCount} bills · ${summary.householdDaysCount}d"
                ),
                icon = Icons.Rounded.Home,
                visualColors = householdColors,
                selected = selectedTab == BillCategoryTab.HOUSEHOLD,
                isHigher = summary.higherOverall == HigherBillCategory.HOUSEHOLD,
                language = language,
                onClick = { onSelectTab(BillCategoryTab.HOUSEHOLD) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("bills_compare_tile_household")
            )

            ComparisonCategoryTile(
                title = tr(language, "Bili Binafsi", "Personal Bill"),
                totalText = FormatUtils.formatCompactMoney(summary.personalTotal, currency),
                todayLabel = tr(language, "Leo", "Today"),
                todayValue = FormatUtils.formatCompactMoney(summary.personalTodayTotal, currency),
                avgLabel = tr(language, "Wastani", "Avg/day"),
                avgValue = FormatUtils.formatCompactMoney(summary.personalDailyAvg, currency),
                metaText = tr(
                    language,
                    "${summary.personalCount} bili · siku ${summary.personalDaysCount}",
                    "${summary.personalCount} bills · ${summary.personalDaysCount}d"
                ),
                icon = Icons.Rounded.Person,
                visualColors = personalColors,
                selected = selectedTab == BillCategoryTab.PERSONAL,
                isHigher = summary.higherOverall == HigherBillCategory.PERSONAL,
                language = language,
                onClick = { onSelectTab(BillCategoryTab.PERSONAL) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("bills_compare_tile_personal")
            )
        }

        // Today's quick comparison strip when there is spending today
        if (summary.higherToday != HigherBillCategory.NONE) {
            Spacer(Modifier.height(10.dp))
            val todayLine = when (summary.higherToday) {
                HigherBillCategory.HOUSEHOLD -> tr(
                    language,
                    "Leo: Nyumbani iko juu kwa ${FormatUtils.formatMoney(summary.todayDifference, currency)}",
                    "Today: Household is higher by ${FormatUtils.formatMoney(summary.todayDifference, currency)}"
                )
                HigherBillCategory.PERSONAL -> tr(
                    language,
                    "Leo: Binafsi iko juu kwa ${FormatUtils.formatMoney(summary.todayDifference, currency)}",
                    "Today: Personal is higher by ${FormatUtils.formatMoney(summary.todayDifference, currency)}"
                )
                HigherBillCategory.EQUAL -> tr(
                    language,
                    "Leo: Nyumbani na Binafsi ziko sawa",
                    "Today: Household and Personal are equal"
                )
                HigherBillCategory.NONE -> ""
            }
            if (todayLine.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarToday,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = todayLine,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (summary.dueNowCount > 0) {
            Spacer(Modifier.height(12.dp))
            FilledTonalButton(
                onClick = onPayAllDueBills,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("bills_pay_all_due_btn")
            ) {
                Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = tr(
                        language,
                        "Lipa Bili Zote Zinazodaiwa Sasa (${summary.dueNowCount})",
                        "Pay All Due Bills Now (${summary.dueNowCount})"
                    ),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ComparisonCategoryTile(
    title: String,
    totalText: String,
    todayLabel: String,
    todayValue: String,
    avgLabel: String,
    avgValue: String,
    metaText: String,
    icon: ImageVector,
    visualColors: BucketVisualColors,
    selected: Boolean,
    isHigher: Boolean,
    language: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMengiColors.current
    val perf = LocalDevicePerformance.current
    val animationsActive = perf.animationScale > 0.01f
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val tileScale by animateFloatAsState(
        targetValue = if (isPressed && animationsActive) 0.968f else 1f,
        animationSpec = if (!animationsActive) snap() else MengiMotion.snappySpring(),
        label = "compare_tile_scale"
    )
    val surfaceColor by animateColorAsState(
        targetValue = when {
            selected -> visualColors.softBg
            colors.isDark -> Color(0xFF141824)
            else -> MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = if (!animationsActive) snap() else tween(200, easing = MengiMotion.StandardEasing),
        label = "compare_tile_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            selected -> visualColors.dot.copy(alpha = if (colors.isDark) 0.88f else 0.92f)
            else -> colors.cardBorder
        },
        animationSpec = if (!animationsActive) snap() else tween(200, easing = MengiMotion.StandardEasing),
        label = "compare_tile_border"
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(18.dp),
        color = surfaceColor,
        border = BorderStroke(
            width = if (selected) 1.6.dp else 1.dp,
            color = borderColor
        ),
        modifier = modifier.graphicsLayer {
            scaleX = tileScale
            scaleY = tileScale
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (selected) visualColors.dot
                                else visualColors.dot.copy(alpha = if (colors.isDark) 0.24f else 0.16f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = if (selected) Color.White else if (colors.isDark) visualColors.dot else visualColors.ink,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    if (isHigher) {
                        Surface(
                            shape = CircleShape,
                            color = visualColors.dot
                        ) {
                            Text(
                                text = tr(language, "JUU", "HIGH"),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    letterSpacing = 0.5.sp
                                ),
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 14.5.sp,
                            lineHeight = 18.sp
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = if (selected) visualColors.ink else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = totalText,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 19.5.sp,
                            lineHeight = 24.sp,
                            letterSpacing = (-0.3).sp
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(
                modifier = Modifier.padding(top = 11.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                HorizontalDivider(color = colors.cardBorder.copy(alpha = 0.75f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = todayLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.5.sp),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Text(
                        text = todayValue,
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.5.sp),
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = avgLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.5.sp),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Text(
                        text = avgValue,
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.5.sp),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = visualColors.dot.copy(alpha = if (colors.isDark) 0.18f else 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = metaText,
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                        fontWeight = FontWeight.ExtraBold,
                        color = visualColors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

/**
 * Automatic per-day section header shown inside each category list (Household Bill / Personal Bill).
 * Displays friendly date, automatic daily total, item count, and comparison against the other
 * category on that same day.
 */
@Composable
fun BillsDailyGroupHeader(
    group: DailyBillGroup,
    tab: BillCategoryTab,
    currency: String,
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    val visualColors = bucketVisualColors(
        if (tab == BillCategoryTab.HOUSEHOLD) AutoBucket.HOUSEHOLD_BILL else AutoBucket.BILL
    )
    val otherShortLabel = if (tab == BillCategoryTab.HOUSEHOLD) {
        tr(language, "Binafsi", "Personal")
    } else {
        tr(language, "Nyumbani", "Household")
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(30.dp)
                        .clip(CircleShape)
                        .background(visualColors.dot)
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Text(
                            text = FormatUtils.friendlyDateLabel(group.dayIso, language),
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            shape = CircleShape,
                            color = visualColors.softBg
                        ) {
                            Text(
                                text = "${group.totalCount}",
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                                fontWeight = FontWeight.ExtraBold,
                                color = visualColors.ink,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (group.otherCategoryDayTotal > 0.005) {
                        val compareNote = when {
                            group.isHigherThanOtherOnDay -> tr(
                                language,
                                "Juu ya $otherShortLabel kwa +${FormatUtils.formatCompactMoney(group.dayDifference, currency)}",
                                "Higher than $otherShortLabel by +${FormatUtils.formatCompactMoney(group.dayDifference, currency)}"
                            )
                            group.isLowerThanOtherOnDay -> tr(
                                language,
                                "$otherShortLabel siku hii: ${FormatUtils.formatCompactMoney(group.otherCategoryDayTotal, currency)}",
                                "$otherShortLabel this day: ${FormatUtils.formatCompactMoney(group.otherCategoryDayTotal, currency)}"
                            )
                            else -> tr(
                                language,
                                "Sawa na $otherShortLabel siku hii",
                                "Equal to $otherShortLabel this day"
                            )
                        }
                        Text(
                            text = compareNote,
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                            fontWeight = FontWeight.SemiBold,
                            color = if (group.isHigherThanOtherOnDay) visualColors.ink else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = tr(language, "Jumla ya siku", "Day total"),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = FormatUtils.formatMoney(group.dayTotal, currency),
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.5.sp),
                    fontWeight = FontWeight.ExtraBold,
                    color = visualColors.ink,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Matte card representing an expense transaction automatically synced from the ledger
 * into either the Household Bill or Personal Bill per-day list (zero duplicate counting).
 */
@Composable
fun AutoBillExpenseRowCard(
    entry: BillLedgerEntry.AutoExpense,
    currency: String,
    language: AppLanguage,
    onEdit: () -> Unit = {},
    onQuickSwitchScope: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val txn = entry.txn
    val colors = LocalMengiColors.current
    val isHousehold = entry.tab == BillCategoryTab.HOUSEHOLD
    val bucket = if (isHousehold) {
        AutoBucket.HOUSEHOLD_BILL
    } else {
        AutoBucket.BILL
    }
    val visualColors = bucketVisualColors(bucket)
    val targetColors = bucketVisualColors(
        if (isHousehold) AutoBucket.BILL else AutoBucket.HOUSEHOLD_BILL
    )

    val subtitleParts = buildList {
        if (txn.party.isNotBlank()) add(txn.party)
        add(FormatUtils.localizedCategory(txn.category, language))
        add(FormatUtils.localizedMethod(txn.method, language))
    }

    MengiCard(
        modifier = modifier.testTag("auto_bill_txn_${txn.id}"),
        onClick = onEdit,
        contentPadding = 14.dp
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
                    .background(visualColors.softBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIconForName(txn.category),
                    contentDescription = FormatUtils.localizedCategory(txn.category, language),
                    tint = visualColors.dot,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitleParts.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = FormatUtils.formatMoney(txn.amount, currency),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Text(
                    text = FormatUtils.friendlyDateLabel(entry.dayIso, language),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = colors.cardBorder, thickness = 0.8.dp)
        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    text = tr(language, "Auto", "Auto"),
                    containerColor = visualColors.softBg,
                    contentColor = visualColors.ink
                )
                StatusPill(
                    text = tr(language, "Imelipwa", "Paid"),
                    containerColor = colors.incomeSoft,
                    contentColor = colors.income
                )
            }

            Spacer(Modifier.width(6.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // One-tap switch between Household Bill <-> Personal Bill
                Surface(
                    onClick = onQuickSwitchScope,
                    shape = CircleShape,
                    color = targetColors.softBg,
                    border = BorderStroke(0.8.dp, targetColors.border),
                    modifier = Modifier
                        .heightIn(min = 34.dp)
                        .testTag("auto_bill_switch_scope_${txn.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwapHoriz,
                            contentDescription = if (isHousehold) {
                                tr(language, "Hamisha kwenda Bili Binafsi", "Move to Personal Bill")
                            } else {
                                tr(language, "Hamisha kwenda Bili ya Nyumbani", "Move to Household Bill")
                            },
                            tint = targetColors.ink,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (isHousehold) {
                                tr(language, "Binafsi", "Personal")
                            } else {
                                tr(language, "Nyumbani", "Household")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = targetColors.ink,
                            maxLines = 1
                        )
                    }
                }

                // Direct Edit button
                Surface(
                    onClick = onEdit,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(0.8.dp, colors.cardBorder),
                    modifier = Modifier
                        .heightIn(min = 34.dp)
                        .testTag("auto_bill_edit_btn_${txn.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = tr(language, "Hariri", "Edit"),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = tr(language, "Hariri", "Edit"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
