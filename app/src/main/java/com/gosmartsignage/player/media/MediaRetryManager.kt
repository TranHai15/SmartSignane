package com.gosmartsignage.player.media

import android.util.Log
import com.gosmartsignage.player.data.model.Media
import kotlinx.coroutines.delay

/**
 * Media Retry Manager - Quản lý retry khi có lỗi
 */
object MediaRetryManager {

    private const val TAG = "MediaRetryManager"
    private const val MAX_RETRY_COUNT = 3
    private const val RETRY_DELAY_MS = 2000L // 2 giây

    /**
     * Retry result
     */
    data class RetryResult(
        val success: Boolean,
        val retryCount: Int,
        val error: Throwable? = null
    )

    /**
     * Retry render media với exponential backoff
     */
    suspend fun retryRender(
        media: Media,
        renderAction: suspend () -> Boolean,
        maxRetries: Int = MAX_RETRY_COUNT
    ): RetryResult {
        var retryCount = 0
        var lastError: Throwable? = null

        while (retryCount < maxRetries) {
            try {
                val success = renderAction()
                if (success) {
                    Log.d(TAG, "Render success after $retryCount retries: ${media.urlFile}")
                    return RetryResult(success = true, retryCount = retryCount)
                }
            } catch (e: Exception) {
                lastError = e
                Log.w(TAG, "Render attempt ${retryCount + 1} failed: ${e.message}")
            }

            retryCount++
            if (retryCount < maxRetries) {
                val delayMs = RETRY_DELAY_MS * retryCount // Exponential backoff
                Log.d(TAG, "Retrying in ${delayMs}ms...")
                delay(delayMs)
            }
        }

        Log.e(TAG, "Render failed after $retryCount retries: ${media.urlFile}")
        return RetryResult(
            success = false,
            retryCount = retryCount,
            error = lastError
        )
    }

    /**
     * Retry preload media
     */
    suspend fun retryPreload(
        media: Media,
        preloadAction: suspend () -> Boolean,
        maxRetries: Int = MAX_RETRY_COUNT
    ): RetryResult {
        var retryCount = 0
        var lastError: Throwable? = null

        while (retryCount < maxRetries) {
            try {
                val success = preloadAction()
                if (success) {
                    Log.d(TAG, "Preload success after $retryCount retries: ${media.urlFile}")
                    return RetryResult(success = true, retryCount = retryCount)
                }
            } catch (e: Exception) {
                lastError = e
                Log.w(TAG, "Preload attempt ${retryCount + 1} failed: ${e.message}")
            }

            retryCount++
            if (retryCount < maxRetries) {
                val delayMs = RETRY_DELAY_MS * retryCount
                delay(delayMs)
            }
        }

        Log.w(TAG, "Preload failed after $retryCount retries: ${media.urlFile}")
        return RetryResult(
            success = false,
            retryCount = retryCount,
            error = lastError
        )
    }
}

