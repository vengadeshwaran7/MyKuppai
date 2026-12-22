package com.example.media

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.core.content.FileProvider
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object CivicMediaHelper {

    private const val MAX_PHOTO_DATA_URI_CHARS = 160_000
    private const val MAX_PHOTO_SIDE_PX = 800

    private fun ensurePhotoDir(context: Context): File {
        val dir = File(context.filesDir, "report_photos")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    fun createCameraPhotoTarget(context: Context): Pair<Uri, String> {
        val dir = ensurePhotoDir(context)
        val file = File(dir, "cam_${System.currentTimeMillis()}.jpg")
        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return contentUri to Uri.fromFile(file).toString()
    }

    suspend fun persistImageToAppStorage(context: Context, sourceUri: Uri): String =
        withContext(Dispatchers.IO) {
            try {
                val dir = ensurePhotoDir(context)
                val destFile = File(dir, "pick_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output)
                    }
                } ?: return@withContext ""
                Uri.fromFile(destFile).toString()
            } catch (_: Exception) {
                ""
            }
        }

    suspend fun compressPhotoToDataUri(context: Context, uriOrPath: String): String =
        withContext(Dispatchers.IO) {
            if (uriOrPath.isBlank()) return@withContext ""
            if (uriOrPath.startsWith("data:image/")) return@withContext uriOrPath
            try {
                val parsed = Uri.parse(uriOrPath)
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                openImageStream(context, parsed, uriOrPath)?.use {
                    BitmapFactory.decodeStream(it, null, bounds)
                }
                val rawWidth = bounds.outWidth
                val rawHeight = bounds.outHeight
                if (rawWidth <= 0 || rawHeight <= 0) return@withContext ""

                var sampleSize = 1
                while (rawWidth / sampleSize > MAX_PHOTO_SIDE_PX * 2 || rawHeight / sampleSize > MAX_PHOTO_SIDE_PX * 2) {
                    sampleSize *= 2
                }

                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val sampledBitmap = openImageStream(context, parsed, uriOrPath)?.use {
                    BitmapFactory.decodeStream(it, null, decodeOpts)
                } ?: return@withContext ""

                val scaled = scaleDownBitmap(sampledBitmap, MAX_PHOTO_SIDE_PX)
                if (scaled !== sampledBitmap) {
                    sampledBitmap.recycle()
                }

                val webpFormat = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                    Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    @Suppress("DEPRECATION")
                    Bitmap.CompressFormat.WEBP
                }
                var quality = 74
                var dataUri = ""
                while (quality >= 30) {
                    val baos = ByteArrayOutputStream()
                    scaled.compress(webpFormat, quality, baos)
                    val encoded = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                    val candidate = "data:image/webp;base64,$encoded"
                    dataUri = candidate
                    if (candidate.length <= MAX_PHOTO_DATA_URI_CHARS) {
                        break
                    }
                    quality -= 10
                }
                scaled.recycle()
                if (dataUri.length <= 195_000) dataUri else ""
            } catch (_: Exception) {
                ""
            }
        }

    suspend fun decodeBitmapForAi(context: Context, uriOrPath: String): Bitmap? =
        withContext(Dispatchers.IO) {
            if (uriOrPath.isBlank()) return@withContext null
            try {
                val parsed = Uri.parse(uriOrPath)
                val raw = openImageStream(context, parsed, uriOrPath)?.use {
                    BitmapFactory.decodeStream(it)
                } ?: return@withContext null
                val scaled = scaleDownBitmap(raw, MAX_PHOTO_SIDE_PX)
                if (scaled !== raw) raw.recycle()
                scaled
            } catch (_: Exception) {
                null
            }
        }

    fun decodePhotoModel(photoData: String, fallbackUri: String): Any? {
        if (photoData.startsWith("data:image/") && photoData.contains("base64,")) {
            val base64Part = photoData.substringAfter("base64,", "")
            if (base64Part.isNotBlank()) {
                val bytes = runCatching { Base64.decode(base64Part, Base64.DEFAULT) }.getOrNull()
                if (bytes != null && bytes.isNotEmpty()) {
                    return bytes
                }
            }
        }
        return fallbackUri.takeIf { it.isNotBlank() }
    }

    private fun openImageStream(context: Context, uri: Uri, raw: String) =
        when (uri.scheme) {
            "content", "android.resource" -> context.contentResolver.openInputStream(uri)
            "file" -> uri.path?.let { File(it).takeIf(File::exists)?.inputStream() }
            null -> File(raw).takeIf(File::exists)?.inputStream()
            else -> context.contentResolver.openInputStream(uri)
        }

    private fun scaleDownBitmap(bitmap: Bitmap, maxSidePx: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val maxSide = maxOf(width, height)
        if (maxSide <= maxSidePx) return bitmap
        val ratio = maxSidePx.toFloat() / maxSide.toFloat()
        val targetW = (width * ratio).toInt().coerceAtLeast(1)
        val targetH = (height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    fun shareCivicTextToWhatsApp(context: Context, message: String) {
        val baseIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
        }
        val pm = context.packageManager
        val whatsAppPackages = listOf("com.whatsapp", "com.whatsapp.w4b")
        for (pkg in whatsAppPackages) {
            val targeted = Intent(baseIntent).apply { setPackage(pkg) }
            if (targeted.resolveActivity(pm) != null) {
                context.startActivity(targeted)
                return
            }
        }
        val chooser = Intent.createChooser(baseIntent, null)
        context.startActivity(chooser)
    }

    fun openWhatsAppToPhone(context: Context, phoneDigits: String, message: String) {
        val digits = phoneDigits.filter { it.isDigit() }
        val targetPhone = if (digits.length == 10) "91$digits" else digits
        val uri = Uri.parse("https://wa.me/$targetPhone?text=${Uri.encode(message)}")
        val intent = Intent(Intent.ACTION_VIEW, uri)
        runCatching { context.startActivity(intent) }.onFailure {
            shareCivicTextToWhatsApp(context, message)
        }
    }

    fun openDialer(context: Context, phone: String) {
        val sanitized = phone.filter { it.isDigit() || it == '+' }
        if (sanitized.isBlank()) return
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$sanitized"))
        runCatching { context.startActivity(intent) }
    }

    fun openYouTubeSearch(context: Context, query: String) {
        val uri = Uri.parse("https://www.youtube.com/results?search_query=${Uri.encode(query)}")
        val intent = Intent(Intent.ACTION_VIEW, uri)
        context.startActivity(intent)
    }
}
