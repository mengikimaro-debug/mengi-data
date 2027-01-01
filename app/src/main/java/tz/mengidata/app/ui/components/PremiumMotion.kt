package tz.mengidata.app.ui.components

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.system.LocalDevicePerformance
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Centralized Android Material 3 Expressive motion tokens for silky, native-feel luxury physics.
 */
object MengiMotion {
    val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)
    val StandardEasing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)

    fun <T> spatialSpring() = spring<T>(
        dampingRatio = 0.78f,
        stiffness = 380f
    )

    fun <T> expressiveSpring() = spring<T>(
        dampingRatio = 0.68f,
        stiffness = 440f
    )

    fun <T> snappySpring() = spring<T>(
        dampingRatio = 0.68f,
        stiffness = 430f
    )

    fun <T> gentleSpring() = spring<T>(
        dampingRatio = 0.84f,
        stiffness = 240f
    )

    fun <T> luxurySpring() = spring<T>(
        dampingRatio = 0.74f,
        stiffness = 260f
    )

    fun <T> luxurySheetSpring() = spring<T>(
        dampingRatio = 0.76f,
        stiffness = 250f
    )

    fun <T> luxuryTabSpring() = spring<T>(
        dampingRatio = 0.74f,
        stiffness = 320f
    )

    fun listPlacementSpring() = spring(
        dampingRatio = 0.76f,
        stiffness = 290f,
        visibilityThreshold = IntOffset.VisibilityThreshold
    )

    fun listFadeSpring() = spring<Float>(
        dampingRatio = 0.84f,
        stiffness = 300f
    )

    private fun scaledMs(baseMs: Int, scale: Float): Int {
        if (scale <= 0.01f) return 0
        return (baseMs * scale).roundToInt().coerceIn(90, 620)
    }

    fun luxuryExpandEnter(scale: Float): EnterTransition {
        if (scale <= 0.01f) return EnterTransition.None
        val ms = scaledMs(300, scale)
        return expandVertically(
            animationSpec = spring(
                dampingRatio = 0.76f,
                stiffness = if (scale < 0.85f) 340f else 260f,
                visibilityThreshold = IntSize.VisibilityThreshold
            )
        ) + scaleIn(
            initialScale = 0.945f,
            animationSpec = spring(dampingRatio = 0.76f, stiffness = 270f)
        ) + fadeIn(
            animationSpec = tween(durationMillis = ms, easing = EmphasizedDecelerate)
        )
    }

    fun luxuryExpandExit(scale: Float): ExitTransition {
        if (scale <= 0.01f) return ExitTransition.None
        val ms = scaledMs(225, scale)
        return shrinkVertically(
            animationSpec = tween(durationMillis = ms, easing = EmphasizedAccelerate)
        ) + fadeOut(
            animationSpec = tween(durationMillis = (ms * 0.82f).roundToInt().coerceAtLeast(70), easing = StandardEasing)
        )
    }

    fun luxuryBannerEnter(scale: Float): EnterTransition {
        if (scale <= 0.01f) return EnterTransition.None
        val ms = scaledMs(310, scale)
        return slideInVertically(
            animationSpec = spring(
                dampingRatio = 0.74f,
                stiffness = 280f,
                visibilityThreshold = IntOffset.VisibilityThreshold
            ),
            initialOffsetY = { -it / 2 }
        ) + expandVertically(
            animationSpec = tween(durationMillis = ms, easing = EmphasizedDecelerate)
        ) + fadeIn(
            animationSpec = tween(durationMillis = ms, easing = EmphasizedDecelerate)
        )
    }

    fun luxuryBannerExit(scale: Float): ExitTransition {
        if (scale <= 0.01f) return ExitTransition.None
        val ms = scaledMs(220, scale)
        return slideOutVertically(
            animationSpec = tween(durationMillis = ms, easing = EmphasizedAccelerate),
            targetOffsetY = { -it / 2 }
        ) + shrinkVertically(
            animationSpec = tween(durationMillis = ms, easing = EmphasizedAccelerate)
        ) + fadeOut(
            animationSpec = tween(durationMillis = (ms * 0.8f).roundToInt().coerceAtLeast(70), easing = StandardEasing)
        )
    }

    fun luxuryTabContentTransform(scale: Float): ContentTransform {
        if (scale <= 0.01f) return EnterTransition.None togetherWith ExitTransition.None
        val inMs = scaledMs(290, scale)
        val outMs = scaledMs(170, scale)
        return (fadeIn(tween(inMs, easing = EmphasizedDecelerate)) +
            slideInVertically(
                animationSpec = spring(
                    dampingRatio = 0.78f,
                    stiffness = 300f,
                    visibilityThreshold = IntOffset.VisibilityThreshold
                ),
                initialOffsetY = { it / 18 }
            ) +
            scaleIn(
                initialScale = 0.955f,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 310f)
            )) togetherWith (fadeOut(tween(outMs, easing = EmphasizedAccelerate)) +
            slideOutVertically(
                animationSpec = tween(outMs, easing = EmphasizedAccelerate),
                targetOffsetY = { -it / 28 }
            ))
    }
}

