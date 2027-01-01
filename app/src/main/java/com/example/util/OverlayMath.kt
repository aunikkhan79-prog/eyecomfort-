package com.example.util

import kotlin.math.roundToInt

/**
 * Pure math for combining Extra Dim and Blue Light Filter overlays
 * while strictly guaranteeing total visual opacity never exceeds 75% (0.75f).
 *
 * This protects Android 12+ touch passthrough safety and prevents a completely blacked-out screen.
 */
data class OverlayRenderSpec(
    val colorInt: Int,
    val combinedAlpha: Float,
    val effectiveDimAlpha: Float,
    val effectiveBlueAlpha: Float,
    val wasCapped: Boolean,
)

object OverlayMath {
    const val MAX_TOTAL_OPACITY = 0.75f

    private fun packArgb(alpha: Int, red: Int, green: Int, blue: Int): Int {
        return ((alpha and 0xFF) shl 24) or
            ((red and 0xFF) shl 16) or
            ((green and 0xFF) shl 8) or
            (blue and 0xFF)
    }

    /**
     * Combines dim opacity (black) and blue-light warmth/strength tint into one single ARGB color.
     * Uses Porter-Duff SrcOver compositing:
     * combinedAlpha = 1 - (1 - aDim) * (1 - aBlue)
     * If combinedAlpha > 0.75f, both are proportionally scaled down so the screen stays readable
     * and touchable.
     */
    fun computeOverlay(
        extraDimEnabled: Boolean,
        extraDimPercent: Int,
        blueFilterEnabled: Boolean,
        blueFilterStrengthPercent: Int,
        blueFilterWarmthPercent: Int,
        transitionFactor: Float = 1f,
    ): OverlayRenderSpec {
        val factor = transitionFactor.coerceIn(0f, 1f)
        val rawDim = if (extraDimEnabled) {
            (extraDimPercent.coerceIn(0, 75) / 100f) * factor
        } else 0f
        val rawBlue = if (blueFilterEnabled) {
            (blueFilterStrengthPercent.coerceIn(0, 75) / 100f) * factor
        } else 0f

        if (rawDim <= 0.001f && rawBlue <= 0.001f) {
            return OverlayRenderSpec(
                colorInt = 0,
                combinedAlpha = 0f,
                effectiveDimAlpha = 0f,
                effectiveBlueAlpha = 0f,
                wasCapped = false,
            )
        }

        // Blend warmth color: low warmth = soft golden yellow, high warmth = deep amber-red
        val warmth = blueFilterWarmthPercent.coerceIn(0, 100) / 100f
        val blueR = 255f
        val blueG = (200f - 105f * warmth).coerceIn(85f, 210f)
        val blueB = (95f - 85f * warmth).coerceIn(0f, 110f)

        val unscaledCombined = 1f - (1f - rawDim) * (1f - rawBlue)
        val wasCapped = unscaledCombined > MAX_TOTAL_OPACITY

        val (effDim, effBlue, finalAlpha) = if (wasCapped) {
            // Solve 1 - (1 - k*rawDim)*(1 - k*rawBlue) = MAX_TOTAL_OPACITY using binary search
            var low = 0f
            var high = 1f
            repeat(18) {
                val mid = (low + high) / 2f
                val c = 1f - (1f - rawDim * mid) * (1f - rawBlue * mid)
                if (c > MAX_TOTAL_OPACITY) high = mid else low = mid
            }
            val k = low
            Triple(rawDim * k, rawBlue * k, (1f - (1f - rawDim * k) * (1f - rawBlue * k)).coerceAtMost(MAX_TOTAL_OPACITY))
        } else {
            Triple(rawDim, rawBlue, unscaledCombined)
        }

        // Composite Blue layer OVER Dim (black) layer
        val rPremul = blueR * effBlue
        val gPremul = blueG * effBlue
        val bPremul = blueB * effBlue

        val rFinal = if (finalAlpha > 0.001f) (rPremul / finalAlpha).roundToInt().coerceIn(0, 255) else 0
        val gFinal = if (finalAlpha > 0.001f) (gPremul / finalAlpha).roundToInt().coerceIn(0, 255) else 0
        val bFinal = if (finalAlpha > 0.001f) (bPremul / finalAlpha).roundToInt().coerceIn(0, 255) else 0
        val aFinal = (finalAlpha * 255f).roundToInt().coerceIn(0, 191) // 191/255 = 74.9%

        return OverlayRenderSpec(
            colorInt = packArgb(aFinal, rFinal, gFinal, bFinal),
            combinedAlpha = finalAlpha.coerceAtMost(MAX_TOTAL_OPACITY),
            effectiveDimAlpha = effDim,
            effectiveBlueAlpha = effBlue,
            wasCapped = wasCapped,
        )
    }

    /**
     * Converts hardware ambient light sensor lux value to target brightness percent.
     */
    fun luxToBrightnessPercent(lux: Float): Int {
        val clamped = lux.coerceAtLeast(0f)
        return when {
            clamped <= 5f -> 10
            clamped <= 30f -> 20
            clamped <= 100f -> 35
            clamped <= 300f -> 52
            clamped <= 800f -> 72
            clamped <= 2500f -> 88
            else -> 100
        }
    }
}
