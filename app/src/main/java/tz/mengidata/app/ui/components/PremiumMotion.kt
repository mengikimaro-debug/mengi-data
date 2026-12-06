package tz.mengidata.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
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
 * Centralized Android Material 3 Expressive motion tokens for smooth, native-feel physics.
 */
object MengiMotion {
    val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)
    val StandardEasing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)

    fun <T> spatialSpring() = spring<T>(
        dampingRatio = 0.82f,
        stiffness = Spring.StiffnessMediumLow
    )

    fun <T> expressiveSpring() = spring<T>(
        dampingRatio = 0.68f,
        stiffness = Spring.StiffnessMedium
    )

    fun <T> snappySpring() = spring<T>(
        dampingRatio = 0.78f,
        stiffness = Spring.StiffnessMedium
    )
}

/**
 * GPU-accelerated entrance reveal container using graphicsLayer (zero relayout churn).
 * Cascades smoothly when screens open and respects Android OS animation scale.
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
            val cappedDelay = (delayMillis.coerceIn(0, 140) * perf.animationScale).toLong()
            if (cappedDelay > 0L) delay(cappedDelay)
            val durationMs = perf.scaledDuration(260).coerceIn(140, 320)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = durationMs,
                    easing = MengiMotion.EmphasizedDecelerate
                )
            )
            hasRevealed = true
        }
    }

    val p = progress.value
    Box(
        modifier = modifier.graphicsLayer {
            alpha = p
            translationY = (1f - p) * 20f
            val s = 0.98f + (0.02f * p)
            scaleX = s
            scaleY = s
        }
    ) {
        content()
    }
}

/**
 * Full-precision smoothly rolling monetary counter.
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

    var startAmount by remember { mutableDoubleStateOf(amount) }
    var targetAmount by remember { mutableDoubleStateOf(amount) }
    val animProgress = remember { Animatable(1f) }

    LaunchedEffect(amount, animationsActive) {
        if (!animationsActive || abs(amount - targetAmount) < 0.005) {
            startAmount = amount
            targetAmount = amount
            animProgress.snapTo(1f)
        } else {
            val currentShown = startAmount + (targetAmount - startAmount) * animProgress.value
            startAmount = currentShown
            targetAmount = amount
            animProgress.snapTo(0f)
            val durationMs = perf.scaledDuration(320).coerceIn(160, 420)
            animProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = durationMs,
                    easing = MengiMotion.EmphasizedDecelerate
                )
            )
            startAmount = amount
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

    Text(
        text = display,
        style = style,
        color = color,
        fontWeight = fontWeight ?: style.fontWeight,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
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
            val coreRadius = size.toPx() / 2f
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
        val coreRadius = size.toPx() / 2f
        val haloRadius = coreRadius * (1.15f + 0.85f * pulse)
        val haloAlpha = (1f - pulse) * 0.34f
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
