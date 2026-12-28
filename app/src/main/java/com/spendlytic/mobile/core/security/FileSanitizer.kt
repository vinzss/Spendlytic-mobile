package com.spendlytic.mobile.core.security

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Validates receipt images (content:// scheme only, blocks self-FileProvider authority,
 * MIME allowlist, <= 10 MB, max 8000x8000 px anti-decompression-bomb) and re-encodes
 * via Bitmap to strip GPS/camera EXIF metadata before uploading to the OCR service.
 */
object FileSanitizer {
    const val MAX_RECEIPT_BYTES: Long = 10L * 1024L * 1024L
    const val MAX_IMAGE_DIMENSION: Int = 8000
    private val allowedMimeTypes = setOf("image/jpeg", "image/png", "image/webp")

    fun validateAndStripExif(context: Context, uri: Uri): Result<File> = runCatching {
        require(uri.scheme.equals("content", ignoreCase = true)) {
            "Sumber file tidak diizinkan. Pilih gambar dari Galeri atau Kamera."
        }
        val selfAuthority = "${context.packageName}.fileprovider"
        require(!uri.authority.equals(selfAuthority, ignoreCase = true)) {
            "URI internal aplikasi tidak diizinkan sebagai input struk."
        }

        val resolver = context.contentResolver
        val mime = resolver.getType(uri)?.lowercase()
        require(mime in allowedMimeTypes) {
            "Format struk tidak didukung. Gunakan JPG, PNG, atau WEBP."
        }

        val rawBytes = resolver.openInputStream(uri)?.use { input ->
            val buffer = ByteArray(8192)
            val out = ByteArrayOutputStream()
            var total = 0L
            while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                total += read
                if (total > MAX_RECEIPT_BYTES) {
                    throw IllegalArgumentException("Ukuran file struk melebihi batas 10 MB.")
                }
                out.write(buffer, 0, read)
            }
            out.toByteArray()
        } ?: throw IllegalArgumentException("Gagal membaca gambar struk.")

        require(rawBytes.isNotEmpty()) { "File struk kosong." }

        // Guard against image decompression bombs before allocating full bitmap memory
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
        require(bounds.outWidth in 1..MAX_IMAGE_DIMENSION && bounds.outHeight in 1..MAX_IMAGE_DIMENSION) {
            "Dimensi gambar struk tidak valid atau terlalu besar."
        }

        val bitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
            ?: throw IllegalArgumentException("File bukan gambar yang valid.")

        val receiptDir = File(context.cacheDir, "receipts").apply { mkdirs() }
        val sanitizedFile = File(receiptDir, "receipt_${UUID.randomUUID()}.jpg")

        try {
            FileOutputStream(sanitizedFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 88, fos)
            }
        } finally {
            bitmap.recycle()
        }

        require(sanitizedFile.length() <= MAX_RECEIPT_BYTES) {
            sanitizedFile.delete()
            "Ukuran gambar setelah kompresi masih melebihi 10 MB."
        }

        sanitizedFile
    }

    fun cleanupTempFiles(files: Collection<File>) {
        files.forEach { file ->
            runCatching { if (file.exists()) file.delete() }
        }
    }
}
