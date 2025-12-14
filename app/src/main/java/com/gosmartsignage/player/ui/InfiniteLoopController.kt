package com.gosmartsignage.player.ui

import android.util.Log
import android.view.ViewGroup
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
 * Logic chính:
 * 1. Hiển thị Media[currentIndex] trong currentContainer
 * 2. Sau 5-10s → Preload Media[nextIndex] vào nextContainer (background)
 * 3. Đợi hết duration
 * 4. Crossfade 400ms: swap current ↔ next
 * 5. Release Media cũ
 * 6. Loop vô hạn
 */
class InfiniteLoopController(
    private val rootLayout: ViewGroup,
    private val currentContainer: ViewGroup,
    private val nextContainer: ViewGroup,
    private var listener: MediaPlaybackListener? = null
) {

    // FIXED: Use Mutex for thread-safe index access
    private val indexMutex = Mutex()
    private var currentIndex = 0
    private var playlist: List<Media> = emptyList()
    private var playbackSchedule: com.gosmartsignage.player.playback.PlaybackSchedule? = null
    private var currentRenderer: MediaRenderer? = null
    private var nextRenderer: MediaRenderer? = null
    private var loopJob: Job? = null
    private var scope: CoroutineScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var isPaused: Boolean = false

    init {
        // FIXED: Set tag cho container để PdfRendererWrapper có thể xác định chính xác container type
        // (Thay vì dựa vào visibility vì sau swap cả 2 container đều có thể VISIBLE)
        currentContainer.tag = "CURRENT"
        nextContainer.tag = "NEXT"
        Log.d(TAG, "[init] Container tags set: currentContainer=${currentContainer.tag}, nextContainer=${nextContainer.tag}")
    }

    companion object {
        private const val TAG = "InfiniteLoopController"
        private const val PRELOAD_BEFORE_END_MS = 10000L // Preload khi còn 10 giây trước khi hết media
        private const val CROSSFADE_DURATION_MS = 400L // 400ms fade in/out
        private const val MAX_RETRY_COUNT = 3
    }

    /**
     * Set playback listener
     */
    fun setPlaybackListener(listener: MediaPlaybackListener?) {
        this.listener = listener
    }

    /**
     * Bắt đầu PlaybackSchedule (NEW)
     */
    fun startPlaybackSchedule(playbackSchedule: com.gosmartsignage.player.playback.PlaybackSchedule) {
        this.playbackSchedule = playbackSchedule
        this.playlist = playbackSchedule.playbackItems.map { it.originalMedia }
        
        // Reset index
        runBlocking {
            setCurrentIndexSafe(0)
        }
        
        // Cancel job cũ nếu có
        loopJob?.cancel()
        
        // Bắt đầu loop
        loopJob = scope.launch {
            playLoop()
        }
        
        Log.d(TAG, "PlaybackSchedule started: ${playbackSchedule.totalDurationFormatted}, ${playbackSchedule.totalMediaCount} items")
    }
    
    /**
     * Bắt đầu playlist (backward compatibility)
     */
    fun startPlaylist(playlist: List<Media>) {
        if (playlist.isEmpty()) {
            Log.w(TAG, "Playlist is empty")
            return
        }

        // ✅ FIXED: Filter duplicate media (theo MediaID) để tránh video bị lặp lại
        val uniquePlaylist = playlist.distinctBy { it.mediaID }
        if (uniquePlaylist.size < playlist.size) {
            val duplicateCount = playlist.size - uniquePlaylist.size
            Log.w(TAG, "[startPlaylist] Filtered $duplicateCount duplicate media items (by MediaID)")
            Log.w(TAG, "[startPlaylist] Original size: ${playlist.size}, Unique size: ${uniquePlaylist.size}")
            // Log duplicate MediaIDs để debug
            val duplicateMediaIds = playlist.groupBy { it.mediaID }
                .filter { it.value.size > 1 }
                .keys
            Log.w(TAG, "[startPlaylist] Duplicate MediaIDs: $duplicateMediaIds")
        }

        this.playlist = uniquePlaylist // ✅ FIXED: Dùng uniquePlaylist
        this.playbackSchedule = null // Clear PlaybackSchedule khi dùng backward compatibility
        // FIXED: Dùng runBlocking để gọi suspend function từ non-suspend context
        runBlocking {
            setCurrentIndexSafe(0)
        }

        // Cancel job cũ nếu có
        loopJob?.cancel()

        // Bắt đầu loop
        loopJob = scope.launch {
            playLoop()
        }

        Log.d(TAG, "Playlist started with ${uniquePlaylist.size} items (${playlist.size} original)")
    }

    /**
     * Dừng loop
     * FIXED: Wait for scope to cancel properly to prevent resource leak
     */
    fun stop() {
        loopJob?.cancel()
        loopJob = null
        currentRenderer?.release()
        nextRenderer?.release()
        currentRenderer = null
        nextRenderer = null
        
        // FIXED: Wait for scope to cancel properly
        val oldScope = scope
        scope = CoroutineScope(Dispatchers.Main + SupervisorJob()) // Tạo scope mới
        
        // Cancel old scope in background (non-blocking)
        oldScope.cancel()
        
        Log.d(TAG, "Loop stopped")
    }

    /**
     * Main loop logic
     */
    private suspend fun playLoop() {
        Log.d(TAG, "========== PLAY LOOP START ==========")
        Log.d(TAG, "[playLoop] Playlist size: ${playlist.size}")
        
        while (coroutineContext.isActive && playlist.isNotEmpty()) {
            try {
                val startIndex = getCurrentIndexSafe()
                Log.d(TAG, "========== LOOP ITERATION START ==========")
                Log.d(TAG, "[playLoop] Current index: $startIndex, Start index: $startIndex")
                
                // 1. Hiển thị media hiện tại
                Log.d(TAG, "[playLoop] Step 1: Playing current media...")
                val mediaPlayed = playCurrentMedia()
                val currentIndexAfter = getCurrentIndexSafe()
                Log.d(TAG, "[playLoop] Step 1 result: mediaPlayed=$mediaPlayed, currentIndex=$currentIndexAfter")

                // Nếu media bị skip (index đã thay đổi), delay tối thiểu rồi tiếp tục
                if (currentIndexAfter != startIndex) {
                    Log.w(TAG, "[playLoop] Media skipped (index changed from $startIndex to $currentIndexAfter), waiting 2s...")
                    delay(2000) // Delay 2s khi skip media
                    continue // Bỏ qua các bước còn lại, chuyển sang media tiếp theo
                }

                // Nếu không play được, skip
                if (!mediaPlayed) {
                    Log.w(TAG, "[playLoop] Media not played, skipping to next...")
                    setCurrentIndexSafe(getNextIndex())
                    delay(2000) // Delay 2s
                    continue
                }

                // 2. Tính toán timing để preload và đợi hết duration
                val currentIdx = getCurrentIndexSafe()
                val currentMedia = playlist[currentIdx]
                val isVideo = MediaRendererFactory.getMediaType(currentMedia) == MediaRendererFactory.MediaType.VIDEO
                
                // NEW: Dùng PlaybackSchedule nếu có, nếu không dùng cách cũ
                // FIXED: Lưu playbackSchedule vào local val để tránh smart cast error
                val schedule = playbackSchedule
                val currentItem = schedule?.getMediaByIndex(currentIdx)
                val duration = if (currentItem != null) {
                    currentItem.durationMs
                } else {
                    maxOf(getDuration(currentMedia), 1000L)
                }
                Log.d(TAG, "[playLoop] Step 2: Media duration: ${duration}ms ${if (currentItem != null) "(from PlaybackSchedule)" else "(calculated)"}, isVideo=$isVideo")
                
                // ✅ FIXED: Nếu là video, đợi completion event thay vì delay duration
                if (isVideo) {
                    Log.d(TAG, "[playLoop] Step 2: Video detected, waiting for completion event...")
                    
                    // ✅ BEST: Set completion deferred TRƯỚC KHI start video (đảm bảo không bị miss)
                    val renderer = currentRenderer
                    val videoCompletionDeferred = CompletableDeferred<Unit>()
                    if (renderer is com.gosmartsignage.player.media.VideoRenderer) {
                        // ✅ Set deferred TRƯỚC KHI start video (video đã được start trong playCurrentMedia())
                        // Nhưng deferred sẽ được set ngay để đảm bảo không bị miss completion event
                        renderer.setVideoCompletionDeferred(videoCompletionDeferred)
                        Log.d(TAG, "[playLoop] Step 2: Video completion deferred set")
                    }
                    
                    // Preload khi còn PRELOAD_BEFORE_END_MS trước khi hết
                    val preloadTime = if (currentItem != null) {
                        currentItem.preloadDelayMs
                    } else {
                        maxOf(duration - PRELOAD_BEFORE_END_MS, 0L)
                    }
                    
                    if (preloadTime > 0 && coroutineContext.isActive) {
                        Log.d(TAG, "[playLoop] Step 2: Waiting ${preloadTime}ms before preload...")
                        delay(preloadTime)
                        
                        if (coroutineContext.isActive) {
                            Log.d(TAG, "[playLoop] Step 2: Preloading next media...")
                            preloadNextMedia()
                            Log.d(TAG, "[playLoop] Step 2: Preload completed")
                        }
                    }
                    
                    // Đợi video completion HOẶC timeout (duration) - lấy cái nào đến trước
                    val timeoutJob = scope.launch {
                        delay(duration)
                        if (!videoCompletionDeferred.isCompleted) {
                            Log.w(TAG, "[playLoop] Step 2: Video completion timeout (${duration}ms), forcing transition")
                            videoCompletionDeferred.complete(Unit)
                        }
                    }
                    
                    // Đợi video completion
                    videoCompletionDeferred.await()
                    timeoutJob.cancel()
                    Log.d(TAG, "[playLoop] Step 2: Video completed (or timeout)")
                } else {
                    // Image/PDF: Đợi hết duration như cũ
                    val preloadTime = if (currentItem != null) {
                        currentItem.preloadDelayMs
                    } else {
                        maxOf(duration - PRELOAD_BEFORE_END_MS, 0L)
                    }
                    
                    if (preloadTime > 0 && coroutineContext.isActive) {
                        Log.d(TAG, "[playLoop] Step 2: Waiting ${preloadTime}ms before preload (when ${PRELOAD_BEFORE_END_MS}ms remaining)...")
                        delay(preloadTime)
                        
                        if (coroutineContext.isActive) {
                            Log.d(TAG, "[playLoop] Step 2: Preloading next media (download/cache only, no render)...")
                            preloadNextMedia()
                            Log.d(TAG, "[playLoop] Step 2: Preload completed")
                            
                            // Đợi phần còn lại
                            Log.d(TAG, "[playLoop] Step 2: Waiting remaining ${PRELOAD_BEFORE_END_MS}ms...")
                            delay(PRELOAD_BEFORE_END_MS)
                        } else {
                            Log.w(TAG, "[playLoop] Step 2: Coroutine cancelled, skipping preload")
                            delay(PRELOAD_BEFORE_END_MS)
                        }
                    } else {
                        // Nếu duration quá ngắn, không preload
                        Log.d(TAG, "[playLoop] Step 2: Duration too short (${duration}ms), skipping preload, waiting full duration...")
                        delay(duration)
                    }
                    Log.d(TAG, "[playLoop] Step 2: Duration completed")
                }

                // 3. Fade out current media
                if (coroutineContext.isActive) {
                    Log.d(TAG, "[playLoop] Step 3: Fading out current media...")
                    fadeOutCurrentMedia()
                    Log.d(TAG, "[playLoop] Step 3: Fade out completed")
                } else {
                    Log.w(TAG, "[playLoop] Step 3: Coroutine cancelled, skipping fade out")
                }

                // 4. Lưu oldRenderer TRƯỚC khi release (FIXED: tránh release nhầm PDF mới)
                val oldRenderer = currentRenderer
                Log.d(TAG, "[playLoop] Step 4: Saved old renderer: ${oldRenderer?.javaClass?.simpleName} (hash: ${oldRenderer?.hashCode()})")
                
                // 5. Release old renderer TRƯỚC khi render PDF mới (FIXED: tránh old renderer tiếp tục render)
                Log.d(TAG, "[playLoop] Step 5: Releasing old renderer BEFORE rendering new media...")
                oldRenderer?.release()
                Log.d(TAG, "[playLoop] Step 5: Old renderer released")
                
                // 6. Render next media vào currentContainer và fade in
                // FIXED: Lưu nextIndex để dùng lại ở Step 7 (tránh gọi getNextIndex() 2 lần)
                val oldIndex = getCurrentIndexSafe()
                // NEW: Dùng PlaybackSchedule nếu có
                // FIXED: Lưu playbackSchedule vào local val để tránh smart cast error
                val scheduleForNext = playbackSchedule
                val nextIndex = if (scheduleForNext != null) {
                    val nextItem = scheduleForNext.getNextMedia(oldIndex)
                    nextItem?.index ?: getNextIndex()
                } else {
                    getNextIndex()
                }
                Log.d(TAG, "[playLoop] Step 6: Next index calculated: $nextIndex (from current index: $oldIndex) ${if (scheduleForNext != null) "(from PlaybackSchedule)" else ""}")
                
                if (coroutineContext.isActive) {
                    Log.d(TAG, "[playLoop] Step 6: Rendering next media to currentContainer...")
                    val nextMedia = playlist[nextIndex]
                    renderNextMediaToCurrent(nextMedia)
                    Log.d(TAG, "[playLoop] Step 6: Next media rendered")
                    
                    Log.d(TAG, "[playLoop] Step 6: Fading in next media...")
                    fadeInCurrentMedia()
                    Log.d(TAG, "[playLoop] Step 6: Fade in completed")
                } else {
                    Log.w(TAG, "[playLoop] Step 6: Coroutine cancelled, skipping render")
                }

                // 7. Update index (SAU khi render PDF mới)
                // FIXED: Update index để loop iteration tiếp theo sẽ play PDF tiếp theo
                // Sử dụng nextIndex đã tính ở Step 6 (tránh gọi getNextIndex() lại)
                Log.d(TAG, "[playLoop] Step 7: Updating index from $oldIndex to $nextIndex...")
                setCurrentIndexSafe(nextIndex)
                val newIndex = getCurrentIndexSafe()
                Log.d(TAG, "[playLoop] Step 7: Index updated from $oldIndex to $newIndex")
                
                // NEW: Update progress trong PlaybackSchedule
                // FIXED: Lưu playbackSchedule vào local val để tránh smart cast error
                val scheduleForProgress = playbackSchedule
                scheduleForProgress?.updateProgress(newIndex)
                
                Log.d(TAG, "========== LOOP ITERATION END ==========")

            } catch (e: CancellationException) {
                Log.d(TAG, "[playLoop] PlayLoop cancelled")
                break
            } catch (e: Exception) {
                Log.e(TAG, "[playLoop] ERROR in playLoop: ${e.message}", e)
                e.printStackTrace()
                delay(2000) // Đợi 2s trước khi retry
            }
        }
        Log.d(TAG, "========== PLAY LOOP END ==========")
    }

    /**
     * Hiển thị media hiện tại với retry logic
     * @return true nếu play thành công, false nếu bị skip
     */
    private suspend fun playCurrentMedia(): Boolean {
        Log.d(TAG, "========== PLAY CURRENT MEDIA START ==========")
        return withContext(Dispatchers.Main) {
            val currentIdx = getCurrentIndexSafe()
            val media = playlist[currentIdx]
            val context = rootLayout.context
            
            Log.d(TAG, "[playCurrentMedia] Current index: $currentIdx")
            Log.d(TAG, "[playCurrentMedia] Media URL: ${media.urlFile}")
            Log.d(TAG, "[playCurrentMedia] Media type: ${media.mediaType}")
            Log.d(TAG, "[playCurrentMedia] Current container child count: ${currentContainer.childCount}")
            Log.d(TAG, "[playCurrentMedia] Current container visibility: ${currentContainer.visibility}")

            // Validate media trước
            Log.d(TAG, "[playCurrentMedia] Validating media...")
            
            // FIXED: Validate media type trước (để skip PPTX và các loại không hỗ trợ)
            val typeValidation = MediaValidator.validateMediaType(media)
            if (!typeValidation.isValid) {
                Log.e(TAG, "[playCurrentMedia] ERROR: Media type validation failed: ${typeValidation.error}")
                Log.e(TAG, "[playCurrentMedia] Skipping unsupported media type: ${MediaRendererFactory.getMediaType(media)}")
                // Skip media này và chuyển sang media tiếp theo
                val oldIndex = getCurrentIndexSafe()
                setCurrentIndexSafe(getNextIndex())
                val newIndex = getCurrentIndexSafe()
                Log.w(TAG, "[playCurrentMedia] Skipping media (unsupported type), index changed from $oldIndex to $newIndex")
                return@withContext false
            }
            Log.d(TAG, "[playCurrentMedia] Media type validation passed")
            
            // Validate file tồn tại
            val fileValidation = MediaValidator.validateMedia(context, media)
            if (!fileValidation.isValid) {
                Log.e(TAG, "[playCurrentMedia] ERROR: Media file validation failed: ${fileValidation.error}")
                MediaErrorHandler.handleFileNotFound(media)
                listener?.onMediaError(media, Exception(fileValidation.error))
                // Skip media này và chuyển sang media tiếp theo
                val oldIndex = getCurrentIndexSafe()
                setCurrentIndexSafe(getNextIndex())
                val newIndex = getCurrentIndexSafe()
                Log.w(TAG, "[playCurrentMedia] Skipping media (file not found), index changed from $oldIndex to $newIndex")
                return@withContext false
            }
            Log.d(TAG, "[playCurrentMedia] Media file validation passed")

            // Retry render với MediaRetryManager
            Log.d(TAG, "[playCurrentMedia] Starting render with retry...")
            val retryResult = MediaRetryManager.retryRender(
                media = media,
                renderAction = {
                    try {
                        Log.d(TAG, "[playCurrentMedia] Render attempt: Releasing old renderer...")
                        // Release renderer cũ
                        currentRenderer?.release()

                        Log.d(TAG, "[playCurrentMedia] Render attempt: Creating new renderer...")
                        // Tạo renderer mới
                        currentRenderer = MediaRendererFactory.createRenderer(context, media)
                        Log.d(TAG, "[playCurrentMedia] Render attempt: Renderer created: ${currentRenderer?.javaClass?.simpleName}")
                        
                        Log.d(TAG, "[playCurrentMedia] Render attempt: Rendering to currentContainer...")
                        Log.d(TAG, "[playCurrentMedia] Render attempt: Container child count BEFORE: ${currentContainer.childCount}")
                        currentRenderer?.render(currentContainer, media)
                        Log.d(TAG, "[playCurrentMedia] Render attempt: Container child count AFTER: ${currentContainer.childCount}")
                        Log.d(TAG, "[playCurrentMedia] Render attempt: Container visibility: ${currentContainer.visibility}")
                        
                        // FIXED: Start video sau khi render (giống code cũ: onBind() chỉ setVideoURI, start() được gọi riêng)
                        // Với video, cần gọi resume() để start (resume() sẽ start nếu chưa playing)
                        // FIXED: Lưu vào biến local để tránh smart cast error
                        val renderer = currentRenderer
                        if (renderer is com.gosmartsignage.player.media.VideoRenderer) {
                            Log.d(TAG, "[playCurrentMedia] Render attempt: Starting video (calling resume)...")
                            renderer.resume() // resume() sẽ start video nếu chưa playing
                        }
                        
                        Log.d(TAG, "[playCurrentMedia] Render attempt: SUCCESS")
                        true
                    } catch (e: Exception) {
                        Log.e(TAG, "[playCurrentMedia] Render attempt FAILED: ${e.message}", e)
                        e.printStackTrace()
                        false
                    }
                },
                maxRetries = MAX_RETRY_COUNT
            )

            if (retryResult.success) {
                Log.d(TAG, "[playCurrentMedia] SUCCESS: Playing media[$currentIdx]: ${media.urlFile} (retries: ${retryResult.retryCount})")
                Log.d(TAG, "[playCurrentMedia] Final container child count: ${currentContainer.childCount}")
                Log.d(TAG, "[playCurrentMedia] Final container visibility: ${currentContainer.visibility}")
                listener?.onMediaStarted(media)
                Log.d(TAG, "========== PLAY CURRENT MEDIA SUCCESS ==========")
                true
            } else {
                Log.e(TAG, "[playCurrentMedia] FAILED: Failed to play media after ${retryResult.retryCount} retries: ${media.urlFile}")
                MediaErrorHandler.handleRenderError(media, retryResult.error ?: Exception("Render failed"))
                listener?.onMediaError(media, retryResult.error ?: Exception("Render failed"))
                // Skip media này và chuyển sang media tiếp theo
                val oldIndex = getCurrentIndexSafe()
                setCurrentIndexSafe(getNextIndex())
                val newIndex = getCurrentIndexSafe()
                Log.w(TAG, "[playCurrentMedia] Skipping media, index changed from $oldIndex to $newIndex")
                Log.d(TAG, "========== PLAY CURRENT MEDIA FAILED ==========")
                false
            }
        }
    }

    /**
     * Preload media kế tiếp - CHỈ download/cache, KHÔNG render
     */
    private suspend fun preloadNextMedia() {
        Log.d(TAG, "========== PRELOAD NEXT MEDIA START ==========")
        withContext(Dispatchers.IO) {
            val nextIndex = getNextIndex()
            val media = playlist[nextIndex]
            val context = rootLayout.context
            
            Log.d(TAG, "[preloadNextMedia] Next index: $nextIndex")
            Log.d(TAG, "[preloadNextMedia] Next media URL: ${media.urlFile}")

            // Kiểm tra memory trước khi preload
            Log.d(TAG, "[preloadNextMedia] Checking memory...")
            if (!MediaMemoryManager.shouldPreload(context)) {
                Log.w(TAG, "[preloadNextMedia] Not enough memory to preload, skipping preload for: ${media.urlFile}")
                MediaMemoryManager.forceGCIfNeeded(context)
                return@withContext
            }
            Log.d(TAG, "[preloadNextMedia] Memory check passed")

            // Validate media trước
            Log.d(TAG, "[preloadNextMedia] Validating media...")
            val validation = MediaValidator.validateMedia(context, media)
            if (!validation.isValid) {
                Log.w(TAG, "[preloadNextMedia] Media validation failed for preload: ${validation.error}")
                listener?.onPreloadFailed(media, Exception(validation.error))
                return@withContext
            }
            Log.d(TAG, "[preloadNextMedia] Media validation passed")

            // Retry preload với MediaRetryManager - CHỈ download/cache, KHÔNG render
            Log.d(TAG, "[preloadNextMedia] Starting preload (download/cache only, no render)...")
            val retryResult = MediaRetryManager.retryPreload(
                media = media,
                preloadAction = {
                    try {
                        Log.d(TAG, "[preloadNextMedia] Preload attempt: Calling MediaPreloadManager...")
                        // CHỈ preload (download, cache) - KHÔNG tạo renderer, KHÔNG render
                        MediaPreloadManager.preloadMedia(context, media)
                    } catch (e: Exception) {
                        Log.e(TAG, "[preloadNextMedia] Preload attempt failed: ${e.message}", e)
                        false
                    }
                },
                maxRetries = MAX_RETRY_COUNT
            )

            if (retryResult.success) {
                Log.d(TAG, "[preloadNextMedia] SUCCESS: Preloaded (download/cache) media[$nextIndex]: ${media.urlFile} (retries: ${retryResult.retryCount})")
                listener?.onMediaPreloaded(media)
            } else {
                Log.w(TAG, "[preloadNextMedia] FAILED: Preload failed after ${retryResult.retryCount} retries: ${media.urlFile}")
                MediaErrorHandler.handlePreloadError(media, retryResult.error ?: Exception("Preload failed"))
                listener?.onPreloadFailed(media, retryResult.error ?: Exception("Preload failed"))
            }
        }
        Log.d(TAG, "========== PRELOAD NEXT MEDIA END ==========")
    }

    /**
     * Fade out current media
     */
    private suspend fun fadeOutCurrentMedia() {
        Log.d(TAG, "========== FADE OUT START ==========")
        withContext(Dispatchers.Main) {
            val currentIdx = getCurrentIndexSafe()
            val currentMedia = playlist[currentIdx]
            
            Log.d(TAG, "[fadeOut] Current media: ${currentMedia.urlFile} (index: $currentIdx)")
            Log.d(TAG, "[fadeOut] Current container visibility: ${currentContainer.visibility}")
            Log.d(TAG, "[fadeOut] Current container alpha: ${currentContainer.alpha}")
            
            // Notify transition started
            val nextIndex = getNextIndex()
            val nextMedia = playlist[nextIndex]
            listener?.onTransitionStarted(currentMedia, nextMedia)
            
            // Fade out
            Log.d(TAG, "[fadeOut] Starting fade out (${CROSSFADE_DURATION_MS}ms)...")
            currentContainer.animate()
                .alpha(0f)
                .setDuration(CROSSFADE_DURATION_MS)
                .withEndAction {
                    Log.d(TAG, "[fadeOut] Fade out animation completed")
                }
                .start()
        }
        
        delay(CROSSFADE_DURATION_MS)
        Log.d(TAG, "========== FADE OUT END ==========")
    }

    /**
     * Render next media vào currentContainer và fade in
     * FIXED: KHÔNG release old renderer ở đây - để step 6 release (tránh release nhầm)
     */
    private suspend fun renderNextMediaToCurrent(media: Media) {
        Log.d(TAG, "========== RENDER NEXT MEDIA START ==========")
        withContext(Dispatchers.Main) {
            Log.d(TAG, "[renderNextMedia] Next media: ${media.urlFile}")
            Log.d(TAG, "[renderNextMedia] Current container child count BEFORE: ${currentContainer.childCount}")
            Log.d(TAG, "[renderNextMedia] Current container alpha BEFORE: ${currentContainer.alpha}")
            Log.d(TAG, "[renderNextMedia] Current renderer BEFORE: ${currentRenderer?.javaClass?.simpleName}")
            
            // FIXED: KHÔNG release old renderer ở đây - để step 6 release
            // (Tránh release nhầm PDF mới nếu có race condition)
            
            // Clear container (old renderer vẫn đang render, nhưng sẽ bị release sau)
            Log.d(TAG, "[renderNextMedia] Clearing current container...")
            currentContainer.removeAllViews()
            Log.d(TAG, "[renderNextMedia] Current container child count AFTER clear: ${currentContainer.childCount}")
            
            // Set alpha to 0 (invisible) trước khi render
            currentContainer.alpha = 0f
            
            // Create new renderer
            val context = rootLayout.context
            Log.d(TAG, "[renderNextMedia] Creating new renderer...")
            currentRenderer = MediaRendererFactory.createRenderer(context, media)
            Log.d(TAG, "[renderNextMedia] Renderer created: ${currentRenderer?.javaClass?.simpleName}")
            
            // Render vào currentContainer
            Log.d(TAG, "[renderNextMedia] Rendering to currentContainer...")
            currentRenderer?.render(currentContainer, media)
            Log.d(TAG, "[renderNextMedia] Current container child count AFTER render: ${currentContainer.childCount}")
        }
        Log.d(TAG, "========== RENDER NEXT MEDIA END ==========")
    }

    /**
     * Fade in current media
     */
    private suspend fun fadeInCurrentMedia() {
        Log.d(TAG, "========== FADE IN START ==========")
        withContext(Dispatchers.Main) {
            val currentIdx = getCurrentIndexSafe()
            val currentMedia = playlist[currentIdx]
            val previousIdx = if (currentIdx > 0) currentIdx - 1 else playlist.size - 1
            val previousMedia = playlist[previousIdx]
            
            Log.d(TAG, "[fadeIn] Current media: ${currentMedia.urlFile} (index: $currentIdx)")
            Log.d(TAG, "[fadeIn] Current container visibility: ${currentContainer.visibility}")
            Log.d(TAG, "[fadeIn] Current container alpha BEFORE: ${currentContainer.alpha}")
            
            // Fade in
            Log.d(TAG, "[fadeIn] Starting fade in (${CROSSFADE_DURATION_MS}ms)...")
            currentContainer.animate()
                .alpha(1f)
                .setDuration(CROSSFADE_DURATION_MS)
                .withEndAction {
                    Log.d(TAG, "[fadeIn] Fade in animation completed")
                }
                .start()
            
            // Notify media completed và transition completed
            listener?.onMediaCompleted(previousMedia)
            listener?.onTransitionCompleted(previousMedia, currentMedia)
        }
        
        delay(CROSSFADE_DURATION_MS)
        Log.d(TAG, "========== FADE IN END ==========")
    }

    /**
     * Crossfade transition với listener callbacks (DEPRECATED - không dùng nữa)
     */
    @Deprecated("Use fadeOutCurrentMedia() and fadeInCurrentMedia() instead")
    private suspend fun crossfadeToNext() {
        Log.d(TAG, "========== CROSSFADE START ==========")
        withContext(Dispatchers.Main) {
            val currentIdx = getCurrentIndexSafe()
            val currentMedia = playlist[currentIdx]
            val nextIndex = getNextIndex()
            val nextMedia = playlist[nextIndex]
            
            Log.d(TAG, "[crossfade] Current media: ${currentMedia.urlFile} (index: $currentIdx)")
            Log.d(TAG, "[crossfade] Next media: ${nextMedia.urlFile} (index: $nextIndex)")
            Log.d(TAG, "[crossfade] Current container visibility: ${currentContainer.visibility}")
            Log.d(TAG, "[crossfade] Next container visibility: ${nextContainer.visibility}")
            Log.d(TAG, "[crossfade] Next container child count: ${nextContainer.childCount}")

            // Notify transition started
            Log.d(TAG, "[crossfade] Notifying transition started...")
            listener?.onTransitionStarted(currentMedia, nextMedia)

            Log.d(TAG, "[crossfade] Starting crossfade transition (${CROSSFADE_DURATION_MS}ms)...")
            CrossfadeTransitionManager.startCrossfade(
                rootLayout,
                currentContainer,
                nextContainer,
                CROSSFADE_DURATION_MS
            )
            
            Log.d(TAG, "[crossfade] Waiting for transition to complete...")
            delay(CROSSFADE_DURATION_MS) // Đợi transition hoàn thành
            
            Log.d(TAG, "[crossfade] Transition completed")
            Log.d(TAG, "[crossfade] Current container visibility after: ${currentContainer.visibility}")
            Log.d(TAG, "[crossfade] Next container visibility after: ${nextContainer.visibility}")

            // Notify media completed và transition completed
            Log.d(TAG, "[crossfade] Notifying media completed and transition completed...")
            listener?.onMediaCompleted(currentMedia)
            listener?.onTransitionCompleted(currentMedia, nextMedia)
            Log.d(TAG, "========== CROSSFADE END ==========")
        }
    }

    /**
     * Swap containers và release media cũ
     * QUAN TRỌNG: Thứ tự phải đúng để tránh màn hình đen
     */
    private fun swapAndRelease() {
        Log.d(TAG, "========== SWAP AND RELEASE START ==========")
        Log.d(TAG, "[swapAndRelease] Current renderer: ${currentRenderer?.javaClass?.simpleName}")
        Log.d(TAG, "[swapAndRelease] Next renderer: ${nextRenderer?.javaClass?.simpleName}")
        Log.d(TAG, "[swapAndRelease] Current container child count: ${currentContainer.childCount}")
        Log.d(TAG, "[swapAndRelease] Next container child count: ${nextContainer.childCount}")
        Log.d(TAG, "[swapAndRelease] Current container visibility: ${currentContainer.visibility}")
        Log.d(TAG, "[swapAndRelease] Next container visibility: ${nextContainer.visibility}")
        
        // QUAN TRỌNG: Kiểm tra nextRenderer và nextContainer có content không
        // FIXED: Add error recovery instead of just returning
        if (nextRenderer == null || nextContainer.childCount == 0) {
            Log.e(TAG, "[swapAndRelease] ERROR: Cannot swap (nextRenderer=${nextRenderer != null}, nextContainer.children=${nextContainer.childCount})")
            Log.e(TAG, "[swapAndRelease] Attempting recovery: retrying preload and skipping to next media")
            
            // Recovery: Retry preload immediately and skip to next media
            scope.launch {
                val currentIdx = getCurrentIndexSafe()
                Log.w(TAG, "[swapAndRelease] Recovery: Preloading next media from index $currentIdx")
                preloadNextMedia()
                
                // If preload still fails, skip to next media
                if (nextRenderer == null || nextContainer.childCount == 0) {
                    Log.w(TAG, "[swapAndRelease] Recovery: Preload failed, skipping to next media")
                    setCurrentIndexSafe(getNextIndex())
                }
            }
            return
        }
        
        // Step 1: Release renderer cũ (đang ở currentContainer) - TRƯỚC KHI SWAP
        // QUAN TRỌNG: Release TRƯỚC để tránh xóa nhầm container mới sau khi swap
        Log.d(TAG, "[swapAndRelease] Step 1: Releasing old renderer (currentRenderer)...")
        val oldRenderer = currentRenderer
        oldRenderer?.release()
        Log.d(TAG, "[swapAndRelease] Step 1: Old renderer released")
        Log.d(TAG, "[swapAndRelease] Current container child count after release: ${currentContainer.childCount}")

        // Step 2: Swap renderers TRƯỚC KHI swap containers
        // QUAN TRỌNG: Giữ nextRenderer cho đến khi swap xong
        Log.d(TAG, "[swapAndRelease] Step 2: Swapping renderers...")
        currentRenderer = nextRenderer  // nextRenderer (đã preload) → currentRenderer mới
        // CHƯA set nextRenderer = null ở đây, sẽ set sau khi swap containers xong
        Log.d(TAG, "[swapAndRelease] Step 2: Renderers swapped")
        Log.d(TAG, "[swapAndRelease] New currentRenderer: ${currentRenderer?.javaClass?.simpleName}")
        Log.d(TAG, "[swapAndRelease] Next renderer (temporary): ${nextRenderer?.javaClass?.simpleName}")

        // Step 3: Swap containers - SAU KHI swap renderers
        Log.d(TAG, "[swapAndRelease] Step 3: Swapping containers...")
        CrossfadeTransitionManager.swapContainers(currentContainer, nextContainer)
        Log.d(TAG, "[swapAndRelease] Step 3: Containers swapped")
        
        // Step 4: Bây giờ mới set nextRenderer = null (sau khi swap xong)
        Log.d(TAG, "[swapAndRelease] Step 4: Clearing nextRenderer (will be created on next preload)...")
        nextRenderer = null
        Log.d(TAG, "[swapAndRelease] Step 4: Next renderer cleared")
        
        // Step 5: Kiểm tra và đảm bảo state đúng
        Log.d(TAG, "[swapAndRelease] Step 5: Verifying after swap...")
        Log.d(TAG, "[swapAndRelease] Current container child count after swap: ${currentContainer.childCount}")
        Log.d(TAG, "[swapAndRelease] Next container child count after swap: ${nextContainer.childCount}")
        Log.d(TAG, "[swapAndRelease] Current container visibility after swap: ${currentContainer.visibility}")
        Log.d(TAG, "[swapAndRelease] Next container visibility after swap: ${nextContainer.visibility}")
        Log.d(TAG, "[swapAndRelease] Current renderer after swap: ${currentRenderer?.javaClass?.simpleName}")
        
        // Đảm bảo currentContainer (mới) có visibility = VISIBLE
        if (currentContainer.visibility != ViewGroup.VISIBLE) {
            Log.w(TAG, "[swapAndRelease] WARNING: Current container visibility is not VISIBLE! Fixing...")
            currentContainer.visibility = ViewGroup.VISIBLE
            Log.d(TAG, "[swapAndRelease] Current container visibility fixed to VISIBLE")
        }
        
        // Đảm bảo currentContainer có content
        if (currentContainer.childCount == 0) {
            Log.e(TAG, "[swapAndRelease] ERROR: Current container has no children after swap!")
            Log.e(TAG, "[swapAndRelease] This will cause black screen!")
        } else {
            Log.d(TAG, "[swapAndRelease] SUCCESS: Current container has ${currentContainer.childCount} children")
        }
        
        Log.d(TAG, "========== SWAP AND RELEASE END ==========")
    }

    /**
     * Lấy index tiếp theo (loop vô hạn)
     * FIXED: Thread-safe access
     */
    private suspend fun getNextIndex(): Int = indexMutex.withLock {
        (currentIndex + 1) % playlist.size
    }
    
    /**
     * Get current index (thread-safe)
     */
    private suspend fun getCurrentIndexSafe(): Int = indexMutex.withLock {
        currentIndex
    }
    
    /**
     * Set current index (thread-safe)
     */
    private suspend fun setCurrentIndexSafe(index: Int) {
        indexMutex.withLock {
            currentIndex = index
        }
    }

    /**
     * Convert duration string (HH:mm:ss) sang milliseconds
     */
    private fun getDuration(media: Media): Long {
        val durationString = media.thoiLuongTrinhChieu ?: "00:00:05" // Default 5 giây
        return try {
            val localTime = LocalTime.parse(durationString)
            val hours = localTime.hour
            val minutes = localTime.minute
            val seconds = localTime.second
            (hours * 3600 + minutes * 60 + seconds) * 1000L
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing duration: $durationString", e)
            5000L // Default 5 giây nếu parse lỗi
        }
    }

    /**
     * Pause media hiện tại và loop
     */
    fun pause() {
        isPaused = true
        currentRenderer?.pause()
        Log.d(TAG, "Playback paused")
    }

    /**
     * Resume media hiện tại và loop
     */
    fun resume() {
        isPaused = false
        currentRenderer?.resume()
        Log.d(TAG, "Playback resumed")
    }

    /**
     * Kiểm tra đang pause không
     */
    fun isPaused(): Boolean = isPaused

    /**
     * Skip tới media tiếp theo
     */
    fun skipToNext() {
        scope.launch {
            setCurrentIndexSafe(getNextIndex())
            val newIndex = getCurrentIndexSafe()
            playCurrentMedia()
            Log.d(TAG, "Skipped to next media: $newIndex")
        }
    }

    /**
     * Skip về media trước đó
     */
    fun skipToPrevious() {
        scope.launch {
            val currentIdx = getCurrentIndexSafe()
            val prevIndex = if (currentIdx > 0) currentIdx - 1 else playlist.size - 1
            setCurrentIndexSafe(prevIndex)
            playCurrentMedia()
            val newIndex = getCurrentIndexSafe()
            Log.d(TAG, "Skipped to previous media: $newIndex")
        }
    }

    /**
     * Get current media index
     * FIXED: Thread-safe access
     */
    fun getCurrentIndex(): Int = runBlocking {
        getCurrentIndexSafe()
    }

    /**
     * Get total media count
     */
    fun getPlaylistSize(): Int = playlist.size

    /**
     * Get current media
     * FIXED: Thread-safe access
     */
    fun getCurrentMedia(): Media? = runBlocking {
        playlist.getOrNull(getCurrentIndexSafe())
    }

    /**
     * Force GC nếu cần
     */
    fun forceGarbageCollection() {
        MediaMemoryManager.forceGCIfNeeded(rootLayout.context)
    }
}