/**
 * Tactile weighted press micro-scale using GPU graphicsLayer (zero layout churn).
 */
fun Modifier.luxuryPressScale(
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = 0.945f
): Modifier = composed {
    val perf = LocalDevicePerformance.current
    val animationsActive = enabled && perf.animationScale > 0.01f
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && animationsActive) pressedScale else 1f,
        animationSpec = if (!animationsActive) snap() else MengiMotion.snappySpring(),
        label = "luxury_press_scale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Architectural top-edge metallic/champagne-gold specular bevel drawn purely on GPU canvas.
 */
fun Modifier.luxurySpecularTopEdge(
    cornerRadius: Dp = 24.dp,
    highlightAlpha: Float = 0.24f,
    enabled: Boolean = true,
    tintColor: Color = Color.White
): Modifier {
    if (!enabled || highlightAlpha <= 0.005f) return this
    return this.drawWithContent {
        drawContent()
        val w = size.width
        if (w.isFinite() && w > 8f) {
            val inset = (cornerRadius.toPx() * 0.55f).coerceIn(4f, w * 0.22f)
            val y = 1.1.dp.toPx()
            drawLine(
                brush = Brush.horizontalGradient(
                    colorStops = arrayOf(
                        0.00f to Color.Transparent,
                        0.18f to tintColor.copy(alpha = (highlightAlpha * 1.1f).coerceAtMost(0.95f)),
                        0.50f to Color.White.copy(alpha = (highlightAlpha * 1.25f).coerceAtMost(0.95f)),
                        0.82f to tintColor.copy(alpha = (highlightAlpha * 0.65f).coerceAtMost(0.95f)),
                        1.00f to Color.Transparent
                    ),
                    startX = inset,
                    endX = w - inset
                ),
                start = Offset(inset, y),
                end = Offset(w - inset, y),
                strokeWidth = 1.25.dp.toPx()
            )
        }
    }
}

/**
 * Remembers a lightweight haptic callback for luxury interactive controls.
 * Pass heavy = true for confirm/destructive actions or false for crisp selection ticks.
 */
@Composable
fun rememberLuxuryHaptic(): (Boolean) -> Unit {
    val haptics = LocalHapticFeedback.current
    return remember(haptics) {
        { heavy: Boolean ->
            haptics.performHapticFeedback(
                if (heavy) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
            )
        }
    }
}

/**
 * Smooth rotating chevron icon for minimized/expandable sections (0deg collapsed -> 180deg expanded).
 */
