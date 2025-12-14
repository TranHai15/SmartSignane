package com.gosmartsignage.player.playback

import android.util.Log
import java.time.LocalTime

/**
 * Utility functions cho PlaybackSchedule
 */
object PlaybackScheduleUtils {
    
    private const val TAG = "PlaybackScheduleUtils"
    
    /**
     * Parse duration string (HH:mm:ss) sang milliseconds
     */
    fun parseDurationString(durationStr: String): Long {
        return try {
            Log.d(TAG, "[parseDurationString] Parsing: $durationStr")
            val localTime = LocalTime.parse(durationStr)
            val hours = localTime.hour
            val minutes = localTime.minute
            val seconds = localTime.second
            val milliseconds = (hours * 3600 + minutes * 60 + seconds) * 1000L
            Log.d(TAG, "[parseDurationString] Parsed: $hours:$minutes:$seconds → ${milliseconds}ms")
            milliseconds
        } catch (e: Exception) {
            Log.e(TAG, "[parseDurationString] Error parsing duration: $durationStr", e)
            Log.w(TAG, "[parseDurationString] Using default: 5000ms (5 seconds)")
            5000L // Default 5 giây nếu parse lỗi
        }
    }
    
    /**
     * Format duration (milliseconds) sang string "X phút Y giây"
     */
    fun formatDurationMs(durationMs: Long): String {
        val totalSeconds = (durationMs / 1000).toInt()
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        
        return when {
            hours > 0 -> "${hours} giờ ${minutes} phút ${seconds} giây"
            minutes > 0 -> "${minutes} phút ${seconds} giây"
            else -> "${seconds} giây"
        }
    }
    
    /**
     * Format file size (bytes) sang string "X MB" hoặc "X KB"
     */
    fun formatFileSize(bytes: Long): String {
        return when {
            bytes >= 1024 * 1024 -> {
                val mb = bytes / (1024.0 * 1024.0)
                String.format("%.2f MB", mb)
            }
            bytes >= 1024 -> {
                val kb = bytes / 1024.0
                String.format("%.2f KB", kb)
            }
            else -> "$bytes bytes"
        }
    }
    
    /**
     * Normalize URL: replace backslash với forward slash
     */
    fun normalizeUrl(url: String?): String? {
        return url?.replace("\\", "/")
    }
    
    /**
     * Extract filename từ URL
     */
    fun extractFileName(url: String?): String? {
        if (url.isNullOrBlank()) return null
        
        val normalizedUrl = normalizeUrl(url) ?: return null
        return normalizedUrl.substringAfterLast("/")
    }
}

