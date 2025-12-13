package com.gosmartsignage.player.media

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * ExoPlayer Manager - Quản lý video playback
 * Thay thế VideoView với ExoPlayer (Media3) để hỗ trợ preload và adaptive bitrate
 */
class ExoPlayerManager(private val context: Context) {

    private var exoPlayer: ExoPlayer? = null
    private var currentPlayerView: PlayerView? = null

    companion object {
        private const val TAG = "ExoPlayerManager"
    }

    /**
     * Tạo ExoPlayer instance mới
     */
    fun createPlayer(): ExoPlayer {
        releasePlayer() // Release player cũ nếu có

        exoPlayer = ExoPlayer.Builder(context)
            .build()
            .apply {
                // Cấu hình player
                repeatMode = Player.REPEAT_MODE_OFF
                volume = 1f
            }

        Log.d(TAG, "ExoPlayer created")
        return exoPlayer!!
    }

    /**
     * Gắn player vào PlayerView
     */
    fun attachToView(playerView: PlayerView) {
        exoPlayer?.let { player ->
            playerView.player = player
            currentPlayerView = playerView
            Log.d(TAG, "ExoPlayer attached to view")
        } ?: run {
            Log.w(TAG, "ExoPlayer is null, cannot attach to view")
        }
    }

    /**
     * Load video từ URL
     */
    fun loadVideo(url: String) {
        exoPlayer?.let { player ->
            val mediaItem = MediaItem.fromUri(Uri.parse(url))
            player.setMediaItem(mediaItem)
            player.prepare()
            Log.d(TAG, "Video loaded: $url")
        } ?: run {
            Log.w(TAG, "ExoPlayer is null, cannot load video")
        }
    }

    /**
     * Preload video (tải vài MB đầu nhưng không play)
     */
    suspend fun preloadVideo(url: String): ExoPlayer {
        return withContext(Dispatchers.IO) {
            val player = createPlayer()
            val mediaItem = MediaItem.fromUri(Uri.parse(url))
            player.setMediaItem(mediaItem)
            player.prepare()
            player.playWhenReady = false // Không tự động play
            Log.d(TAG, "Video preloaded: $url")
            player
        }
    }

    /**
     * Play video
     */
    fun play() {
        exoPlayer?.let { player ->
            player.playWhenReady = true
            Log.d(TAG, "Video playing")
        }
    }

    /**
     * Pause video
     */
    fun pause() {
        exoPlayer?.let { player ->
            player.pause()
            Log.d(TAG, "Video paused")
        }
    }

    /**
     * Stop video
     */
    fun stop() {
        exoPlayer?.let { player ->
            player.stop()
            Log.d(TAG, "Video stopped")
        }
    }

    /**
     * Kiểm tra video đang play
     */
    fun isPlaying(): Boolean {
        return exoPlayer?.isPlaying == true
    }

    /**
     * Get current position (milliseconds)
     */
    fun getCurrentPosition(): Long {
        return exoPlayer?.currentPosition ?: 0L
    }

    /**
     * Get duration (milliseconds)
     */
    fun getDuration(): Long {
        return exoPlayer?.duration ?: 0L
    }

    /**
     * Seek to position
     */
    fun seekTo(positionMs: Long) {
        exoPlayer?.seekTo(positionMs)
    }

    /**
     * Set completion listener
     */
    fun setOnCompletionListener(listener: () -> Unit) {
        exoPlayer?.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    listener()
                }
            }
        })
    }

    /**
     * Get thumbnail từ video (frame đầu tiên)
     */
    suspend fun getThumbnail(url: String): Bitmap? {
        return withContext(Dispatchers.IO) {
            try {
                val player = ExoPlayer.Builder(context).build()
                val mediaItem = MediaItem.fromUri(Uri.parse(url))
                player.setMediaItem(mediaItem)
                player.prepare()
                
                // Đợi video ready
                var retry = 0
                while (player.videoSize.width == 0 && retry < 50) {
                    Thread.sleep(100)
                    retry++
                }
                
                // TODO: Extract frame từ video (cần thêm dependency hoặc dùng VideoFrameExtractor)
                // Tạm thời return null
                player.release()
                null
            } catch (e: Exception) {
                Log.e(TAG, "Error getting thumbnail: ${e.message}", e)
                null
            }
        }
    }

    /**
     * Release player và giải phóng resources
     */
    fun releasePlayer() {
        currentPlayerView?.player = null
        currentPlayerView = null
        
        exoPlayer?.let { player ->
            player.release()
            exoPlayer = null
            Log.d(TAG, "ExoPlayer released")
        }
    }

    /**
     * Get current ExoPlayer instance
     */
    fun getPlayer(): ExoPlayer? {
        return exoPlayer
    }
}