@Composable
fun LuxuryRotatingChevron(
    expanded: Boolean,
    contentDescription: String? = null,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    val perf = LocalDevicePerformance.current
    val animationsActive = perf.animationScale > 0.01f
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = if (!animationsActive) snap() else MengiMotion.luxuryTabSpring(),
        label = "luxury_chevron_rot"
    )
    Icon(
        imageVector = Icons.Rounded.KeyboardArrowDown,
        contentDescription = contentDescription,
        tint = tint,
        modifier = modifier
            .size(size)
            .graphicsLayer { rotationZ = rotation }
    )
}

/**
 * Weighted luxury spring entrance wrapper for custom Compose Dialog cards.
 */
@Composable
fun LuxuryDialogContent(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val perf = LocalDevicePerformance.current
    val animationsActive = perf.animationScale > 0.01f
    val progress = remember { Animatable(if (animationsActive) 0f else 1f) }
    LaunchedEffect(animationsActive) {
        if (!animationsActive) {
            progress.snapTo(1f)
        } else {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = MengiMotion.luxurySheetSpring()
            )
        }
    }
    val p = progress.value.coerceIn(0f, 1.06f)
    Box(
        modifier = modifier.graphicsLayer {
            alpha = p.coerceIn(0f, 1f)
            val s = 0.86f + (0.14f * p)
            scaleX = s
            scaleY = s
            translationY = (1f - p) * 62f
        }
    ) {
        content()
    }
}

/**
 * GPU-accelerated entrance reveal container using real spring physics on graphicsLayer
 * (zero relayout churn). Cascades visibly when screens open and respects OS animation scale.
 */
@Composable
fun PremiumReveal(
    delayMillis: Int = 0,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val perf = LocalDevicePerformance.current
    val animationsActive = perf.animationScale > 0.01f
    val progress = remember { Animatable(if (animationsActive) 0f else 1f) }
    var hasRevealed by remember { mutableStateOf(!animationsActive) }

    LaunchedEffect(animationsActive) {
        if (!animationsActive) {
            progress.snapTo(1f)
            hasRevealed = true
        } else if (!hasRevealed) {
            val cappedDelay = (delayMillis.coerceIn(0, 320) * perf.animationScale).toLong()
            if (cappedDelay > 0L) delay(cappedDelay)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.76f,
                    stiffness = if (perf.animationScale < 0.85f) 360f else 250f
                )
            )
            hasRevealed = true
        }
    }

    val p = progress.value.coerceIn(0f, 1.06f)
    val clampedAlpha = p.coerceIn(0f, 1f)
    Box(
        modifier = modifier.graphicsLayer {
            alpha = clampedAlpha
            translationY = (1f - p) * 56f
            val s = 0.93f + (0.07f * p)
            scaleX = s
            scaleY = s
        }
    ) {
        content()
    }
}

/**
 * Full-precision smoothly rolling monetary counter with subtle settle micro-pulse.
 * Interpolates Double balances cleanly via normalized 0..1 progress so large TZS totals
 * glide smoothly with zero Float rounding drift.
 */
@Composable
fun AnimatedMoneyText(
    amount: Double,
    currency: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    prefix: String = "",
    fontWeight: FontWeight? = null
) {
    val perf = LocalDevicePerformance.current
    val animationsActive = perf.animationScale > 0.01f

    val safeAmount = if (amount.isFinite()) amount else 0.0
    var startAmount by remember { mutableDoubleStateOf(safeAmount) }
    var targetAmount by remember { mutableDoubleStateOf(safeAmount) }
    val animProgress = remember { Animatable(1f) }
    val settleScale = remember { Animatable(1f) }

    LaunchedEffect(safeAmount, animationsActive) {
        if (!animationsActive || abs(safeAmount - targetAmount) < 0.005) {
            startAmount = safeAmount
            targetAmount = safeAmount
            animProgress.snapTo(1f)
            settleScale.snapTo(1f)
        } else {
            val currentShown = startAmount + (targetAmount - startAmount) * animProgress.value
            startAmount = currentShown
            targetAmount = safeAmount
            animProgress.snapTo(0f)
            settleScale.snapTo(1.032f)
            val durationMs = perf.scaledDuration(440).coerceIn(180, 520)
            animProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = durationMs,
                    easing = MengiMotion.EmphasizedDecelerate
                )
            )
            settleScale.animateTo(
                targetValue = 1f,
                animationSpec = MengiMotion.expressiveSpring()
            )
            startAmount = safeAmount
        }
    }

    val shownValue = if (animProgress.value >= 0.999f) {
        targetAmount
    } else {
        startAmount + (targetAmount - startAmount) * animProgress.value
    }

    val display = remember(shownValue, currency, compact, prefix) {
        val formatted = if (compact) {
            FormatUtils.formatCompactMoney(shownValue, currency)
        } else {
            FormatUtils.formatMoney(shownValue, currency)
        }
        prefix + formatted
    }

    val pulseScale = settleScale.value.coerceIn(0.96f, 1.06f)
    Text(
        text = display,
        style = style.copy(fontFeatureSettings = "tnum"),
        color = color,
        fontWeight = fontWeight ?: style.fontWeight,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.graphicsLayer {
            scaleX = pulseScale
            scaleY = pulseScale
        }
    )
}

