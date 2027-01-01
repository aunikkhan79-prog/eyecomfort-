package com.example.camera

import android.graphics.Bitmap
import android.graphics.Matrix
import android.media.FaceDetector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import java.nio.ByteBuffer
import kotlin.math.roundToInt

enum class DistanceZone {
    NO_FACE,
    TOO_CLOSE,
    GOOD,
    FAR,
}

data class FaceDistanceReading(
    val zone: DistanceZone = DistanceZone.NO_FACE,
    val estimatedCm: Int? = null,
    val confidence: Float = 0f,
    val eyeRatio: Float = 0f,
)

/**
 * Pure on-device face distance analyzer using CameraX + built-in Android FaceDetector.
 * - Converts only the Y (luminance) plane in memory to a tiny RGB_565 bitmap.
 * - Never saves, caches, or transmits any image or biometric data.
 * - Recycles temporary bitmaps immediately after analysis.
 */
class FaceDistanceAnalyzer(
    private val onReading: (FaceDistanceReading) -> Unit,
) : ImageAnalysis.Analyzer {

    private var lastAnalyzedMs = 0L
    private val faces = arrayOfNulls<FaceDetector.Face>(1)

    override fun analyze(image: ImageProxy) {
        val now = System.currentTimeMillis()
        if (now - lastAnalyzedMs < 650L) {
            image.close()
            return
        }
        lastAnalyzedMs = now

        var rawBmp: Bitmap? = null
        var uprightBmp: Bitmap? = null
        try {
            val yPlane = image.planes.firstOrNull() ?: run {
                onReading(FaceDistanceReading(DistanceZone.NO_FACE))
                return
            }
            val buffer: ByteBuffer = yPlane.buffer
            val rowStride = yPlane.rowStride
            val pixelStride = yPlane.pixelStride
            val srcW = image.width
            val srcH = image.height

            // Downsample sharply in-memory so CPU/battery stays low on Samsung Galaxy A12
            val step = (maxOf(srcW, srcH) / 200).coerceAtLeast(1)
            val dstW = (srcW / step).coerceAtLeast(2) and 1.inv() // FaceDetector requires even width
            val dstH = (srcH / step).coerceAtLeast(2) and 1.inv()

            val pixels = IntArray(dstW * dstH)
            for (y in 0 until dstH) {
                val srcY = (y * step).coerceAtMost(srcH - 1)
                val rowOffset = srcY * rowStride
                for (x in 0 until dstW) {
                    val srcX = (x * step).coerceAtMost(srcW - 1)
                    val idx = rowOffset + srcX * pixelStride
                    val lum = if (idx < buffer.limit()) buffer.get(idx).toInt() and 0xFF else 0
                    pixels[y * dstW + x] = (0xFF shl 24) or (lum shl 16) or (lum shl 8) or lum
                }
            }

            rawBmp = Bitmap.createBitmap(pixels, dstW, dstH, Bitmap.Config.RGB_565)
            val rotation = image.imageInfo.rotationDegrees
            uprightBmp = if (rotation != 0) {
                val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
                val rotated = Bitmap.createBitmap(rawBmp, 0, 0, rawBmp.width, rawBmp.height, matrix, false)
                // Ensure even width for FaceDetector
                if (rotated.width % 2 != 0) {
                    val cropped = Bitmap.createBitmap(rotated, 0, 0, rotated.width - 1, rotated.height)
                    rotated.recycle()
                    cropped
                } else {
                    rotated
                }
            } else {
                rawBmp
            }

            val detector = FaceDetector(uprightBmp.width, uprightBmp.height, 1)
            val found = detector.findFaces(uprightBmp, faces)
            val face = if (found > 0) faces[0] else null

            if (face == null || face.confidence() < 0.35f) {
                onReading(FaceDistanceReading(DistanceZone.NO_FACE))
            } else {
                val eyeDist = face.eyesDistance()
                val refDim = minOf(uprightBmp.width, uprightBmp.height).toFloat().coerceAtLeast(1f)
                val ratio = (eyeDist / refDim).coerceIn(0.01f, 0.9f)
                val estimatedCm = estimateCentimeters(ratio)
                val zone = classifyDistance(estimatedCm)
                onReading(
                    FaceDistanceReading(
                        zone = zone,
                        estimatedCm = estimatedCm,
                        confidence = face.confidence(),
                        eyeRatio = ratio,
                    ),
                )
            }
        } catch (_: Exception) {
            onReading(FaceDistanceReading(DistanceZone.NO_FACE))
        } finally {
            if (uprightBmp != null && uprightBmp !== rawBmp) uprightBmp.recycle()
            rawBmp?.recycle()
            image.close()
        }
    }

    companion object {
        /**
         * Approximate phone-screen distance in cm using inter-pupillary ratio on typical
         * front camera FoV (~70–75 degrees on Galaxy A12).
         */
        fun estimateCentimeters(eyeDistanceToFrameRatio: Float): Int {
            val safe = eyeDistanceToFrameRatio.coerceIn(0.04f, 0.85f)
            // Empirically calibrated: ~0.24 ratio ≈ 35 cm, ~0.36 ratio ≈ 23 cm
            return (8.4f / safe).roundToInt().coerceIn(10, 95)
        }

        fun classifyDistance(estimatedCm: Int): DistanceZone = when {
            estimatedCm < 28 -> DistanceZone.TOO_CLOSE
            estimatedCm <= 55 -> DistanceZone.GOOD
            else -> DistanceZone.FAR
        }
    }
}
