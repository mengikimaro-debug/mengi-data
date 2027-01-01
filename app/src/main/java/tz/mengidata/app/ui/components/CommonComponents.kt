package tz.mengidata.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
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
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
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
import tz.mengidata.app.ui.theme.heroDashboardBorderBrush
import tz.mengidata.app.ui.theme.heroDashboardBrush
import tz.mengidata.app.viewmodel.PastMonthSummary
import kotlin.math.PI
import kotlin.math.sin

// Samsung One UI 8.5 / Android 17 Expressive Shared Shape Tokens
val OneUiSheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
val OneUiDialogShape = RoundedCornerShape(26.dp)
val OneUiFieldShape = RoundedCornerShape(16.dp)
val ReUiDropdownShape = RoundedCornerShape(18.dp)
val ReUiButtonShape = CircleShape

/**
 * Standard Material 3 / One UI 8.5 Bottom Sheet Drag Handle pill.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReUiSheetDragHandle(modifier: Modifier = Modifier) {
    BottomSheetDefaults.DragHandle(
        modifier = modifier,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.36f)
    )
}

@Composable
fun oneUiTextFieldColors(): TextFieldColors {
    val colors = LocalMengiColors.current
    return OutlinedTextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surface,
        unfocusedContainerColor = if (colors.isDark) Color(0xFF0C0C0D) else Color(0xFFFFFFFF),
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = if (colors.isDark) Color(0xFF343438) else Color(0xFFBFC8D8),
        focusedTextColor = MaterialTheme.colorScheme.onSurface,
        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
        focusedLabelColor = MaterialTheme.colorScheme.primary,
        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/**
 * Matte edge modifier retained for API compatibility (zero neon/glowing edge filaments).
 */
@Suppress("UNUSED_PARAMETER")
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
    val isDefaultSurface = containerColor == MaterialTheme.colorScheme.surface
    val border = remember(borderColor, highContrast, colors.cardBorder, colors.luxuryGoldBorder, colors.isDark) {
        when {
            borderColor != null -> BorderStroke(1.dp, borderColor)
            highContrast -> BorderStroke(1.25.dp, colors.cardBorder)
            else -> BorderStroke(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colorStops = arrayOf(
                        0.00f to colors.luxuryGoldBorder,
                        0.42f to colors.cardBorder,
                        1.00f to colors.cardBorder
                    )
                )
            )
        }
    }
    val shape = MaterialTheme.shapes.large
    val tonal = 0.dp
    val shadow = if (highContrast) 0.dp else if (colors.isDark) 6.dp else 7.dp
    val topSpecAlpha = if (colors.isDark) 0.34f else 0.72f
    val satinBrush = remember(containerColor, isDefaultSurface, colors.luxuryCardTop, colors.luxuryCardBottom, highContrast) {
        when {
            highContrast -> Brush.verticalGradient(listOf(containerColor, containerColor))
            isDefaultSurface -> Brush.verticalGradient(listOf(colors.luxuryCardTop, colors.luxuryCardBottom))
            else -> Brush.verticalGradient(
                listOf(
                    containerColor,
                    containerColor.copy(alpha = 0.94f)
                )
            )
        }
    }

    val cardInnerModifier = Modifier
        .fillMaxWidth()
        .background(satinBrush)
        .drawBehind {
            if (!highContrast) {
                drawRect(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.00f to colors.luxuryGold.copy(alpha = if (colors.isDark) 0.085f else 0.065f),
                            0.55f to colors.luxuryGold.copy(alpha = 0.015f),
                            1.00f to Color.Transparent
                        ),
                        center = Offset(size.width * 0.92f, size.height * 0.06f),
                        radius = maxOf(size.width, size.height) * 0.58f
                    )
                )
            }
        }
        .padding(contentPadding)

    if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            modifier = modifier
                .fillMaxWidth()
                .luxuryPressScale(interactionSource = interactionSource, pressedScale = 0.972f)
                .luxurySpecularTopEdge(
                    cornerRadius = 26.dp,
                    highlightAlpha = topSpecAlpha,
                    enabled = !highContrast,
                    tintColor = colors.luxuryGold
                ),
            shape = shape,
            color = containerColor,
            border = border,
            tonalElevation = tonal,
            shadowElevation = shadow
        ) {
            Column(modifier = cardInnerModifier, content = content)
        }
    } else {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .luxurySpecularTopEdge(
                    cornerRadius = 26.dp,
                    highlightAlpha = topSpecAlpha,
                    enabled = !highContrast,
                    tintColor = colors.luxuryGold
                ),
            shape = shape,
            color = containerColor,
            border = border,
            tonalElevation = tonal,
            shadowElevation = shadow
        ) {
            Column(modifier = cardInnerModifier, content = content)
        }
    }
}