/**
 * Signature breathing live-status indicator dot with a crisp expanding sonar ring.
 * Respects OS animation scale and stays matte/refined without heavy glow bloat.
 */
@Composable
fun PulsingStatusDot(
    color: Color,
    size: Dp = 9.dp,
    modifier: Modifier = Modifier
) {
    val perf = LocalDevicePerformance.current
    val animationsActive = perf.animationScale > 0.01f
    val pulseFraction = if (animationsActive) {
        val transition = rememberInfiniteTransition(label = "vault_status_pulse")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1900, easing = MengiMotion.EmphasizedDecelerate),
                repeatMode = RepeatMode.Restart
            ),
            label = "vault_status_pulse_frac"
        )
        value
    } else {
        0f
    }

    Canvas(modifier = modifier.size(size)) {
        if (this.size.width <= 0f || this.size.height <= 0f) return@Canvas
        val coreRadius = (this.size.minDimension / 2f).coerceAtLeast(0.5f)
        if (animationsActive) {
            val ringRadius = coreRadius * (1.0f + pulseFraction * 1.15f)
            val ringAlpha = (1f - pulseFraction) * 0.42f
            drawCircle(
                color = color.copy(alpha = ringAlpha),
                radius = ringRadius
            )
        }
        drawCircle(color = color, radius = coreRadius)
    }
}

/**
 * Signature breathing cherry-red heartbeat dot for active executive hero headers.
 */
@Composable
fun AnimatedCherryPulseDot(
    size: Dp = 8.dp,
    isDark: Boolean = true,
    modifier: Modifier = Modifier
) {
    val core = if (isDark) Color(0xFFE8486A) else Color(0xFFB3394D)
    val perf = LocalDevicePerformance.current
    val animationsActive = perf.animationScale > 0.01f
    val pulse = if (animationsActive) {
        val transition = rememberInfiniteTransition(label = "vault_cherry_pulse")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "vault_cherry_pulse_frac"
        )
        value
    } else {
        0f
    }

    Canvas(modifier = modifier.size(size)) {
        if (this.size.width <= 0f || this.size.height <= 0f) return@Canvas
        val coreR = (this.size.minDimension / 2f).coerceAtLeast(0.5f)
        if (animationsActive) {
            val ringR = coreR * (1.0f + pulse * 1.35f)
            val ringA = (1f - pulse) * 0.45f
            drawCircle(color = core.copy(alpha = ringA), radius = ringR)
        }
        drawCircle(color = core, radius = coreR)
    }
}

/**
 * Silky staggered entrance animation designed for Ledger list rows and card stacks.
 * Caps delay so long scrolling lists remain fast and responsive while initial rows cascade smoothly.
 */
