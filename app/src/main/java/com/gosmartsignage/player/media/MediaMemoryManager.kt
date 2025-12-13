package com.gosmartsignage.player.media

import android.app.ActivityManager
import android.content.Context
import android.util.Log
import com.gosmartsignage.player.MainApplication

/**
 * Media Memory Manager - Quản lý memory để tránh OOM
 */
object MediaMemoryManager {

    private const val TAG = "MediaMemoryManager"
    private const val MEMORY_THRESHOLD_PERCENT = 0.8 // 80% memory usage

    /**
     * Kiểm tra memory có đủ không
     */
    fun hasEnoughMemory(context: Context = MainApplication.getApplicationContext()): Boolean {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memInfo)

        val availableMemory = memInfo.availMem
        val totalMemory = memInfo.totalMem
        val usedMemory = totalMemory - availableMemory
        val usagePercent = usedMemory.toFloat() / totalMemory.toFloat()

        Log.d(TAG, "Memory usage: ${(usagePercent * 100).toInt()}%")

        return usagePercent < MEMORY_THRESHOLD_PERCENT
    }

    /**
     * Get available memory (MB)
     */
    fun getAvailableMemoryMB(context: Context = MainApplication.getApplicationContext()): Long {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memInfo)
        return memInfo.availMem / (1024 * 1024) // Convert to MB
    }

    /**
     * Get total memory (MB)
     */
    fun getTotalMemoryMB(context: Context = MainApplication.getApplicationContext()): Long {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memInfo)
        return memInfo.totalMem / (1024 * 1024) // Convert to MB
    }

    /**
     * Kiểm tra có nên preload không (dựa trên memory)
     */
    fun shouldPreload(context: Context = MainApplication.getApplicationContext()): Boolean {
        val hasMemory = hasEnoughMemory(context)
        val availableMB = getAvailableMemoryMB(context)
        
        // Cần ít nhất 100MB để preload
        val shouldPreload = hasMemory && availableMB > 100
        
        if (!shouldPreload) {
            Log.w(TAG, "Not enough memory to preload. Available: ${availableMB}MB")
        }
        
        return shouldPreload
    }

    /**
     * Force GC nếu memory thấp
     */
    fun forceGCIfNeeded(context: Context = MainApplication.getApplicationContext()) {
        if (!hasEnoughMemory(context)) {
            Log.w(TAG, "Memory low, forcing GC...")
            System.gc()
            System.runFinalization()
            System.gc()
        }
    }
}