/**
 * Unified Luxury Option Pill for all filters, currencies, units, methods, and quick controls.
 * Features satin gradient fills, champagne-gold active rim, jewel indicator, haptics, and 48dp touch safety.
 */
@Composable
fun LuxuryOptionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingBadge: String? = null,
    selectedContainerColor: Color = MaterialTheme.colorScheme.primary,
    selectedContentColor: Color = MaterialTheme.colorScheme.onPrimary,
    unselectedContainerColor: Color = MaterialTheme.colorScheme.surface,
    unselectedContentColor: Color = MaterialTheme.colorScheme.onSurface,
    selectedBorderColor: Color = selectedContainerColor,
    unselectedBorderColor: Color? = null,
    showActiveDot: Boolean = false,
    trailingIcon: ImageVector? = null,
    trailingContentDescription: String? = null
) {
    val colors = LocalMengiColors.current
    val highContrast = LocalMengiThemeState.current.highContrastEnabled
    val perf = LocalDevicePerformance.current
    val haptics = LocalHapticFeedback.current
    val animationsActive = perf.animationScale > 0.01f
    val colorMs = perf.scaledDuration(210).coerceAtLeast(0)
    val interactionSource = remember { MutableInteractionSource() }

    val bg by animateColorAsState(
        targetValue = if (selected) selectedContainerColor else unselectedContainerColor,
        animationSpec = if (!animationsActive || colorMs == 0) snap() else tween(colorMs, easing = MengiMotion.StandardEasing),
        label = "luxury_pill_bg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) selectedContentColor else unselectedContentColor,
        animationSpec = if (!animationsActive || colorMs == 0) snap() else tween(colorMs, easing = MengiMotion.StandardEasing),
        label = "luxury_pill_fg"
    )
    val targetBorder = when {
        selected && selectedBorderColor == selectedContainerColor && !highContrast ->
            colors.luxuryGold.copy(alpha = if (colors.isDark) 0.72f else 0.78f)
        selected -> selectedBorderColor
        else -> unselectedBorderColor ?: colors.cardBorder
    }
    val borderCol by animateColorAsState(
        targetValue = targetBorder,
        animationSpec = if (!animationsActive || colorMs == 0) snap() else tween(colorMs, easing = MengiMotion.StandardEasing),
        label = "luxury_pill_border"
    )
    val selectedScale by animateFloatAsState(
        targetValue = if (selected && animationsActive) 1.035f else 1f,
        animationSpec = if (!animationsActive) snap() else MengiMotion.snappySpring(),
        label = "luxury_pill_select_scale"
    )

    val pillGradient = remember(bg, selected, colors.isDark, colors.luxuryCardTop, colors.luxuryCardBottom, highContrast) {
        if (highContrast) {
            Brush.verticalGradient(listOf(bg, bg))
        } else if (selected) {
            Brush.verticalGradient(
                listOf(
                    bg,
                    bg.copy(alpha = 0.86f)
                )
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    colors.luxuryCardTop,
                    colors.luxuryCardBottom
                )
            )
        }
    }

    Surface(
        onClick = {
            if (!selected) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            onClick()
        },
        interactionSource = interactionSource,
        shape = CircleShape,
        color = bg,
        border = BorderStroke(if (selected) 1.35.dp else 1.dp, borderCol),
        tonalElevation = 0.dp,
        shadowElevation = if (selected && !colors.isDark) 5.dp else if (selected) 4.dp else if (!colors.isDark) 1.5.dp else 0.dp,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 40.dp)
            .graphicsLayer {
                scaleX = selectedScale
                scaleY = selectedScale
            }
            .luxuryPressScale(interactionSource = interactionSource, pressedScale = 0.925f)
            .luxurySpecularTopEdge(
                cornerRadius = 20.dp,
                highlightAlpha = if (selected) 0.48f else 0.22f,
                enabled = !highContrast,
                tintColor = colors.luxuryGold
            )
    ) {
        Box(
            modifier = Modifier.background(pillGradient)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
            ) {
                if (leadingContent != null) {
                    leadingContent()
                } else if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = if (selected && selectedContentColor == MaterialTheme.colorScheme.onPrimary && !highContrast) {
                            colors.luxuryGold
                        } else {
                            fg
                        },
                        modifier = Modifier.size(16.dp)
                    )
                } else if (showActiveDot || selected) {
                    Box(
                        modifier = Modifier
                            .size(if (selected) 7.dp else 5.5.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    selected && !highContrast -> colors.luxuryGold
                                    selected -> fg
                                    else -> MaterialTheme.colorScheme.tertiary
                                }
                            )
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!trailingBadge.isNullOrBlank()) {
                    Surface(
                        shape = CircleShape,
                        color = fg.copy(alpha = if (selected) 0.20f else 0.10f)
                    ) {
                        Text(
                            text = trailingBadge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = fg,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
                if (trailingIcon != null) {
                    Icon(
                        imageVector = trailingIcon,
                        contentDescription = trailingContentDescription,
                        tint = fg,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

/**
 * Responsive Bento 2-Pane container: stacks vertically on compact phones and displays
 * two balanced side-by-side columns on tablets / unfolded foldables (>= 680.dp).
 */
@Composable
fun AdaptiveBentoPane(
    modifier: Modifier = Modifier,
    breakpoint: Dp = 680.dp,
    spacing: Dp = 14.dp,
    leftWeight: Float = 1f,
    rightWeight: Float = 1f,
    first: @Composable () -> Unit,
    second: @Composable () -> Unit
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        if (maxWidth >= breakpoint) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing),
                verticalAlignment = Alignment.Top
            ) {
                Box(modifier = Modifier.weight(leftWeight)) {
                    first()
                }
                Box(modifier = Modifier.weight(rightWeight)) {
                    second()
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing)
            ) {
                first()
                second()
            }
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
    val colors = LocalMengiColors.current
    val perf = LocalDevicePerformance.current
    val animationsActive = perf.animationScale > 0.01f
    val headerProgress = remember(title) { Animatable(if (animationsActive) 0f else 1f) }
    LaunchedEffect(title, animationsActive) {
        if (!animationsActive) {
            headerProgress.snapTo(1f)
        } else {
            headerProgress.animateTo(
                targetValue = 1f,
                animationSpec = MengiMotion.luxurySpring()
            )
        }
    }
    val hp = headerProgress.value.coerceIn(0f, 1.05f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 6.dp)
            .graphicsLayer {
                alpha = hp.coerceIn(0f, 1f)
                translationX = (1f - hp) * -28f
            },
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (!eyebrow.isNullOrBlank()) {
            SectionEyebrow(text = eyebrow)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    modifier = Modifier
                        .width((42f * hp.coerceIn(0.2f, 1f)).dp)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    colors.luxuryGold,
                                    Color(0xFFD62249)
                                )
                            )
                        )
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
 * Samsung One UI 8.5 Segmented Capsule Tabs (sculpted track + floating gold-accented thumb).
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
    val highContrast = LocalMengiThemeState.current.highContrastEnabled
    val perf = LocalDevicePerformance.current
    val haptics = LocalHapticFeedback.current
    val animationsActive = perf.animationScale > 0.01f
    val clampedIndex = selectedIndex.coerceIn(0, options.lastIndex)
    val textFgMs = perf.scaledDuration(200)
    val trackShape = CircleShape
    val thumbShape = CircleShape

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .luxurySpecularTopEdge(
                cornerRadius = 28.dp,
                highlightAlpha = if (colors.isDark) 0.16f else 0.42f,
                enabled = !highContrast,
                tintColor = colors.luxuryGold
            ),
        shape = trackShape,
        color = if (colors.isDark) Color(0xFF0E0E11) else Color(0xFFE6ECF4),
        border = BorderStroke(1.dp, if (highContrast) colors.cardBorder else colors.luxuryGoldBorder)
    ) {
        var rowHeightPx by remember { mutableIntStateOf(0) }
        val density = LocalDensity.current
        val indicatorHeight = with(density) {
            if (rowHeightPx > 0) rowHeightPx.toDp() else 46.dp
        }
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
        ) {
            val count = options.size.coerceAtLeast(1)
            val gap = 4.dp
            val totalGap = gap * (count - 1)
            val itemWidth = ((maxWidth - totalGap) / count).coerceAtLeast(1.dp)
            val indicatorOffset by animateDpAsState(
                targetValue = (itemWidth + gap) * clampedIndex,
                animationSpec = if (!animationsActive) snap() else MengiMotion.luxuryTabSpring(),
                label = "oneui_tab_slide"
            )

            Surface(
                shape = thumbShape,
                color = if (colors.isDark) Color(0xFF28282D) else Color(0xFFFFFFFF),
                border = BorderStroke(
                    width = 1.2.dp,
                    color = if (highContrast) {
                        colors.cardBorder
                    } else {
                        colors.luxuryGold.copy(alpha = if (colors.isDark) 0.56f else 0.65f)
                    }
                ),
                shadowElevation = if (colors.isDark) 6.dp else 5.dp,
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(itemWidth)
                    .height(indicatorHeight)
                    .luxurySpecularTopEdge(
                        cornerRadius = 24.dp,
                        highlightAlpha = if (colors.isDark) 0.30f else 0.80f,
                        tintColor = colors.luxuryGold
                    )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    colors.luxuryCardTop,
                                    colors.luxuryCardBottom
                                )
                            )
                        ),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    if (!highContrast) {
                        Box(
                            modifier = Modifier
                                .padding(bottom = 4.dp)
                                .width(26.dp)
                                .height(2.5.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(colors.luxuryGold, Color(0xFFD62249))
                                    )
                                )
                        )
                    }
                }
            }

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
                        targetValue = if (itemPressed && animationsActive) 0.94f else 1f,
                        animationSpec = if (!animationsActive) snap() else MengiMotion.snappySpring(),
                        label = "oneui_tab_scale"
                    )
                    val textColor by animateColorAsState(
                        targetValue = if (selected) {
                            if (colors.isDark) Color(0xFFF8FAFC) else Color(0xFF0A0F1A)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        animationSpec = if (textFgMs == 0) snap() else tween(textFgMs, easing = MengiMotion.StandardEasing),
                        label = "oneui_tab_fg"
                    )
                    val tag = testTags.getOrNull(idx)
                    val compactGrid = count >= 4
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(thumbShape)
                            .clickable(
                                interactionSource = itemInteraction,
                                indication = null,
                                onClick = {
                                    if (!selected) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onSelect(idx)
                                }
                            )
                            .graphicsLayer {
                                scaleX = itemScale
                                scaleY = itemScale
                            }
                            .padding(horizontal = if (compactGrid) 4.dp else 10.dp, vertical = 10.dp)
                            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = if (compactGrid) 12.sp else 13.sp,
                                lineHeight = if (compactGrid) 15.sp else 17.sp,
                                letterSpacing = 0.sp
                            ),
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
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
 * Samsung One UI 8.5 Solid Opaque Floating Capsule Bottom Dock.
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
    val highContrast = LocalMengiThemeState.current.highContrastEnabled
    val perf = LocalDevicePerformance.current
    val haptics = LocalHapticFeedback.current
    val animationsActive = perf.animationScale > 0.01f
    val dockHorizontalPad = when {
        tabs.size >= 6 -> 8.dp
        perf.isCompactScreen -> 12.dp
        else -> 18.dp
    }
    val isDenseDock = tabs.size >= 6 || perf.isCompactScreen
    val dockColorMs = perf.scaledDuration(200)
    val activeIdx = tabs.indexOfFirst { it.selected }
    val dockShape = CircleShape
    val itemShape = CircleShape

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
            border = BorderStroke(
                width = 1.2.dp,
                brush = Brush.linearGradient(
                    listOf(
                        if (highContrast) colors.dockBorder else colors.luxuryGoldBorder,
                        colors.dockBorder,
                        if (highContrast) colors.dockBorder else colors.luxuryGoldBorder
                    )
                )
            ),
            shadowElevation = if (colors.isDark) 14.dp else 16.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .luxurySpecularTopEdge(
                    cornerRadius = 32.dp,
                    highlightAlpha = if (colors.isDark) 0.32f else 0.72f,
                    enabled = !highContrast,
                    tintColor = colors.luxuryGold
                )
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                colors.luxuryCardTop,
                                colors.luxuryCardBottom
                            )
                        )
                    )
                    .padding(horizontal = if (isDenseDock) 6.dp else 8.dp, vertical = 6.dp)
            ) {
                val gap = if (isDenseDock) 2.dp else 4.dp
                val count = tabs.size.coerceAtLeast(1)
                val slotWidth = ((maxWidth - gap * (count - 1)) / count).coerceAtLeast(1.dp)
                val targetSlot = if (activeIdx >= 0) activeIdx else 0
                val indicatorOffset by animateDpAsState(
                    targetValue = (slotWidth + gap) * targetSlot,
                    animationSpec = if (!animationsActive) snap() else MengiMotion.luxuryTabSpring(),
                    label = "oneui_dock_sliding_pill"
                )
                val indicatorAlpha by animateFloatAsState(
                    targetValue = if (activeIdx >= 0) 1f else 0f,
                    animationSpec = if (!animationsActive) snap() else tween(180),
                    label = "oneui_dock_pill_alpha"
                )

                Surface(
                    shape = itemShape,
                    color = MaterialTheme.colorScheme.primary,
                    border = BorderStroke(
                        1.2.dp,
                        if (highContrast) Color.White.copy(alpha = 0.28f) else colors.luxuryGold.copy(alpha = 0.76f)
                    ),
                    shadowElevation = if (colors.isDark) 6.dp else 7.dp,
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(slotWidth)
                        .height(54.dp)
                        .graphicsLayer { alpha = indicatorAlpha }
                        .luxurySpecularTopEdge(
                            cornerRadius = 27.dp,
                            highlightAlpha = 0.45f,
                            tintColor = colors.luxuryGold
                        )
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primary,
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.86f)
                                    )
                                )
                            )
                    )
                }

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
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            animationSpec = if (dockColorMs == 0) snap() else tween(dockColorMs, easing = MengiMotion.StandardEasing),
                            label = "oneui_dock_fg"
                        )
                        val iconScale by animateFloatAsState(
                            targetValue = when {
                                isPressed && animationsActive -> 0.86f
                                tab.selected && animationsActive -> 1.16f
                                else -> 1f
                            },
                            animationSpec = if (!animationsActive) snap() else MengiMotion.snappySpring(),
                            label = "oneui_dock_icon_scale"
                        )
                        val iconLiftPx by animateFloatAsState(
                            targetValue = if (tab.selected && animationsActive) -4.5f else 0f,
                            animationSpec = if (!animationsActive) snap() else MengiMotion.snappySpring(),
                            label = "oneui_dock_icon_lift"
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 54.dp)
                                .clip(itemShape)
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    onClick = {
                                        if (!tab.selected) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        tab.onClick()
                                    }
                                )
                                .padding(vertical = 6.dp, horizontal = 4.dp)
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
                                    tint = if (tab.selected && !highContrast) colors.luxuryGold else contentColor,
                                    modifier = Modifier
                                        .size(if (isDenseDock) 20.dp else 21.dp)
                                        .graphicsLayer {
                                            scaleX = iconScale
                                            scaleY = iconScale
                                            translationY = iconLiftPx
                                        }
                                )
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = if (isDenseDock) 10.sp else 11.sp,
                                        letterSpacing = 0.sp
                                    ),
                                    fontWeight = if (tab.selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = contentColor,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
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
 * Samsung One UI 8.5 / Android 17 Expressive Floating Action Button with Champagne Gold bezel.
 */
@Composable
fun OneUiFloatingFab(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMengiColors.current
    val highContrast = LocalMengiThemeState.current.highContrastEnabled
    val perf = LocalDevicePerformance.current
    val haptics = LocalHapticFeedback.current
    val animationsActive = perf.animationScale > 0.01f
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    var fabMounted by remember { mutableStateOf(!animationsActive) }
    LaunchedEffect(animationsActive) {
        fabMounted = true
    }
    val mountScale by animateFloatAsState(
        targetValue = if (fabMounted) 1f else 0.74f,
        animationSpec = if (!animationsActive) snap() else MengiMotion.luxurySpring(),
        label = "oneui_fab_mount"
    )
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && animationsActive) 0.88f else 1f,
        animationSpec = if (!animationsActive) snap() else MengiMotion.snappySpring(),
        label = "oneui_fab_scale"
    )
    val scale = mountScale * pressScale
    val iconRotate by animateFloatAsState(
        targetValue = if (isPressed && animationsActive) 45f else 0f,
        animationSpec = if (!animationsActive) snap() else MengiMotion.snappySpring(),
        label = "oneui_fab_rot"
    )

    Surface(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        interactionSource = interactionSource,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        border = BorderStroke(
            1.35.dp,
            if (highContrast) Color.White.copy(alpha = 0.35f) else colors.luxuryGold.copy(alpha = 0.82f)
        ),
        tonalElevation = 0.dp,
        shadowElevation = if (colors.isDark) 10.dp else 14.dp,
        modifier = modifier
            .size(58.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .luxurySpecularTopEdge(cornerRadius = 20.dp, highlightAlpha = 0.48f, tintColor = colors.luxuryGold)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.86f)
                        )
                    )
                )
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (highContrast) MaterialTheme.colorScheme.onPrimary else colors.luxuryGold,
                modifier = Modifier
                    .size(26.dp)
                    .graphicsLayer { rotationZ = iconRotate }
            )
        }
    }
}

