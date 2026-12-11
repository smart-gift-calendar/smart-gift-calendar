package com.smartgiftcalendar.app.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.FileOutputStream

/**
 * Copies a picked photo into the app's private storage as a small JPEG.
 *
 * The image is sampled down while decoding and then scaled so its longest side is at most
 * [MAX_SIDE] pixels. Nothing leaves the app sandbox, so no storage permission is needed. The
 * returned absolute path is what the gift row keeps in `image_url`.
 */
object ProductImageStore {

    private const val MAX_SIDE = 1024
    private const val JPEG_QUALITY = 85
    private const val DIRECTORY = "product-images"

    /** Returns the saved file path, or null when the picked image cannot be decoded. */
    fun save(context: Context, uri: Uri): String? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) } ?: return null
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight)
        }
        val decoded = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        } ?: return null

        val scaled = scaleDown(decoded)
        val directory = File(context.filesDir, DIRECTORY).apply { mkdirs() }
        val file = File(directory, "gift-${System.currentTimeMillis()}.jpg")
        FileOutputStream(file).use { stream ->
            scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, stream)
        }
        if (scaled !== decoded) decoded.recycle()
        scaled.recycle()
        return file.absolutePath
    }

    private fun sampleSize(width: Int, height: Int): Int {
        var sample = 1
        while (width / sample > MAX_SIDE || height / sample > MAX_SIDE) {
            sample *= 2
        }
        return sample
    }

    private fun scaleDown(bitmap: Bitmap): Bitmap {
        val longest = maxOf(bitmap.width, bitmap.height)
        if (longest <= MAX_SIDE) return bitmap
        val ratio = MAX_SIDE.toFloat() / longest
        return Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * ratio).toInt().coerceAtLeast(1),
            (bitmap.height * ratio).toInt().coerceAtLeast(1),
            true
        )
    }
}
