package tz.mengidata.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.PeriodFilter
import tz.mengidata.app.i18n.tr
import tz.mengidata.app.system.LocalDevicePerformance
import tz.mengidata.app.ui.theme.LocalMengiColors
import tz.mengidata.app.ui.theme.LocalMengiThemeState
import tz.mengidata.app.viewmodel.PastMonthSummary

// ReUI Shared Shape Tokens (rounded-xl sheet/dialog, rounded-lg inputs/menus/buttons)
val OneUiSheetShape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
val OneUiDialogShape = RoundedCornerShape(14.dp)
val OneUiFieldShape = RoundedCornerShape(10.dp)
val ReUiDropdownShape = RoundedCornerShape(10.dp)
val ReUiButtonShape = RoundedCornerShape(8.dp)

/**
 * Matte ReUI Bottom Sheet Drag Handle (crisp 36x4dp Smoke Grey bar, zero blur/glare).
 */
@Composable
fun ReUiSheetDragHandle(modifier: Modifier = Modifier) {
    val colors = LocalMengiColors.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(36.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(
                    if (colors.isDark) MaterialTheme.colorScheme.outlineVariant
                    else colors.cardBorder
                )
        )
    }
}

@Composable
fun oneUiTextFieldColors(): TextFieldColors {
    val colors = LocalMengiColors.current
    return OutlinedTextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surface,
        unfocusedContainerColor = if (colors.isDark) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surface,
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = colors.cardBorder
    )
}

/**
 * ReUI Flat Matte Card Edge (zero neon, zero glow, zero sheen).
 * Preserves modifier signature for seamless whole-app compatibility.
 */
fun Modifier.cherryRedPartialNeonEdge(
    cornerRadius: Dp,
    isDark: Boolean,
    startFraction: Float = 0.06f,
    endFraction: Float = 0.31f
): Modifier = this

/**
 * ReUI Card Primitive (rounded-xl 14.dp, pure --card surface, crisp 1.dp --border hairline).
 */
@Composable
fun MengiCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color? = null,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalMengiColors.current
    val highContrast = LocalMengiThemeState.current.highContrastEnabled
    val border = remember(borderColor, highContrast, colors.cardBorder, colors.isDark) {
        when {
            borderColor != null -> BorderStroke(1.dp, borderColor)
            highContrast -> BorderStroke(1.25.dp, colors.cardBorder)
            else -> BorderStroke(1.dp, colors.cardBorder)
        }
    }
    val shape = MaterialTheme.shapes.large // 14.dp ReUI rounded-xl card
    val shadow = if (colors.isDark || highContrast) 0.dp else 0.75.dp

    if (onClick != null) {
        val perf = LocalDevicePerformance.current
        val interactionSource = remember { MutableInteractionSource() }
        val isPressed by interactionSource.collectIsPressedAsState()
        val cardScale by animateFloatAsState(
            targetValue = if (isPressed && perf.animationScale > 0.01f) 0.985f else 1f,
            animationSpec = if (perf.animationScale <= 0.01f) snap() else MengiMotion.snappySpring(),
            label = "reui_card_press_scale"
        )
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            modifier = modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = cardScale
                    scaleY = cardScale
                },
            shape = shape,
            color = containerColor,
            border = border,
            tonalElevation = 0.dp,
            shadowElevation = shadow
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = containerColor,
            border = border,
            tonalElevation = 0.dp,
            shadowElevation = shadow
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    }
}

/**
 * Android 17 Material 3 Expressive Screen Header.
 */
@Composable
fun OneUiScreenHeader(
    title: String,
    eyebrow: String? = null,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (!eyebrow.isNullOrBlank()) {
            SectionEyebrow(text = eyebrow)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (trailing != null) {
                Spacer(Modifier.width(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    content = trailing
                )
            }
        }
    }
}

/**
 * ReUI Segmented TabsList (rounded-lg muted track + elevated rounded-md crisp active thumb).
 */
