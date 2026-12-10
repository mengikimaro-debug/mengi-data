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
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import android.graphics.BlurMaskFilter
import android.graphics.SweepGradient
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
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
 * Razor-thin outward-diffused Cherry Red neon quarter-circle ("robo") filament
 * that emerges cleanly at the top-left corner, glides smoothly across the upper-right
 * half ("nusu") of the card perimeter, and disappears at the bottom-right corner
 * without ever completing a full loop.
 */
fun Modifier.cherryRedPartialNeonEdge(
    cornerRadius: Dp,
    isDark: Boolean,
    startFraction: Float = 0.06f,
    endFraction: Float = 0.31f
): Modifier = composed {
    val perf = LocalDevicePerformance.current
    val animationsActive = perf.animationScale > 0.01f

    val sweepHeadDeg: Float
    val breathe: Float
    if (animationsActive) {
        val transition = rememberInfiniteTransition(label = "cherry_neon_edge_motion")
        val animHead by transition.animateFloat(
            initialValue = -190f,
            targetValue = 95f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 20000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "cherry_neon_corner_sweep"
        )
        val animBreathe by transition.animateFloat(
            initialValue = 0.94f,
            targetValue = 1.03f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 9000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "cherry_neon_breathe"
        )
        sweepHeadDeg = if (animHead.isFinite()) animHead.coerceIn(-195f, 100f) else -45f
        breathe = if (animBreathe.isFinite()) animBreathe.coerceIn(0.84f, 1.08f) else 1f
    } else {
        sweepHeadDeg = -45f
        breathe = 1f
    }

    val outlinePath = remember { Path() }
    val rimOutlinePath = remember { Path() }
    val outerGlowPaint = remember { Paint() }
    val midGlowPaint = remember { Paint() }
    val rimPaint = remember { Paint() }
    val sweepStops = remember { FloatArray(25) { idx -> idx / 24f } }
    val outerColors = remember { IntArray(25) }
    val midColors = remember { IntArray(25) }
    val rimColors = remember { IntArray(25) }

    this.drawWithContent {
        val w = size.width
        val h = size.height
        val validCanvas = w.isFinite() && h.isFinite() && w > 6f && h > 6f

        if (!validCanvas) {
            drawContent()
            return@drawWithContent
        }

        val maxRadius = (minOf(w, h) / 2f).coerceAtLeast(1f)
        val outerR = cornerRadius.toPx().coerceIn(0f, maxRadius)
        val cx = w * 0.5f
        val cy = h * 0.5f

        val rawStart = if (startFraction.isFinite()) startFraction.coerceIn(0f, 1f) else 0.06f
        val rawEnd = if (endFraction.isFinite()) endFraction.coerceIn(rawStart, 1f) else 0.31f
        val requestedHalfWidthDeg = ((rawEnd - rawStart) * 180f).coerceIn(40f, 50f)
        val activeCenterDeg = sweepHeadDeg + ((rawStart - 0.06f) * 40f).coerceIn(-8f, 8f)

        val cherryCore = if (isDark) Color(0xFFFF4D6D) else Color(0xFFFF1744)
        val cherryDeep = if (isDark) Color(0xFFE11D48) else Color(0xFFC80E38)
        val cherryHighlight = if (isDark) Color(0xFFFF8AA0) else Color(0xFFFF3864)

        // Precompute 25-stop SweepGradient around the full 360° perimeter:
        // - Half-card envelope strictly spans Top-Left (-140°) -> Top -> Bottom-Right (+45°).
        // - Moving 90° ("robo") filament emerges smoothly at Top-Left, travels across upper-right,
        //   and fades away cleanly at Bottom-Right.
        for (i in 0..23) {
            val degRaw = i * 15f // 0° = 3 o'clock (right), +90° = bottom, 180° = left, 270° (-90°) = top
            val deg = if (degRaw > 180f) degRaw - 360f else degRaw

            // Stationary half-card window: emerges at Top-Left (-140°..-110°), disappears at Bottom-Right (+15°..+48°)
            val windowAlpha = when {
                deg <= -140f || deg >= 48f -> 0f
                deg < -110f -> {
                    val u = ((deg + 140f) / 30f).coerceIn(0f, 1f)
                    u * u * (3f - 2f * u)
                }
                deg > 15f -> {
                    val u = ((48f - deg) / 33f).coerceIn(0f, 1f)
                    u * u * (3f - 2f * u)
                }
                else -> 1f
            }

            // Moving quarter-circle (90° total span) intensity centered at activeCenterDeg
            var delta = deg - activeCenterDeg
            while (delta <= -180f) delta += 360f
            while (delta > 180f) delta -= 360f
            val absDelta = kotlin.math.abs(delta)
            val filamentAlpha = if (absDelta >= requestedHalfWidthDeg) {
                0f
            } else {
                val u = (1f - absDelta / requestedHalfWidthDeg).coerceIn(0f, 1f)
                u * u * (3f - 2f * u)
            }

            val combined = (windowAlpha * filamentAlpha * breathe).coerceIn(0f, 1f)
            val coreBlend = (filamentAlpha * filamentAlpha).coerceIn(0f, 1f)

            val outerBase = if (coreBlend > 0.55f) cherryCore else cherryDeep
            val outerAlpha = if (isDark) {
                (0.72f * combined).coerceIn(0f, 0.85f)
            } else {
                (0.88f * combined).coerceIn(0f, 0.94f)
            }
            outerColors[i] = outerBase.copy(alpha = outerAlpha).toArgb()

            val midBase = if (coreBlend > 0.65f) cherryHighlight else cherryCore
            val midAlpha = if (isDark) {
                (0.94f * combined).coerceIn(0f, 0.98f)
            } else {
                (0.98f * combined).coerceIn(0f, 1f)
            }
            midColors[i] = midBase.copy(alpha = midAlpha).toArgb()

            val rimBase = if (isDark) {
                cherryHighlight
            } else if (coreBlend > 0.50f) {
                cherryCore
            } else {
                cherryDeep
            }
            val rimAlpha = if (isDark) {
                (0.44f * combined).coerceIn(0f, 0.56f)
            } else {
                (0.96f * combined).coerceIn(0f, 0.98f)
            }
            rimColors[i] = rimBase.copy(alpha = rimAlpha).toArgb()
        }
        outerColors[24] = outerColors[0]
        midColors[24] = midColors[0]
        rimColors[24] = rimColors[0]

        outlinePath.reset()
        outlinePath.addRoundRect(
            RoundRect(
                left = 0f,
                top = 0f,
                right = w,
                bottom = h,
                cornerRadius = CornerRadius(outerR, outerR)
            )
        )

        // 1) Diffused outward Neon Cherry Red backlight BEHIND the card edge
        val outerShader = SweepGradient(cx, cy, outerColors, sweepStops)
        val outerBlurPx = (if (isDark) 1.6.dp else 2.8.dp).toPx()
        outerGlowPaint.apply {
            isAntiAlias = true
            style = PaintingStyle.Stroke
            strokeWidth = (if (isDark) 2.4.dp else 4.2.dp).toPx()
            strokeCap = StrokeCap.Round
            asFrameworkPaint().apply {
                shader = outerShader
                maskFilter = if (outerBlurPx > 0.5f) {
                    BlurMaskFilter(outerBlurPx, BlurMaskFilter.Blur.NORMAL)
                } else {
                    null
                }
            }
        }

        val midShader = SweepGradient(cx, cy, midColors, sweepStops)
        val midBlurPx = (if (isDark) 0.7.dp else 1.1.dp).toPx()
        midGlowPaint.apply {
            isAntiAlias = true
            style = PaintingStyle.Stroke
            strokeWidth = (if (isDark) 1.0.dp else 2.0.dp).toPx()
            strokeCap = StrokeCap.Round
            asFrameworkPaint().apply {
                shader = midShader
                maskFilter = if (midBlurPx > 0.5f) {
                    BlurMaskFilter(midBlurPx, BlurMaskFilter.Blur.NORMAL)
                } else {
                    null
                }
            }
        }

        drawIntoCanvas { canvas ->
            canvas.drawPath(outlinePath, outerGlowPaint)
            canvas.drawPath(outlinePath, midGlowPaint)
        }

        // 2) Draw the clean matte card surface & content cleanly on top
        drawContent()

        // 3) Crisp Neon Cherry Red bevel filament ON TOP of the card edge
        //    (wider & luminous on Light Mode so it pops just like Dark Mode against light surfaces)
        val inset = (if (isDark) 0.25.dp else 0.65.dp).toPx()
        val rimR = (outerR - inset).coerceIn(0f, maxRadius)
        rimOutlinePath.reset()
        rimOutlinePath.addRoundRect(
            RoundRect(
                left = inset,
                top = inset,
                right = (w - inset).coerceAtLeast(inset + 1f),
                bottom = (h - inset).coerceAtLeast(inset + 1f),
                cornerRadius = CornerRadius(rimR, rimR)
            )
        )
        val rimShader = SweepGradient(cx, cy, rimColors, sweepStops)
        val rimBlurPx = if (isDark) 0f else 0.45.dp.toPx()
        rimPaint.apply {
            isAntiAlias = true
            style = PaintingStyle.Stroke
            strokeWidth = (if (isDark) 0.35.dp else 1.45.dp).toPx()
            strokeCap = StrokeCap.Round
            asFrameworkPaint().apply {
                shader = rimShader
                maskFilter = if (rimBlurPx > 0.5f) {
                    BlurMaskFilter(rimBlurPx, BlurMaskFilter.Blur.NORMAL)
                } else {
                    null
                }
            }
        }
        drawIntoCanvas { canvas ->
            canvas.drawPath(rimOutlinePath, rimPaint)
        }
    }
}

