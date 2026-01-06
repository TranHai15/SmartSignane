package com.gosmartsignage.player.ui

import android.animation.ValueAnimator
import android.util.Log
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import com.gosmartsignage.player.data.model.Media
import com.gosmartsignage.player.media.MediaErrorHandler
import com.gosmartsignage.player.media.MediaMemoryManager
import com.gosmartsignage.player.media.MediaPlaybackListener
import com.gosmartsignage.player.media.MediaPreloadManager
import com.gosmartsignage.player.media.MediaRenderer
import com.gosmartsignage.player.media.MediaRendererFactory
import com.gosmartsignage.player.media.MediaRetryManager
import com.gosmartsignage.player.media.MediaValidator
import com.gosmartsignage.player.ui.transition.CrossfadeTransitionManager
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalTime
import kotlin.coroutines.coroutineContext

/**
 * Infinite Loop Controller - Quản lý loop vô hạn với Double View Pattern
 */
class InfiniteLoopController(
    private val rootLayout: ViewGroup,
    private var currentContainer: ViewGroup,
    private var nextContainer: ViewGroup,
    private var listener: MediaPlaybackListener? = null
) {

    private val indexMutex = Mutex()
    private var currentIndex = 0
    private var playlist: List<Media> = emptyList()
    private var currentRenderer: MediaRenderer? = null
    private var nextRenderer: MediaRenderer? = null
    private var loopJob: Job? = null
    private var scope: CoroutineScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var isPaused: Boolean = false

    init {
        currentContainer.tag = "CURRENT"
        nextContainer.tag = "NEXT"
    }

    companion object {
        private const val TAG = "InfiniteLoopController"
        private const val PRELOAD_BEFORE_END_MS = 10000L
        private const val CROSSFADE_DURATION_MS = 400L
        private const val MAX_RETRY_COUNT = 3
    }

    fun setPlaybackListener(listener: MediaPlaybackListener?) {
        this.listener = listener
    }

    fun startPlaylist(playlist: List<Media>) {
        if (playlist.isEmpty()) {
            Log.w(TAG, "Playlist is empty")
            return
        }

        this.playlist = playlist
        runBlocking {
            setCurrentIndexSafe(0)
        }

        loopJob?.cancel()
        loopJob = scope.launch {
            playLoop()
        }

        Log.d(TAG, "Playlist started with ${playlist.size} items")
    }

    fun stop() {
        loopJob?.cancel()
        loopJob = null
        currentRenderer?.release()
        nextRenderer?.release()
        currentRenderer = null
        nextRenderer = null
        
        val oldScope = scope
        scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
        oldScope.cancel()
        
        Log.d(TAG, "Loop stopped")
    }

    private suspend fun playLoop() {
        Log.d(TAG, "========== PLAY LOOP START ==========")
        
        while (coroutineContext.isActive && playlist.isNotEmpty()) {
            try {
                // 1. Play Current (First run or recovery)
                if (currentRenderer == null) {
                    val mediaPlayed = playCurrentMedia()
                    if (!mediaPlayed) {
                        setCurrentIndexSafe(getNextIndex())
                        delay(2000)
                        continue
                    }
                }

                // 2. Timing & Preload
                val currentIdx = getCurrentIndexSafe()
                val duration = maxOf(getDuration(playlist[currentIdx]), 1000L)
                
                val preloadTime = duration - PRELOAD_BEFORE_END_MS
                if (preloadTime > 0 && coroutineContext.isActive) {
                    delay(preloadTime)
                    
                    if (coroutineContext.isActive) {
                        preloadNextMedia() // Data cache
                        
                        val nextIndex = getNextIndex()
                        prepareNextMedia(playlist[nextIndex]) // Render hidden
                        
                        delay(PRELOAD_BEFORE_END_MS)
                    }
                } else {
                    delay(duration)
                    if (coroutineContext.isActive) {
                        val nextIndex = getNextIndex()
                        prepareNextMedia(playlist[nextIndex])
                    }
                }

                // 3. Crossfade & Cleanup (Bọc trong try-finally để đảm bảo an toàn volume)
                if (coroutineContext.isActive) {
                    try {
                        performCrossfade()
                    } catch (e: Exception) {
                        Log.e(TAG, "Crossfade failed: ${e.message}")
                    } finally {
                        cleanupAfterCrossfade()
                        
                        // 4. Update Index
                        val nextIndex = getNextIndex()
                        setCurrentIndexSafe(nextIndex)
                    }
                }

            } catch (e: CancellationException) {
                break
            } catch (e: Exception) {
                e.printStackTrace()
                delay(2000)
            }
        }
    }

    private suspend fun playCurrentMedia(): Boolean {
        return withContext(Dispatchers.Main) {
            val currentIdx = getCurrentIndexSafe()
            val media = playlist[currentIdx]
            val context = rootLayout.context
            
            val validation = MediaValidator.validateMedia(context, media)
            if (!validation.isValid) return@withContext false

            val retryResult = MediaRetryManager.retryRender(
                media = media,
                renderAction = {
                    try {
                        currentRenderer?.release()
                        currentRenderer = MediaRendererFactory.createRenderer(context, media)
                        currentRenderer?.render(currentContainer, media)
                        currentRenderer?.setVolume(1.0f) // Ensure full volume
                        true
                    } catch (e: Exception) {
                        false
                    }
                }
            )

            if (retryResult.success) {
                listener?.onMediaStarted(media)
                currentContainer.alpha = 1f
                currentContainer.visibility = android.view.View.VISIBLE
                nextContainer.visibility = android.view.View.GONE
                true
            } else {
                false
            }
        }
    }

    private suspend fun preloadNextMedia() {
        withContext(Dispatchers.IO) {
            val nextIndex = getNextIndex()
            val media = playlist[nextIndex]
            val context = rootLayout.context
            
            if (!MediaMemoryManager.shouldPreload(context)) {
                MediaMemoryManager.forceGCIfNeeded(context)
                return@withContext
            }

            MediaRetryManager.retryPreload(
                media = media,
                preloadAction = {
                    try {
                        MediaPreloadManager.preloadMedia(context, media)
                    } catch (e: Exception) {
                        false
                    }
                }
            )
        }
    }

    private suspend fun prepareNextMedia(media: Media) {
        withContext(Dispatchers.Main) {
            val context = rootLayout.context
            
            val validation = MediaValidator.validateMedia(context, media)
            if (!validation.isValid) return@withContext

            val retryResult = MediaRetryManager.retryRender(
                media = media,
                renderAction = {
                    try {
                        nextContainer.removeAllViews()
                        nextContainer.alpha = 0f
                        nextContainer.visibility = android.view.View.VISIBLE
                        
                        nextRenderer = MediaRendererFactory.createRenderer(context, media)
                        nextRenderer?.render(nextContainer, media)
                        nextRenderer?.setVolume(0f) // Start silent for crossfade
                        true
                    } catch (e: Exception) {
                        false
                    }
                }
            )
            
            if (retryResult.success) {
                delay(200) 
            }
        }
    }

    private suspend fun performCrossfade() {
        withContext(Dispatchers.Main) {
            val currentIdx = getCurrentIndexSafe()
            val nextIndex = getNextIndex()
            
            if (playlist.isNotEmpty()) {
                listener?.onTransitionStarted(playlist[currentIdx], playlist[nextIndex])
            }

            val animDuration = CROSSFADE_DURATION_MS

            // Capture local references to avoid race condition when swapping renderers
            val fadeOutRenderer = currentRenderer
            val fadeInRenderer = nextRenderer

            // View Alpha Animation
            currentContainer.animate().alpha(0f).setDuration(animDuration).start()
            nextContainer.animate().alpha(1f).setDuration(animDuration).start()

            // Volume Animation (Crossfade Audio)
            val volumeAnimator = ValueAnimator.ofFloat(0f, 1f)
            volumeAnimator.duration = animDuration
            volumeAnimator.addUpdateListener { animator ->
                val value = animator.animatedValue as Float
                // Fade In Next: 0 -> 1
                fadeInRenderer?.setVolume(value)
                // Fade Out Current: 1 -> 0
                fadeOutRenderer?.setVolume(1f - value)
            }
            volumeAnimator.start()
            
            delay(animDuration)
            
            if (playlist.isNotEmpty()) {
                listener?.onMediaCompleted(playlist[currentIdx])
                listener?.onTransitionCompleted(playlist[currentIdx], playlist[nextIndex])
            }
        }
    }

    private suspend fun cleanupAfterCrossfade() {
        withContext(Dispatchers.Main) {
            currentRenderer?.release()
            currentRenderer = null
            
            currentContainer.visibility = android.view.View.GONE
            currentContainer.alpha = 1f 
            currentContainer.removeAllViews()
            
            currentRenderer = nextRenderer
            nextRenderer = null
            
            // Swap Variables
            val temp = currentContainer
            currentContainer = nextContainer
            nextContainer = temp
            
            currentContainer.tag = "CURRENT"
            nextContainer.tag = "NEXT"

            // CHỐT CHẶN AN TOÀN: Luôn set volume về 100% sau khi swap
            // Bất kể animation có chạy xong hay không
            currentRenderer?.setVolume(1.0f)
        }
    }

    private suspend fun getNextIndex(): Int = indexMutex.withLock {
        (currentIndex + 1) % playlist.size
    }
    
    private suspend fun getCurrentIndexSafe(): Int = indexMutex.withLock {
        currentIndex
    }
    
    private suspend fun setCurrentIndexSafe(index: Int) {
        indexMutex.withLock {
            currentIndex = index
        }
    }

    private fun getDuration(media: Media): Long {
        val durationString = media.thoiLuongTrinhChieu ?: "00:00:05"
        return try {
            val localTime = LocalTime.parse(durationString)
            val hours = localTime.hour
            val minutes = localTime.minute
            val seconds = localTime.second
            (hours * 3600 + minutes * 60 + seconds) * 1000L
        } catch (e: Exception) {
            5000L
        }
    }

    fun pause() {
        isPaused = true
        currentRenderer?.pause()
    }

    fun resume() {
        isPaused = false
        currentRenderer?.resume()
    }

    fun isPaused(): Boolean = isPaused

    fun skipToNext() {
        scope.launch {
            setCurrentIndexSafe(getNextIndex())
            playCurrentMedia()
        }
    }

    fun skipToPrevious() {
        scope.launch {
            val currentIdx = getCurrentIndexSafe()
            val prevIndex = if (currentIdx > 0) currentIdx - 1 else playlist.size - 1
            setCurrentIndexSafe(prevIndex)
            playCurrentMedia()
        }
    }

    fun getCurrentIndex(): Int = runBlocking {
        getCurrentIndexSafe()
    }

    fun getPlaylistSize(): Int = playlist.size

    fun getCurrentMedia(): Media? = runBlocking {
        playlist.getOrNull(getCurrentIndexSafe())
    }

    fun forceGarbageCollection() {
        MediaMemoryManager.forceGCIfNeeded(rootLayout.context)
    }
}