@Composable
fun OneUiSegmentedTabs(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    testTags: List<String> = emptyList()
) {
    if (options.isEmpty()) return
    val colors = LocalMengiColors.current
    val perf = LocalDevicePerformance.current
    val animationsActive = perf.animationScale > 0.01f
    val clampedIndex = selectedIndex.coerceIn(0, options.lastIndex)
    val textFgMs = perf.scaledDuration(180)
    val trackShape = RoundedCornerShape(10.dp)
    val thumbShape = RoundedCornerShape(8.dp)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = trackShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colors.cardBorder)
    ) {
        var rowHeightPx by remember { mutableIntStateOf(0) }
        val density = LocalDensity.current
        val indicatorHeight = with(density) {
            if (rowHeightPx > 0) rowHeightPx.toDp() else 44.dp
        }
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(3.dp)
        ) {
            val count = options.size.coerceAtLeast(1)
            val gap = 3.dp
            val totalGap = gap * (count - 1)
            val itemWidth = ((maxWidth - totalGap) / count).coerceAtLeast(1.dp)
            val indicatorOffset by animateDpAsState(
                targetValue = (itemWidth + gap) * clampedIndex,
                animationSpec = if (!animationsActive) snap() else MengiMotion.spatialSpring(),
                label = "reui_tab_slide"
            )

            // Crisp Matte Smoke Grey active tab thumb on Jet Black track
            Surface(
                shape = thumbShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (colors.isDark) Color(0xFF3E424E) else colors.cardBorder
                ),
                shadowElevation = 0.dp,
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(itemWidth)
                    .height(indicatorHeight)
            ) {}

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { rowHeightPx = it.height },
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                options.forEachIndexed { idx, label ->
                    val selected = idx == clampedIndex
                    val itemInteraction = remember { MutableInteractionSource() }
                    val itemPressed by itemInteraction.collectIsPressedAsState()
                    val itemScale by animateFloatAsState(
                        targetValue = if (itemPressed && animationsActive) 0.96f else 1f,
                        animationSpec = if (!animationsActive) snap() else MengiMotion.snappySpring(),
                        label = "reui_tab_scale"
                    )
                    val textColor by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        animationSpec = if (textFgMs == 0) snap() else tween(textFgMs, easing = MengiMotion.StandardEasing),
                        label = "reui_tab_fg"
                    )
                    val tag = testTags.getOrNull(idx)
                    val compactGrid = count >= 4
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .clip(thumbShape)
                            .clickable(
                                interactionSource = itemInteraction,
                                indication = null,
                                onClick = { onSelect(idx) }
                            )
                            .graphicsLayer {
                                scaleX = itemScale
                                scaleY = itemScale
                            }
                            .padding(horizontal = if (compactGrid) 4.dp else 10.dp, vertical = 9.dp)
                            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = if (compactGrid) 12.sp else 13.sp,
                                lineHeight = if (compactGrid) 15.sp else 17.sp,
                                letterSpacing = 0.sp
                            ),
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = textColor,
                            textAlign = TextAlign.Center,
                            maxLines = if (compactGrid) 1 else 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * ReUI Floating Dock Navigation Bar (rounded-2xl crisp bordered dock + Cobalt Blue active pill).
 */
data class OneUiNavTab(
    val label: String,
    val icon: ImageVector,
    val testTag: String,
    val selected: Boolean,
    val onClick: () -> Unit
)

