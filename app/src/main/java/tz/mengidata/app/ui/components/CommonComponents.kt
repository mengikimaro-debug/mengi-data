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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.PeriodFilter
import tz.mengidata.app.i18n.tr
import tz.mengidata.app.system.LocalDevicePerformance
import tz.mengidata.app.ui.theme.LocalMengiColors
import tz.mengidata.app.ui.theme.LocalMengiThemeState
import tz.mengidata.app.viewmodel.PastMonthSummary

// Android 17 Material 3 Expressive Shared Shape Tokens
val OneUiSheetShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
val OneUiDialogShape = RoundedCornerShape(28.dp)
val OneUiFieldShape = RoundedCornerShape(18.dp)

@Composable
fun oneUiTextFieldColors(): TextFieldColors {
    return OutlinedTextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = Color.Transparent
    )
}

/**
 * 3D Edge-Lit Background Neon Halo + Sculpted 3D Bevel Rim:
 * Places ALL Cherry Red neon luminescence strictly BEHIND the card (`drawBehind`) so light
 * spills smoothly from behind the edges and lifts the card in 3D space, while keeping a crisp,
 * matte, directional 3D specular bevel on the foreground perimeter.
 */
fun Modifier.cherryRedPartialNeonEdge(
    cornerRadius: Dp,
    isDark: Boolean,
    startFraction: Float = 0.08f,
    endFraction: Float = 0.40f
): Modifier = composed {
    val perf = LocalDevicePerformance.current
    val animationsActive = perf.animationScale > 0.01f

    val sweepPhase: Float
    val breathe: Float
    if (animationsActive) {
        val transition = rememberInfiniteTransition(label = "cherry_neon_edge_motion")
        val animSweep by transition.animateFloat(
            initialValue = 0.14f,
            targetValue = 0.86f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "cherry_neon_sweep"
        )
        val animBreathe by transition.animateFloat(
            initialValue = 0.82f,
            targetValue = 1.12f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3100, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "cherry_neon_breathe"
        )
        sweepPhase = if (animSweep.isFinite()) animSweep.coerceIn(0.10f, 0.90f) else 0.50f
        breathe = if (animBreathe.isFinite()) animBreathe.coerceIn(0.70f, 1.20f) else 1f
    } else {
        sweepPhase = 0.50f
        breathe = 1f
    }

    this
        .drawBehind {
            val w = size.width
            val h = size.height
            if (!w.isFinite() || !h.isFinite() || w <= 4f || h <= 4f) return@drawBehind
            val maxRadius = (minOf(w, h) / 2f).coerceAtLeast(1f)
            val r = cornerRadius.toPx().coerceIn(0f, maxRadius)

            val glowColor = Color(0xFFF43F5E)
            val deepCrimson = Color(0xFFE11D48)
            val silverCounter = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)

            // 1. Deep 3D floating cast shadow beneath the monolith card
            val farY = 12.dp.toPx()
            val nearY = 5.dp.toPx()
            val inset = 4.dp.toPx().coerceAtMost(w * 0.12f)
            drawRoundRect(
                color = Color.Black.copy(alpha = if (isDark) 0.58f else 0.16f),
                topLeft = Offset(inset, farY),
                size = Size((w - inset * 2f).coerceAtLeast(1f), h),
                cornerRadius = CornerRadius(r, r)
            )
            drawRoundRect(
                color = Color.Black.copy(alpha = if (isDark) 0.70f else 0.12f),
                topLeft = Offset(inset * 0.4f, nearY),
                size = Size((w - inset * 0.8f).coerceAtLeast(1f), h),
                cornerRadius = CornerRadius(r, r)
            )

            // 2. Ambient Cherry Red Neon Backlight spilling softly OUTWARD from behind the side edges
            val outerSpreadX = 9.dp.toPx()
            val outerSpreadY = 6.dp.toPx()
            val outerR = (r + outerSpreadX * 0.55f).coerceAtLeast(1f)
            val leftAlpha = ((if (isDark) 0.34f else 0.14f) * breathe).coerceIn(0f, 0.48f)
            val rightAlpha = ((if (isDark) 0.24f else 0.10f) * breathe).coerceIn(0f, 0.36f)
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colorStops = arrayOf(
                        0.00f to glowColor.copy(alpha = leftAlpha),
                        0.22f to deepCrimson.copy(alpha = (leftAlpha * 0.35f).coerceIn(0f, 0.22f)),
                        0.50f to Color.Transparent,
                        0.78f to silverCounter.copy(alpha = if (isDark) 0.08f else 0.03f),
                        1.00f to glowColor.copy(alpha = rightAlpha)
                    ),
                    startX = -outerSpreadX,
                    endX = w + outerSpreadX
                ),
                topLeft = Offset(-outerSpreadX, -outerSpreadY * 0.45f),
                size = Size((w + outerSpreadX * 2f).coerceAtLeast(1f), (h + outerSpreadY * 1.4f).coerceAtLeast(1f)),
                cornerRadius = CornerRadius(outerR, outerR)
            )

            // 3. Soft gliding neon backlight orb moving behind the partial edge perimeter
            val safeStartFrac = if (startFraction.isFinite()) startFraction.coerceIn(0f, 1f) else 0.08f
            val safeEndFrac = if (endFraction.isFinite()) endFraction.coerceIn(safeStartFrac, 1f) else 0.40f
            val outlinePath = Path().apply {
                addRoundRect(
                    RoundRect(
                        left = 0f,
                        top = 0f,
                        right = w,
                        bottom = h,
                        cornerRadius = CornerRadius(r, r)
                    )
                )
            }
            val measure = PathMeasure().apply { setPath(outlinePath, false) }
            val total = measure.length
            if (total.isFinite() && total > 2f) {
                val startDist = (total * safeStartFrac).coerceIn(0f, total)
                val stopDist = (total * safeEndFrac).coerceIn(startDist, total)
                val segLen = stopDist - startDist
                if (segLen > 2f) {
                    val partialPath = Path()
                    if (measure.getSegment(startDist, stopDist, partialPath, true)) {
                        val startPos = measure.getPosition(startDist)
                        val endPos = measure.getPosition(stopDist)
                        if (startPos != Offset.Unspecified && endPos != Offset.Unspecified &&
                            startPos.x.isFinite() && startPos.y.isFinite() &&
                            endPos.x.isFinite() && endPos.y.isFinite() &&
                            (endPos - startPos).getDistance() >= 1f
                        ) {
                            val focusStop = sweepPhase.coerceIn(0.18f, 0.82f)
                            val leftStop = (focusStop - 0.24f).coerceIn(0.05f, (focusStop - 0.05f).coerceAtLeast(0.05f))
                            val rightStop = (focusStop + 0.24f).coerceIn((focusStop + 0.05f).coerceAtMost(0.95f), 0.95f)
                            val backRibbonBrush = Brush.linearGradient(
                                colorStops = arrayOf(
                                    0.00f to Color.Transparent,
                                    leftStop to glowColor.copy(alpha = ((if (isDark) 0.26f else 0.14f) * breathe).coerceIn(0f, 0.42f)),
                                    focusStop to Color(0xFFFF6B86).copy(alpha = ((if (isDark) 0.46f else 0.24f) * breathe).coerceIn(0f, 0.60f)),
                                    rightStop to glowColor.copy(alpha = ((if (isDark) 0.22f else 0.12f) * breathe).coerceIn(0f, 0.38f)),
                                    1.00f to Color.Transparent
                                ),
                                start = startPos,
                                end = endPos
                            )
                            drawPath(
                                path = partialPath,
                                brush = backRibbonBrush,
                                style = Stroke(width = 11.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                    }
                    val orbPos = measure.getPosition((startDist + segLen * sweepPhase).coerceIn(startDist, stopDist))
                    val orbRadius = 22.dp.toPx().coerceAtLeast(1f)
                    if (orbPos != Offset.Unspecified && orbPos.x.isFinite() && orbPos.y.isFinite()) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFFF6B86).copy(alpha = ((if (isDark) 0.40f else 0.20f) * breathe).coerceIn(0f, 0.55f)),
                                    glowColor.copy(alpha = if (isDark) 0.14f else 0.06f),
                                    Color.Transparent
                                ),
                                center = orbPos,
                                radius = orbRadius
                            ),
                            radius = orbRadius,
                            center = orbPos
                        )
                    }
                }
            }
        }
        .drawWithContent {
            drawContent()
            val w = size.width
            val h = size.height
            if (!w.isFinite() || !h.isFinite() || w <= 4f || h <= 4f) return@drawWithContent
            val maxRadius = (minOf(w, h) / 2f).coerceAtLeast(1f)
            val r = cornerRadius.toPx().coerceIn(0f, maxRadius)

            // Crisp directional 3D bevel rim catching the background edge light (never noisy over content)
            val strokeW = 1.15.dp.toPx()
            val half = strokeW / 2f
            val innerR = (r - half).coerceAtLeast(0f)
            val rimBrush = Brush.linearGradient(
                colorStops = arrayOf(
                    0.00f to Color(0xFFFF8CA2).copy(alpha = if (isDark) 0.42f else 0.30f),
                    0.26f to Color.White.copy(alpha = if (isDark) 0.22f else 0.16f),
                    0.66f to Color(0xFF343948).copy(alpha = if (isDark) 0.45f else 0.30f),
                    1.00f to Color(0xFFFF5E7E).copy(alpha = if (isDark) 0.30f else 0.22f)
                ),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )
            drawRoundRect(
                brush = rimBrush,
                topLeft = Offset(half, half),
                size = Size((w - strokeW).coerceAtLeast(1f), (h - strokeW).coerceAtLeast(1f)),
                cornerRadius = CornerRadius(innerR, innerR),
                style = Stroke(width = strokeW)
            )
        }
}

