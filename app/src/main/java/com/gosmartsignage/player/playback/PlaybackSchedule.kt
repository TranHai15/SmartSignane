package com.gosmartsignage.player.playback

import android.util.Log
import com.gosmartsignage.player.data.model.Media
import com.gosmartsignage.player.data.model.Schedule
import com.gosmartsignage.player.media.MediaRendererFactory
import com.gosmartsignage.player.playback.PlaybackScheduleCalculator.DURATION_VALIDATION_TOLERANCE_MS

/**
 * Lưu trữ thông tin tính toán cho toàn bộ schedule/playlist
 */
class PlaybackSchedule private constructor(
    val originalSchedule: Schedule?,
    val scheduleId: Int?,
    val scheduleName: String?,
    val originalMediaList: List<Media>,
    
    val playbackItems: List<MediaPlaybackItem>,
    val totalMediaCount: Int,
    val totalDurationMs: Long,
    val totalDurationSeconds: Int,
    val totalDurationFormatted: String,
    
    val isValid: Boolean,
    val validationErrors: List<String>,
    val validMediaCount: Int,
    val invalidMediaCount: Int,
    
    val serverTotalDurationMs: Long?,
    val serverTotalDurationString: String?,
    val durationMatch: Boolean,
    val durationDifferenceMs: Long,
    
    val startTime: Long,
    val endTime: Long,
    val estimatedEndTime: Long,
    
    val preloadBeforeEndMs: Long,
    val preloadTimings: Map<Int, Long>,
    
    val crossfadeDurationMs: Long,
    val fadeOutTimings: Map<Int, Long>,
    val fadeInTimings: Map<Int, Long>,
    val transitionReadyTimeMs: Map<Int, Long>,
    
    var currentIndex: Int,
    var currentMedia: MediaPlaybackItem?,  // FIXED: Changed to var để có thể update
    var playedMediaCount: Int,
    var remainingMediaCount: Int,
    var progressPercent: Float
) {
    
    companion object {
        private const val TAG = "PlaybackSchedule"
        
        /**
         * Factory method để tạo PlaybackSchedule
         */
        fun create(
            playbackItems: List<MediaPlaybackItem>,
            originalMediaList: List<Media>,
            schedule: Schedule? = null,
            totalDurationMs: Long,
            preloadBeforeEndMs: Long = 10000L,
            validationErrors: List<String> = emptyList()
        ): PlaybackSchedule {
            Log.d(TAG, "========== CREATE PlaybackSchedule.create() START ==========")
            Log.d(TAG, "[create] Input: ${playbackItems.size} playbackItems, ${originalMediaList.size} originalMedia")
            Log.d(TAG, "[create] Schedule: ${schedule?.lichPhatID} - ${schedule?.tenLichPhat}")
            Log.d(TAG, "[create] Total duration: ${totalDurationMs}ms")
            
            val playlistSize = playbackItems.size
            Log.d(TAG, "[create] Playlist size: $playlistSize")
            
            // Update next/previous index cho tất cả items với playlistSize thực tế
            val updatedItems = playbackItems.mapIndexed { index, item ->
                // Tạo lại item với indexes đúng (vì properties là val, cần tạo lại)
                // Tạm thời giữ nguyên, sẽ fix bằng cách tính lại trong getNextMedia/getPreviousMedia
                item
            }
            
            // Tính toán validation
            Log.d(TAG, "[create] Step 1: Calculating validation...")
            val validItems = updatedItems.filter { it.isValid }
            val invalidItems = updatedItems.filter { !it.isValid }
            val isValid = validationErrors.isEmpty() && invalidItems.isEmpty()
            val allValidationErrors = validationErrors + invalidItems.flatMap { it.validationErrors }
            Log.d(TAG, "[create] Step 1: Valid items: ${validItems.size}, Invalid items: ${invalidItems.size}, Is valid: $isValid")
            if (allValidationErrors.isNotEmpty()) {
                Log.w(TAG, "[create] Step 1: Validation errors: $allValidationErrors")
            }
            
            // Tính toán server duration
            Log.d(TAG, "[create] Step 2: Validating duration with server...")
            val serverTotalDurationString = schedule?.tongThoiLuongPhat
            val serverTotalDurationMs = serverTotalDurationString?.let {
                PlaybackScheduleUtils.parseDurationString(it)
            }
            Log.d(TAG, "[create] Step 2: Server duration: $serverTotalDurationString → ${serverTotalDurationMs}ms")
            
            // Validate duration với server
            val durationMatch = if (serverTotalDurationMs != null) {
                PlaybackScheduleCalculator.validateDuration(
                    totalDurationMs,
                    serverTotalDurationMs,
                    DURATION_VALIDATION_TOLERANCE_MS
                )
            } else {
                true // Không có server duration để validate
            }
            
            val durationDifferenceMs = if (serverTotalDurationMs != null) {
                kotlin.math.abs(totalDurationMs - serverTotalDurationMs)
            } else {
                0L
            }
            Log.d(TAG, "[create] Step 2: Duration match: $durationMatch, Difference: ${durationDifferenceMs}ms")
            
            // Tính toán timings
            Log.d(TAG, "[create] Step 3: Calculating timings...")
            val preloadTimings = updatedItems.associate { it.index to it.preloadStartTimeMs }
            val fadeOutTimings = updatedItems.associate { it.index to it.fadeOutStartTimeMs }
            val fadeInTimings = updatedItems.associate { it.index to it.fadeInStartTimeMs }
            val transitionReadyTimeMs = updatedItems.associate { 
                it.index to (it.fadeOutStartTimeMs - 500L) // Buffer 500ms
            }
            Log.d(TAG, "[create] Step 3: Preload timings: ${preloadTimings.size} items")
            Log.d(TAG, "[create] Step 3: Fade out timings: ${fadeOutTimings.size} items")
            Log.d(TAG, "[create] Step 3: Fade in timings: ${fadeInTimings.size} items")
            
            // Tính toán progress
            Log.d(TAG, "[create] Step 4: Calculating progress...")
            val currentIndex = 0
            val currentMedia = updatedItems.firstOrNull()
            val playedMediaCount = 0
            val remainingMediaCount = playlistSize
            Log.d(TAG, "[create] Step 4: Initial progress: currentIndex=$currentIndex, played=$playedMediaCount, remaining=$remainingMediaCount")
            
            // Start time (timestamp hiện tại)
            val startTime = System.currentTimeMillis()
            val estimatedEndTime = startTime + totalDurationMs
            Log.d(TAG, "[create] Step 5: Start time: $startTime, Estimated end time: $estimatedEndTime")
            
            val result = PlaybackSchedule(
                originalSchedule = schedule,
                scheduleId = schedule?.lichPhatID,
                scheduleName = schedule?.tenLichPhat,
                originalMediaList = originalMediaList,
                playbackItems = updatedItems,
                totalMediaCount = playlistSize,
                totalDurationMs = totalDurationMs,
                totalDurationSeconds = (totalDurationMs / 1000).toInt(),
                totalDurationFormatted = PlaybackScheduleUtils.formatDurationMs(totalDurationMs),
                isValid = isValid,
                validationErrors = allValidationErrors,
                validMediaCount = validItems.size,
                invalidMediaCount = invalidItems.size,
                serverTotalDurationMs = serverTotalDurationMs,
                serverTotalDurationString = serverTotalDurationString,
                durationMatch = durationMatch,
                durationDifferenceMs = durationDifferenceMs,
                startTime = startTime,
                endTime = estimatedEndTime,
                estimatedEndTime = estimatedEndTime,
                preloadBeforeEndMs = preloadBeforeEndMs,
                preloadTimings = preloadTimings,
                crossfadeDurationMs = 400L,
                fadeOutTimings = fadeOutTimings,
                fadeInTimings = fadeInTimings,
                transitionReadyTimeMs = transitionReadyTimeMs,
                currentIndex = currentIndex,
                currentMedia = currentMedia,
                playedMediaCount = playedMediaCount,
                remainingMediaCount = remainingMediaCount,
                progressPercent = 0f
            )
            
            Log.d(TAG, "[create] PlaybackSchedule object created successfully")
            Log.d(TAG, "========== CREATE PlaybackSchedule.create() END ==========")
            return result
        }
    }
    
    /**
     * Get MediaPlaybackItem by index
     */
    fun getMediaByIndex(index: Int): MediaPlaybackItem? {
        val item = playbackItems.getOrNull(index)
        if (item == null) {
            Log.w(TAG, "[getMediaByIndex] Index $index out of range (0..${totalMediaCount - 1})")
        }
        return item
    }
    
    /**
     * Get next media (với loop vô hạn)
     */
    fun getNextMedia(currentIndex: Int): MediaPlaybackItem? {
        val nextIndex = (currentIndex + 1) % totalMediaCount
        Log.d(TAG, "[getNextMedia] Current: $currentIndex → Next: $nextIndex (loop: ${currentIndex + 1} % $totalMediaCount)")
        return getMediaByIndex(nextIndex)
    }
    
    /**
     * Get previous media (với loop vô hạn)
     */
    fun getPreviousMedia(currentIndex: Int): MediaPlaybackItem? {
        val previousIndex = (currentIndex - 1 + totalMediaCount) % totalMediaCount
        Log.d(TAG, "[getPreviousMedia] Current: $currentIndex → Previous: $previousIndex (loop: ${currentIndex - 1 + totalMediaCount} % $totalMediaCount)")
        return getMediaByIndex(previousIndex)
    }
    
    /**
     * Get media by ID
     */
    fun getMediaById(mediaId: Int): MediaPlaybackItem? {
        val item = playbackItems.find { it.mediaId == mediaId }
        if (item == null) {
            Log.w(TAG, "[getMediaById] MediaID $mediaId not found")
        }
        return item
    }
    
    /**
     * Update progress khi play
     */
    fun updateProgress(currentIndex: Int) {
        val oldIndex = this.currentIndex
        val oldProgress = this.progressPercent
        
        this.currentIndex = currentIndex
        this.currentMedia = getMediaByIndex(currentIndex)
        this.playedMediaCount = currentIndex + 1
        this.remainingMediaCount = totalMediaCount - playedMediaCount
        
        val currentItem = getMediaByIndex(currentIndex)
        if (currentItem != null && totalDurationMs > 0) {
            this.progressPercent = (currentItem.cumulativeDurationMs.toFloat() / totalDurationMs) * 100f
        }
        
        Log.d(TAG, "[updateProgress] Index: $oldIndex → $currentIndex, Progress: ${String.format("%.2f", oldProgress)}% → ${String.format("%.2f", progressPercent)}%")
    }
    
    /**
     * Get progress percent cho index
     */
    fun getProgressPercent(index: Int): Float {
        val item = getMediaByIndex(index) ?: return 0f
        return if (totalDurationMs > 0) {
            (item.cumulativeDurationMs.toFloat() / totalDurationMs) * 100f
        } else {
            0f
        }
    }
    
    /**
     * Get remaining duration từ index hiện tại
     */
    fun getRemainingDurationMs(currentIndex: Int): Long {
        val item = getMediaByIndex(currentIndex) ?: return 0L
        return totalDurationMs - item.cumulativeDurationMs
    }
    
    /**
     * Get media type count
     */
    fun getMediaTypeCount(mediaType: MediaRendererFactory.MediaType): Int {
        return playbackItems.count { it.mediaType == mediaType }
    }
    
    /**
     * Get total file size (bytes)
     */
    fun getTotalFileSizeBytes(): Long {
        return playbackItems.sumOf { it.fileSizeBytes ?: 0L }
    }
    
    /**
     * Get total file size formatted
     */
    fun getTotalFileSizeFormatted(): String {
        return PlaybackScheduleUtils.formatFileSize(getTotalFileSizeBytes())
    }
    
    // Utility methods
    fun hasPDF(): Boolean = playbackItems.any { it.isPDF() }
    fun hasVideo(): Boolean = playbackItems.any { it.isVideo() }
    fun hasImage(): Boolean = playbackItems.any { it.isImage() }
    fun hasPPTX(): Boolean = playbackItems.any { it.isPPTX() }
}

