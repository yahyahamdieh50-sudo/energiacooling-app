package com.example.data.security

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import kotlin.math.max

/**
 * Sliding-window client-side rate limiter to protect AI Parts Finder, OCR, and upload endpoints.
 */
class SlidingWindowRateLimiter(
    private val maxRequests: Int = 6,
    private val windowMillis: Long = 60_000L,
    private val clock: () -> Long = { System.currentTimeMillis() }
) {
    private val timestamps = ArrayDeque<Long>()

    @Synchronized
    fun tryAcquire(): RateLimitDecision {
        val now = clock()
        while (timestamps.isNotEmpty() && now - timestamps.first() >= windowMillis) {
            timestamps.removeFirst()
        }
        return if (timestamps.size < maxRequests) {
            timestamps.addLast(now)
            RateLimitDecision.Allowed(remaining = maxRequests - timestamps.size)
        } else {
            val retryAfterSeconds = max(1L, (windowMillis - (now - timestamps.first()) + 999L) / 1000L)
            RateLimitDecision.Throttled(retryAfterSeconds = retryAfterSeconds)
        }
    }
}

sealed interface RateLimitDecision {
    data class Allowed(val remaining: Int) : RateLimitDecision
    data class Throttled(val retryAfterSeconds: Long) : RateLimitDecision
}

data class ValidatedPhotoUpload(
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val bitmap: Bitmap
)

sealed interface FileValidationResult {
    data class Valid(val upload: ValidatedPhotoUpload) : FileValidationResult
    data class Invalid(val reason: String) : FileValidationResult
}

object UploadFileValidator {
    private const val MAX_FILE_BYTES = 10L * 1024L * 1024L // 10 MB limit (well under Gemini 20MB inline limit)
    private const val MAX_IMAGE_DIMENSION = 1600
    private val ALLOWED_IMAGE_MIMES = setOf(
        "image/jpeg",
        "image/jpg",
        "image/png",
        "image/webp",
        "image/heic"
    )
    private val ALLOWED_DOC_MIMES = ALLOWED_IMAGE_MIMES + setOf("application/pdf")

    fun validateAndDecodeImage(context: Context, uri: Uri): FileValidationResult {
        val contentResolver = context.contentResolver
        val mimeType = contentResolver.getType(uri)?.lowercase() ?: "image/jpeg"
        if (mimeType !in ALLOWED_IMAGE_MIMES) {
            return FileValidationResult.Invalid(
                "Unsupported file format ($mimeType). Please upload a JPEG, PNG, or WEBP photo."
            )
        }

        var displayName = "hvac_photo_${System.currentTimeMillis()}.jpg"
        var fileSize = -1L
        contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (cursor.moveToFirst()) {
                if (nameIdx >= 0) {
                    cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { displayName = it }
                }
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                    fileSize = cursor.getLong(sizeIdx)
                }
            }
        }

        if (fileSize > MAX_FILE_BYTES) {
            return FileValidationResult.Invalid(
                "File exceeds the 10 MB upload limit. Please select a smaller image."
            )
        }

        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return FileValidationResult.Invalid("Could not read image data. Please try another photo.")
            }

            val sampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, MAX_IMAGE_DIMENSION)
            val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: return FileValidationResult.Invalid("Unable to decode selected image.")

            FileValidationResult.Valid(
                ValidatedPhotoUpload(
                    displayName = displayName.take(80),
                    mimeType = mimeType,
                    sizeBytes = if (fileSize > 0) fileSize else (bitmap.byteCount.toLong()),
                    bitmap = bitmap
                )
            )
        } catch (e: Exception) {
            FileValidationResult.Invalid("Image validation failed: ${e.localizedMessage ?: "unknown error"}")
        }
    }

    fun validateSupportingDocument(context: Context, uri: Uri): Result<String> {
        val resolver = context.contentResolver
        val mime = resolver.getType(uri)?.lowercase() ?: return Result.failure(
            IllegalArgumentException("Unknown file type.")
        )
        if (mime !in ALLOWED_DOC_MIMES) {
            return Result.failure(
                IllegalArgumentException("Only PDF, JPEG, PNG, or WEBP files are accepted.")
            )
        }
        var name = "document_${System.currentTimeMillis()}"
        var size = 0L
        resolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (cursor.moveToFirst()) {
                if (nameIdx >= 0) cursor.getString(nameIdx)?.let { name = it }
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
            }
        }
        if (size > MAX_FILE_BYTES) {
            return Result.failure(IllegalArgumentException("Document exceeds 10 MB security limit."))
        }
        return Result.success(name.take(80))
    }

    private fun computeInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        val largest = max(width, height)
        while (largest / inSampleSize > maxDim) {
            inSampleSize *= 2
        }
        return inSampleSize
    }
}
