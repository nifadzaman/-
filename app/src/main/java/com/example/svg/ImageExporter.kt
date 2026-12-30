package com.example.svg

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.BackdropPalette
import com.example.data.ExportFormat
import com.example.data.ExportedPhotoInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

object ImageExporter {

    suspend fun saveToGallery(
        context: Context,
        svgCode: String,
        fileBaseName: String,
        format: ExportFormat,
        widthPx: Int,
        heightPx: Int,
        quality: Int,
        backgroundHex: String,
    ): Result<ExportedPhotoInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val resolvedBg = if (!format.supportsAlpha && backgroundHex == BackdropPalette.TRANSPARENT) {
                "#FFFFFF"
            } else {
                backgroundHex
            }
            val bitmap = SvgEngine.renderToBitmap(
                svgCode = svgCode,
                targetWidth = widthPx,
                targetHeight = heightPx,
                backgroundHex = resolvedBg,
            ).getOrThrow()

            val bytes = compressBitmap(bitmap, format, quality)
            val safeName = sanitizeFileName(fileBaseName)
            val fullFileName = "${safeName}_${widthPx}x${heightPx}.${format.extension}"

            val uri: Uri
            val savedToPublicGallery: Boolean

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fullFileName)
                    put(MediaStore.Images.Media.MIME_TYPE, format.mimeType)
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/VectorSnap")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val inserted = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("Could not create MediaStore entry.")
                try {
                    resolver.openOutputStream(inserted)?.use { out ->
                        out.write(bytes)
                        out.flush()
                    } ?: error("Could not open output stream for gallery image.")
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(inserted, values, null, null)
                } catch (e: Exception) {
                    resolver.delete(inserted, null, null)
                    throw e
                }
                uri = inserted
                savedToPublicGallery = true
            } else {
                val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "VectorSnap")
                dir.mkdirs()
                val outFile = File(dir, fullFileName)
                FileOutputStream(outFile).use { out ->
                    out.write(bytes)
                    out.flush()
                }
                MediaScannerConnection.scanFile(context, arrayOf(outFile.absolutePath), arrayOf(format.mimeType), null)
                uri = Uri.fromFile(outFile)
                savedToPublicGallery = false
            }

            ExportedPhotoInfo(
                uriString = uri.toString(),
                fileName = fullFileName,
                format = format,
                widthPx = widthPx,
                heightPx = heightPx,
                sizeBytes = bytes.size.toLong(),
                savedToGallery = savedToPublicGallery,
            )
        }
    }

    suspend fun createShareIntent(
        context: Context,
        svgCode: String,
        fileBaseName: String,
        format: ExportFormat,
        widthPx: Int,
        heightPx: Int,
        quality: Int,
        backgroundHex: String,
    ): Result<Intent> = withContext(Dispatchers.IO) {
        runCatching {
            val resolvedBg = if (!format.supportsAlpha && backgroundHex == BackdropPalette.TRANSPARENT) {
                "#FFFFFF"
            } else {
                backgroundHex
            }
            val bitmap = SvgEngine.renderToBitmap(
                svgCode = svgCode,
                targetWidth = widthPx,
                targetHeight = heightPx,
                backgroundHex = resolvedBg,
            ).getOrThrow()

            val bytes = compressBitmap(bitmap, format, quality)
            val cacheDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val safeName = sanitizeFileName(fileBaseName)
            val outFile = File(cacheDir, "${safeName}.${format.extension}")
            FileOutputStream(outFile).use { it.write(bytes) }

            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile,
            )
            Intent(Intent.ACTION_SEND).apply {
                type = format.mimeType
                putExtra(Intent.EXTRA_STREAM, contentUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
    }

    private fun compressBitmap(bitmap: Bitmap, format: ExportFormat, quality: Int): ByteArray {
        val safeQuality = quality.coerceIn(50, 100)
        val stream = ByteArrayOutputStream()
        val compressFormat = when (format) {
            ExportFormat.PNG -> Bitmap.CompressFormat.PNG
            ExportFormat.JPEG -> Bitmap.CompressFormat.JPEG
            ExportFormat.WEBP -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    @Suppress("DEPRECATION")
                    Bitmap.CompressFormat.WEBP
                }
            }
        }
        val ok = bitmap.compress(compressFormat, safeQuality, stream)
        if (!ok) error("Failed to encode bitmap as ${format.label}.")
        return stream.toByteArray()
    }

    private fun sanitizeFileName(raw: String): String {
        val cleaned = raw.trim()
            .lowercase()
            .replace(Regex("[^a-z0-9_\\-]+"), "_")
            .trim('_')
        return if (cleaned.isNotEmpty()) cleaned.take(40) else "vectorsnap"
    }

    fun formatByteSize(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024) return String.format(java.util.Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        return String.format(java.util.Locale.US, "%.2f MB", mb)
    }
}