@Composable
fun VaultListRowReveal(
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val perf = LocalDevicePerformance.current
    val animationsActive = perf.animationScale > 0.01f
    val progress = remember { Animatable(if (animationsActive) 0f else 1f) }
    var done by remember { mutableStateOf(!animationsActive) }

    LaunchedEffect(animationsActive) {
        if (!animationsActive) {
            progress.snapTo(1f)
            done = true
        } else if (!done) {
            val stepDelay = ((index.coerceIn(0, 10)) * 42L * perf.animationScale).toLong()
            if (stepDelay > 0L) delay(stepDelay)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.76f,
                    stiffness = if (perf.animationScale < 0.85f) 380f else 270f
                )
            )
            done = true
        }
    }

    val p = progress.value.coerceIn(0f, 1.05f)
    val a = p.coerceIn(0f, 1f)
    Box(
        modifier = modifier.graphicsLayer {
            alpha = a
            translationY = (1f - p) * 44f
            val sc = 0.945f + (0.055f * p)
            scaleX = sc
            scaleY = sc
        }
    ) {
        content()
    }
}

/**
 * Full-screen sculpted luxury ambient atmosphere behind all VaultLedger screens.
 * Softly breathes champagne-gold and crimson-velvet radial washes without compromising readability.
 */
@Composable
fun LuxuryAmbientCanvasBackdrop(
    goldTint: Color,
    accentTint: Color,
    isDark: Boolean,
    highContrast: Boolean,
    modifier: Modifier = Modifier
) {
    if (highContrast) return
    val perf = LocalDevicePerformance.current
    val animationsActive = perf.animationScale > 0.01f
    val drift = if (animationsActive) {
        val infinite = rememberInfiniteTransition(label = "luxury_canvas_drift")
        val v by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 7200, easing = MengiMotion.StandardEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "luxury_canvas_drift_val"
        )
        v
    } else {
        0.5f
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (!w.isFinite() || !h.isFinite() || w <= 2f || h <= 2f) return@Canvas

        val topGoldAlpha = if (isDark) 0.14f else 0.11f
        val bottomAccentAlpha = if (isDark) 0.11f else 0.07f

        drawRect(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.00f to goldTint.copy(alpha = topGoldAlpha),
                    0.48f to goldTint.copy(alpha = topGoldAlpha * 0.32f),
                    1.00f to Color.Transparent
                ),
                center = Offset(w * (0.86f - drift * 0.10f), h * (0.08f + drift * 0.04f)),
                radius = maxOf(w, h) * 0.72f
            )
        )

        drawRect(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.00f to accentTint.copy(alpha = bottomAccentAlpha),
                    0.52f to accentTint.copy(alpha = bottomAccentAlpha * 0.25f),
                    1.00f to Color.Transparent
                ),
                center = Offset(w * (0.12f + drift * 0.08f), h * (0.82f - drift * 0.05f)),
                radius = maxOf(w, h) * 0.76f
            )
        )
    }
}

internal data class MetricBarGeometry(
    val shouldDraw: Boolean,
    val fillWidth: Float,
    val drawShimmer: Boolean,
    val shimmerStartX: Float,
    val shimmerEndX: Float
)

/**
 * Pure, crash-proof geometry solver for [AnimatedMetricProgressBar].
 * Guarantees valid ranges (min <= max) and strictly increasing gradient bounds (endX > startX)
 * for every possible viewport size, animation frame, and non-finite input.
 */