/**
 * Clean Matte Expressive Card on Jet Black / Smoke-Mist canvas.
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
            colors.isDark -> BorderStroke(0.6.dp, colors.cardBorder)
            else -> BorderStroke(1.dp, colors.cardBorder)
        }
    }
    val shape = MaterialTheme.shapes.large // 28.dp Android 17 expressive rounded container
    val shadow = if (colors.isDark || highContrast) 0.dp else 1.5.dp
    val tonal = if (colors.isDark) 1.dp else 0.dp

    if (onClick != null) {
        val perf = LocalDevicePerformance.current
        val interactionSource = remember { MutableInteractionSource() }
        val isPressed by interactionSource.collectIsPressedAsState()
        val cardScale by animateFloatAsState(
            targetValue = if (isPressed && perf.animationScale > 0.01f) 0.976f else 1f,
            animationSpec = if (perf.animationScale <= 0.01f) snap() else MengiMotion.snappySpring(),
            label = "mengi_card_press_scale"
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
            tonalElevation = tonal,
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
        color = if (colors.isDark) Color(0xFF16171C) else Color(0xFFE4DDD1),
        border = if (colors.isDark) BorderStroke(1.dp, Color(0xFF2A2D36)) else BorderStroke(1.dp, Color(0xFFD0C9BC))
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
                animationSpec = if (!animationsActive) snap() else MengiMotion.spatialSpring(),
                label = "seg_pill_slide"
            )

            // Smoothly sliding Matte Smoke Grey spring capsule indicator matching exact row height
            Surface(
                shape = CircleShape,
                color = if (colors.isDark) Color(0xFF3A3F4B) else Color(0xFF3B404C),
                shadowElevation = if (colors.isDark) 0.dp else 1.5.dp,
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
                        targetValue = when {
                            itemPressed && animationsActive -> 0.94f
                            selected && animationsActive -> 1.02f
                            else -> 1f
                        },
                        animationSpec = if (!animationsActive) snap() else MengiMotion.snappySpring(),
                        label = "seg_item_scale"
                    )
                    val textColor by animateColorAsState(
                        targetValue = when {
                            selected -> Color(0xFFFFFFFF)
                            colors.isDark -> Color(0xFFB8BECC)
                            else -> Color(0xFF1F232B)
                        },
                        animationSpec = if (textFgMs == 0) snap() else tween(textFgMs, easing = MengiMotion.StandardEasing),
                        label = "seg_pill_fg"
                    )
                    val tag = testTags.getOrNull(idx)
                    val compactGrid = count >= 4
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 46.dp)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = itemInteraction,
                                indication = null,
                                onClick = { onSelect(idx) }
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
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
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
            color = colors.dockSurface,
            tonalElevation = 3.dp,
            border = BorderStroke(1.dp, colors.dockBorder),
            shadowElevation = if (colors.isDark) 6.dp else 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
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
    var fabMounted by remember { mutableStateOf(!animationsActive) }
    LaunchedEffect(animationsActive) {
        fabMounted = true
    }
    val mountScale by animateFloatAsState(
        targetValue = if (fabMounted) 1f else 0.72f,
        animationSpec = if (!animationsActive) snap() else MengiMotion.expressiveSpring(),
        label = "m3_expressive_fab_mount"
    )
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && animationsActive) 0.86f else 1f,
        animationSpec = if (!animationsActive) snap() else MengiMotion.expressiveSpring(),
        label = "m3_expressive_fab_scale"
    )
    val scale = mountScale * pressScale
    val iconRotate by animateFloatAsState(
        targetValue = if (isPressed && animationsActive) 22f else 0f,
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
        color = if (isDark) Color(0xFF1B1D24) else Color(0xFFE6E0D5),
        border = if (isDark) BorderStroke(0.8.dp, Color(0xFF323642)) else BorderStroke(0.8.dp, Color(0xFFC9C2B5))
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
                    isSelected -> Color(0xFF3E434E)
                    colors.isDark -> Color(0xFF14161B)
                    else -> Color(0xFFF7F4EE)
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
                isSelected -> BorderStroke(1.dp, Color(0xFF3E434E))
                else -> BorderStroke(1.dp, Color(0xFFD3CCC0))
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
    val perf = LocalDevicePerformance.current
    val animationsActive = perf.animationScale > 0.01f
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
            val interactionSource = remember { MutableInteractionSource() }
            val isPressed by interactionSource.collectIsPressedAsState()
            val chipScale by animateFloatAsState(
                targetValue = when {
                    isPressed && animationsActive -> 0.94f
                    isSelected && animationsActive -> 1.02f
                    else -> 1f
                },
                animationSpec = if (!animationsActive) snap() else MengiMotion.snappySpring(),
                label = "past_month_scale"
            )
            val bg by animateColorAsState(
                targetValue = when {
                    isSelected && colors.isDark -> Color(0xFF3A3F4B)
                    isSelected -> Color(0xFF3E434E)
                    colors.isDark -> Color(0xFF14161B)
                    else -> Color(0xFFF5F1E9)
                },
                animationSpec = if (!animationsActive) snap() else tween(200, easing = MengiMotion.StandardEasing),
                label = "past_month_bg"
            )
            val fg by animateColorAsState(
                targetValue = when {
                    isSelected -> Color(0xFFFFFFFF)
                    colors.isDark -> Color(0xFFAAB0BC)
                    else -> Color(0xFF252830)
                },
                animationSpec = if (!animationsActive) snap() else tween(200, easing = MengiMotion.StandardEasing),
                label = "past_month_fg"
            )
            val border = when {
                isSelected && colors.isDark -> BorderStroke(1.dp, Color(0xFF626878))
                isSelected -> BorderStroke(1.dp, Color(0xFF3E434E))
                colors.isDark -> BorderStroke(1.dp, Color(0xFF2A2E38))
                else -> BorderStroke(1.dp, Color(0xFFD3CCC0))
            }
            Surface(
                onClick = { onSelectMonth(month.monthKey) },
                interactionSource = interactionSource,
                shape = CircleShape,
                color = bg,
                border = border,
                tonalElevation = if (isSelected) 1.dp else 0.dp,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .heightIn(min = 38.dp)
                    .graphicsLayer {
                        scaleX = chipScale
                        scaleY = chipScale
                    }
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


