package com.gosmartsignage.player.playback

import android.util.Log
import com.gosmartsignage.player.data.model.Media
import com.gosmartsignage.player.data.model.Schedule
import com.gosmartsignage.player.media.MediaRendererFactory

/**
 * Factory/Calculator để tạo PlaybackSchedule từ dữ liệu CMS
 */
object PlaybackScheduleCalculator {
    
    private const val TAG = "PlaybackScheduleCalculator"
    
    // Constants (không dùng companion object vì đây là object, không phải class)
    const val DEFAULT_PRELOAD_BEFORE_END_MS = 10000L  // 10 giây
    const val DEFAULT_DURATION_MS = 60000L            // 1 phút (nếu parse lỗi)
    const val DURATION_VALIDATION_TOLERANCE_MS = 1000L // Cho phép sai lệch 1 giây
    const val CROSSFADE_DURATION_MS = 400L            // 400ms cho fade in/out
    const val TRANSITION_BUFFER_MS = 500L              // 500ms buffer trước khi transition
    
    /**
     * Factory method chính: Tạo PlaybackSchedule từ List<Media>
     */
    fun createFromMediaList(
        mediaList: List<Media>,
        schedule: Schedule? = null,
        preloadBeforeEndMs: Long = DEFAULT_PRELOAD_BEFORE_END_MS
    ): PlaybackSchedule {
        return try {
            Log.d(TAG, "========== CREATE PlaybackSchedule START ==========")
            Log.d(TAG, "[createFromMediaList] Input: ${mediaList.size} media items")
            Log.d(TAG, "[createFromMediaList] Schedule: ${schedule?.lichPhatID} - ${schedule?.tenLichPhat}")
            Log.d(TAG, "[createFromMediaList] Preload before end: ${preloadBeforeEndMs}ms")
            
            // ✅ FIXED: Filter duplicate media (theo MediaID) để tránh video bị lặp lại
            val uniqueMediaList = mediaList.distinctBy { it.mediaID }
            if (uniqueMediaList.size < mediaList.size) {
                val duplicateCount = mediaList.size - uniqueMediaList.size
                Log.w(TAG, "[createFromMediaList] Filtered $duplicateCount duplicate media items (by MediaID)")
                Log.w(TAG, "[createFromMediaList] Original size: ${mediaList.size}, Unique size: ${uniqueMediaList.size}")
                // Log duplicate MediaIDs để debug
                val duplicateMediaIds = mediaList.groupBy { it.mediaID }
                    .filter { it.value.size > 1 }
                    .keys
                Log.w(TAG, "[createFromMediaList] Duplicate MediaIDs: $duplicateMediaIds")
            }
            
            // 1. Tính tổng duration từ unique media list
            Log.d(TAG, "[createFromMediaList] Step 1: Calculating total duration...")
            val totalDurationMs = calculateTotalDuration(uniqueMediaList)
            Log.d(TAG, "[createFromMediaList] Step 1: Total duration calculated: ${totalDurationMs}ms (${PlaybackScheduleUtils.formatDurationMs(totalDurationMs)})")
            
            // 2. Tạo MediaPlaybackItem cho mỗi unique media
            Log.d(TAG, "[createFromMediaList] Step 2: Creating MediaPlaybackItem for each unique media...")
            val playbackItems = mutableListOf<MediaPlaybackItem>()
            var cumulativeDurationMs = 0L
            
            for (i in uniqueMediaList.indices) {
                val media = uniqueMediaList[i]
                Log.d(TAG, "[createFromMediaList] Step 2.${i + 1}: Processing media[$i]: MediaID=${media.mediaID}, Name=${media.tenFile}")
                val item = MediaPlaybackItem.create(
                    media = media,
                    index = i,
                    cumulativeDurationMs = cumulativeDurationMs,
                    totalPlaylistDurationMs = totalDurationMs,
                    preloadBeforeEndMs = preloadBeforeEndMs
                )
                playbackItems.add(item)
                
                // Update cumulative duration cho media tiếp theo
                cumulativeDurationMs += item.durationMs
                Log.d(TAG, "[createFromMediaList] Step 2.${i + 1}: Cumulative duration updated: ${cumulativeDurationMs}ms")
            }
            Log.d(TAG, "[createFromMediaList] Step 2: Created ${playbackItems.size} MediaPlaybackItems")
            
            // 3. Note: nextIndex và previousIndex trong MediaPlaybackItem là tạm thời
            // Sẽ tính lại trong PlaybackSchedule.getNextMedia() và getPreviousMedia()
            Log.d(TAG, "[createFromMediaList] Step 3: Note: nextIndex/previousIndex will be calculated in PlaybackSchedule.getNextMedia()")
            
            // 4. Tạo PlaybackSchedule
            Log.d(TAG, "[createFromMediaList] Step 4: Creating PlaybackSchedule object...")
            val playbackSchedule = PlaybackSchedule.create(
                playbackItems = playbackItems,
                originalMediaList = uniqueMediaList, // ✅ FIXED: Dùng uniqueMediaList thay vì mediaList
                schedule = schedule,
                totalDurationMs = totalDurationMs,
                preloadBeforeEndMs = preloadBeforeEndMs
            )
            
            Log.d(TAG, "[createFromMediaList] Step 4: PlaybackSchedule created successfully")
            Log.d(TAG, "[createFromMediaList] Summary:")
            Log.d(TAG, "  - Total media: ${playbackSchedule.totalMediaCount}")
            Log.d(TAG, "  - Total duration: ${playbackSchedule.totalDurationFormatted}")
            Log.d(TAG, "  - Valid media: ${playbackSchedule.validMediaCount}")
            Log.d(TAG, "  - Invalid media: ${playbackSchedule.invalidMediaCount}")
            Log.d(TAG, "  - Duration match with server: ${playbackSchedule.durationMatch}")
            Log.d(TAG, "  - Is valid: ${playbackSchedule.isValid}")
            if (playbackSchedule.validationErrors.isNotEmpty()) {
                Log.w(TAG, "  - Validation errors: ${playbackSchedule.validationErrors}")
            }
            Log.d(TAG, "========== CREATE PlaybackSchedule END ==========")
            
            return playbackSchedule
        } catch (e: Exception) {
            Log.e(TAG, "========== ERROR CREATING PlaybackSchedule ==========")
            Log.e(TAG, "[createFromMediaList] Error: ${e.message}", e)
            e.printStackTrace()
            // Return PlaybackSchedule với errors
            val errorSchedule = PlaybackSchedule.create(
                playbackItems = emptyList(),
                originalMediaList = mediaList,
                schedule = schedule,
                totalDurationMs = 0L,
                preloadBeforeEndMs = preloadBeforeEndMs,
                validationErrors = listOf("Error creating schedule: ${e.message}")
            )
            Log.e(TAG, "========== ERROR PlaybackSchedule END ==========")
            return errorSchedule
        }
    }
    
