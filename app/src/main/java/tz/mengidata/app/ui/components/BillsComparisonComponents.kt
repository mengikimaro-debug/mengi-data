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
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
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
import tz.mengidata.app.ui.theme.heroDashboardBrush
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
    val cherryAccent = Color(0xFFEF5370)
    val smokeSilver = Color(0xFFD0D2DC)

    val householdPct = (summary.householdShare * 100f).roundToInt().coerceIn(0, 100)
    val personalPct = (100 - householdPct).coerceIn(0, 100)

    val verdictChipText: String
    val verdictLineText: String
    val verdictAccent: Color
    val verdictIcon: ImageVector

    when (summary.higherOverall) {
        HigherBillCategory.HOUSEHOLD -> {
            verdictAccent = cherryAccent
            verdictIcon = Icons.AutoMirrored.Rounded.TrendingUp
            verdictChipText = tr(language, "Nyumbani juu $householdPct%", "Household $householdPct%")
            verdictLineText = tr(
                language,
                "Bili ya Nyumbani iko juu kwa ${FormatUtils.formatCompactMoney(summary.overallDifference, currency)}",
                "Household is higher by ${FormatUtils.formatCompactMoney(summary.overallDifference, currency)}"
            )
        }
        HigherBillCategory.PERSONAL -> {
            verdictAccent = smokeSilver
            verdictIcon = Icons.AutoMirrored.Rounded.TrendingUp
            verdictChipText = tr(language, "Binafsi juu $personalPct%", "Personal $personalPct%")
            verdictLineText = tr(
                language,
                "Bili Binafsi iko juu kwa ${FormatUtils.formatCompactMoney(summary.overallDifference, currency)}",
                "Personal is higher by ${FormatUtils.formatCompactMoney(summary.overallDifference, currency)}"
            )
        }
        HigherBillCategory.EQUAL -> {
            verdictAccent = Color(0xFFE0E0E8)
            verdictIcon = Icons.Rounded.SwapHoriz
            verdictChipText = tr(language, "Ziko sawa", "Equal")
            verdictLineText = tr(
                language,
                "Bili ya Nyumbani na Binafsi ziko sawa",
                "Household and Personal spending are equal"
            )
        }
        HigherBillCategory.NONE -> {
            verdictAccent = Color(0xFFE0E0E8)
            verdictIcon = Icons.Rounded.AutoAwesome
            verdictChipText = tr(language, "Hakuna bili", "No bills")
            verdictLineText = tr(
                language,
                "Ongeza bili au matumizi kuanza ufuatiliaji",
                "Add bills or expenses to track"
            )
        }
    }

    val monthSuffix = if (summary.activeMonthKey.isNotBlank()) {
        " · ${FormatUtils.monthYearLabel(summary.activeMonthKey, language)}"
    } else {
        ""
    }
    val perf = LocalDevicePerformance.current
    val animationsActive = perf.animationScale > 0.01f

    HeroDashboardCard(
        contentPadding = 18.dp,
        contentSpacing = 12.dp,
        modifier = modifier.testTag("bills_comparison_card")
    ) {
                // Row 1: Unified Executive Eyebrow + Frosted/Cherry Verdict Capsule
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HeroDashboardEyebrow(
                        icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                        text = tr(language, "BILI$monthSuffix", "BILLS$monthSuffix"),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    HeroStatusCapsule(
                        text = verdictChipText,
                        highlighted = summary.higherOverall == HigherBillCategory.HOUSEHOLD,
                        modifier = Modifier.testTag("bills_higher_verdict")
                    )
                }

                // Row 2: Hero Combined Figure + Single Concise Insight Line
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    AnimatedMoneyText(
                        amount = summary.combinedTotal,
                        currency = currency,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 29.sp,
                            lineHeight = 35.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.5).sp
                        ),
                        color = Color.White
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = verdictIcon,
                            contentDescription = null,
                            tint = verdictAccent,
                            modifier = Modifier.size(15.dp)
                        )
                        val insightFull = if (summary.dueNowCount > 0) {
                            "$verdictLineText · ${tr(language, "${summary.dueNowCount} zinadaiwa", "${summary.dueNowCount} due")}"
                        } else {
                            verdictLineText
                        }
                        Text(
                            text = insightFull,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFE4E0E8),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (summary.combinedTotal > 0.005) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.heroTileBg,
                            border = BorderStroke(1.dp, colors.heroTileBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${tr(language, "Zimetoka Wallet", "Paid (Out)")}: ${FormatUtils.formatCompactMoney(summary.paidTotal, currency)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFFFFFF),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${tr(language, "Bado Kulipa", "Unpaid")}: ${FormatUtils.formatCompactMoney(summary.unpaidTotal, currency)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (summary.unpaidTotal > 0.005) Color(0xFFF49AA8) else Color(0xFFC8C8D4),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                // Row 3: Two Crisp Side-by-Side Tiles (No nested dividers or stacked clutter)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ComparisonCategoryTile(
                        title = tr(language, "Nyumbani", "Household"),
                        totalText = FormatUtils.formatCompactMoney(summary.householdTotal, currency),
                        metaText = tr(
                            language,
                            "${summary.householdCount} bili · Leo ${FormatUtils.formatCompactMoney(summary.householdTodayTotal, currency)}",
                            "${summary.householdCount} bills · Today ${FormatUtils.formatCompactMoney(summary.householdTodayTotal, currency)}"
                        ),
                        icon = Icons.Rounded.Home,
                        accentColor = cherryAccent,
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
                        title = tr(language, "Binafsi", "Personal"),
                        totalText = FormatUtils.formatCompactMoney(summary.personalTotal, currency),
                        metaText = tr(
                            language,
                            "${summary.personalCount} bili · Leo ${FormatUtils.formatCompactMoney(summary.personalTodayTotal, currency)}",
                            "${summary.personalCount} bills · Today ${FormatUtils.formatCompactMoney(summary.personalTodayTotal, currency)}"
                        ),
                        icon = Icons.Rounded.Person,
                        accentColor = smokeSilver,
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

                // Row 4: Slim Integrated Proportional Bar + Clean Legend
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
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.36f)),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            if (animHouseholdShare > 0.005f) {
                                Box(
                                    modifier = Modifier
                                        .weight(animHouseholdShare.coerceAtLeast(0.03f))
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(cherryAccent)
                                )
                            }
                            if (animPersonalShare > 0.005f) {
                                Box(
                                    modifier = Modifier
                                        .weight(animPersonalShare.coerceAtLeast(0.03f))
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(smokeSilver)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(cherryAccent)
                                )
                                Text(
                                    text = tr(language, "Nyumbani $householdPct%", "Household $householdPct%"),
                                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.5.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFEAE8EE)
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = tr(language, "Binafsi $personalPct%", "Personal $personalPct%"),
                                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.5.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFEAE8EE)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(smokeSilver)
                                )
                            }
                        }
                    }
                }

                if (summary.dueNowCount > 0) {
                    FilledTonalButton(
                        onClick = onPayAllDueBills,
                        shape = CircleShape,
                        colors = androidx.compose.material3.ButtonDefaults.filledTonalButtonColors(
                            containerColor = Color.White,
                            contentColor = Color(0xFF101014)
                        ),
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
                                "Lipa Bili Zote Zinazodaiwa (${summary.dueNowCount})",
                                "Pay All Due Bills (${summary.dueNowCount})"
                            ),
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                            fontWeight = FontWeight.ExtraBold,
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
    metaText: String,
    icon: ImageVector,
    accentColor: Color,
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
        targetValue = if (selected) {
            Color(0xFF23242B)
        } else {
            colors.heroTileBg
        },
        animationSpec = if (!animationsActive) snap() else tween(200, easing = MengiMotion.StandardEasing),
        label = "compare_tile_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) {
            accentColor.copy(alpha = 0.95f)
        } else {
            colors.heroTileBorder
        },
        animationSpec = if (!animationsActive) snap() else tween(200, easing = MengiMotion.StandardEasing),
        label = "compare_tile_border"
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(16.dp),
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
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.5.sp),
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFEAE8EE),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isHigher) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF8C1D35),
                        border = BorderStroke(1.dp, Color(0xFFD93B58).copy(alpha = 0.7f))
                    ) {
                        Text(
                            text = tr(language, "JUU", "HIGH"),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Text(
                text = totalText,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 18.5.sp,
                    lineHeight = 22.sp,
                    letterSpacing = (-0.2).sp
                ),
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = metaText,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFFD4D4DE),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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

        val cleanNotes = txn.notes.trim()
        if (cleanNotes.isNotBlank()) {
            Spacer(Modifier.height(9.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.subtleSurface,
                border = BorderStroke(0.8.dp, colors.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auto_bill_notes_${txn.id}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Notes,
                        contentDescription = tr(language, "Maelezo mafupi", "Short note"),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .size(15.dp)
                    )
                    Text(
                        text = cleanNotes,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.90f),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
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
