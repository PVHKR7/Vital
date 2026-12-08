package com.mavik.vital.data.photos

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

/**
 * Progress photos live only under filesDir/photos/{yyyy-MM-dd}/.
 * Never logged, never synced to Firestore / export / backup.
 */
class PhotoStore(context: Context) {
    private val appContext = context.applicationContext
    private val root: File = File(appContext.filesDir, "photos").also { it.mkdirs() }

    /** Removes every progress photo from this device. */
    fun deleteAll() {
        root.deleteRecursively()
        root.mkdirs()
    }

    fun dayDir(dateKey: String): File = File(root, dateKey).also { it.mkdirs() }

    fun file(dateKey: String, pose: PhotoPose): File = File(dayDir(dateKey), pose.fileName)

    fun exists(dateKey: String, pose: PhotoPose): Boolean = file(dateKey, pose).isFile

    fun listDatesWithPhotos(): List<String> =
        root.listFiles()
            ?.filter { it.isDirectory && PhotoPose.entries.any { pose -> File(it, pose.fileName).isFile } }
            ?.map { it.name }
            ?.sorted()
            .orEmpty()

    fun posesPresent(dateKey: String): List<PhotoPose> =
        PhotoPose.entries.filter { exists(dateKey, it) }

    /** Shared poses present on both dates (for compare / AI). */
    fun sharedPoses(dateA: String, dateB: String): List<PhotoPose> =
        posesPresent(dateA).filter { exists(dateB, it) }

    suspend fun saveFromUri(dateKey: String, pose: PhotoPose, uri: Uri): Boolean =
        withContext(Dispatchers.IO) {
            try {
                val bytes = appContext.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: return@withContext false
                saveProcessed(dateKey, pose, bytes)
            } catch (e: Exception) {
                Log.e(TAG, "Photo save failed", e)
                false
            }
        }

    suspend fun saveFromFile(dateKey: String, pose: PhotoPose, source: File): Boolean =
        withContext(Dispatchers.IO) {
            try {
                if (!source.isFile) return@withContext false
                saveProcessed(dateKey, pose, source.readBytes())
            } catch (e: Exception) {
                Log.e(TAG, "Photo save failed", e)
                false
            }
        }

    suspend fun delete(dateKey: String, pose: PhotoPose): Boolean = withContext(Dispatchers.IO) {
        val f = file(dateKey, pose)
        if (!f.exists()) return@withContext true
        f.delete().also { ok ->
            if (!ok) Log.e(TAG, "Photo delete failed")
            val dir = dayDir(dateKey)
            if (dir.isDirectory && dir.list().isNullOrEmpty()) dir.delete()
        }
    }

    /** JPEG bytes for AI (never log these). */
    suspend fun readJpegBytes(dateKey: String, pose: PhotoPose): ByteArray? =
        withContext(Dispatchers.IO) {
            val f = file(dateKey, pose)
            if (!f.isFile) null else f.readBytes()
        }

    fun cameraCaptureFile(): File {
        val dir = File(appContext.cacheDir, "camera").also { it.mkdirs() }
        return File(dir, "capture_${System.currentTimeMillis()}.jpg")
    }

    private fun saveProcessed(dateKey: String, pose: PhotoPose, raw: ByteArray): Boolean {
        val processed = downscaleAndStripExif(raw) ?: return false
        val out = file(dateKey, pose)
        FileOutputStream(out).use { it.write(processed) }
        return true
    }

    companion object {
        private const val TAG = "Vital"
        private const val MAX_EDGE = 1280
        private const val JPEG_QUALITY = 85

        /**
         * Decode → scale so long edge ≤ 1280 → re-encode JPEG (EXIF stripped by re-encode).
         * Pure enough to unit-test via [downscaleAndStripExif] on sample bytes.
         */
        fun downscaleAndStripExif(raw: ByteArray): ByteArray? {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(raw, 0, raw.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            val longEdge = maxOf(bounds.outWidth, bounds.outHeight)
            var sample = 1
            while (longEdge / sample > MAX_EDGE * 2) sample *= 2

            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = BitmapFactory.decodeByteArray(raw, 0, raw.size, opts) ?: return null
            val scaled = scaleToMaxEdge(decoded, MAX_EDGE)
            if (scaled !== decoded) decoded.recycle()

            val baos = ByteArrayOutputStream()
            val ok = scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, baos)
            scaled.recycle()
            return if (ok) baos.toByteArray() else null
        }

        private fun scaleToMaxEdge(src: Bitmap, maxEdge: Int): Bitmap {
            val w = src.width
            val h = src.height
            val long = maxOf(w, h)
            if (long <= maxEdge) return src
            val scale = maxEdge.toFloat() / long
            val nw = (w * scale).toInt().coerceAtLeast(1)
            val nh = (h * scale).toInt().coerceAtLeast(1)
            return Bitmap.createScaledBitmap(src, nw, nh, true)
        }
    }
}
