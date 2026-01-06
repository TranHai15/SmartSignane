package com.gosmartsignage.player.media

import android.util.Log
import android.view.ViewGroup
import androidx.media3.ui.PlayerView
import com.gosmartsignage.player.data.model.Media
import com.gosmartsignage.player.utils.FileUtils.getUrlFromFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Video Renderer - Render video bằng ExoPlayer
 */
class VideoRenderer(private val context: android.content.Context) : MediaRenderer {

    private var exoPlayerManager: ExoPlayerManager? = null
    private var currentPlayerView: PlayerView? = null
    private var currentContainer: ViewGroup? = null

    companion object {
        private const val TAG = "VideoRenderer"
    }

    override fun render(container: ViewGroup, media: Media) {
        Log.d(TAG, "========== VIDEO RENDER START ==========")
        Log.d(TAG, "[render] Media URL: ${media.urlFile}")
        Log.d(TAG, "[render] Container child count BEFORE: ${container.childCount}")
        Log.d(TAG, "[render] Container visibility: ${container.visibility}")
        
        currentContainer = container
        
        // Release player cũ nếu có
        Log.d(TAG, "[render] Releasing old player...")
        release()
        
        // Tạo ExoPlayerManager mới
        Log.d(TAG, "[render] Creating ExoPlayerManager...")
        exoPlayerManager = ExoPlayerManager(context)
        exoPlayerManager!!.createPlayer()
        
        // Tạo PlayerView
        Log.d(TAG, "[render] Creating PlayerView...")
        val playerView = PlayerView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            useController = false // Ẩn controls
        }
        
        Log.d(TAG, "[render] Removing old views and adding PlayerView...")
        container.removeAllViews()
        container.addView(playerView)
        Log.d(TAG, "[render] Container child count AFTER addView: ${container.childCount}")
        
        exoPlayerManager!!.attachToView(playerView)
        currentPlayerView = playerView
        
        // Load và play video
        val filePath = getUrlFromFile(context, media.urlFile ?: "")
        if (filePath.isNotBlank()) {
            Log.d(TAG, "[render] Loading video from: $filePath")
            exoPlayerManager!!.loadVideo(filePath)
            exoPlayerManager!!.play()
            Log.d(TAG, "[render] Video load and play request sent")
            Log.d(TAG, "========== VIDEO RENDER COMPLETE ==========")
        } else {
            Log.e(TAG, "[render] ERROR: File path is blank for: ${media.urlFile}")
            Log.d(TAG, "========== VIDEO RENDER FAILED ==========")
        }
    }

    override suspend fun preload(media: Media): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                val filePath = getUrlFromFile(context, media.urlFile ?: "")
                
                if (filePath.isBlank()) {
                    Log.e(TAG, "File path is blank for preload: ${media.urlFile}")
                    return@withContext false
                }
                
                // Preload video (tải vài MB đầu)
                val tempManager = ExoPlayerManager(context)
                tempManager.preloadVideo(filePath)
                
                Log.d(TAG, "Video preloaded: ${media.urlFile}")
                true
            } catch (e: Exception) {
                Log.e(TAG, "Error preloading video: ${e.message}", e)
                false
            }
        }
    }

    override fun release() {
        Log.d(TAG, "========== VIDEO RELEASE START ==========")
        Log.d(TAG, "[release] Container child count BEFORE release: ${currentContainer?.childCount ?: 0}")
        Log.d(TAG, "[release] Container reference: ${currentContainer?.javaClass?.simpleName}")
        
        exoPlayerManager?.releasePlayer()
        exoPlayerManager = null
        currentPlayerView = null
        
        // FIXED: Smart cast - lưu currentContainer vào biến local để tránh lỗi smart cast
        val container = currentContainer
        if (container != null) {
            Log.d(TAG, "[release] Removing all views from container (child count: ${container.childCount})...")
            container.removeAllViews()
            Log.d(TAG, "[release] Container child count AFTER removeAllViews: ${container.childCount}")
        } else {
            Log.w(TAG, "[release] WARNING: currentContainer is null, cannot remove views")
        }
        
        currentContainer = null
        Log.d(TAG, "========== VIDEO RELEASE COMPLETE ==========")
    }

    override fun pause() {
        exoPlayerManager?.pause()
    }

    override fun resume() {
        exoPlayerManager?.play()
    }

    override fun setVolume(volume: Float) {
        exoPlayerManager?.setVolume(volume)
    }
}

