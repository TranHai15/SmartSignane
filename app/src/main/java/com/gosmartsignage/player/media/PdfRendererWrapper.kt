package com.gosmartsignage.player.media

import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.AlphaAnimation
import android.view.animation.Animation
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.appcompat.widget.AppCompatImageView
import com.gosmartsignage.player.data.model.Media
import com.gosmartsignage.player.utils.FileUtils.getUrlFromFile
import kotlinx.coroutines.*
import java.io.File
import java.time.LocalTime

/**
 * PDF Renderer - Render PDF bằng PdfRenderer native
 * Sử dụng PdfCacheManager để cache trang đầu
 */
class PdfRendererWrapper : MediaRenderer {

    private var currentImageView: ImageView? = null
    private var currentContainer: ViewGroup? = null
    private var pdfRenderer: PdfRenderer? = null
    private var pdfFileDescriptor: ParcelFileDescriptor? = null
    private var currentPage = 0
    private var totalPages = 0
    private var autoPageChangeJob: Job? = null
    private var scope: CoroutineScope? = null
    // FIXED: Thêm flag để phân biệt container type (giúp debug Double View Pattern)
    private var isCurrentContainer: Boolean = true
    // FIXED: Thêm flag để track state - tránh render sau khi release
    private var isReleased = false

    companion object {
        private const val TAG = "PdfRendererWrapper"
        private const val DEFAULT_PAGE_DURATION_MS = 3000L // 3 giây mỗi trang
        private const val PAGE_TRANSITION_DURATION_MS = 500L // 0.5 giây cho hiệu ứng chuyển trang
    }

