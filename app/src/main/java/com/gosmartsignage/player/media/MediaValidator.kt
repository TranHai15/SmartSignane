package com.gosmartsignage.player.media

import android.content.Context
import android.util.Log
import com.gosmartsignage.player.data.model.Media
import com.gosmartsignage.player.utils.FileUtils.getUrlFromFile
import java.io.File

/**
 * Media Validator - Validate media files trước khi render
 */
object MediaValidator {

    private const val TAG = "MediaValidator"

    /**
     * Validation result
     */
    data class ValidationResult(
        val isValid: Boolean,
        val error: String? = null
    )

    /**
     * Validate media file có tồn tại và readable không
     */
    fun validateMedia(context: Context, media: Media): ValidationResult {
        val filePath = getUrlFromFile(context, media.urlFile ?: "")
        
        if (filePath.isBlank()) {
            return ValidationResult(
                isValid = false,
                error = "File path is blank"
            )
        }

        Log.d(TAG, "Validating file path: $filePath")

        return try {
            val file = if (filePath.startsWith("file://")) {
                val path = filePath.removePrefix("file://")
                Log.d(TAG, "Parsed file path (removed file://): $path")
                File(path)
            } else if (filePath.startsWith("content://")) {
                // Content URI - skip validation (khó validate)
                return ValidationResult(isValid = true)
            } else {
                Log.d(TAG, "Using file path directly: $filePath")
                File(filePath)
            }
            
            Log.d(TAG, "Checking file: ${file.absolutePath}, exists: ${file.exists()}")

            if (!file.exists()) {
                ValidationResult(
                    isValid = false,
                    error = "File does not exist: ${file.absolutePath}"
                )
            } else if (!file.canRead()) {
                ValidationResult(
                    isValid = false,
                    error = "File cannot be read: ${file.absolutePath}"
                )
            } else if (file.length() == 0L) {
                ValidationResult(
                    isValid = false,
                    error = "File is empty: ${file.absolutePath}"
                )
            } else {
                ValidationResult(isValid = true)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error validating media: ${e.message}", e)
            ValidationResult(
                isValid = false,
                error = "Validation error: ${e.message}"
            )
        }
    }

    /**
     * Validate media type có được hỗ trợ không
     */
    fun validateMediaType(media: Media): ValidationResult {
        val mediaType = MediaRendererFactory.getMediaType(media)
        
        return when (mediaType) {
            MediaRendererFactory.MediaType.PPTX -> {
                // PPTX chưa được implement đầy đủ
                ValidationResult(
                    isValid = false,
                    error = "PPTX support is not fully implemented"
                )
            }
            else -> ValidationResult(isValid = true)
        }
    }
}
