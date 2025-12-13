package com.gosmartsignage.player.ui.transition

import android.view.animation.AccelerateDecelerateInterpolator
import android.transition.AutoTransition
import android.transition.TransitionManager
import android.util.Log
import android.view.View
import android.view.ViewGroup

/**
 * Crossfade Transition Manager - Quản lý transition mượt mà giữa 2 container
 */
object CrossfadeTransitionManager {

    private const val TAG = "CrossfadeTransition"
    private const val DEFAULT_DURATION = 400L // milliseconds

    /**
     * Thực hiện crossfade transition giữa 2 container
     * @param rootLayout Root layout chứa cả 2 container
     * @param currentContainer Container đang hiển thị
     * @param nextContainer Container sẽ hiển thị (đã preload)
     * @param duration Thời gian transition (ms)
     */
    fun startCrossfade(
        rootLayout: ViewGroup,
        currentContainer: ViewGroup,
        nextContainer: ViewGroup,
        duration: Long = DEFAULT_DURATION
    ) {
        Log.d(TAG, "========== CROSSFADE TRANSITION START ==========")
        Log.d(TAG, "[startCrossfade] Duration: ${duration}ms")
        Log.d(TAG, "[startCrossfade] Current container visibility BEFORE: ${currentContainer.visibility}")
        Log.d(TAG, "[startCrossfade] Next container visibility BEFORE: ${nextContainer.visibility}")
        Log.d(TAG, "[startCrossfade] Current container child count: ${currentContainer.childCount}")
        Log.d(TAG, "[startCrossfade] Next container child count: ${nextContainer.childCount}")
        
        try {
            // Tạo AutoTransition với duration và interpolator
            Log.d(TAG, "[startCrossfade] Creating AutoTransition...")
            val transition = AutoTransition().apply {
                this.duration = duration
                interpolator = AccelerateDecelerateInterpolator()
            }
            Log.d(TAG, "[startCrossfade] AutoTransition created")

            // Bắt đầu transition
            Log.d(TAG, "[startCrossfade] Beginning delayed transition...")
            TransitionManager.beginDelayedTransition(rootLayout, transition)
            Log.d(TAG, "[startCrossfade] Delayed transition begun")

            // Ẩn container hiện tại
            Log.d(TAG, "[startCrossfade] Setting current container to GONE...")
            currentContainer.visibility = View.GONE
            Log.d(TAG, "[startCrossfade] Current container set to GONE")
            
            // Hiện container tiếp theo
            Log.d(TAG, "[startCrossfade] Setting next container to VISIBLE...")
            nextContainer.visibility = View.VISIBLE
            Log.d(TAG, "[startCrossfade] Next container set to VISIBLE")
            
            Log.d(TAG, "[startCrossfade] Current container visibility AFTER: ${currentContainer.visibility}")
            Log.d(TAG, "[startCrossfade] Next container visibility AFTER: ${nextContainer.visibility}")
            Log.d(TAG, "========== CROSSFADE TRANSITION END ==========")
        } catch (e: Exception) {
            Log.e(TAG, "[startCrossfade] ERROR starting crossfade: ${e.message}", e)
            e.printStackTrace()
            // Fallback: không dùng transition
            Log.w(TAG, "[startCrossfade] Using fallback (no transition)...")
            currentContainer.visibility = View.GONE
            nextContainer.visibility = View.VISIBLE
            Log.d(TAG, "[startCrossfade] Fallback applied")
        }
    }

    /**
     * Swap 2 containers (đổi chỗ reference)
     * Sau khi swap, currentContainer sẽ trở thành nextContainer và ngược lại
     */
    fun swapContainers(
        currentContainer: ViewGroup,
        nextContainer: ViewGroup
    ) {
        Log.d(TAG, "========== SWAP CONTAINERS START ==========")
        Log.d(TAG, "[swapContainers] Current container visibility BEFORE: ${currentContainer.visibility}")
        Log.d(TAG, "[swapContainers] Next container visibility BEFORE: ${nextContainer.visibility}")
        Log.d(TAG, "[swapContainers] Current container child count: ${currentContainer.childCount}")
        Log.d(TAG, "[swapContainers] Next container child count: ${nextContainer.childCount}")
        
        // Swap visibility
        val currentVisibility = currentContainer.visibility
        currentContainer.visibility = nextContainer.visibility
        nextContainer.visibility = currentVisibility

        Log.d(TAG, "[swapContainers] Current container visibility AFTER: ${currentContainer.visibility}")
        Log.d(TAG, "[swapContainers] Next container visibility AFTER: ${nextContainer.visibility}")
        Log.d(TAG, "========== SWAP CONTAINERS END ==========")
    }
}

