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

        // Tối ưu renderers: EXTENSION_RENDERER_MODE_ON cho phép dùng Software Decoder nếu cần (fix mất tiếng)
        val renderersFactory = androidx.media3.exoplayer.DefaultRenderersFactory(context)
            .setExtensionRendererMode(androidx.media3.exoplayer.DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)

        // Tối ưu buffering: Tăng buffer size cho Signage
        val loadControl = androidx.media3.exoplayer.DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                15000, // Min buffer: 15s
                50000, // Max buffer: 50s
                2500,  // Buffer to start play: 2.5s
                5000   // Buffer to resume: 5s
            )
            .build()

        // Cấu hình Audio Attributes để giành quyền ưu tiên âm thanh
        val audioAttributes = androidx.media3.common.AudioAttributes.Builder()
            .setUsage(androidx.media3.common.C.USAGE_MEDIA)
            .setContentType(androidx.media3.common.C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        exoPlayer = ExoPlayer.Builder(context, renderersFactory)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, true) // handleAudioFocus = true
            .setHandleAudioBecomingNoisy(true)
            .build()
            .apply {
                // Cấu hình player
                repeatMode = Player.REPEAT_MODE_OFF
                volume = 1f
            }

        Log.d(TAG, "ExoPlayer created with optimized config (Software Audio Enabled)")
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
     * Note: Hàm này sẽ tạo player, load, đợi buffer một chút rồi release ngay.
     * Mục đích là để ExoPlayer cache file vào disk/memory cache (nếu có cấu hình cache).
     */
    suspend fun preloadVideo(url: String) {
        withContext(Dispatchers.Main) { // ExoPlayer phải tạo trên Main thread (hoặc Looper thread)
            var tempPlayer: ExoPlayer? = null
            try {
                // Config load control aggressive hơn cho preload
                val loadControl = androidx.media3.exoplayer.DefaultLoadControl.Builder()
                    .setBufferDurationsMs(5000, 5000, 1000, 1000)
                    .build()

                tempPlayer = ExoPlayer.Builder(context)
                    .setLoadControl(loadControl)
                    .build()

                val mediaItem = MediaItem.fromUri(Uri.parse(url))
                tempPlayer.setMediaItem(mediaItem)
                tempPlayer.playWhenReady = false
                tempPlayer.prepare()
                
                Log.d(TAG, "Preload started for: $url")
                
                // Giữ player sống một chút để nó kịp download chunk đầu tiên
                // (Đây là cách đơn giản, chuẩn hơn là dùng CacheDataSource nhưng phức tạp hơn)
                kotlinx.coroutines.delay(2000) 
                
            } catch (e: Exception) {
                Log.e(TAG, "Error during preload: ${e.message}")
            } finally {
                tempPlayer?.release()
                Log.d(TAG, "Preload finished and player released for: $url")
            }
        }
    }

    /**
     * Play video
     */
    fun play() {
        exoPlayer?.let { player ->
            player.playWhenReady = true
            Log.e(TAG, "ExoPlayer: START PLAYBACK [${player.hashCode()}]")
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
            try {
                Log.e(TAG, "ExoPlayer: STOP PLAYBACK REQUEST [${player.hashCode()}]")
                // Ensure playback stops immediately
                if (player.isPlaying) {
                    player.stop()
                    Log.e(TAG, "ExoPlayer: STOP CALLED")
                }
                player.clearMediaItems()
                player.release()
                Log.e(TAG, "ExoPlayer: STOP SUCCESS & RELEASED")
            } catch (e: Exception) {
                Log.e(TAG, "Error releasing ExoPlayer: ${e.message}")
            } finally {
                exoPlayer = null
            }
        }
    }

    /**
     * Set volume (0.0 - 1.0)
     */
    fun setVolume(volume: Float) {
        Log.v(TAG, "setVolume: $volume")
        exoPlayer?.volume = volume
    }

    /**
     * Get current ExoPlayer instance
     */
    fun getPlayer(): ExoPlayer? {
        return exoPlayer
    }
}