@Composable
fun OneUiFloatingNavBar(
    tabs: List<OneUiNavTab>,
    modifier: Modifier = Modifier
) {
    if (tabs.isEmpty()) return
    val colors = LocalMengiColors.current
    val perf = LocalDevicePerformance.current
    val animationsActive = perf.animationScale > 0.01f
    val dockHorizontalPad = when {
        tabs.size >= 6 -> 8.dp
        perf.isCompactScreen -> 10.dp
        else -> 16.dp
    }
    val isDenseDock = tabs.size >= 6 || perf.isCompactScreen
    val dockColorMs = perf.scaledDuration(180)
    val activeIdx = tabs.indexOfFirst { it.selected }
    val dockShape = RoundedCornerShape(16.dp)
    val itemShape = RoundedCornerShape(11.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = dockHorizontalPad, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = dockShape,
            color = colors.dockSurface,
            tonalElevation = 0.dp,
            border = BorderStroke(1.dp, colors.dockBorder),
            shadowElevation = if (colors.isDark) 0.dp else 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isDenseDock) 4.dp else 6.dp, vertical = 5.dp)
            ) {
                val gap = if (isDenseDock) 2.dp else 4.dp
                val count = tabs.size.coerceAtLeast(1)
                val slotWidth = ((maxWidth - gap * (count - 1)) / count).coerceAtLeast(1.dp)
                val targetSlot = if (activeIdx >= 0) activeIdx else 0
                val indicatorOffset by animateDpAsState(
                    targetValue = (slotWidth + gap) * targetSlot,
                    animationSpec = if (!animationsActive) snap() else MengiMotion.spatialSpring(),
                    label = "reui_dock_sliding_pill"
                )
                val indicatorAlpha by animateFloatAsState(
                    targetValue = if (activeIdx >= 0) 1f else 0f,
                    animationSpec = if (!animationsActive) snap() else tween(160),
                    label = "reui_dock_pill_alpha"
                )

                // Matte Smoke Grey active indicator box on Jet Black dock
                Surface(
                    shape = itemShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(
                        1.dp,
                        if (colors.isDark) Color(0xFF3E424E) else colors.cardBorder
                    ),
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(slotWidth)
                        .height(54.dp)
                        .graphicsLayer { alpha = indicatorAlpha }
                ) {}

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEach { tab ->
                        val interactionSource = remember { MutableInteractionSource() }
                        val isPressed by interactionSource.collectIsPressedAsState()
                        val contentColor by animateColorAsState(
                            targetValue = if (tab.selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            animationSpec = if (dockColorMs == 0) snap() else tween(dockColorMs, easing = MengiMotion.StandardEasing),
                            label = "reui_dock_fg"
                        )
                        val iconScale by animateFloatAsState(
                            targetValue = when {
                                isPressed && animationsActive -> 0.90f
                                tab.selected && animationsActive -> 1.08f
                                else -> 1f
                            },
                            animationSpec = if (!animationsActive) snap() else MengiMotion.snappySpring(),
                            label = "reui_dock_icon_scale"
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 54.dp)
                                .clip(itemShape)
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    onClick = tab.onClick
                                )
                                .padding(vertical = 6.dp, horizontal = 2.dp)
                                .testTag(tab.testTag),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label,
                                    tint = contentColor,
                                    modifier = Modifier
                                        .size(if (isDenseDock) 20.dp else 21.dp)
                                        .graphicsLayer {
                                            scaleX = iconScale
                                            scaleY = iconScale
                                        }
                                )
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = if (isDenseDock) 10.sp else 11.sp,
                                        letterSpacing = 0.sp
                                    ),
                                    fontWeight = if (tab.selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = contentColor,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val barWidth by animateDpAsState(
                                    targetValue = if (tab.selected) 16.dp else 0.dp,
                                    animationSpec = if (!animationsActive) snap() else MengiMotion.spatialSpring(),
                                    label = "reui_dock_bar_w"
                                )
                                Box(
                                    modifier = Modifier
                                        .width(barWidth)
                                        .height(2.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * ReUI Primary Action FAB (rounded-xl 12.dp Cobalt Blue button with crisp border & tactile spring).
 */
@Composable
fun OneUiFloatingFab(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val perf = LocalDevicePerformance.current
    val animationsActive = perf.animationScale > 0.01f
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    var fabMounted by remember { mutableStateOf(!animationsActive) }
    LaunchedEffect(animationsActive) {
        fabMounted = true
    }
    val mountScale by animateFloatAsState(
        targetValue = if (fabMounted) 1f else 0.80f,
        animationSpec = if (!animationsActive) snap() else MengiMotion.snappySpring(),
        label = "reui_fab_mount"
    )
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && animationsActive) 0.90f else 1f,
        animationSpec = if (!animationsActive) snap() else MengiMotion.snappySpring(),
        label = "reui_fab_scale"
    )
    val scale = mountScale * pressScale
    val iconRotate by animateFloatAsState(
        targetValue = if (isPressed && animationsActive) 18f else 0f,
        animationSpec = if (!animationsActive) snap() else MengiMotion.snappySpring(),
        label = "reui_fab_rot"
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 0.dp,
        shadowElevation = 2.dp,
        modifier = modifier
            .size(54.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .size(24.dp)
                    .graphicsLayer { rotationZ = iconRotate }
            )
        }
    }
}

/**
 * ReUI Eyebrow Badge (rounded-md 6.dp with crisp hairline border and live Cobalt dot).
 */
@Composable
fun SectionEyebrow(
    text: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalMengiColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colors.cardBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(5.5.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            )
            Text(
                text = text.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * ReUI Badge / Status Pill (rounded-md 6.dp soft tinted surface + matching subtle border).
 */
@Composable
fun StatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = containerColor,
        border = BorderStroke(0.8.dp, contentColor.copy(alpha = 0.22f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.5.dp)
        )
    }
}

