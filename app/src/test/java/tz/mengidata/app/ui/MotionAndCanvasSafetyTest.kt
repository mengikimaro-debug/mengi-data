package tz.mengidata.app.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import tz.mengidata.app.ui.components.computeAnimatedMetricBarGeometry
import tz.mengidata.app.ui.components.computeSafeNeonRadius

class MotionAndCanvasSafetyTest {

    @Test
    fun savingsHeroAndGoalProgressBar_neverCrashesAcrossAllAnimationFrames() {
        // Reproduces exact HubScreen (Savings) hero bar (10.dp @ 3x = 30px) and goal card bar (8.dp @ 3x = 24px)
        // plus narrow/tablet widths and every animation progress + shimmer sheen frame.
        val widths = floatArrayOf(12f, 24f, 48f, 120f, 320f, 720f, 900f, 1440f)
        val heights = floatArrayOf(6f, 12f, 18f, 24f, 30f, 40f)
        var shimmerFramesObserved = 0

        for (w in widths) {
            for (h in heights) {
                var p = 0f
                while (p <= 1.001f) {
                    var sheen = -0.35f
                    while (sheen <= 1.36f) {
                        val geom = computeAnimatedMetricBarGeometry(
                            width = w,
                            height = h,
                            animProgress = p,
                            shimmerHighlight = true,
                            sheenPos = sheen
                        )
                        assertTrue("Expected shouldDraw for valid ($w x $h)", geom.shouldDraw)
                        assertTrue("fillWidth must be finite", geom.fillWidth.isFinite())
                        assertTrue("fillWidth must be within [0, $w]", geom.fillWidth in 0f..w)
                        if (geom.drawShimmer) {
                            shimmerFramesObserved++
                            assertTrue("shimmerStartX must be finite", geom.shimmerStartX.isFinite())
                            assertTrue("shimmerEndX must be finite", geom.shimmerEndX.isFinite())
                            assertTrue("shimmerStartX >= 0", geom.shimmerStartX >= 0f)
                            assertTrue("shimmerEndX <= fillWidth", geom.shimmerEndX <= geom.fillWidth + 0.001f)
                            assertTrue(
                                "Brush.horizontalGradient requires endX > startX (got ${geom.shimmerStartX}..${geom.shimmerEndX})",
                                geom.shimmerEndX - geom.shimmerStartX > 2f
                            )
                        }
                        sheen += 0.05f
                    }
                    p += 0.01f
                }
            }
        }
        assertTrue("Shimmer must still render on valid filled frames", shimmerFramesObserved > 0)
    }

    @Test
    fun metricBarGeometry_handlesZeroNegativeAndNonFiniteInputsSafely() {
        val badValues = floatArrayOf(
            -100f, -1f, 0f, 0.5f, 1f,
            Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY
        )
        for (bad in badValues) {
            val g1 = computeAnimatedMetricBarGeometry(bad, 24f, 0.5f, true, 0.5f)
            assertFalse("Invalid width $bad must skip draw", g1.shouldDraw)

            val g2 = computeAnimatedMetricBarGeometry(600f, bad, 0.5f, true, 0.5f)
            assertFalse("Invalid height $bad must skip draw", g2.shouldDraw)

            val g3 = computeAnimatedMetricBarGeometry(600f, 24f, bad, true, 0.5f)
            assertTrue("Valid size with bad progress $bad should not throw", g3.shouldDraw)
            assertTrue("fillWidth must remain in [0, 600]", g3.fillWidth in 0f..600f)

            val g4 = computeAnimatedMetricBarGeometry(600f, 24f, 0.6f, true, bad)
            assertTrue("Valid size with bad sheen $bad should not throw", g4.shouldDraw)
            if (g4.drawShimmer) {
                assertTrue(g4.shimmerEndX > g4.shimmerStartX)
            }
        }
    }

    @Test
    fun metricBarGeometry_exactPreviousSavingsCrashFrameIsSafe() {
        // Previously threw IllegalArgumentException: Cannot coerce value to an empty range:
        // fillW = 54f, h = 30f -> min = 42f > max = 29.7f
        val geom = computeAnimatedMetricBarGeometry(
            width = 900f,
            height = 30f,
            animProgress = 0.06f,
            shimmerHighlight = true,
            sheenPos = 0.25f
        )
        assertTrue(geom.shouldDraw)
        assertTrue(geom.fillWidth in 30f..900f)
        assertFalse("Narrow early-animation bar should suppress shimmer cleanly", geom.drawShimmer)
    }

    @Test
    fun ambientNeon3DRadius_alwaysPositiveAndFiniteAcrossAllViewportDimensions() {
        val values = floatArrayOf(
            -500f, -1f, 0f, 0.01f, 1f, 360f, 1080f, 2400f,
            Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY
        )
        for (w in values) {
            for (h in values) {
                for (f in floatArrayOf(-1f, 0f, 0.5f, 1f, Float.NaN, Float.POSITIVE_INFINITY)) {
                    val radius = computeSafeNeonRadius(w, h, f)
                    assertTrue("Radius must be finite for ($w, $h, $f)", radius.isFinite())
                    assertTrue("Radius must be >= 1f for Brush.radialGradient", radius >= 1f)
                }
            }
        }
    }
}