/**
 * Expressive One UI Eyebrow Capsule Badge with Gold Emblem Dot.
 */
@Composable
fun SectionEyebrow(
    text: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalMengiColors.current
    Surface(
        modifier = modifier.luxurySpecularTopEdge(12.dp, if (colors.isDark) 0.18f else 0.45f, tintColor = colors.luxuryGold),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colors.luxuryGoldBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.5.dp)
                    .clip(CircleShape)
                    .background(colors.luxuryGold)
            )
            Text(
                text = text.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Expressive Capsule Status Pill.
 */
@Composable
fun StatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.luxurySpecularTopEdge(14.dp, 0.25f),
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(0.9.dp, contentColor.copy(alpha = 0.28f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp)
        )
    }
}

/**
 * One UI Pill Filter Chip Row.
 */
@Composable
fun PeriodSelectorRow(
    selected: PeriodFilter,
    language: AppLanguage,
    onSelect: (PeriodFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    val visiblePeriods = remember {
        listOf(
            PeriodFilter.DAY,
            PeriodFilter.WEEK,
            PeriodFilter.MONTH,
            PeriodFilter.LAST_MONTHS
        )
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        visiblePeriods.forEach { period ->
            LuxuryOptionPill(
                label = if (language == AppLanguage.EN) period.labelEn else period.labelSw,
                selected = period == selected,
                onClick = { onSelect(period) },
                modifier = Modifier.testTag("period_chip_${period.key}")
            )
        }
    }
}

/**
 * One UI Horizontal Past-Month Pill Selector Row.
 */
@Composable
fun PastMonthSelectorRow(
    months: List<PastMonthSummary>,
    selectedMonthKey: String,
    onSelectMonth: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (months.isEmpty()) return
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag("past_month_selector_row"),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        months.forEach { month ->
            LuxuryOptionPill(
                label = month.label,
                selected = month.monthKey == selectedMonthKey,
                onClick = { onSelectMonth(month.monthKey) },
                showActiveDot = month.transactionCount > 0,
                modifier = Modifier.testTag("past_month_chip_${month.monthKey}")
            )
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
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(25.dp)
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
                    shape = CircleShape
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
                        brush = Brush.verticalGradient(
                            colors = listOf(incomeTopColor.copy(alpha = 0.92f), incomeColor),
                            startY = topY,
                            endY = chartBottom
                        ),
                        topLeft = Offset(centerX - barWidth - gap / 2f, topY),
                        size = Size(barWidth, incHeight),
                        cornerRadius = corner
                    )
                }
                if (expHeight > 0f) {
                    val topY = chartBottom - expHeight
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(expenseSoftTop.copy(alpha = 0.85f), expenseColor),
                            startY = topY,
                            endY = chartBottom
                        ),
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
        LuxuryDialogContent {
            Surface(
                shape = OneUiDialogShape,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp,
                shadowElevation = if (colors.isDark) 6.dp else 10.dp,
                border = BorderStroke(1.dp, colors.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .widthIn(max = 380.dp)
                    .luxurySpecularTopEdge(cornerRadius = 26.dp, highlightAlpha = if (colors.isDark) 0.14f else 0.45f)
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
}

/**
 * Sculpted Executive Hero Backdrop (70% Smoke Grey + 30% Cherry Red architectural depth):
 * Soft ambient corner sheen, subtle brushed-metal top edge highlight, and precision geometric arcs.
 */
@Composable
fun HeroArchitecturalBackdrop(
    modifier: Modifier = Modifier,
    ringColor: Color = Color(0xFFE6C26E).copy(alpha = 0.14f),
    accentTint: Color = Color(0xFFD62249)
) {
    val colors = LocalMengiColors.current
    val perf = LocalDevicePerformance.current
    val animationsActive = perf.animationScale > 0.01f
    val sheenProgress: Float
    val ringBreath: Float
    if (animationsActive) {
        val infinite = rememberInfiniteTransition(label = "vault_hero_ambient")
        val sp by infinite.animateFloat(
            initialValue = -0.35f,
            targetValue = 1.45f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 5200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "vault_hero_sheen"
        )
        val rb by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "vault_hero_breath"
        )
        sheenProgress = sp
        ringBreath = rb
    } else {
        sheenProgress = -1f
        ringBreath = 0f
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (!w.isFinite() || !h.isFinite() || w <= 2f || h <= 2f) return@Canvas

        // 1. Warm Champagne-Gold brushed metal illumination in upper-left
        val topLeftRadius = maxOf(w, h) * (0.76f + ringBreath * 0.07f)
        drawRect(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.00f to colors.luxuryGold.copy(alpha = 0.14f + ringBreath * 0.04f),
                    0.45f to Color.White.copy(alpha = 0.045f),
                    1.00f to Color.Transparent
                ),
                center = Offset(w * 0.10f, h * 0.06f),
                radius = topLeftRadius
            )
        )

        // 2. Sculpted 30% Cherry Red satin ambient sweep anchored in bottom-right corner
        val cherryRadius = maxOf(w, h) * (0.82f + ringBreath * 0.09f)
        drawRect(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.00f to accentTint.copy(alpha = 0.34f + ringBreath * 0.08f),
                    0.48f to accentTint.copy(alpha = 0.12f),
                    1.00f to Color.Transparent
                ),
                center = Offset(w * 0.96f, h * 0.90f),
                radius = cherryRadius
            )
        )

        // 3. Precision champagne-gold concentric architectural rings breathing gently in upper-right corner
        val topRight = Offset(w * 0.94f, h * 0.12f)
        val baseRadius = minOf(w, h) * (0.45f + ringBreath * 0.045f)
        listOf(0.54f, 0.90f, 1.28f).forEachIndexed { idx, factor ->
            drawCircle(
                color = ringColor.copy(alpha = ringColor.alpha * (1.25f - idx * 0.25f)),
                radius = baseRadius * factor,
                center = topRight,
                style = Stroke(width = 1.15.dp.toPx())
            )
        }

        // 4. Slow diagonal satin light sweep across the hero card
        if (sheenProgress in -0.4f..1.5f) {
            val sweepCenter = w * sheenProgress
            val band = w * 0.30f
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        colors.luxuryGold.copy(alpha = 0.085f),
                        Color.White.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    start = Offset(sweepCenter - band, 0f),
                    end = Offset(sweepCenter + band, h)
                )
            )
        }

        // 5. Crisp top-edge champagne-gold metallic specular bevel
        drawLine(
            brush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0.00f to Color.Transparent,
                    0.18f to colors.luxuryGold.copy(alpha = 0.52f),
                    0.50f to Color.White.copy(alpha = 0.40f),
                    0.82f to colors.luxuryGold.copy(alpha = 0.24f),
                    1.00f to Color.Transparent
                )
            ),
            start = Offset(0f, 1.2.dp.toPx()),
            end = Offset(w, 1.2.dp.toPx()),
            strokeWidth = 1.3.dp.toPx()
        )
    }
}