    override fun render(container: ViewGroup, media: Media) {
        Log.d(TAG, "========== PDF RENDER START ==========")
        Log.d(TAG, "Media URL: ${media.urlFile}")
        Log.d(TAG, "Media duration: ${media.thoiLuongTrinhChieu}")
        Log.d(TAG, "[render] Instance: ${this.hashCode()}")
        Log.d(TAG, "[render] isReleased BEFORE: $isReleased")
        Log.d(TAG, "[render] currentContainer BEFORE: ${currentContainer?.hashCode()}")
        
        // FIXED: Release resources cũ TRƯỚC khi set container mới (tránh race condition)
        // (Với instance mới, release() sẽ không làm gì vì chưa có resources)
        Log.d(TAG, "[render] Releasing old resources (if any)...")
        release()
        
        // FIXED: Reset flag sau khi release (cho instance mới)
        isReleased = false
        Log.d(TAG, "[render] isReleased AFTER reset: $isReleased")
        
        currentContainer = container
        // FIXED: Xác định container type dựa trên tag (chính xác hơn visibility)
        // Sau khi swap, cả 2 container đều có thể có visibility = VISIBLE
        // → Dùng tag để phân biệt chính xác
        val containerTag = container.tag?.toString() ?: "UNKNOWN"
        isCurrentContainer = containerTag == "CURRENT"
        val containerType = if (isCurrentContainer) "CURRENT" else "NEXT"
        Log.d(TAG, "[render] Container type: $containerType (tag: $containerTag, visibility: ${container.visibility})")
        
        // Xóa views cũ
        Log.d(TAG, "Removing old views from container...")
        container.removeAllViews()
        
        // Tạo wrapper FrameLayout với border
        val borderSize = (4 * container.context.resources.displayMetrics.density).toInt() // 4dp
        Log.d(TAG, "Creating PDF wrapper with border (${borderSize}px)...")
        
        val wrapperLayout = FrameLayout(container.context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(android.graphics.Color.WHITE) // Background trắng cho container
        }
        
        // Border trên
        val borderTop = View(container.context).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                borderSize,
                android.view.Gravity.TOP
            )
            setBackgroundColor(android.graphics.Color.BLACK)
        }
        wrapperLayout.addView(borderTop)
        
        // Border dưới
        val borderBottom = View(container.context).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                borderSize,
                android.view.Gravity.BOTTOM
            )
            setBackgroundColor(android.graphics.Color.BLACK)
        }
        wrapperLayout.addView(borderBottom)
        
        // Tạo ImageView để hiển thị PDF pages
        Log.d(TAG, "Creating ImageView...")
        val imageView = AppCompatImageView(container.context).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            ).apply {
                topMargin = borderSize
                bottomMargin = borderSize
            }
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setBackgroundColor(android.graphics.Color.WHITE) // Background trắng để thấy PDF
        }
        
        wrapperLayout.addView(imageView)
        
        Log.d(TAG, "Adding wrapper to container...")
        container.addView(wrapperLayout)
        currentImageView = imageView
        Log.d(TAG, "PDF wrapper added, container child count: ${container.childCount}")
        
        // Load PDF
        Log.d(TAG, "Getting file path from URL...")
        val filePath = getUrlFromFile(container.context, media.urlFile ?: "")
        if (filePath.isBlank()) {
            Log.e(TAG, "ERROR: File path is blank for: ${media.urlFile}")
            return
        }
        Log.d(TAG, "File path: $filePath")

        try {
            val file = if (filePath.startsWith("file://")) {
                File(filePath.removePrefix("file://"))
            } else {
                File(filePath)
            }
            Log.d(TAG, "Parsed file: ${file.absolutePath}, exists: ${file.exists()}, canRead: ${file.canRead()}")

            if (!file.exists() || !file.canRead()) {
                Log.e(TAG, "ERROR: File not found or cannot read: ${file.absolutePath}")
                return
            }

            // Mở PDF
            Log.d(TAG, "Opening PDF file descriptor...")
            pdfFileDescriptor = ParcelFileDescriptor.open(
                file,
                ParcelFileDescriptor.MODE_READ_ONLY
            )

            Log.d(TAG, "Creating PdfRenderer...")
            pdfRenderer = PdfRenderer(pdfFileDescriptor!!)
            totalPages = pdfRenderer!!.pageCount
            currentPage = 0
            Log.d(TAG, "PDF opened successfully: $totalPages pages")

            // FIXED: Không render page 0 ở đây, để startAutoPageChange() render
            // (tránh render page 0 2 lần: một lần ở đây và một lần trong loop)
            
            // Bắt đầu auto page change (sẽ render page 0 đầu tiên)
            Log.d(TAG, "Starting auto page change...")
            startAutoPageChange(media)
            
            Log.d(TAG, "========== PDF RENDER COMPLETE ==========")
        } catch (e: Exception) {
            Log.e(TAG, "ERROR rendering PDF: ${e.message}", e)
            e.printStackTrace()
        }
    }

    /**
     * Render một trang PDF vào ImageView
     */
    private fun renderPage(pageIndex: Int) {
        // FIXED: Check xem đã release chưa - tránh render sau khi release (race condition)
        if (isReleased) {
            Log.w(TAG, "[renderPage] Instance ${this.hashCode()}: Already released, skipping render page $pageIndex")
            return
        }
        
        // FIXED: Check xem container và ImageView có còn valid không
        if (currentContainer == null || currentImageView == null) {
            Log.w(TAG, "[renderPage] Instance ${this.hashCode()}: Container or ImageView is null, skipping render page $pageIndex")
            return
        }
        
        // FIXED: Check xem PDF renderer có còn valid không
        if (pdfRenderer == null) {
            Log.w(TAG, "[renderPage] Instance ${this.hashCode()}: PdfRenderer is null, skipping render page $pageIndex")
            return
        }
        
        // FIXED: Thêm log để phân biệt container (current vs next) - giúp debug Double View Pattern
        val containerType = if (isCurrentContainer) "CURRENT" else "NEXT"
        Log.d(TAG, "[renderPage] Instance ${this.hashCode()} [$containerType] Starting render page $pageIndex/$totalPages")
        Log.d(TAG, "[renderPage] Container hash: ${currentContainer?.hashCode()}")
        try {
            if (pdfRenderer == null) {
                Log.e(TAG, "[renderPage] ERROR: pdfRenderer is null")
                return
            }
            
            if (currentImageView == null) {
                Log.e(TAG, "[renderPage] ERROR: currentImageView is null")
                return
            }
            
            val page = pdfRenderer?.openPage(pageIndex)
            if (page == null) {
                Log.e(TAG, "[renderPage] ERROR: Cannot open page $pageIndex")
                return
            }
            
            val imageView = currentImageView!!
            Log.d(TAG, "[renderPage] Page opened, width: ${page.width}, height: ${page.height}")
            
            val displayMetrics = imageView.context.resources.displayMetrics
            val screenWidth = displayMetrics.widthPixels
            Log.d(TAG, "[renderPage] Screen width: $screenWidth")
            
            // Scale để fit width, giữ aspect ratio
            val scale = screenWidth.toFloat() / page.width.toFloat()
            val scaledWidth = screenWidth
            val scaledHeight = (page.height * scale).toInt()
            Log.d(TAG, "[renderPage] Scale: $scale, Scaled size: ${scaledWidth}x${scaledHeight}")
            
            val bitmap = Bitmap.createBitmap(
                scaledWidth,
                scaledHeight,
                Bitmap.Config.ARGB_8888
            )
            Log.d(TAG, "[renderPage] Bitmap created: ${bitmap.width}x${bitmap.height}")
            
            val matrix = Matrix().apply {
                postScale(scale, scale)
            }
            
            Log.d(TAG, "[renderPage] Rendering page to bitmap...")
            page.render(bitmap, null, matrix, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            page.close()
            Log.d(TAG, "[renderPage] Page rendered to bitmap")
            
            // Thêm hiệu ứng fade khi chuyển trang
            Log.d(TAG, "[renderPage] Applying fade transition animation...")
            applyPageTransition(imageView, bitmap)
            currentPage = pageIndex
            
            Log.d(TAG, "[renderPage] SUCCESS: PDF page ${pageIndex + 1}/$totalPages rendered and displayed")
        } catch (e: Exception) {
            Log.e(TAG, "[renderPage] ERROR rendering page $pageIndex: ${e.message}", e)
            e.printStackTrace()
        }
    }
    
    /**
     * Áp dụng hiệu ứng chuyển trang (fade in/out)
     */
    private fun applyPageTransition(imageView: ImageView, newBitmap: Bitmap) {
        try {
            // Fade out animation
            val fadeOut = AlphaAnimation(1.0f, 0.0f).apply {
                duration = PAGE_TRANSITION_DURATION_MS / 2
                interpolator = AccelerateDecelerateInterpolator()
                setAnimationListener(object : Animation.AnimationListener {
                    override fun onAnimationStart(animation: Animation?) {}
                    
                    override fun onAnimationEnd(animation: Animation?) {
                        // Đổi bitmap khi fade out xong
                        imageView.setImageBitmap(newBitmap)
                        
                        // Fade in animation
                        val fadeIn = AlphaAnimation(0.0f, 1.0f).apply {
                            duration = PAGE_TRANSITION_DURATION_MS / 2
                            interpolator = AccelerateDecelerateInterpolator()
                        }
                        imageView.startAnimation(fadeIn)
                    }
                    
                    override fun onAnimationRepeat(animation: Animation?) {}
                })
            }
            
            imageView.startAnimation(fadeOut)
            Log.d(TAG, "[applyPageTransition] Fade transition started")
        } catch (e: Exception) {
            Log.e(TAG, "[applyPageTransition] Error applying transition: ${e.message}", e)
            // Fallback: set bitmap trực tiếp nếu animation lỗi
            imageView.setImageBitmap(newBitmap)
        }
    }
    
    /**
     * Bắt đầu auto page change cho PDF
     */
    private fun startAutoPageChange(media: Media) {
        stopAutoPageChange() // Dừng job cũ nếu có
        
        if (totalPages <= 1) {
            Log.d(TAG, "[autoPageChange] PDF has only 1 page, no auto change needed")
            return
        }
        
        // Tính duration cho mỗi trang
        val totalDuration = getTotalDurationMs(media)
        val pageDuration = totalDuration / totalPages
        Log.d(TAG, "[autoPageChange] Total duration: ${totalDuration}ms, Pages: $totalPages, Page duration: ${pageDuration}ms")
        
        scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
        autoPageChangeJob = scope!!.launch {
            var page = 0
            Log.d(TAG, "[autoPageChange] Starting auto page change loop...")
            
            // FIXED: Loop vô hạn thay vì gọi lại startAutoPageChange() (tránh render trùng)
            while (isActive) {
                Log.d(TAG, "[autoPageChange] Rendering page $page/$totalPages")
                renderPage(page)
                
                // Delay trước khi chuyển trang tiếp theo
                Log.d(TAG, "[autoPageChange] Waiting ${pageDuration}ms before next page...")
                delay(pageDuration)
                
                // Tăng page và loop lại từ đầu nếu đã hết
                page++
                if (page >= totalPages) {
                    Log.d(TAG, "[autoPageChange] All pages shown, looping back to page 0...")
                    page = 0
                }
            }
            
            Log.d(TAG, "[autoPageChange] Job cancelled, stopping auto page change")
        }
    }
    
    /**
     * Dừng auto page change
     */
    private fun stopAutoPageChange() {
        Log.d(TAG, "[stopAutoPageChange] Stopping auto page change...")
        Log.d(TAG, "[stopAutoPageChange] Auto page change job: ${autoPageChangeJob?.isActive}")
        Log.d(TAG, "[stopAutoPageChange] Scope: ${scope?.isActive}")
        
        // FIXED: Cancel job và scope để đảm bảo không còn render sau khi release
        autoPageChangeJob?.cancel()
        autoPageChangeJob = null
        
        scope?.cancel()
        scope = null
        
        Log.d(TAG, "[stopAutoPageChange] Auto page change stopped")
    }
    
    /**
     * Convert duration string (HH:mm:ss) sang milliseconds
     */
    private fun getTotalDurationMs(media: Media): Long {
        val durationString = media.thoiLuongTrinhChieu ?: "00:00:05"
        return try {
            val localTime = LocalTime.parse(durationString)
            val hours = localTime.hour
            val minutes = localTime.minute
            val seconds = localTime.second
            val totalMs = (hours * 3600 + minutes * 60 + seconds) * 1000L
            Log.d(TAG, "[getTotalDurationMs] Parsed duration: $durationString = ${totalMs}ms")
            totalMs
        } catch (e: Exception) {
            Log.e(TAG, "[getTotalDurationMs] Error parsing duration: $durationString, using default 5000ms", e)
            5000L
        }
    }

    override suspend fun preload(media: Media): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                // Preload bằng cách cache trang đầu
                PdfCacheManager.cacheFirstPage(media.urlFile ?: "")
                Log.d(TAG, "PDF preloaded: ${media.urlFile}")
                true
            } catch (e: Exception) {
                Log.e(TAG, "Error preloading PDF: ${e.message}", e)
                false
            }
        }
    }

    override fun release() {
        Log.d(TAG, "========== PDF RELEASE START ==========")
        Log.d(TAG, "[release] Instance: ${this.hashCode()}")
        Log.d(TAG, "[release] isReleased BEFORE: $isReleased")
        Log.d(TAG, "[release] Container child count BEFORE release: ${currentContainer?.childCount ?: 0}")
        Log.d(TAG, "[release] Container reference: ${currentContainer?.javaClass?.simpleName}")
        Log.d(TAG, "[release] Container hash: ${currentContainer?.hashCode()}")
        Log.d(TAG, "[release] autoPageChangeJob active: ${autoPageChangeJob?.isActive}")
        Log.d(TAG, "[release] scope active: ${scope?.isActive}")
        
        // FIXED: Set flag TRƯỚC khi stop auto page change (tránh race condition)
        // Nếu auto page change đã schedule renderPage(), nó sẽ check flag này và skip
        if (!isReleased) {
            isReleased = true
            Log.d(TAG, "[release] Set isReleased = true")
        } else {
            Log.w(TAG, "[release] Already released, skipping...")
            return
        }
        
        Log.d(TAG, "[release] Stopping auto page change...")
        stopAutoPageChange()
        
        Log.d(TAG, "[release] Closing PdfRenderer...")
        pdfRenderer?.close()
        pdfRenderer = null
        
        Log.d(TAG, "[release] Closing ParcelFileDescriptor...")
        pdfFileDescriptor?.close()
        pdfFileDescriptor = null
        
        Log.d(TAG, "[release] Clearing ImageView reference...")
        currentImageView = null
        
        // QUAN TRỌNG: Chỉ removeAllViews() nếu container không null
        // Và log để debug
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
        
        currentPage = 0
        totalPages = 0
        Log.d(TAG, "========== PDF RELEASE COMPLETE ==========")
    }

    override fun pause() {
        // PDF không cần pause
    }

    override fun resume() {
        // PDF không cần resume
    }
}