/**
 * ReUI Filter Chip Toggle Group (rounded-md 8.dp crisp bordered chips, Cobalt Blue active state).
 */
@Composable
fun PeriodSelectorRow(
    selected: PeriodFilter,
    language: AppLanguage,
    onSelect: (PeriodFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMengiColors.current
    val perf = LocalDevicePerformance.current
    val animationsActive = perf.animationScale > 0.01f
    val chipShape = RoundedCornerShape(8.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        PeriodFilter.entries.forEach { period ->
            val isSelected = period == selected
            val interactionSource = remember { MutableInteractionSource() }
            val isPressed by interactionSource.collectIsPressedAsState()
            val chipScale by animateFloatAsState(
                targetValue = if (isPressed && animationsActive) 0.95f else 1f,
                animationSpec = if (!animationsActive) snap() else MengiMotion.snappySpring(),
                label = "reui_period_scale"
            )
            val bg by animateColorAsState(
                targetValue = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surface
                },
                animationSpec = if (!animationsActive) snap() else tween(170, easing = MengiMotion.StandardEasing),
                label = "reui_period_bg"
            )
            val fg by animateColorAsState(
                targetValue = if (isSelected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                animationSpec = if (!animationsActive) snap() else tween(170, easing = MengiMotion.StandardEasing),
                label = "reui_period_fg"
            )
            val chipBorder = if (isSelected) {
                BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
            } else {
                BorderStroke(1.dp, colors.cardBorder)
            }
            Surface(
                onClick = { onSelect(period) },
                interactionSource = interactionSource,
                shape = chipShape,
                color = bg,
                border = chipBorder,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .heightIn(min = 36.dp)
                    .graphicsLayer {
                        scaleX = chipScale
                        scaleY = chipScale
                    }
                    .testTag("period_chip_${period.key}")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = if (language == AppLanguage.EN) period.labelEn else period.labelSw,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = fg,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * ReUI Horizontal Past-Month Selector Row.
 */
@Composable
fun PastMonthSelectorRow(
    months: List<PastMonthSummary>,
    selectedMonthKey: String,
    onSelectMonth: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (months.isEmpty()) return
    val colors = LocalMengiColors.current
    val perf = LocalDevicePerformance.current
    val animationsActive = perf.animationScale > 0.01f
    val chipShape = RoundedCornerShape(8.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag("past_month_selector_row"),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        months.forEach { month ->
            val isSelected = month.monthKey == selectedMonthKey
            val interactionSource = remember { MutableInteractionSource() }
            val isPressed by interactionSource.collectIsPressedAsState()
            val chipScale by animateFloatAsState(
                targetValue = if (isPressed && animationsActive) 0.95f else 1f,
                animationSpec = if (!animationsActive) snap() else MengiMotion.snappySpring(),
                label = "reui_past_month_scale"
            )
            val bg by animateColorAsState(
                targetValue = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surface
                },
                animationSpec = if (!animationsActive) snap() else tween(170, easing = MengiMotion.StandardEasing),
                label = "reui_past_month_bg"
            )
            val fg by animateColorAsState(
                targetValue = if (isSelected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                animationSpec = if (!animationsActive) snap() else tween(170, easing = MengiMotion.StandardEasing),
                label = "reui_past_month_fg"
            )
            val border = if (isSelected) {
                BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
            } else {
                BorderStroke(1.dp, colors.cardBorder)
            }
            Surface(
                onClick = { onSelectMonth(month.monthKey) },
                interactionSource = interactionSource,
                shape = chipShape,
                color = bg,
                border = border,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .heightIn(min = 36.dp)
                    .graphicsLayer {
                        scaleX = chipScale
                        scaleY = chipScale
                    }
                    .testTag("past_month_chip_${month.monthKey}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    if (month.transactionCount > 0) {
                        Box(
                            modifier = Modifier
                                .size(5.5.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    }
                                )
                        )
                    }
                    Text(
                        text = month.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = fg,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String = "",
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalMengiColors.current
    MengiCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                modifier = Modifier.size(50.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

data class MonthlyChartPoint(
    val label: String,
    val income: Double,
    val expense: Double
)

@Composable
fun IncomeExpenseBarChart(
    points: List<MonthlyChartPoint>,
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    val colors = LocalMengiColors.current
    val gridColor = colors.cardBorder
    val incomeColor = colors.income
    val incomeTopColor = colors.lime
    val expenseColor = colors.expense
    val expenseSoftTop = colors.warning

    val perf = LocalDevicePerformance.current
    val animationsActive = perf.enableChartAnimations && perf.animationScale > 0.01f
    var animateChart by remember(points, animationsActive) {
        mutableStateOf(!animationsActive)
    }
    LaunchedEffect(points, animationsActive) { animateChart = true }
    val growth by animateFloatAsState(
        targetValue = if (animateChart || !animationsActive) 1f else 0.04f,
        animationSpec = if (!animationsActive) {
            snap()
        } else {
            tween(
                durationMillis = perf.scaledDuration(420).coerceIn(220, 520),
                easing = MengiMotion.EmphasizedDecelerate
            )
        },
        label = "chart_bar_growth"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot(color = incomeColor, label = tr(language, "Mapato", "Income"))
            LegendDot(color = expenseColor, label = tr(language, "Matumizi", "Expenses"))
        }
        Spacer(Modifier.height(14.dp))

        val maxValue = points.maxOfOrNull { maxOf(it.income, it.expense) }?.coerceAtLeast(1.0) ?: 1.0

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(166.dp)
        ) {
            val w = size.width
            val h = size.height
            val chartBottom = h - 6.dp.toPx()
            val chartTop = 8.dp.toPx()
            val usableHeight = (chartBottom - chartTop).coerceAtLeast(1f)

            for (i in 0..2) {
                val y = chartTop + usableHeight * (i / 2f)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 0.9.dp.toPx()
                )
            }

            if (points.isEmpty()) return@Canvas
            val groupWidth = w / points.size
            val barWidth = (groupWidth * 0.28f).coerceAtMost(18.dp.toPx())
            val gap = 5.dp.toPx()
            val corner = CornerRadius(5.dp.toPx(), 5.dp.toPx())

            points.forEachIndexed { idx, pt ->
                val centerX = groupWidth * idx + groupWidth / 2f

                val incHeight = (((pt.income / maxValue).toFloat() * usableHeight) * growth).coerceAtLeast(
                    if (pt.income > 0.0) 5.dp.toPx() else 0f
                )
                val expHeight = (((pt.expense / maxValue).toFloat() * usableHeight) * growth).coerceAtLeast(
                    if (pt.expense > 0.0) 5.dp.toPx() else 0f
                )

                if (incHeight > 0f) {
                    val topY = chartBottom - incHeight
                    drawRoundRect(
                        color = incomeColor,
                        topLeft = Offset(centerX - barWidth - gap / 2f, topY),
                        size = Size(barWidth, incHeight),
                        cornerRadius = corner
                    )
                }
                if (expHeight > 0f) {
                    val topY = chartBottom - expHeight
                    drawRoundRect(
                        color = expenseColor,
                        topLeft = Offset(centerX + gap / 2f, topY),
                        size = Size(barWidth, expHeight),
                        cornerRadius = corner
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            points.forEach { pt ->
                Text(
                    text = pt.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun ConfirmActionDialog(
    title: String,
    message: String,
    confirmLabel: String,
    cancelLabel: String,
    isDanger: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalMengiColors.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = OneUiDialogShape,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            shadowElevation = if (colors.isDark) 0.dp else 4.dp,
            border = BorderStroke(1.dp, colors.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 380.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isDanger) colors.expense else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider(color = colors.cardBorder)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = ReUiButtonShape,
                        border = BorderStroke(1.dp, colors.cardBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("confirm_dialog_cancel")
                    ) {
                        Text(cancelLabel, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = onConfirm,
                        shape = ReUiButtonShape,
                        colors = if (isDanger) {
                            ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError
                            )
                        } else {
                            ButtonDefaults.buttonColors()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("confirm_dialog_ok")
                    ) {
                        Text(confirmLabel, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/**
 * ReUI Flat Matte Hero Backdrop (zero radial glow, zero spotlight shine).
 * Keeps signature for seamless whole-app compatibility.
 */
@Composable
fun HeroArchitecturalBackdrop(
    modifier: Modifier = Modifier,
    ringColor: Color = Color.Transparent,
    accentTint: Color = Color.Transparent
) {
    Box(modifier = modifier)
}