internal fun computeAnimatedMetricBarGeometry(
    width: Float,
    height: Float,
    animProgress: Float,
    shimmerHighlight: Boolean,
    sheenPos: Float
): MetricBarGeometry {
    if (!width.isFinite() || !height.isFinite() || width <= 1f || height <= 1f) {
        return MetricBarGeometry(
            shouldDraw = false,
            fillWidth = 0f,
            drawShimmer = false,
            shimmerStartX = 0f,
            shimmerEndX = 0f
        )
    }
    val currentProgress = if (animProgress.isFinite()) animProgress.coerceIn(0f, 1f) else 0f
    if (currentProgress <= 0.005f) {
        return MetricBarGeometry(
            shouldDraw = true,
            fillWidth = 0f,
            drawShimmer = false,
            shimmerStartX = 0f,
            shimmerEndX = 0f
        )
    }
    val minFill = height.coerceAtMost(width)
    val fillW = (width * currentProgress).coerceIn(minFill, width)
    val safeSheen = if (sheenPos.isFinite()) sheenPos else -1f
    if (shimmerHighlight && safeSheen in -0.25f..1.25f && fillW > height * 2.6f) {
        val glintCenterX = fillW * safeSheen
        val maxGlint = (fillW * 0.55f).coerceAtLeast(1f)
        val minGlint = (height * 1.1f).coerceAtMost(maxGlint)
        val glintWidth = (fillW * 0.28f).coerceIn(minGlint, maxGlint)
        val gStart = (glintCenterX - glintWidth / 2f).coerceIn(0f, fillW)
        val gEnd = (glintCenterX + glintWidth / 2f).coerceIn(0f, fillW)
        if (gEnd - gStart > 2f) {
            return MetricBarGeometry(
                shouldDraw = true,
                fillWidth = fillW,
                drawShimmer = true,
                shimmerStartX = gStart,
                shimmerEndX = gEnd
            )
        }
    }
    return MetricBarGeometry(
        shouldDraw = true,
        fillWidth = fillW,
        drawShimmer = false,
        shimmerStartX = 0f,
        shimmerEndX = 0f
    )
}

/**
 * Animated horizontal progress track that smoothly grows from 0 to [targetFraction]
 * with emphasized deceleration physics and a subtle traveling optical sheen on Cherry Red fills.
 */
@Composable
fun AnimatedMetricProgressBar(
    targetFraction: Float,
    fillColor: Color,
    trackColor: Color,
    height: Dp = 6.dp,
    shimmerHighlight: Boolean = false,
    modifier: Modifier = Modifier
) {
    val perf = LocalDevicePerformance.current
    val animationsActive = perf.animationScale > 0.01f
    val clamped = if (targetFraction.isFinite()) targetFraction.coerceIn(0f, 1f) else 0f
    val animProgress = remember { Animatable(if (animationsActive) 0f else clamped) }

    LaunchedEffect(clamped, animationsActive) {
        if (!animationsActive) {
            animProgress.snapTo(clamped)
        } else {
            animProgress.animateTo(
                targetValue = clamped,
                animationSpec = spring(
                    dampingRatio = 0.84f,
                    stiffness = if (perf.animationScale < 0.85f) 340f else 240f
                )
            )
        }
    }

    val sheenPos = if (shimmerHighlight && animationsActive && clamped > 0.02f) {
        val transition = rememberInfiniteTransition(label = "vault_metric_sheen")
        val value by transition.animateFloat(
            initialValue = -0.3f,
            targetValue = 1.3f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "vault_metric_sheen_pos"
        )
        value
    } else {
        -1f
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val geom = computeAnimatedMetricBarGeometry(
            width = size.width,
            height = size.height,
            animProgress = animProgress.value,
            shimmerHighlight = shimmerHighlight && animationsActive,
            sheenPos = sheenPos
        )
        if (!geom.shouldDraw) return@Canvas
        val h = size.height
        val r = h / 2f
        val corner = androidx.compose.ui.geometry.CornerRadius(r, r)
        drawRoundRect(
            color = trackColor,
            cornerRadius = corner
        )
        if (geom.fillWidth > 0f) {
            drawRoundRect(
                color = fillColor,
                size = androidx.compose.ui.geometry.Size(geom.fillWidth, h),
                cornerRadius = corner
            )
            if (geom.drawShimmer) {
                drawRoundRect(
                    brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.36f),
                            Color.Transparent
                        ),
                        startX = geom.shimmerStartX,
                        endX = geom.shimmerEndX
                    ),
                    size = androidx.compose.ui.geometry.Size(geom.fillWidth, h),
                    cornerRadius = corner
                )
            }
        }
    }
}

