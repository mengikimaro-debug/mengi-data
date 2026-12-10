package tz.mengidata.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.system.LocalDevicePerformance
import kotlin.math.abs

/**
 * Centralized Android Material 3 Expressive motion tokens for silky, native-feel physics.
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
        dampingRatio = 0.62f,
        stiffness = 460f
    )

    fun <T> snappySpring() = spring<T>(
        dampingRatio = 0.76f,
        stiffness = 560f
    )

    fun <T> gentleSpring() = spring<T>(
        dampingRatio = 0.86f,
        stiffness = 280f
    )

    fun listPlacementSpring() = spring(
        dampingRatio = 0.82f,
        stiffness = 380f,
        visibilityThreshold = IntOffset.VisibilityThreshold
    )

    fun listFadeSpring() = spring<Float>(
        dampingRatio = 0.88f,
        stiffness = 360f
    )
}

/**
 * GPU-accelerated entrance reveal container using real spring physics on graphicsLayer
 * (zero relayout churn). Cascades organically when screens open and respects OS animation scale.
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
            val cappedDelay = (delayMillis.coerceIn(0, 220) * perf.animationScale).toLong()
            if (cappedDelay > 0L) delay(cappedDelay)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.82f,
                    stiffness = if (perf.animationScale < 0.85f) 460f else 340f
                )
            )
            hasRevealed = true
        }
    }

    val p = progress.value.coerceIn(0f, 1.05f)
    val clampedAlpha = p.coerceIn(0f, 1f)
    Box(
        modifier = modifier.graphicsLayer {
            alpha = clampedAlpha
            translationY = (1f - p) * 28f
            val s = 0.968f + (0.032f * p)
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
        style = style,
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
 * Subtle breathing live status dot with soft expanding halo.
 * Falls back cleanly to a crisp static halo when Android animations are disabled.
 */
@Composable
fun PulsingStatusDot(
    color: Color,
    size: Dp = 9.dp,
    modifier: Modifier = Modifier
) {
    val perf = LocalDevicePerformance.current
    if (perf.animationScale <= 0.01f) {
        Canvas(modifier = modifier.size(size * 2.1f)) {
            if (this.size.width <= 0f || this.size.height <= 0f) return@Canvas
            val coreRadius = (size.toPx() / 2f).coerceAtLeast(0.5f)
            drawCircle(color = color.copy(alpha = 0.24f), radius = coreRadius * 1.75f)
            drawCircle(color = color, radius = coreRadius)
        }
        return
    }

    val transition = rememberInfiniteTransition(label = "status_dot_pulse")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1750, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "status_dot_ring"
    )

    Canvas(modifier = modifier.size(size * 2.1f)) {
        if (this.size.width <= 0f || this.size.height <= 0f) return@Canvas
        val coreRadius = (size.toPx() / 2f).coerceAtLeast(0.5f)
        val safePulse = if (pulse.isFinite()) pulse.coerceIn(0f, 1f) else 0f
        val haloRadius = coreRadius * (1.15f + 0.85f * safePulse)
        val haloAlpha = ((1f - safePulse) * 0.34f).coerceIn(0f, 1f)
        drawCircle(
            color = color.copy(alpha = haloAlpha),
            radius = haloRadius
        )
        drawCircle(
            color = color.copy(alpha = 0.20f),
            radius = coreRadius * 1.35f
        )
        drawCircle(
            color = color,
            radius = coreRadius
        )
    }
}

/**
 * Signature Cherry Red dual-wave optical pulse dot for live accent highlights.
 * Renders two staggered concentric breathing rings around a luminous Cherry Red core.
 */
@Composable
fun AnimatedCherryPulseDot(
    size: Dp = 8.dp,
    isDark: Boolean = true,
    modifier: Modifier = Modifier
) {
    val perf = LocalDevicePerformance.current
    val core = if (isDark) Color(0xFFFF5E7E) else Color(0xFFFF1744)
    val halo = if (isDark) Color(0xFFF43F5E) else Color(0xFFFF2A55)
    val wave1Peak = if (isDark) 0.36f else 0.48f
    val wave2Peak = if (isDark) 0.28f else 0.38f
    if (perf.animationScale <= 0.01f) {
        Canvas(modifier = modifier.size(size * 2.3f)) {
            if (this.size.width <= 0f || this.size.height <= 0f) return@Canvas
            val r = (size.toPx() / 2f).coerceAtLeast(0.5f)
            drawCircle(color = halo.copy(alpha = if (isDark) 0.22f else 0.32f), radius = r * 1.85f)
            drawCircle(color = core, radius = r)
        }
        return
    }

    val transition = rememberInfiniteTransition(label = "cherry_pulse_dot")
    val wave1 by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cherry_wave_1"
    )
    val safeWave1 = if (wave1.isFinite()) wave1.coerceIn(0f, 1f) else 0f
    val wave2 = (safeWave1 + 0.5f) % 1f

    Canvas(modifier = modifier.size(size * 2.3f)) {
        if (this.size.width <= 0f || this.size.height <= 0f) return@Canvas
        val coreR = (size.toPx() / 2f).coerceAtLeast(0.5f)
        drawCircle(
            color = halo.copy(alpha = ((1f - safeWave1) * wave1Peak).coerceIn(0f, 1f)),
            radius = coreR * (1.05f + 1.15f * safeWave1)
        )
        drawCircle(
            color = halo.copy(alpha = ((1f - wave2) * wave2Peak).coerceIn(0f, 1f)),
            radius = coreR * (1.05f + 1.15f * wave2)
        )
        drawCircle(
            color = core.copy(alpha = if (isDark) 0.30f else 0.38f),
            radius = coreR * 1.32f
        )
        drawCircle(
            color = core,
            radius = coreR
        )
        drawCircle(
            color = Color(0xFFFFD6DF).copy(alpha = 0.72f),
            radius = coreR * 0.38f,
            center = androidx.compose.ui.geometry.Offset(
                x = center.x - coreR * 0.24f,
                y = center.y - coreR * 0.24f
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

    val sheenPos = if (shimmerHighlight && animationsActive) {
        val inf = rememberInfiniteTransition(label = "metric_bar_sheen")
        val p by inf.animateFloat(
            initialValue = -0.35f,
            targetValue = 1.35f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2900, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "metric_bar_sheen_pos"
        )
        p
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
            shimmerHighlight = shimmerHighlight,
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
                val brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.34f),
                        Color.Transparent
                    ),
                    startX = geom.shimmerStartX,
                    endX = geom.shimmerEndX
                )
                drawRoundRect(
                    brush = brush,
                    size = androidx.compose.ui.geometry.Size(geom.fillWidth, h),
                    cornerRadius = corner
                )
            }
        }
    }
}

