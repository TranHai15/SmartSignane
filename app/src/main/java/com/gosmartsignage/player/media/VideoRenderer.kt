package com.gosmartsignage.player.media

import android.net.Uri
import android.util.Log
import android.view.ViewGroup
import com.gosmartsignage.player.data.model.Media
import com.gosmartsignage.player.ui.MyVideoView
import com.gosmartsignage.player.utils.FileUtils.getUrlFromFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Video Renderer - Render video bằng MyVideoView (giống code cũ)
 */
class VideoRenderer(private val context: android.content.Context) : MediaRenderer {

    private var currentVideoView: MyVideoView? = null
    private var currentContainer: ViewGroup? = null
    private var onVideoCompletionListener: (() -> Unit)? = null
    private var videoCompletionDeferred: kotlinx.coroutines.CompletableDeferred<Unit>? = null

    companion object {
        private const val TAG = "VideoRenderer"
    }
    
    /**
     * Set completion listener để transition ngay khi video hết (giống code cũ)
     */
    fun setOnVideoCompletionListener(listener: () -> Unit) {
        this.onVideoCompletionListener = listener
        // Update listener cho videoView hiện tại nếu có
        currentVideoView?.setOnCompletionListener {
            Log.d(TAG, "[setOnVideoCompletionListener] Video completion detected")
            listener()
        }
    }
    
    /**
     * Set completion deferred để transition ngay khi video hết (BEST solution)
     * Set TRƯỚC KHI start video để đảm bảo không bị miss completion event
     */
    fun setVideoCompletionDeferred(deferred: kotlinx.coroutines.CompletableDeferred<Unit>) {
        this.videoCompletionDeferred = deferred
        // Update listener cho videoView hiện tại nếu có
        currentVideoView?.setOnCompletionListener {
            Log.d(TAG, "[setVideoCompletionDeferred] Video completion detected")
            if (!deferred.isCompleted) {
                deferred.complete(Unit)
            }
        }
    }

    override fun render(container: ViewGroup, media: Media) {
        Log.d(TAG, "========== VIDEO RENDER START ==========")
        Log.d(TAG, "[render] Media URL: ${media.urlFile}")
        Log.d(TAG, "[render] Container child count BEFORE: ${container.childCount}")
        Log.d(TAG, "[render] Container visibility: ${container.visibility}")
        
        currentContainer = container
        
        // ✅ FIXED: Release player cũ TRƯỚC KHI tạo mới (đảm bảo chỉ có 1 instance)
        // Lưu videoView cũ để release đúng cách
        val oldVideoView = currentVideoView
        if (oldVideoView != null) {
            Log.d(TAG, "[render] Releasing old player BEFORE creating new one...")
            // ✅ Pause nếu đang playing (trước khi stop để tránh audio I/O error)
            if (oldVideoView.isPlaying()) {
                Log.d(TAG, "[render] Old video is playing, pausing first...")
                oldVideoView.pause()
            }
            // ✅ Stop playback
            oldVideoView.stopPlayback()
            Log.d(TAG, "[render] Old video stopped")
        }
        
        // Clear references (listener sẽ được set lại khi tạo videoView mới)
        currentVideoView = null
        videoCompletionDeferred = null
        onVideoCompletionListener = null
        
        // Tạo MyVideoView mới (giống code cũ)
        Log.d(TAG, "[render] Creating MyVideoView...")
        val videoView = MyVideoView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
        
        Log.d(TAG, "[render] Removing old views and adding MyVideoView...")
        container.removeAllViews()
        container.addView(videoView)
        Log.d(TAG, "[render] Container child count AFTER addView: ${container.childCount}")
        
        currentVideoView = videoView
        
        // Load video (giống code cũ: chỉ setVideoURI, KHÔNG start ngay)
        val mediaFile = getUrlFromFile(context, media.urlFile ?: "")
        if (mediaFile.isNotBlank()) {
            Log.d(TAG, "[render] Loading video from: $mediaFile")
            // Giống code cũ: videoView.setVideoURI(Uri.parse(mediaFile)) - CHỈ set URI, KHÔNG start
            videoView.setVideoURI(Uri.parse(mediaFile))
            
            // ✅ FIXED: Set completion listener (ưu tiên deferred, fallback về listener)
            videoView.setOnCompletionListener {
                Log.d(TAG, "[render] Video completion detected - calling completion handler")
                // ✅ Ưu tiên: Complete deferred nếu có
                videoCompletionDeferred?.let { deferred ->
                    if (!deferred.isCompleted) {
                        Log.d(TAG, "[render] Completing videoCompletionDeferred")
                        deferred.complete(Unit)
                    }
                } ?: run {
                    // ✅ Fallback: Call listener nếu không có deferred
                    onVideoCompletionListener?.invoke()
                }
            }
            
            // NOTE: KHÔNG gọi start() ở đây - sẽ được gọi sau khi video prepared (qua resume() method)
            Log.d(TAG, "[render] Video URI set, completion listener set, waiting for start() call")
            Log.d(TAG, "========== VIDEO RENDER COMPLETE ==========")
        } else {
            Log.e(TAG, "[render] ERROR: File path is blank for: ${media.urlFile}")
            Log.d(TAG, "========== VIDEO RENDER FAILED ==========")
        }
    }

    override suspend fun preload(media: Media): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                val mediaFile = getUrlFromFile(context, media.urlFile ?: "")
                
                if (mediaFile.isBlank()) {
                    Log.e(TAG, "File path is blank for preload: ${media.urlFile}")
                    return@withContext false
                }
                
                // Preload video (code cũ không có preload riêng, chỉ download file)
                // File đã được download trước đó, nên chỉ cần return true
                Log.d(TAG, "Video preloaded (file already downloaded): ${media.urlFile}")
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
        
        // Clear completion deferred và listener (listener sẽ không được gọi nữa sau khi stop)
        videoCompletionDeferred = null
        onVideoCompletionListener = null
        
        // ✅ FIXED: Pause video TRƯỚC KHI stopPlayback() để tránh audio I/O error
        currentVideoView?.let { videoView ->
            if (videoView.isPlaying()) {
                Log.d(TAG, "[release] Video is playing, pausing first to avoid audio I/O error...")
                videoView.pause() // ✅ Pause trước để cleanup audio track đúng cách
            }
            // ✅ Stop playback sau khi pause (hoặc nếu không playing)
            videoView.stopPlayback()
            Log.d(TAG, "[release] Video stopped and released")
        }
        
        currentVideoView = null
        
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
        // Giống code cũ: videoView.pause()
        currentVideoView?.pause()
    }

    override fun resume() {
        // Giống code cũ: videoView.resume() hoặc start() nếu chưa playing
        currentVideoView?.let { videoView ->
            if (!videoView.isPlaying()) {
                // Nếu chưa playing, start video (giống code cũ: start() được gọi sau setVideoURI)
                Log.d(TAG, "[resume] Video not playing, starting...")
                videoView.start()
            } else {
                // Nếu đang playing, resume (giống code cũ)
                Log.d(TAG, "[resume] Video already playing, resuming...")
                videoView.resume()
            }
        }
    }
}

