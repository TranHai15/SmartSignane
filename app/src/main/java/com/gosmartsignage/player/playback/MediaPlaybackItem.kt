package com.gosmartsignage.player.playback

import android.util.Log
import com.gosmartsignage.player.data.model.Media
import com.gosmartsignage.player.media.MediaRendererFactory
import com.gosmartsignage.player.media.MediaValidator

/**
 * Lưu trữ thông tin tính toán cho 1 media item
 */
class MediaPlaybackItem private constructor(
    val originalMedia: Media,
    val mediaId: Int,
    val mediaName: String,
    val mediaType: MediaRendererFactory.MediaType,
    val originalUrl: String?,
    
    // Duration
    val durationString: String,
    val durationMs: Long,
    val durationSeconds: Int,
    val durationFormatted: String,
    
    // Timing
    val startTimeMs: Long,
    val endTimeMs: Long,
    val preloadStartTimeMs: Long,
    val preloadDelayMs: Long,
    
    // Transition timing
    val fadeOutStartTimeMs: Long,
    val fadeOutEndTimeMs: Long,
    val fadeInStartTimeMs: Long,
    val fadeInEndTimeMs: Long,
    val transitionDurationMs: Long,
    val shouldPreloadBeforeTransition: Boolean,
    
    // Index & Order
    val index: Int,
    val playOrder: Int,
    val nextIndex: Int,
    val previousIndex: Int,
    
    // File (có thể update sau khi download)
    var localFileUri: String?,
    var isDownloaded: Boolean,
    var fileSizeBytes: Long?,
    var fileSizeFormatted: String?,
    
    // PDF (có thể update sau khi download)
    var totalPages: Int?,
    var pageDurationMs: Long?,
    var pageChangeIntervalMs: Long?,
    
    // Validation
    val isValid: Boolean,
    val validationErrors: List<String>,
    val canPlay: Boolean,
    
    // Progress
    val progressPercent: Float,
    val cumulativeDurationMs: Long
) {
    
    companion object {
        private const val TAG = "MediaPlaybackItem"
        private const val DEFAULT_DURATION_MS = 60000L // 1 phút
        private const val PRELOAD_BEFORE_END_MS = 10000L // 10 giây
        private const val CROSSFADE_DURATION_MS = 400L // 400ms
        private const val TRANSITION_BUFFER_MS = 500L // 500ms
        
        /**
         * Factory method để tạo MediaPlaybackItem
         */
        fun create(
            media: Media,
            index: Int,
            cumulativeDurationMs: Long,
            totalPlaylistDurationMs: Long,
            preloadBeforeEndMs: Long = PRELOAD_BEFORE_END_MS
        ): MediaPlaybackItem {
            Log.d(TAG, "========== CREATE MediaPlaybackItem START ==========")
            Log.d(TAG, "[create] MediaID: ${media.mediaID}, Index: $index, Name: ${media.tenFile}")
            
            // 1. Xác định media type
            val mediaType = MediaRendererFactory.getMediaType(media)
            Log.d(TAG, "[create] MediaType determined: $mediaType")
            
            // 2. Parse duration
            val durationString = media.thoiLuongTrinhChieu ?: "00:00:05"
            val durationMs = PlaybackScheduleUtils.parseDurationString(durationString)
            val durationSeconds = (durationMs / 1000).toInt()
            val durationFormatted = PlaybackScheduleUtils.formatDurationMs(durationMs)
            Log.d(TAG, "[create] Duration parsed: $durationString → ${durationMs}ms ($durationFormatted)")
            
            // 3. Tính toán timing
            val startTimeMs = cumulativeDurationMs
            val endTimeMs = startTimeMs + durationMs
            val preloadDelayMs = maxOf(durationMs - preloadBeforeEndMs, 0L)
            val preloadStartTimeMs = startTimeMs + preloadDelayMs
            Log.d(TAG, "[create] Timing calculated:")
            Log.d(TAG, "  - Start: ${startTimeMs}ms (${startTimeMs / 1000}s)")
            Log.d(TAG, "  - End: ${endTimeMs}ms (${endTimeMs / 1000}s)")
            Log.d(TAG, "  - Preload delay: ${preloadDelayMs}ms (${preloadDelayMs / 1000}s)")
            Log.d(TAG, "  - Preload start: ${preloadStartTimeMs}ms (${preloadStartTimeMs / 1000}s)")
            
            // 4. Tính toán transition timing
            val fadeOutStartTimeMs = maxOf(endTimeMs - CROSSFADE_DURATION_MS, startTimeMs)
            val fadeOutEndTimeMs = endTimeMs
            val fadeInStartTimeMs = endTimeMs
            val fadeInEndTimeMs = fadeInStartTimeMs + CROSSFADE_DURATION_MS
            val transitionDurationMs = CROSSFADE_DURATION_MS * 2
            val shouldPreloadBeforeTransition = preloadStartTimeMs < fadeOutStartTimeMs - TRANSITION_BUFFER_MS
            Log.d(TAG, "[create] Transition timing calculated:")
            Log.d(TAG, "  - Fade out: ${fadeOutStartTimeMs}ms → ${fadeOutEndTimeMs}ms")
            Log.d(TAG, "  - Fade in: ${fadeInStartTimeMs}ms → ${fadeInEndTimeMs}ms")
            Log.d(TAG, "  - Transition duration: ${transitionDurationMs}ms")
            Log.d(TAG, "  - Should preload before transition: $shouldPreloadBeforeTransition")
            
            // 5. Tính toán index (sẽ được update sau khi có playlistSize)
            // Tạm thời dùng index + 1 và index - 1, sẽ update trong PlaybackSchedule
            val nextIndex = index + 1 // Sẽ được update với % playlistSize
            val previousIndex = index - 1 // Sẽ được update với + playlistSize
            
            // 6. Tính toán progress
            val progressPercent = if (totalPlaylistDurationMs > 0) {
                (cumulativeDurationMs.toFloat() / totalPlaylistDurationMs) * 100f
            } else {
                0f
            }
            Log.d(TAG, "[create] Progress: ${String.format("%.2f", progressPercent)}% (cumulative: ${cumulativeDurationMs}ms / total: ${totalPlaylistDurationMs}ms)")
            
            // 7. Validation (tạm thời, sẽ validate sau khi download)
            val validation = MediaValidator.validateMediaType(media)
            val isValid = validation.isValid
            val validationErrors = if (!isValid) listOf(validation.error ?: "Unknown error") else emptyList()
            val canPlay = isValid && media.trangThai == true
            Log.d(TAG, "[create] Validation: isValid=$isValid, canPlay=$canPlay, errors=$validationErrors")
            
            // 8. File info (sẽ update sau khi download)
            val localFileUri: String? = null
            val isDownloaded = false
            val fileSizeBytes: Long? = null
            val fileSizeFormatted: String? = null
            
            // 9. PDF info (sẽ update sau khi download)
            val totalPages: Int? = null
            val pageDurationMs: Long? = null
            val pageChangeIntervalMs: Long? = null
            
            val result = MediaPlaybackItem(
                originalMedia = media,
                mediaId = media.mediaID ?: 0,
                mediaName = media.tenFile ?: "",
                mediaType = mediaType,
                originalUrl = media.urlFile,
                durationString = durationString,
                durationMs = durationMs,
                durationSeconds = durationSeconds,
                durationFormatted = durationFormatted,
                startTimeMs = startTimeMs,
                endTimeMs = endTimeMs,
                preloadStartTimeMs = preloadStartTimeMs,
                preloadDelayMs = preloadDelayMs,
                fadeOutStartTimeMs = fadeOutStartTimeMs,
                fadeOutEndTimeMs = fadeOutEndTimeMs,
                fadeInStartTimeMs = fadeInStartTimeMs,
                fadeInEndTimeMs = fadeInEndTimeMs,
                transitionDurationMs = transitionDurationMs,
                shouldPreloadBeforeTransition = shouldPreloadBeforeTransition,
                index = index,
                playOrder = media.thuTu ?: (index + 1),
                nextIndex = nextIndex,
                previousIndex = previousIndex,
                localFileUri = localFileUri,
                isDownloaded = isDownloaded,
                fileSizeBytes = fileSizeBytes,
                fileSizeFormatted = fileSizeFormatted,
                totalPages = totalPages,
                pageDurationMs = pageDurationMs,
                pageChangeIntervalMs = pageChangeIntervalMs,
                isValid = isValid,
                validationErrors = validationErrors,
                canPlay = canPlay,
                progressPercent = progressPercent,
                cumulativeDurationMs = cumulativeDurationMs
            )
            
            Log.d(TAG, "[create] MediaPlaybackItem created successfully")
            Log.d(TAG, "========== CREATE MediaPlaybackItem END ==========")
            return result
        }
    }
    
    /**
     * Update local file URI sau khi download
     */
    fun updateLocalFile(localUri: String?) {
        Log.d(TAG, "[updateLocalFile] MediaID: $mediaId, localUri: $localUri")
        this.localFileUri = localUri
        this.isDownloaded = localUri != null
        Log.d(TAG, "[updateLocalFile] Updated: isDownloaded=$isDownloaded")
    }
    
    /**
     * Update file size sau khi download
     */
    fun updateFileSize(fileSizeBytes: Long?) {
        Log.d(TAG, "[updateFileSize] MediaID: $mediaId, fileSize: $fileSizeBytes bytes")
        this.fileSizeBytes = fileSizeBytes
        this.fileSizeFormatted = fileSizeBytes?.let { PlaybackScheduleUtils.formatFileSize(it) }
        Log.d(TAG, "[updateFileSize] Updated: fileSizeFormatted=$fileSizeFormatted")
    }
    
    /**
     * Update total pages cho PDF
     */
    fun updateTotalPages(totalPages: Int) {
        if (mediaType == MediaRendererFactory.MediaType.PDF) {
            Log.d(TAG, "[updateTotalPages] MediaID: $mediaId, totalPages: $totalPages")
            this.totalPages = totalPages
            recalculatePageDuration()
            Log.d(TAG, "[updateTotalPages] Updated: pageDurationMs=$pageDurationMs, pageChangeIntervalMs=$pageChangeIntervalMs")
        } else {
            Log.w(TAG, "[updateTotalPages] MediaID: $mediaId is not PDF, skipping")
        }
    }
    
    /**
     * Recalculate page duration sau khi có totalPages
     */
    private fun recalculatePageDuration() {
        if (mediaType == MediaRendererFactory.MediaType.PDF && totalPages != null && totalPages!! > 0) {
            pageDurationMs = durationMs / totalPages!!
            pageChangeIntervalMs = pageDurationMs
        }
    }
    
    /**
     * Update next/previous index khi playlist size thay đổi
     */
    @Suppress("UNUSED_PARAMETER")
    fun updateIndexes(playlistSize: Int) {
        // Note: Properties là val, cần tạo lại object hoặc dùng var
        // Tạm thời giữ nguyên, sẽ tính lại trong PlaybackSchedule
        // playlistSize will be used when implementing index updates
    }
    
    // Utility methods
    fun isPDF(): Boolean = mediaType == MediaRendererFactory.MediaType.PDF
    fun isVideo(): Boolean = mediaType == MediaRendererFactory.MediaType.VIDEO
    fun isImage(): Boolean = mediaType == MediaRendererFactory.MediaType.IMAGE
    fun isPPTX(): Boolean = mediaType == MediaRendererFactory.MediaType.PPTX
}