/**
 * Sculpted 3D Expressive Floating Card.
 * Floats above the side-lit ambient neon background with layered cast shadows,
 * soft side backlight reflection behind the edges, and a directional 3D beveled rim.
 */
@Composable
fun MengiCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color? = null,
    contentPadding: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalMengiColors.current
    val highContrast = LocalMengiThemeState.current.highContrastEnabled
    val border = remember(borderColor, highContrast, colors.cardBorder, colors.isDark) {
        when {
            borderColor != null -> BorderStroke(1.dp, borderColor)
            highContrast -> BorderStroke(1.2.dp, colors.cardBorder)
            else -> null // Handled cleanly by sculpted3DCardModifier's directional 3D bevel rim
        }
    }
    val shape = MaterialTheme.shapes.large // 28.dp Android 17 expressive rounded container
    val shadow = if (colors.isDark || highContrast) 0.dp else 1.dp
    val tonal = if (colors.isDark) 1.dp else 0.dp
    val card3DModifier = Modifier.sculpted3DCardModifier(
        cornerRadius = 28.dp,
        isDark = colors.isDark,
        elevated = true,
        accentBacklight = !highContrast
    )

    if (onClick != null) {
        val perf = LocalDevicePerformance.current
        val interactionSource = remember { MutableInteractionSource() }
        val isPressed by interactionSource.collectIsPressedAsState()
        val cardScale by animateFloatAsState(
            targetValue = if (isPressed && perf.animationScale > 0.01f) 0.978f else 1f,
            animationSpec = if (perf.animationScale <= 0.01f) snap() else MengiMotion.snappySpring(),
            label = "mengi_card_press_scale"
        )
        val cardPressDepth by animateFloatAsState(
            targetValue = if (isPressed && perf.animationScale > 0.01f) 3f else 0f,
            animationSpec = if (perf.animationScale <= 0.01f) snap() else MengiMotion.snappySpring(),
            label = "mengi_card_press_depth"
        )
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            modifier = modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = cardScale
                    scaleY = cardScale
                    translationY = cardPressDepth
                }
                .then(card3DModifier),
            shape = shape,
            color = containerColor,
            border = border,
            tonalElevation = tonal,
            shadowElevation = shadow
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    } else {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .then(card3DModifier),
            shape = shape,
            color = containerColor,
            border = border,
            tonalElevation = tonal,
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
 * Android 17 Material 3 Expressive Connected Pill-Track Segmented Switcher.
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
    val textFgMs = perf.scaledDuration(200)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = CircleShape,
        color = if (colors.isDark) Color(0xFF16171C) else Color(0xFFE6E8ED),
        border = if (colors.isDark) BorderStroke(1.dp, Color(0xFF2A2D36)) else BorderStroke(1.dp, Color(0xFFCFD3DC))
    ) {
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
                animationSpec = if (!animationsActive) snap() else MengiMotion.spatialSpring(),
                label = "seg_pill_slide"
            )

            // Smoothly sliding Matte Smoke Grey spring capsule indicator
            Surface(
                shape = CircleShape,
                color = if (colors.isDark) Color(0xFF3A3F4B) else Color(0xFF454A56),
                shadowElevation = if (colors.isDark) 0.dp else 1.5.dp,
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(itemWidth)
                    .height(42.dp)
            ) {}

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                options.forEachIndexed { idx, label ->
                    val selected = idx == clampedIndex
                    val textColor by animateColorAsState(
                        targetValue = when {
                            selected -> Color(0xFFFFFFFF)
                            colors.isDark -> Color(0xFFA9AFBC)
                            else -> Color(0xFF23262E)
                        },
                        animationSpec = if (textFgMs == 0) snap() else tween(textFgMs, easing = MengiMotion.StandardEasing),
                        label = "seg_pill_fg"
                    )
                    val tag = testTags.getOrNull(idx)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 42.dp)
                            .clip(CircleShape)
                            .clickable(onClick = { onSelect(idx) })
                            .padding(horizontal = 8.dp, vertical = 8.dp)
                            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                lineHeight = 16.sp
                            ),
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                            color = textColor,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Android 17 Material 3 Expressive Floating Pill Navigation Toolbar.
 * Uses tonal surfaceContainerHigh dock with bouncy primaryContainer active capsule indicator.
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
        tabs.size >= 6 -> 6.dp
        perf.isCompactScreen -> 8.dp
        else -> 16.dp
    }
    val isDenseDock = tabs.size >= 6 || perf.isCompactScreen
    val dockColorMs = perf.scaledDuration(190)
    val activeIdx = tabs.indexOfFirst { it.selected }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = dockHorizontalPad, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = if (colors.isDark) Color(0xFF101218) else Color(0xFFFDFEFF),
            tonalElevation = 4.dp,
            border = null,
            shadowElevation = if (colors.isDark) 0.dp else 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .sculpted3DCardModifier(
                    cornerRadius = 34.dp,
                    isDark = colors.isDark,
                    elevated = true,
                    accentBacklight = true
                )
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isDenseDock) 4.dp else 6.dp, vertical = 6.dp)
            ) {
                val gap = if (isDenseDock) 1.dp else 4.dp
                val count = tabs.size.coerceAtLeast(1)
                val slotWidth = ((maxWidth - gap * (count - 1)) / count).coerceAtLeast(1.dp)
                val targetSlot = if (activeIdx >= 0) activeIdx else 0
                val indicatorOffset by animateDpAsState(
                    targetValue = (slotWidth + gap) * targetSlot,
                    animationSpec = if (!animationsActive) snap() else MengiMotion.spatialSpring(),
                    label = "dock_sliding_pill"
                )
                val indicatorAlpha by animateFloatAsState(
                    targetValue = if (activeIdx >= 0) 1f else 0f,
                    animationSpec = if (!animationsActive) snap() else tween(160),
                    label = "dock_pill_alpha"
                )

                // Gliding Matte Smoke Grey active capsule behind tabs
                Surface(
                    shape = CircleShape,
                    color = if (colors.isDark) Color(0xFF333845) else Color(0xFF383D4A),
                    border = BorderStroke(
                        0.8.dp,
                        if (colors.isDark) Color(0xFF52586A) else Color(0xFF4F5566)
                    ),
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(slotWidth)
                        .height(56.dp)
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
                            targetValue = when {
                                tab.selected -> Color(0xFFFFFFFF)
                                colors.isDark -> Color(0xFFA7ACB8)
                                else -> Color(0xFF2E323C)
                            },
                            animationSpec = if (dockColorMs == 0) snap() else tween(dockColorMs, easing = MengiMotion.StandardEasing),
                            label = "dock_fg"
                        )
                        val iconScale by animateFloatAsState(
                            targetValue = when {
                                isPressed && animationsActive -> 0.88f
                                tab.selected && animationsActive -> 1.14f
                                else -> 1f
                            },
                            animationSpec = if (!animationsActive) snap() else MengiMotion.expressiveSpring(),
                            label = "dock_icon_scale"
                        )
                        val iconLiftPx by animateFloatAsState(
                            targetValue = if (tab.selected && animationsActive) -2.5f else 0f,
                            animationSpec = if (!animationsActive) snap() else MengiMotion.expressiveSpring(),
                            label = "dock_icon_lift"
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 56.dp)
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    onClick = tab.onClick
                                )
                                .padding(vertical = 7.dp, horizontal = 1.dp)
                                .testTag(tab.testTag),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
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
                                            translationY = iconLiftPx
                                        }
                                )
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = if (isDenseDock) 10.sp else 11.sp,
                                        letterSpacing = 0.sp
                                    ),
                                    fontWeight = if (tab.selected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = contentColor,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val dotWidth by animateDpAsState(
                                    targetValue = if (tab.selected) 12.dp else 0.dp,
                                    animationSpec = if (!animationsActive) snap() else MengiMotion.spatialSpring(),
                                    label = "dock_cherry_dot_w"
                                )
                                Box(
                                    modifier = Modifier
                                        .width(dotWidth)
                                        .height(2.5.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (colors.isDark) Color(0xFFFB7185) else Color(0xFFF43F5E)
                                        )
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
 * Android 17 Material 3 Expressive Squircle FAB with tactile spring physics.
 */
@Composable
fun OneUiFloatingFab(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMengiColors.current
    val perf = LocalDevicePerformance.current
    val animationsActive = perf.animationScale > 0.01f
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && animationsActive) 0.88f else 1f,
        animationSpec = if (!animationsActive) snap() else MengiMotion.expressiveSpring(),
        label = "m3_expressive_fab_scale"
    )
    val iconRotate by animateFloatAsState(
        targetValue = if (isPressed && animationsActive) 14f else 0f,
        animationSpec = if (!animationsActive) snap() else MengiMotion.expressiveSpring(),
        label = "m3_expressive_fab_rot"
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(20.dp),
        color = if (colors.isDark) Color(0xFF282C36) else Color(0xFF252933),
        contentColor = Color(0xFFFFFFFF),
        border = BorderStroke(1.dp, if (colors.isDark) Color(0xFF464C5C) else Color(0xFF424756)),
        tonalElevation = 4.dp,
        shadowElevation = 6.dp,
        modifier = modifier
            .size(58.dp)
            .cherryRedPartialNeonEdge(
                cornerRadius = 20.dp,
                isDark = colors.isDark,
                startFraction = 0.06f,
                endFraction = 0.36f
            )
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = Color(0xFFFFFFFF),
                modifier = Modifier
                    .size(26.dp)
                    .graphicsLayer { rotationZ = iconRotate }
            )
        }
    }
}

