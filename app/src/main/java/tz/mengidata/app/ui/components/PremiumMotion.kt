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
            val stepDelay = ((index.coerceIn(0, 8)) * 34L * perf.animationScale).toLong()
            if (stepDelay > 0L) delay(stepDelay)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.78f,
                    stiffness = if (perf.animationScale < 0.85f) 480f else 360f
                )
            )
            done = true
        }
    }

    val p = progress.value.coerceIn(0f, 1.04f)
    val a = p.coerceIn(0f, 1f)
    Box(
        modifier = modifier.graphicsLayer {
            alpha = a
            translationY = (1f - p) * 20f
            val sc = 0.975f + (0.025f * p)
            scaleX = sc
            scaleY = sc
        }
    ) {
        content()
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