    /**
     * Factory từ Schedule
     */
    fun createFromSchedule(
        schedule: Schedule,
        preloadBeforeEndMs: Long = DEFAULT_PRELOAD_BEFORE_END_MS
    ): PlaybackSchedule {
        val mediaList = schedule.listMedia ?: emptyList()
        return createFromMediaList(mediaList, schedule, preloadBeforeEndMs)
    }
    
    /**
     * Factory từ List<Schedule>
     */
    fun createFromScheduleList(
        scheduleList: List<Schedule>,
        preloadBeforeEndMs: Long = DEFAULT_PRELOAD_BEFORE_END_MS
    ): PlaybackSchedule {
        // Aggregate media từ tất cả schedules
        val allMediaList = scheduleList.flatMap { it.listMedia ?: emptyList() }
        // Dùng schedule đầu tiên làm reference
        val firstSchedule = scheduleList.firstOrNull()
        return createFromMediaList(allMediaList, firstSchedule, preloadBeforeEndMs)
    }
    
    /**
     * Parse duration string (HH:mm:ss) sang milliseconds
     */
    fun parseDuration(durationStr: String): Long {
        return PlaybackScheduleUtils.parseDurationString(durationStr)
    }
    
    /**
     * Format duration (milliseconds) sang string
     */
    fun formatDuration(durationMs: Long): String {
        return PlaybackScheduleUtils.formatDurationMs(durationMs)
    }
    
    /**
     * Calculate total duration từ List<Media>
     */
    fun calculateTotalDuration(mediaList: List<Media>): Long {
        var totalMs = 0L
        for (media in mediaList) {
            val durationStr = media.thoiLuongTrinhChieu ?: "00:00:05"
            val durationMs = parseDuration(durationStr)
            totalMs += durationMs
        }
        return totalMs
    }
    
    /**
     * Validate duration với server
     */
    fun validateDuration(
        calculatedMs: Long,
        serverMs: Long?,
        toleranceMs: Long = DURATION_VALIDATION_TOLERANCE_MS
    ): Boolean {
        if (serverMs == null) return true // Không có server duration để validate
        
        val difference = kotlin.math.abs(calculatedMs - serverMs)
        return difference <= toleranceMs
    }
    
    /**
     * Determine media type (dùng MediaRendererFactory)
     */
    fun determineMediaType(media: Media): MediaRendererFactory.MediaType {
        return MediaRendererFactory.getMediaType(media)
    }
    
    /**
     * Normalize URL
     */
    fun normalizeUrl(url: String?): String? {
        return PlaybackScheduleUtils.normalizeUrl(url)
    }
    
    /**
     * Extract filename từ URL
     */
    fun extractFileName(url: String?): String? {
        return PlaybackScheduleUtils.extractFileName(url)
    }
    
    /**
     * Format file size
     */
    fun formatFileSize(bytes: Long): String {
        return PlaybackScheduleUtils.formatFileSize(bytes)
    }
}

