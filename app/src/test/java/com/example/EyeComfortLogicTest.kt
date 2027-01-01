package com.example

import com.example.camera.DistanceZone
import com.example.camera.FaceDistanceAnalyzer
import com.example.util.BengaliFormat
import com.example.util.OverlayMath
import com.example.util.SolarCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class EyeComfortLogicTest {

    @Test
    fun `overlay combined opacity strictly capped at 75 percent`() {
        val spec = OverlayMath.computeOverlay(
            extraDimEnabled = true,
            extraDimPercent = 75,
            blueFilterEnabled = true,
            blueFilterStrengthPercent = 75,
            blueFilterWarmthPercent = 80,
        )
        assertTrue("Expected cap to trigger", spec.wasCapped)
        assertTrue("Combined alpha must be <= 0.75f", spec.combinedAlpha <= 0.7501f)
        val androidAlpha = (spec.colorInt ushr 24) and 0xFF
        assertTrue("ARGB alpha must be <= 191, was $androidAlpha", androidAlpha <= 191)
    }

    @Test
    fun `overlay under cap is not flagged as capped`() {
        val spec = OverlayMath.computeOverlay(
            extraDimEnabled = true,
            extraDimPercent = 20,
            blueFilterEnabled = true,
            blueFilterStrengthPercent = 20,
            blueFilterWarmthPercent = 50,
        )
        assertFalse(spec.wasCapped)
        assertEquals(0.36f, spec.combinedAlpha, 0.01f)
    }

    @Test
    fun `overlay disabled returns transparent`() {
        val spec = OverlayMath.computeOverlay(
            extraDimEnabled = false,
            extraDimPercent = 50,
            blueFilterEnabled = false,
            blueFilterStrengthPercent = 50,
            blueFilterWarmthPercent = 50,
        )
        assertEquals(0f, spec.combinedAlpha, 0.0001f)
        assertEquals(0, spec.colorInt)
    }

    @Test
    fun `solar calculator produces sensible Dhaka sunrise and sunset`() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.MARCH, 21)
        }
        val solar = SolarCalculator.calculate(23.8103, 90.4125, cal, 6.0)
        assertTrue("Sunrise should be between 5:00 and 7:00, was ${solar.sunriseMinutes}", solar.sunriseMinutes in 300..420)
        assertTrue("Sunset should be between 17:00 and 19:30, was ${solar.sunsetMinutes}", solar.sunsetMinutes in 1020..1170)
    }

    @Test
    fun `schedule transition factor handles overnight ramp smoothly`() {
        // Window: 19:00 (1140) to 06:00 (360) with 30-min ramp
        assertEquals(0f, SolarCalculator.scheduleTransitionFactor(12 * 60, 1140, 360, 30), 0.01f)
        assertEquals(0.5f, SolarCalculator.scheduleTransitionFactor(19 * 60 + 15, 1140, 360, 30), 0.02f)
        assertEquals(1f, SolarCalculator.scheduleTransitionFactor(23 * 60, 1140, 360, 30), 0.01f)
        assertEquals(1f, SolarCalculator.scheduleTransitionFactor(2 * 60, 1140, 360, 30), 0.01f)
        assertEquals(0.5f, SolarCalculator.scheduleTransitionFactor(5 * 60 + 45, 1140, 360, 30), 0.02f)
        assertEquals(0f, SolarCalculator.scheduleTransitionFactor(6 * 60 + 10, 1140, 360, 30), 0.01f)
    }

    @Test
    fun `time of day auto brightness uses saved preferences`() {
        assertEquals(75, SolarCalculator.timeOfDayBrightnessPercent(12, 75, 45, 20))
        assertEquals(45, SolarCalculator.timeOfDayBrightnessPercent(19, 75, 45, 20))
        assertEquals(20, SolarCalculator.timeOfDayBrightnessPercent(23, 75, 45, 20))
    }

    @Test
    fun `bengali formatting produces accurate localized strings`() {
        assertEquals("৭৫%", BengaliFormat.percent(75))
        assertEquals("০১:০৫", BengaliFormat.secondsToClock(65))
        assertEquals("২ ঘণ্টা ১৫ মি.", BengaliFormat.minutesToDuration(135))
        assertEquals("রাত ১০:৩০", BengaliFormat.minutesOfDayToTime12h(22 * 60 + 30))
    }

    @Test
    fun `face distance classification identifies too close and good ranges`() {
        val closeCm = FaceDistanceAnalyzer.estimateCentimeters(0.42f)
        assertEquals(DistanceZone.TOO_CLOSE, FaceDistanceAnalyzer.classifyDistance(closeCm))

        val goodCm = FaceDistanceAnalyzer.estimateCentimeters(0.22f)
        assertEquals(DistanceZone.GOOD, FaceDistanceAnalyzer.classifyDistance(goodCm))

        val farCm = FaceDistanceAnalyzer.estimateCentimeters(0.12f)
        assertEquals(DistanceZone.FAR, FaceDistanceAnalyzer.classifyDistance(farCm))
    }

    @Test
    fun `lux curve increases monotonically`() {
        assertTrue(OverlayMath.luxToBrightnessPercent(2f) < OverlayMath.luxToBrightnessPercent(200f))
        assertTrue(OverlayMath.luxToBrightnessPercent(200f) < OverlayMath.luxToBrightnessPercent(3000f))
    }
}