@Composable
fun SectionEyebrow(
    text: String,
    modifier: Modifier = Modifier
) {
    val isDark = LocalMengiColors.current.isDark
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = if (isDark) Color(0xFF1B1D24) else Color(0xFFE8EAEE),
        border = if (isDark) BorderStroke(0.8.dp, Color(0xFF323642)) else BorderStroke(0.8.dp, Color(0xFFC4C9D4))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(if (isDark) Color(0xFF9EA4B2) else Color(0xFF4B505C))
            )
            Text(
                text = text.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (isDark) Color(0xFFECEEF2) else Color(0xFF14161B)
            )
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = containerColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.5.dp)
        )
    }
}

/**
 * Android 17 Material 3 Expressive Tonal Filter Pill Strip.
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
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PeriodFilter.entries.forEach { period ->
            val isSelected = period == selected
            val interactionSource = remember { MutableInteractionSource() }
            val isPressed by interactionSource.collectIsPressedAsState()
            val chipScale by animateFloatAsState(
                targetValue = when {
                    isPressed && animationsActive -> 0.94f
                    isSelected && animationsActive -> 1.02f
                    else -> 1f
                },
                animationSpec = if (!animationsActive) snap() else MengiMotion.snappySpring(),
                label = "period_chip_scale"
            )
            val bg by animateColorAsState(
                targetValue = when {
                    isSelected && colors.isDark -> Color(0xFF3A3F4B)
                    isSelected -> Color(0xFF454A56)
                    colors.isDark -> Color(0xFF14161B)
                    else -> Color(0xFFFFFFFF)
                },
                animationSpec = if (!animationsActive) snap() else tween(200, easing = MengiMotion.StandardEasing),
                label = "period_bg"
            )
            val fg by animateColorAsState(
                targetValue = when {
                    isSelected -> Color(0xFFFFFFFF)
                    colors.isDark -> Color(0xFFB5BAC6)
                    else -> Color(0xFF1A1C22)
                },
                animationSpec = if (!animationsActive) snap() else tween(200, easing = MengiMotion.StandardEasing),
                label = "period_fg"
            )
            val chipBorder = when {
                isSelected && colors.isDark -> BorderStroke(1.dp, Color(0xFF626878))
                colors.isDark -> BorderStroke(1.dp, Color(0xFF2A2E38))
                isSelected -> BorderStroke(1.dp, Color(0xFF454A56))
                else -> BorderStroke(1.dp, Color(0xFFD0D4DC))
            }
            Surface(
                onClick = { onSelect(period) },
                interactionSource = interactionSource,
                shape = CircleShape,
                color = bg,
                border = chipBorder,
                tonalElevation = if (isSelected) 1.dp else 0.dp,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .heightIn(min = 38.dp)
                    .graphicsLayer {
                        scaleX = chipScale
                        scaleY = chipScale
                    }
                    .testTag("period_chip_${period.key}")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = if (language == AppLanguage.EN) period.labelEn else period.labelSw,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        color = fg,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Horizontal selector for completed calendar months (after a month ends).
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
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag("past_month_selector_row"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        months.forEach { month ->
            val isSelected = month.monthKey == selectedMonthKey
            val bg by animateColorAsState(
                targetValue = when {
                    isSelected && colors.isDark -> Color(0xFF3A3F4B)
                    isSelected -> Color(0xFF454A56)
                    colors.isDark -> Color(0xFF14161B)
                    else -> Color(0xFFECEEF2)
                },
                animationSpec = tween(160),
                label = "past_month_bg"
            )
            val fg by animateColorAsState(
                targetValue = when {
                    isSelected -> Color(0xFFFFFFFF)
                    colors.isDark -> Color(0xFFAAB0BC)
                    else -> Color(0xFF252830)
                },
                animationSpec = tween(160),
                label = "past_month_fg"
            )
            val border = when {
                isSelected && colors.isDark -> BorderStroke(1.dp, Color(0xFF626878))
                isSelected -> BorderStroke(1.dp, Color(0xFF454A56))
                colors.isDark -> BorderStroke(1.dp, Color(0xFF2A2E38))
                else -> BorderStroke(1.dp, Color(0xFFCDD2DB))
            }
            Surface(
                onClick = { onSelectMonth(month.monthKey) },
                shape = CircleShape,
                color = bg,
                border = border,
                tonalElevation = if (isSelected) 1.dp else 0.dp,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .heightIn(min = 38.dp)
                    .testTag("past_month_chip_${month.monthKey}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    if (month.transactionCount > 0) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isSelected -> Color(0xFFD8DCE4)
                                        colors.isDark -> Color(0xFF9EA4B2)
                                        else -> Color(0xFF565C6B)
                                    }
                                )
                        )
                    }
                    Text(
                        text = month.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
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
    MengiCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(28.dp)
                )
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
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
            val corner = CornerRadius(10.dp.toPx(), 10.dp.toPx())

            points.forEachIndexed { idx, pt ->
                val centerX = groupWidth * idx + groupWidth / 2f

                val incHeight = (((pt.income / maxValue).toFloat() * usableHeight) * growth).coerceAtLeast(
                    if (pt.income > 0.0) 6.dp.toPx() else 0f
                )
                val expHeight = (((pt.expense / maxValue).toFloat() * usableHeight) * growth).coerceAtLeast(
                    if (pt.expense > 0.0) 6.dp.toPx() else 0f
                )

                if (incHeight > 0f) {
                    val topY = chartBottom - incHeight
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(incomeTopColor, incomeColor),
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
                            colors = listOf(expenseSoftTop, expenseColor),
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
                .size(10.dp)
                .clip(CircleShape)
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
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = OneUiDialogShape,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = CircleShape,
                colors = if (isDanger) {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                } else {
                    ButtonDefaults.buttonColors()
                },
                modifier = Modifier.testTag("confirm_dialog_ok")
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = CircleShape,
                modifier = Modifier.testTag("confirm_dialog_cancel")
            ) {
                Text(cancelLabel)
            }
        }
    )
}

/**
 * Subtle matte architectural geometric arc depth for Hero cards with gentle,
 * low-power orbital breathing motion that respects OS animation scale.
 */
