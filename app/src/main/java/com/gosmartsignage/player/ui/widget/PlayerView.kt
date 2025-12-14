package com.gosmartsignage.player.ui.widget

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.AttributeSet
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.RelativeLayout
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.gosmartsignage.player.R
import com.gosmartsignage.player.data.model.Media
import com.gosmartsignage.player.media.MediaPlaybackListener
import com.gosmartsignage.player.ui.InfiniteLoopController
import com.gosmartsignage.player.utils.FileUtils.downloadUrlFile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicInteger

/**
 * PlayerView - Double View Pattern với Infinite Loop
 * Thay thế ViewPager2 bằng Double View Pattern để tránh màn hình đen khi chuyển cảnh
 */
class PlayerView(context: Context, attrs: AttributeSet?) : RelativeLayout(context, attrs) {

    companion object {
        val TAG = PlayerView::class.java.simpleName
    }

    // NEW: Double View Pattern
    private val rootLayout: FrameLayout by lazy {
        findViewById(R.id.rootLayout)
    }

    private val currentContainer: FrameLayout by lazy {
        findViewById(R.id.currentContainer)
    }

    private val nextContainer: FrameLayout by lazy {
        findViewById(R.id.nextContainer)
    }

    private val ivDefault: ImageView by lazy {
        findViewById(R.id.ivDefault)
    }

    // NEW: Infinite Loop Controller
    private var infiniteLoopController: InfiniteLoopController? = null

    // Playback listener
    private var playbackListener: MediaPlaybackListener? = null

    // Coroutine scope for downloads (lifecycle-aware)
    private var downloadScope: CoroutineScope? = null

