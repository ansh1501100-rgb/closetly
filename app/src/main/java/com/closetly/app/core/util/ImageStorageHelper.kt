package com.closetly.app.core.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max

object ImageStorageHelper {

    private const val IMAGES_DIR = "wardrobe_images"
    private const val MAX_DIMENSION = 1200

    /**
     * Copies and compresses an image from a content/camera URI into internal app storage,
     * preserving EXIF orientation so images never break across app restarts.
     */
    suspend fun saveImageToInternalStorage(context: Context, sourceUri: Uri): String? =
        withContext(Dispatchers.IO) {
            try {
                val dir = File(context.filesDir, IMAGES_DIR).apply { if (!exists()) mkdirs() }
                val destFile = File(dir, "garment_${UUID.randomUUID()}.jpg")

                // First decode bounds
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    BitmapFactory.decodeStream(input, null, boundsOpts)
                }

                var sampleSize = 1
                val maxSide = max(boundsOpts.outWidth, boundsOpts.outHeight)
                if (maxSide > MAX_DIMENSION) {
                    while ((maxSide / sampleSize) > MAX_DIMENSION) {
                        sampleSize *= 2
                    }
                }

                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded = context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    BitmapFactory.decodeStream(input, null, decodeOpts)
                } ?: return@withContext null

                val oriented = applyExifOrientation(context, sourceUri, decoded)
                FileOutputStream(destFile).use { out ->
                    oriented.compress(Bitmap.CompressFormat.JPEG, 85, out)
                }
                if (oriented !== decoded) decoded.recycle()
                oriented.recycle()

                Uri.fromFile(destFile).toString()
            } catch (e: Exception) {
                null
            }
        }

    fun deleteAllSavedImages(context: Context) {
        val dir = File(context.filesDir, IMAGES_DIR)
        if (dir.exists()) {
            dir.deleteRecursively()
        }
    }

    fun createTempCameraUri(context: Context): Uri {
        val cacheImages = File(context.cacheDir, "camera").apply { if (!exists()) mkdirs() }
        val file = File(cacheImages, "capture_${System.currentTimeMillis()}.jpg")
        return androidx.core.content.FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    /**
     * Transiently extracts coarse colour family observations on-device without retaining
     * any face or personal photo. Returns tentative palette notes.
     */
    suspend fun extractCoarsePaletteFromUri(context: Context, uri: Uri): CoarsePaletteResult? =
        withContext(Dispatchers.IO) {
            var bmp: Bitmap? = null
            try {
                val opts = BitmapFactory.Options().apply { inSampleSize = 8 }
                bmp = context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, opts)
                } ?: return@withContext null

                val width = bmp.width
                val height = bmp.height
                var warmCount = 0
                var coolCount = 0
                var brightSum = 0.0
                var satSum = 0.0
                var samples = 0

                val stepX = max(1, width / 24)
                val stepY = max(1, height / 24)
                val hsv = FloatArray(3)

                for (x in 0 until width step stepX) {
                    for (y in 0 until height step stepY) {
                        val pixel = bmp.getPixel(x, y)
                        Color.colorToHSV(pixel, hsv)
                        val hue = hsv[0]
                        val sat = hsv[1]
                        val valB = hsv[2]
                        if (valB in 0.12f..0.92f) {
                            if (sat > 0.12f) {
                                if (hue < 75f || hue > 315f) warmCount++ else coolCount++
                            }
                            brightSum += valB
                            satSum += sat
                            samples++
                        }
                    }
                }

                if (samples == 0) return@withContext null
                val avgBright = brightSum / samples
                val avgSat = satSum / samples
                val leaning = when {
                    warmCount > coolCount * 1.25 -> "Warm-leaning"
                    coolCount > warmCount * 1.25 -> "Cool-leaning"
                    else -> "Neutral-leaning"
                }
                val contrast = if (avgSat > 0.35) "Medium-High Contrast" else "Soft / Muted Contrast"
                val suggestedColours = when (leaning) {
                    "Warm-leaning" -> listOf("Terracotta", "Olive", "Cream", "Mustard", "Camel")
                    "Cool-leaning" -> listOf("Navy", "Sage", "Charcoal", "Slate Blue", "Soft Lavender")
                    else -> listOf("Warm Ivory", "Charcoal", "Sage", "Taupe", "Dusty Rose")
                }

                CoarsePaletteResult(
                    undertoneLeaning = leaning,
                    contrastHint = contrast,
                    brightnessHint = if (avgBright > 0.55) "Light & Airy" else "Rich & Grounded",
                    suggestedColours = suggestedColours,
                    confidenceNote = "Tentative on-device estimate — camera white balance, indoor lighting, and screen calibration affect colours."
                )
            } catch (e: Exception) {
                null
            } finally {
                bmp?.recycle()
            }
        }

    private fun applyExifOrientation(context: Context, uri: Uri, bitmap: Bitmap): Bitmap {
        return try {
            val orientation = context.contentResolver.openInputStream(uri)?.use { input ->
                ExifInterface(input).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL

            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
                else -> return bitmap
            }
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        } catch (e: Exception) {
            bitmap
        }
    }
}

data class CoarsePaletteResult(
    val undertoneLeaning: String,
    val contrastHint: String,
    val brightnessHint: String,
    val suggestedColours: List<String>,
    val confidenceNote: String
)
