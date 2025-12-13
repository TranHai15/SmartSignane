package com.gosmartsignage.player.media

import android.util.Log
import com.gosmartsignage.player.data.model.Media

/**
 * Media Error Handler - Xử lý lỗi khi render/preload media
 */
object MediaErrorHandler {

    private const val TAG = "MediaErrorHandler"

    /**
     * Xử lý lỗi khi render media
     */
    fun handleRenderError(media: Media, error: Throwable) {
        Log.e(TAG, "Render error for media: ${media.urlFile}", error)
        // Có thể thêm logic:
        // - Retry
        // - Skip media này
        // - Show error message
        // - Report to server
    }

    /**
     * Xử lý lỗi khi preload media
     */
    fun handlePreloadError(media: Media, error: Throwable) {
        Log.e(TAG, "Preload error for media: ${media.urlFile}", error)
        // Preload error không critical, chỉ log
    }

    /**
     * Xử lý lỗi khi file không tồn tại
     */
    fun handleFileNotFound(media: Media) {
        Log.w(TAG, "File not found: ${media.urlFile}")
        // Có thể trigger re-download
    }

    /**
     * Xử lý lỗi khi file corrupt
     */
    fun handleCorruptFile(media: Media) {
        Log.e(TAG, "Corrupt file: ${media.urlFile}")
        // Có thể trigger re-download
    }

    /**
     * Xử lý lỗi khi network error
     */
    fun handleNetworkError(media: Media, error: Throwable) {
        Log.e(TAG, "Network error for media: ${media.urlFile}", error)
        // Có thể retry sau
    }
}
