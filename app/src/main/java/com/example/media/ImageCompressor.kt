package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class CompressedImageResult(
    val filePath: String,
    val sizeBytes: Long,
    val width: Int,
    val height: Int
)

/**
 * Ultra-fast client-side image compressor equivalent to HTML5 Canvas compression:
 * max width 1200px, JPEG quality 72, target ~150KB-250KB, with EXIF rotation fix.
 */
object ImageCompressor {
    private const val MAX_WIDTH = 1200
    private const val MAX_HEIGHT = 1800
    private const val JPEG_QUALITY = 72
    private const val FALLBACK_QUALITY = 58
    private const val MAX_TARGET_BYTES = 260_000L

    suspend fun compressUriToFile(context: Context, uri: Uri, folder: String = "sheets"): CompressedImageResult? =
        withContext(Dispatchers.IO) {
            runCatching {
                val contentBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: return@withContext null
                compressBytesToFile(context, contentBytes, folder)
            }.getOrNull()
        }

    suspend fun compressBitmapToFile(
        context: Context,
        bitmap: Bitmap,
        rotationDegrees: Int = 0,
        folder: String = "sheets"
    ): CompressedImageResult? = withContext(Dispatchers.IO) {
        runCatching {
            val rotated = if (rotationDegrees != 0) rotateBitmap(bitmap, rotationDegrees.toFloat()) else bitmap
            val scaled = scaleDown(rotated, MAX_WIDTH, MAX_HEIGHT)
            val jpegBytes = encodeJpegWithinBudget(scaled)
            val dir = File(context.filesDir, folder).apply { mkdirs() }
            val outFile = File(dir, "${UUID.randomUUID()}.jpg")
            FileOutputStream(outFile).use { it.write(jpegBytes) }
            val finalW = scaled.width
            val finalH = scaled.height
            if (scaled !== rotated && scaled !== bitmap) scaled.recycle()
            if (rotated !== bitmap) rotated.recycle()
            CompressedImageResult(
                filePath = outFile.absolutePath,
                sizeBytes = outFile.length(),
                width = finalW,
                height = finalH
            )
        }.getOrNull()
    }

    suspend fun compressBytesToFile(
        context: Context,
        rawBytes: ByteArray,
        folder: String = "sheets"
    ): CompressedImageResult? = withContext(Dispatchers.IO) {
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

            val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_WIDTH, MAX_HEIGHT)
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
                ?: return@withContext null

            val rotation = readExifRotation(rawBytes)
            val rotated = if (rotation != 0f) rotateBitmap(decoded, rotation) else decoded
            val scaled = scaleDown(rotated, MAX_WIDTH, MAX_HEIGHT)
            val jpegBytes = encodeJpegWithinBudget(scaled)
            val finalW = scaled.width
            val finalH = scaled.height

            val dir = File(context.filesDir, folder).apply { mkdirs() }
            val outFile = File(dir, "${UUID.randomUUID()}.jpg")
            FileOutputStream(outFile).use { it.write(jpegBytes) }

            if (scaled !== rotated) scaled.recycle()
            if (rotated !== decoded) rotated.recycle()
            decoded.recycle()

            CompressedImageResult(
                filePath = outFile.absolutePath,
                sizeBytes = outFile.length(),
                width = finalW,
                height = finalH
            )
        }.getOrNull()
    }

    private fun encodeJpegWithinBudget(bitmap: Bitmap): ByteArray {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
        if (out.size() > MAX_TARGET_BYTES) {
            out.reset()
            bitmap.compress(Bitmap.CompressFormat.JPEG, FALLBACK_QUALITY, out)
        }
        return out.toByteArray()
    }

    private fun scaleDown(bitmap: Bitmap, maxWidth: Int, maxHeight: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxWidth && height <= maxHeight) return bitmap
        val ratioW = maxWidth.toFloat() / width.toFloat()
        val ratioH = maxHeight.toFloat() / height.toFloat()
        val ratio = minOf(ratioW, ratioH)
        val newW = (width * ratio).toInt().coerceAtLeast(1)
        val newH = (height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }

    private fun rotateBitmap(bitmap: Bitmap, degrees: Float): Bitmap {
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun calculateInSampleSize(rawW: Int, rawH: Int, reqW: Int, reqH: Int): Int {
        var inSampleSize = 1
        if (rawH > reqH * 2 || rawW > reqW * 2) {
            val halfH = rawH / 2
            val halfW = rawW / 2
            while ((halfH / inSampleSize) >= reqH && (halfW / inSampleSize) >= reqW) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    private fun readExifRotation(rawBytes: ByteArray): Float {
        return runCatching {
            val exif = ExifInterface(rawBytes.inputStream())
            when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        }.getOrDefault(0f)
    }
}