    init {
        layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        )
        // Dùng layout Double View Pattern
        LayoutInflater.from(context).inflate(R.layout.layout_player_new, this, true)
    }

    /**
     * Set playback listener để nhận callbacks
     */
    fun setPlaybackListener(listener: MediaPlaybackListener) {
        this.playbackListener = listener
        infiniteLoopController?.setPlaybackListener(listener)
    }

    /**
     * Set PlaybackSchedule và bắt đầu play
     * NEW: Dùng PlaybackSchedule với tính toán từ đầu
     */
    fun setPlaybackSchedule(playbackSchedule: com.gosmartsignage.player.playback.PlaybackSchedule) {
        Log.d(TAG, "setPlaybackSchedule: ${playbackSchedule.totalMediaCount} items, duration: ${playbackSchedule.totalDurationFormatted}")
        
        if (playbackSchedule.playbackItems.isEmpty()) {
            Log.w(TAG, "setPlaybackSchedule: playbackItems is empty")
            ivDefault.visibility = View.VISIBLE
            return
        }

        if (!havePermission()) {
            Toast.makeText(context, "Permission denied", Toast.LENGTH_SHORT).show()
            return
        }

        // Stop controller cũ nếu có
        infiniteLoopController?.stop()

        // Tạo controller mới với listener
        infiniteLoopController = InfiniteLoopController(
            rootLayout,
            currentContainer,
            nextContainer,
            playbackListener
        )

        // Download tất cả media trước
        val mediaList = playbackSchedule.playbackItems.map { it.originalMedia }
        downloadAllMedia(mediaList) { downloadedMediaList ->
            // Update PlaybackSchedule với local file URIs sau khi download
            updatePlaybackScheduleWithLocalFiles(playbackSchedule, downloadedMediaList)
            
            if (downloadedMediaList.isNotEmpty()) {
                ivDefault.visibility = View.GONE
                // Bắt đầu play với PlaybackSchedule
                infiniteLoopController?.startPlaybackSchedule(playbackSchedule)
            }
        }
    }
    
    /**
     * Update PlaybackSchedule với local file URIs sau khi download
     */
    private fun updatePlaybackScheduleWithLocalFiles(
        playbackSchedule: com.gosmartsignage.player.playback.PlaybackSchedule,
        downloadedMediaList: List<Media>
    ) {
        for (item in playbackSchedule.playbackItems) {
            val downloadedMedia = downloadedMediaList.find { it.mediaID == item.mediaId }
            if (downloadedMedia != null && downloadedMedia.urlFile != null) {
                item.updateLocalFile(downloadedMedia.urlFile)
                // Có thể lấy file size từ file (async)
                // item.updateFileSize(getFileSize(downloadedMedia.urlFile))
            }
        }
    }
    
    /**
     * Set playlist và bắt đầu play (backward compatibility)
     * NEW: Dùng InfiniteLoopController thay vì ViewPager2
     */
    fun setPlayList(mediaList: List<Media>) {
        Log.d(TAG, "setPlayList: mediaList size = ${mediaList.size}")
        
        if (mediaList.isEmpty()) {
            Log.w(TAG, "setPlayList: mediaList is empty")
            ivDefault.visibility = View.VISIBLE
            return
        }

        if (!havePermission()) {
            Toast.makeText(context, "Permission denied", Toast.LENGTH_SHORT).show()
            return
        }

        // Stop controller cũ nếu có
        infiniteLoopController?.stop()

        // Tạo controller mới với listener
        infiniteLoopController = InfiniteLoopController(
            rootLayout,
            currentContainer,
            nextContainer,
            playbackListener
        )

        // Download tất cả media trước (giữ logic cũ tạm thời)
        downloadAllMedia(mediaList) { downloadedMediaList ->
            if (downloadedMediaList.isNotEmpty()) {
                ivDefault.visibility = View.GONE
                // Bắt đầu play với InfiniteLoopController
                infiniteLoopController?.startPlaylist(downloadedMediaList)
            }
        }
    }

    /**
     * Download tất cả media (giữ logic cũ)
     * FIXED: Race condition, logic error, memory leak
     */
    private fun downloadAllMedia(
        mediaList: List<Media>,
        onComplete: (List<Media>) -> Unit
    ) {
        // Cancel previous download scope if exists
        downloadScope?.cancel()
        
        // Create new scope with SupervisorJob for lifecycle management
        downloadScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        
        val downloadedMediaList = mutableListOf<Media>()
        val totalMedia = mediaList.size
        // FIXED: Use AtomicInteger for thread-safe counter
        val completedCount = AtomicInteger(0)
        var onCompleteCalled = AtomicInteger(0) // Prevent multiple calls

        Log.d(TAG, "Starting download for $totalMedia media items")

        downloadScope?.launch {
            for (media in mediaList) {
                // FIXED: Handle null/blank urlFile properly - count it as completed
                val urlDownload = media.urlFile?.replace("\\", "/")
                if (urlDownload.isNullOrBlank()) {
                    Log.w(TAG, "Skipping media with null/blank urlFile: ${media.tenFile}")
                    val count = completedCount.incrementAndGet()
                    if (count == totalMedia && onCompleteCalled.compareAndSet(0, 1)) {
                        withContext(Dispatchers.Main) {
                            Log.d(TAG, "All downloads completed. Successfully downloaded ${downloadedMediaList.size} items.")
                            onComplete(downloadedMediaList)
                        }
                    }
                    continue
                }
                
                val latch = java.util.concurrent.CountDownLatch(1)
                downloadUrlFile(context, urlDownload) { success ->
                    if (success) {
                        // Lấy local file path sau khi download
                        val localFileUri = com.gosmartsignage.player.utils.FileUtils.getUrlFromFile(context, urlDownload)
                        if (localFileUri.isNotBlank()) {
                            // Tạo Media mới với local file URI (Media không phải data class nên không có copy())
                            val downloadedMedia = com.gosmartsignage.player.data.model.Media().apply {
                                kichThuoc = media.kichThuoc
                                loai = media.loai
                                mediaID = media.mediaID
                                this.mediaType = media.mediaType
                                tenFile = media.tenFile
                                thoiLuongTrinhChieu = media.thoiLuongTrinhChieu
                                thuTu = media.thuTu
                                trangThai = media.trangThai
                                urlFile = localFileUri // Cập nhật với local path
                            }
                            synchronized(downloadedMediaList) {
                                downloadedMediaList.add(downloadedMedia)
                            }
                            Log.d(TAG, "Download Success: ${media.tenFile}, local: $localFileUri")
                        } else {
                            Log.e(TAG, "Local file URI not found after download for ${media.tenFile}")
                        }
                    } else {
                        Log.d(TAG, "Download Failed: $urlDownload")
                    }
                    latch.countDown()
                }
                latch.await() // Wait for each download to complete before proceeding

                // FIXED: Thread-safe increment and check
                val count = completedCount.incrementAndGet()
                if (count == totalMedia && onCompleteCalled.compareAndSet(0, 1)) {
                    withContext(Dispatchers.Main) {
                        Log.d(TAG, "All downloads completed. Successfully downloaded ${downloadedMediaList.size} items.")
                        onComplete(downloadedMediaList)
                    }
                }
            }
        }
    }

    /**
     * Pause media hiện tại
     */
    fun pauseMedia() {
        infiniteLoopController?.pause()
    }

    /**
     * Resume media hiện tại
     */
    fun resumeMedia() {
        infiniteLoopController?.resume()
    }

    /**
     * Skip tới media tiếp theo
     */
    fun skipToNext() {
        infiniteLoopController?.skipToNext()
    }

    /**
     * Skip về media trước đó
     */
    fun skipToPrevious() {
        infiniteLoopController?.skipToPrevious()
    }

    /**
     * Kiểm tra đang pause không
     */
    fun isPaused(): Boolean = infiniteLoopController?.isPaused() ?: false

    /**
     * Get current media index
     */
    fun getCurrentIndex(): Int = infiniteLoopController?.getCurrentIndex() ?: 0

    /**
     * Get total media count
     */
    fun getPlaylistSize(): Int = infiniteLoopController?.getPlaylistSize() ?: 0

    /**
     * Get current media
     */
    fun getCurrentMedia(): Media? = infiniteLoopController?.getCurrentMedia()

    /**
     * Release resources
     */
    fun release() {
        // Cancel download scope to prevent memory leak
        downloadScope?.cancel()
        downloadScope = null
        
        infiniteLoopController?.stop()
        infiniteLoopController = null
        playbackListener = null
    }

    private fun havePermission(): Boolean {
        val permissions = permString

        val allPermissionsGranted = permissions.all { permission ->
            ContextCompat.checkSelfPermission(
                context,
                permission
            ) == PackageManager.PERMISSION_GRANTED
        }

        return allPermissionsGranted
    }

    private val permString: Array<String> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
            )
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO
            )
        } else {
            arrayOf(
                Manifest.permission.WRITE_EXTERNAL_STORAGE,
                Manifest.permission.READ_EXTERNAL_STORAGE
            )
        }
}