@Composable
fun HeroArchitecturalBackdrop(
    modifier: Modifier = Modifier,
    ringColor: Color = Color(0xFFFFFFFF),
    accentTint: Color = Color(0xFF6B7285)
) {
    val perf = LocalDevicePerformance.current
    val animationsActive = perf.animationScale > 0.01f
    val drift: Float
    val sweepAngle: Float
    if (animationsActive) {
        val transition = rememberInfiniteTransition(label = "hero_arch_backdrop")
        val d by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 6400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "hero_ring_drift"
        )
        val rot by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 18000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "hero_arc_orbit"
        )
        drift = d
        sweepAngle = rot
    } else {
        drift = 0.5f
        sweepAngle = 220f
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (!w.isFinite() || !h.isFinite() || w <= 2f || h <= 2f) return@Canvas
        val safeDrift = if (drift.isFinite()) drift.coerceIn(0f, 1f) else 0.5f
        val anchor = Offset(
            x = w * (0.89f + 0.022f * (safeDrift - 0.5f)),
            y = h * (0.16f + 0.03f * (safeDrift - 0.5f))
        )
        val strokeThin = 0.9.dp.toPx()
        val pulseScale = 0.97f + 0.06f * safeDrift
        val glowRadius = (h * 0.84f * pulseScale).coerceAtLeast(1f)

        // Subtle side-emitted Cherry Red ambient rim lighting inside the Hero backdrop (left side)
        val leftRimAnchor = Offset(
            x = -w * 0.04f,
            y = h * (0.34f + 0.14f * safeDrift)
        )
        val leftRimRadius = (maxOf(w, h) * 0.62f * pulseScale).coerceAtLeast(1f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFE11D48).copy(alpha = (0.18f + 0.06f * safeDrift).coerceIn(0f, 1f)),
                    Color(0xFFF43F5E).copy(alpha = 0.055f),
                    Color.Transparent
                ),
                center = leftRimAnchor,
                radius = leftRimRadius
            ),
            radius = leftRimRadius,
            center = leftRimAnchor
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accentTint.copy(alpha = (0.16f + 0.05f * safeDrift).coerceIn(0f, 1f)),
                    accentTint.copy(alpha = 0.05f),
                    Color.Transparent
                ),
                center = anchor,
                radius = glowRadius
            ),
            radius = glowRadius,
            center = anchor
        )
        // Subtle 3D top specular catchlight shelf
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color(0xFFFF7A94).copy(alpha = 0.24f),
                    Color.White.copy(alpha = 0.16f),
                    Color.Transparent
                ),
                startX = 0f,
                endX = w * 0.78f
            ),
            start = Offset(w * 0.06f, 1.dp.toPx()),
            end = Offset(w * 0.78f, 1.dp.toPx()),
            strokeWidth = 1.dp.toPx()
        )
        val innerR = (h * 0.42f * pulseScale).coerceAtLeast(1f)
        drawCircle(
            color = ringColor.copy(alpha = (0.085f + 0.02f * safeDrift).coerceIn(0f, 1f)),
            radius = innerR,
            center = anchor,
            style = Stroke(width = strokeThin)
        )
        drawCircle(
            color = ringColor.copy(alpha = 0.055f),
            radius = (h * 0.76f * (1.03f - 0.05f * safeDrift)).coerceAtLeast(1f),
            center = anchor,
            style = Stroke(width = strokeThin)
        )
        drawCircle(
            color = ringColor.copy(alpha = 0.035f),
            radius = (h * 1.12f).coerceAtLeast(1f),
            center = anchor,
            style = Stroke(width = strokeThin)
        )
        // Delicate orbiting specular arc on the inner architectural ring
        val arcR = innerR
        drawArc(
            color = ringColor.copy(alpha = 0.22f),
            startAngle = if (sweepAngle.isFinite()) sweepAngle else 220f,
            sweepAngle = 42f,
            useCenter = false,
            topLeft = Offset(anchor.x - arcR, anchor.y - arcR),
            size = Size(arcR * 2f, arcR * 2f),
            style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round)
        )
        // Subtle architectural hairline at bottom-left for balanced symmetry
        drawLine(
            color = ringColor.copy(alpha = 0.05f),
            start = Offset(0f, h * 0.86f),
            end = Offset(w * 0.38f, h),
            strokeWidth = strokeThin
        )
    }
}


