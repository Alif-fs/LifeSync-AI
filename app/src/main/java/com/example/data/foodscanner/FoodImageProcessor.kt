package com.example.data.foodscanner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID

data class PreparedFoodImage(
    val bitmap: Bitmap,
    val jpegBytes: ByteArray,
    val width: Int,
    val height: Int,
    val sizeBytes: Int
)

object FoodImageProcessor {
    private const val CACHE_DIR_NAME = "food_scans"
    private const val MAX_DIMENSION_PX = 1280
    private const val JPEG_QUALITY = 82
    const val MAX_UPLOAD_BYTES = 18 * 1024 * 1024 // Stay safely below Gemini 20MB inline limit

    fun createTempCaptureFile(context: Context): File {
        val dir = File(context.cacheDir, CACHE_DIR_NAME).apply { mkdirs() }
        return File(dir, "scan_${UUID.randomUUID()}.jpg")
    }

    fun getFileProviderUri(context: Context, file: File): Uri {
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    fun deleteTempFile(file: File?) {
        if (file == null) return
        runCatching { if (file.exists()) file.delete() }
    }

    fun cleanupStaleScans(context: Context, maxAgeMillis: Long = 24 * 60 * 60 * 1000L) {
        val dir = File(context.cacheDir, CACHE_DIR_NAME)
        if (!dir.exists()) return
        val cutoff = System.currentTimeMillis() - maxAgeMillis
        dir.listFiles()?.forEach { file ->
            if (file.lastModified() < cutoff) {
                runCatching { file.delete() }
            }
        }
    }

    suspend fun loadAndPrepare(context: Context, uri: Uri): Result<PreparedFoodImage> =
        withContext(Dispatchers.IO) {
            runCatching {
                val resolver = context.contentResolver

                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                resolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOpts)
                } ?: error("Unable to open image stream.")

                require(boundsOpts.outWidth > 0 && boundsOpts.outHeight > 0) {
                    "Selected file is not a valid image."
                }

                val sampleSize = computeInSampleSize(
                    boundsOpts.outWidth,
                    boundsOpts.outHeight,
                    MAX_DIMENSION_PX
                )
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val rawBitmap = resolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: error("Failed to decode image.")

                val orientation = runCatching {
                    resolver.openInputStream(uri)?.use { stream ->
                        ExifInterface(stream).getAttributeInt(
                            ExifInterface.TAG_ORIENTATION,
                            ExifInterface.ORIENTATION_NORMAL
                        )
                    } ?: ExifInterface.ORIENTATION_NORMAL
                }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

                val rotated = applyExifOrientation(rawBitmap, orientation)
                val scaled = scaleDownIfNeeded(rotated, MAX_DIMENSION_PX)

                if (rotated !== rawBitmap) rawBitmap.recycle()
                if (scaled !== rotated) rotated.recycle()

                val output = ByteArrayOutputStream()
                var quality = JPEG_QUALITY
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, output)
                while (output.size() > MAX_UPLOAD_BYTES && quality > 45) {
                    output.reset()
                    quality -= 10
                    scaled.compress(Bitmap.CompressFormat.JPEG, quality, output)
                }
                val bytes = output.toByteArray()
                require(bytes.isNotEmpty() && bytes.size <= MAX_UPLOAD_BYTES) {
                    "Prepared image exceeds upload size limits."
                }

                PreparedFoodImage(
                    bitmap = scaled,
                    jpegBytes = bytes,
                    width = scaled.width,
                    height = scaled.height,
                    sizeBytes = bytes.size
                )
            }
        }

    private fun computeInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        val largest = maxOf(width, height)
        while ((largest / inSampleSize) > maxDim * 2) {
            inSampleSize *= 2
        }
        return inSampleSize
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val largest = maxOf(bitmap.width, bitmap.height)
        if (largest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / largest.toFloat()
        val targetW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val targetH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            else -> return bitmap
        }
        return runCatching {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }.getOrDefault(bitmap)
    }
}