/**
 * Unified Executive Dashboard Card Shell (70% Smoke Grey + 30% Cherry Red with Champagne Gold metallic bevel border).
 */
@Composable
fun HeroDashboardCard(
    modifier: Modifier = Modifier,
    contentPadding: Dp = 20.dp,
    contentSpacing: Dp = 14.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalMengiColors.current
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = colors.heroStart,
        border = BorderStroke(1.35.dp, heroDashboardBorderBrush(colors)),
        shadowElevation = if (colors.isDark) 8.dp else 12.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(heroDashboardBrush(colors))
        ) {
            HeroArchitecturalBackdrop(modifier = Modifier.matchParentSize())
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(contentPadding),
                verticalArrangement = Arrangement.spacedBy(contentSpacing),
                content = content
            )
        }
    }
}

/**
 * Unified Executive Eyebrow Badge for all Dashboards (crisp smoked icon badge + tracked label).
 */
@Composable
fun HeroDashboardEyebrow(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier,
    iconTint: Color = Color(0xFFFFA8B8),
    subtitle: String? = null
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = Color.White.copy(alpha = 0.10f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
            modifier = Modifier.size(30.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 0.75.sp
                ),
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFFF0ECF2),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFFD2CED8),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Unified Frosted-Smoke / Cherry Status Capsule for all Dashboard Hero Headers (consistent in Light & Dark mode).
 */
@Composable
fun HeroStatusCapsule(
    text: String,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val bg = if (highlighted) Color(0xFFB51F42) else Color.White.copy(alpha = 0.12f)
    val borderColor = if (highlighted) Color(0xFFFF9EB2).copy(alpha = 0.45f) else Color.White.copy(alpha = 0.22f)
    val content: @Composable () -> Unit = {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
        )
    }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = bg,
            border = BorderStroke(1.dp, borderColor),
            modifier = modifier
                .minimumInteractiveComponentSize()
                .heightIn(min = 32.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                content()
            }
        }
    } else {
        Surface(
            shape = CircleShape,
            color = bg,
            border = BorderStroke(1.dp, borderColor),
            modifier = modifier
        ) {
            content()
        }
    }
}


