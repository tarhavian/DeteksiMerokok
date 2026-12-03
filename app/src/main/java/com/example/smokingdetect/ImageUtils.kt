package com.example.smokingdetect

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

fun Bitmap.rotated(deg: Int): Bitmap =
    if (deg == 0) this else Bitmap.createBitmap(this, 0, 0, width, height, Matrix().apply { postRotate(deg.toFloat()) }, true)

private fun Bitmap.scaledToLongest(maxSide: Int): Bitmap {
    val longest = max(width, height)
    if (longest <= maxSide) return this
    val s = maxSide.toFloat() / longest
    return Bitmap.createScaledBitmap(
        this, (width * s).roundToInt().coerceAtLeast(1), (height * s).roundToInt().coerceAtLeast(1), true
    )
}

private fun Bitmap.applyExif(orientation: Int): Bitmap {
    val m = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> m.postRotate(90f)
        ExifInterface.ORIENTATION_ROTATE_180 -> m.postRotate(180f)
        ExifInterface.ORIENTATION_ROTATE_270 -> m.postRotate(270f)
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> m.postScale(-1f, 1f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> m.postScale(1f, -1f)
        ExifInterface.ORIENTATION_TRANSPOSE -> { m.postRotate(90f); m.postScale(-1f, 1f) }
        ExifInterface.ORIENTATION_TRANSVERSE -> { m.postRotate(-90f); m.postScale(-1f, 1f) }
        else -> return this
    }
    return Bitmap.createBitmap(this, 0, 0, width, height, m, true)
}

/** Decode dengan ukuran wajar (sisi terpanjang maks [maxSide]) dan orientasi EXIF yang benar. */
fun decodeUri(context: Context, uri: Uri, maxSide: Int = 1024): Bitmap? = runCatching {
    val cr = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    var sample = 1
    while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    val raw = cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        ?: return@runCatching null
    val orientation = cr.openInputStream(uri)?.use {
        ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
    } ?: ExifInterface.ORIENTATION_NORMAL
    raw.scaledToLongest(maxSide).applyExif(orientation)
}.getOrNull()

fun displayName(context: Context, uri: Uri): String =
    runCatching {
        context.contentResolver.query(uri, null, null, null, null)?.use { c ->
            val i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (c.moveToFirst() && i >= 0) c.getString(i) else null
        }
    }.getOrNull() ?: uri.lastPathSegment ?: "gambar"

/** Thumbnail JPEG sisi terpanjang ~160 px di filesDir/thumbs. Tidak pernah diunggah. */
class ThumbStore(context: Context) {
    private val dir = File(context.filesDir, "thumbs").apply { mkdirs() }

    fun save(bmp: Bitmap): String {
        val t = bmp.scaledToLongest(160)
        val f = File(dir, "${UUID.randomUUID()}.jpg")
        f.outputStream().use { t.compress(Bitmap.CompressFormat.JPEG, 80, it) }
        return f.absolutePath
    }

    fun delete(path: String?) {
        path?.let { File(it).delete() }
    }

    fun clearAll() {
        dir.listFiles()?.forEach { it.delete() }
    }
}
