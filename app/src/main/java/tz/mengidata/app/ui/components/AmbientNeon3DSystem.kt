package tz.mengidata.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import tz.mengidata.app.system.LocalDevicePerformance
import tz.mengidata.app.ui.theme.LocalMengiColors

/**
 * Pure crash-proof geometry helper ensuring every radial gradient radius
 * for ambient neon lighting is strictly finite and > 0f.
 */
internal fun computeSafeNeonRadius(width: Float, height: Float, factor: Float): Float {
    if (!width.isFinite() || !height.isFinite() || !factor.isFinite()) return 1f
    val base = maxOf(width, height).coerceAtLeast(1f)
    return (base * factor.coerceIn(0.05f, 3.0f)).coerceAtLeast(1f)
}

/**
 * Global ambient 3D background stage for VaultLedger.
 * Places ALL neon luminescence strictly in the background, radiating softly inward
 * from the left and right edges ("mwanga tokea pembeni") so foreground cards float
 * cleanly in sculptural 3D space over a deep Jet Black / Smoke Grey architectural floor.
 */
@Composable
fun AmbientNeon3DBackdrop(
    modifier: Modifier = Modifier
) {
    val colors = LocalMengiColors.current
    val isDark = colors.isDark
    val perf = LocalDevicePerformance.current
    val animationsActive = perf.animationScale > 0.01f

    val driftA: Float
    val driftB: Float
    if (animationsActive) {
        val transition = rememberInfiniteTransition(label = "ambient_3d_neon_bg")
        val a by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 7600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "neon_edge_drift_a"
        )
        val b by transition.animateFloat(
            initialValue = 1f,
            targetValue = 0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 9400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "neon_edge_drift_b"
        )
        driftA = if (a.isFinite()) a.coerceIn(0f, 1f) else 0.5f
        driftB = if (b.isFinite()) b.coerceIn(0f, 1f) else 0.5f
    } else {
        driftA = 0.5f
        driftB = 0.5f
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (!w.isFinite() || !h.isFinite() || w <= 2f || h <= 2f) return@Canvas

        // 1. Deep 3D architectural stage base (Jet Black obsidian in dark mode, Smoke-Mist in light mode)
        val baseTop = if (isDark) Color(0xFF06070A) else Color(0xFFECEFF4)
        val baseMid = if (isDark) Color(0xFF0A0B10) else Color(0xFFF3F5F9)
        val baseBot = if (isDark) Color(0xFF050608) else Color(0xFFE7EBF2)
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(baseTop, baseMid, baseBot),
                startY = 0f,
                endY = h
            )
        )

        val cherryNeon = if (isDark) Color(0xFFE11D48) else Color(0xFFD91C45)
        val cherrySoft = if (isDark) Color(0xFFFF4D73) else Color(0xFFF43F5E)
        val smokeSilverLight = if (isDark) Color(0xFF6B778D) else Color(0xFF525D73)

        // 2. Left-side edge neon bloom radiating inward from the left border
        val leftCenter = Offset(
            x = -w * 0.08f,
            y = h * (0.20f + 0.14f * driftA)
        )
        val leftRadius = computeSafeNeonRadius(w, h, 0.62f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    cherryNeon.copy(alpha = if (isDark) (0.24f + 0.06f * driftA) else (0.10f + 0.03f * driftA)),
                    cherrySoft.copy(alpha = if (isDark) 0.09f else 0.04f),
                    Color.Transparent
                ),
                center = leftCenter,
                radius = leftRadius
            ),
            radius = leftRadius,
            center = leftCenter
        )

        // 3. Right-side edge neon bloom radiating inward from the right border (lower-mid cross-light)
        val rightCenter = Offset(
            x = w * 1.08f,
            y = h * (0.58f + 0.15f * driftB)
        )
        val rightRadius = computeSafeNeonRadius(w, h, 0.64f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    cherryNeon.copy(alpha = if (isDark) (0.22f + 0.05f * driftB) else (0.09f + 0.025f * driftB)),
                    cherrySoft.copy(alpha = if (isDark) 0.08f else 0.035f),
                    Color.Transparent
                ),
                center = rightCenter,
                radius = rightRadius
            ),
            radius = rightRadius,
            center = rightCenter
        )

        // 4. Upper-right Smoke-Silver counter rim-light for sculptural 3D metallic depth
        val upperRightCenter = Offset(
            x = w * 1.04f,
            y = h * (0.11f + 0.06f * driftA)
        )
        val upperRightRadius = computeSafeNeonRadius(w, h, 0.48f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    smokeSilverLight.copy(alpha = if (isDark) 0.16f else 0.08f),
                    smokeSilverLight.copy(alpha = if (isDark) 0.05f else 0.025f),
                    Color.Transparent
                ),
                center = upperRightCenter,
                radius = upperRightRadius
            ),
            radius = upperRightRadius,
            center = upperRightCenter
        )

        // 5. Lower-left Smoke-Silver ambient bounce so bottom dock & lower cards float cleanly
        val lowerLeftCenter = Offset(
            x = -w * 0.05f,
            y = h * (0.86f - 0.05f * driftB)
        )
        val lowerLeftRadius = computeSafeNeonRadius(w, h, 0.44f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    smokeSilverLight.copy(alpha = if (isDark) 0.13f else 0.06f),
                    Color.Transparent
                ),
                center = lowerLeftCenter,
                radius = lowerLeftRadius
            ),
            radius = lowerLeftRadius,
            center = lowerLeftCenter
        )

        // 6. Continuous feathered side-edge neon curtains along the left & right screen edges
        val sideStripW = (w * 0.14f).coerceAtLeast(12.dp.toPx())
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    cherrySoft.copy(alpha = if (isDark) (0.14f + 0.04f * driftA) else 0.06f),
                    cherryNeon.copy(alpha = if (isDark) 0.045f else 0.018f),
                    Color.Transparent
                ),
                startX = 0f,
                endX = sideStripW
            ),
            topLeft = Offset.Zero,
            size = Size(sideStripW, h)
        )
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    cherryNeon.copy(alpha = if (isDark) 0.045f else 0.018f),
                    cherrySoft.copy(alpha = if (isDark) (0.13f + 0.04f * driftB) else 0.055f)
                ),
                startX = (w - sideStripW).coerceAtLeast(0f),
                endX = w
            ),
            topLeft = Offset((w - sideStripW).coerceAtLeast(0f), 0f),
            size = Size(sideStripW, h)
        )

        // 7. Razor-thin glowing optical side-rails on extreme screen margins (1.5dp feather)
        val railW = 1.6.dp.toPx()
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    cherrySoft.copy(alpha = if (isDark) 0.34f else 0.16f),
                    smokeSilverLight.copy(alpha = if (isDark) 0.16f else 0.08f),
                    cherrySoft.copy(alpha = if (isDark) 0.22f else 0.10f),
                    Color.Transparent
                ),
                startY = 0f,
                endY = h
            ),
            topLeft = Offset.Zero,
            size = Size(railW, h)
        )
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    smokeSilverLight.copy(alpha = if (isDark) 0.18f else 0.09f),
                    cherrySoft.copy(alpha = if (isDark) 0.32f else 0.15f),
                    cherrySoft.copy(alpha = if (isDark) 0.16f else 0.08f),
                    Color.Transparent
                ),
                startY = 0f,
                endY = h
            ),
            topLeft = Offset((w - railW).coerceAtLeast(0f), 0f),
            size = Size(railW, h)
        )
    }
}

/**
 * Sculpted 3D floating card modifier:
 * - Casts a multi-layer 3D depth shadow BELOW the card (`drawBehind`)
 * - Emits soft Cherry Red + Smoke Silver ambient edge backlight strictly BEHIND the card edges
 * - Adds a subtle physical 3D surface curvature sheen & directional beveled catchlight rim
 *   so every card feels physically extruded and floating above the side-lit canvas.
 */
fun Modifier.sculpted3DCardModifier(
    cornerRadius: Dp = 28.dp,
    isDark: Boolean,
    elevated: Boolean = true,
    accentBacklight: Boolean = true
): Modifier = composed {
    this
        .drawBehind {
            val w = size.width
            val h = size.height
            if (!w.isFinite() || !h.isFinite() || w <= 4f || h <= 4f) return@drawBehind
            val maxR = (minOf(w, h) / 2f).coerceAtLeast(1f)
            val r = cornerRadius.toPx().coerceIn(0f, maxR)

            // 1. Background side-emitted ambient neon backlight behind the card's left & right edges
            if (accentBacklight) {
                val cherryGlow = if (isDark) Color(0xFFF43F5E) else Color(0xFFE11D48)
                val silverGlow = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
                val spreadX = (if (elevated) 5.5.dp else 3.5.dp).toPx()
                val spreadY = (if (elevated) 3.5.dp else 2.dp).toPx()
                val haloW = (w + spreadX * 2f).coerceAtLeast(1f)
                val haloH = (h + spreadY * 2f).coerceAtLeast(1f)
                val haloR = (r + spreadX * 0.55f).coerceAtLeast(1f)

                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0.00f to cherryGlow.copy(alpha = if (isDark) 0.22f else 0.085f),
                            0.18f to cherryGlow.copy(alpha = if (isDark) 0.06f else 0.02f),
                            0.50f to Color.Transparent,
                            0.82f to silverGlow.copy(alpha = if (isDark) 0.06f else 0.02f),
                            1.00f to cherryGlow.copy(alpha = if (isDark) 0.16f else 0.065f)
                        ),
                        startX = -spreadX,
                        endX = w + spreadX
                    ),
                    topLeft = Offset(-spreadX, -spreadY * 0.4f),
                    size = Size(haloW, haloH),
                    cornerRadius = CornerRadius(haloR, haloR)
                )
            }

            // 2. Two-tier 3D cast drop shadow lifting the card physically off the canvas
            val farShadowOffsetY = (if (elevated) 9.dp else 5.dp).toPx()
            val nearShadowOffsetY = (if (elevated) 4.dp else 2.5.dp).toPx()
            val insetX = 3.dp.toPx().coerceAtMost(w * 0.1f)
            val farW = (w - insetX * 2f).coerceAtLeast(1f)
            val nearW = (w - insetX * 0.8f).coerceAtLeast(1f)

            drawRoundRect(
                color = Color.Black.copy(alpha = if (isDark) 0.44f else 0.085f),
                topLeft = Offset(insetX, farShadowOffsetY),
                size = Size(farW, h),
                cornerRadius = CornerRadius(r, r)
            )
            drawRoundRect(
                color = Color.Black.copy(alpha = if (isDark) 0.56f else 0.065f),
                topLeft = Offset(insetX * 0.4f, nearShadowOffsetY),
                size = Size(nearW, h),
                cornerRadius = CornerRadius(r, r)
            )
        }
        .drawWithContent {
            drawContent()
            val w = size.width
            val h = size.height
            if (!w.isFinite() || !h.isFinite() || w <= 4f || h <= 4f) return@drawWithContent
            val maxR = (minOf(w, h) / 2f).coerceAtLeast(1f)
            val r = cornerRadius.toPx().coerceIn(0f, maxR)

            // 3. Subtle 3D curved-surface vertical sheen (lit gently at top, deepens toward base)
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.00f to Color.White.copy(alpha = if (isDark) 0.055f else 0.36f),
                        0.26f to Color.Transparent,
                        0.76f to Color.Transparent,
                        1.00f to Color.Black.copy(alpha = if (isDark) 0.14f else 0.035f)
                    ),
                    startY = 0f,
                    endY = h
                ),
                cornerRadius = CornerRadius(r, r)
            )

            // 4. Directional 3D Rim-Light Bevel Border (side-lit catchlight -> dark shadowed edge)
            val strokeW = 1.05.dp.toPx()
            val half = strokeW / 2f
            val innerW = (w - strokeW).coerceAtLeast(1f)
            val innerH = (h - strokeW).coerceAtLeast(1f)
            val innerR = (r - half).coerceAtLeast(0f)

            val bevelBrush = Brush.linearGradient(
                colorStops = arrayOf(
                    0.00f to (if (isDark) Color(0xFFFF8BA1).copy(alpha = 0.24f) else Color(0xFFFFFFFF).copy(alpha = 0.90f)),
                    0.28f to (if (isDark) Color(0xFF9EA6B8).copy(alpha = 0.22f) else Color(0xFFD5DAE4).copy(alpha = 0.85f)),
                    0.68f to (if (isDark) Color(0xFF2B303D).copy(alpha = 0.55f) else Color(0xFFC1C7D4).copy(alpha = 0.65f)),
                    1.00f to (if (isDark) Color(0xFFFF5E7E).copy(alpha = 0.16f) else Color(0xFFB5BCCB).copy(alpha = 0.72f))
                ),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )
            drawRoundRect(
                brush = bevelBrush,
                topLeft = Offset(half, half),
                size = Size(innerW, innerH),
                cornerRadius = CornerRadius(innerR, innerR),
                style = Stroke(width = strokeW)
            )
        }
}
