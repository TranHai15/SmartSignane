package com.gosmartsignage.player.media

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.Log
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.appcompat.widget.AppCompatImageView
import com.gosmartsignage.player.data.model.Media
import com.gosmartsignage.player.utils.FileUtils.getUrlFromFile
import kotlinx.coroutines.*
import java.io.File
import java.time.LocalTime

/**
 * PDF Renderer - Render PDF với hiệu ứng Slide (Trượt ngang)
 */
class PdfRendererWrapper : MediaRenderer {

    // Double Buffering
    private var frontImageView: ImageView? = null 
    private var backImageView: ImageView? = null  
    
    private var currentContainer: ViewGroup? = null
    private var pdfRenderer: PdfRenderer? = null
    private var pdfFileDescriptor: ParcelFileDescriptor? = null
    private var currentPage = 0
    private var totalPages = 0
    private var autoPageChangeJob: Job? = null
    private var scope: CoroutineScope? = null
    private var isReleased = false

    companion object {
        private const val TAG = "PdfRendererWrapper"
        private const val SLIDE_DURATION = 800L // 800ms cho hiệu ứng trượt
    }

    override fun render(container: ViewGroup, media: Media) {
        release()
        isReleased = false
        currentContainer = container
        
        container.removeAllViews()

        // Back Image (Trang sau - sẽ trượt vào)
        backImageView = createImageView(container)
        container.addView(backImageView)
        
        // Front Image (Trang hiện tại - sẽ trượt ra)
        frontImageView = createImageView(container)
        container.addView(frontImageView)
        
        val filePath = getUrlFromFile(container.context, media.urlFile ?: "")
        if (filePath.isBlank()) return

        try {
            val file = if (filePath.startsWith("file://")) File(filePath.removePrefix("file://")) else File(filePath)
            if (!file.exists() || !file.canRead()) return

            pdfFileDescriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            pdfRenderer = PdfRenderer(pdfFileDescriptor!!)
            totalPages = pdfRenderer!!.pageCount
            currentPage = 0

            startAutoPageChange(media)
            
        } catch (e: Exception) {
            Log.e(TAG, "ERROR: ${e.message}")
        }
    }

    private fun createImageView(container: ViewGroup): AppCompatImageView {
        return AppCompatImageView(container.context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setBackgroundColor(Color.BLACK)
            translationX = 0f // Mặc định ở giữa
        }
    }

    private suspend fun renderPage(pageIndex: Int) {
        if (isReleased || pdfRenderer == null || currentContainer == null) return

        val bitmap = withContext(Dispatchers.IO) {
            try {
                if (isReleased || pdfRenderer == null) return@withContext null
                val page = pdfRenderer!!.openPage(pageIndex)
                
                val context = currentContainer!!.context
                val displayMetrics = context.resources.displayMetrics
                val screenWidth = displayMetrics.widthPixels
                val scale = screenWidth.toFloat() / page.width.toFloat()
                val scaledHeight = (page.height * scale).toInt()
                
                val bmp = Bitmap.createBitmap(screenWidth, scaledHeight, Bitmap.Config.ARGB_8888)
                bmp.eraseColor(Color.WHITE) // Nền trắng
                
                val matrix = Matrix().apply { postScale(scale, scale) }
                page.render(bmp, null, matrix, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                page.close()
                bmp
            } catch (e: Exception) { null }
        }

        if (bitmap != null && !isReleased) {
            val back = backImageView ?: return
            val front = frontImageView ?: return
            val width = currentContainer?.width?.toFloat() ?: 1080f

            // Logic SLIDE:
            // 1. Chuẩn bị ảnh mới ở bên phải màn hình (off-screen)
            back.setImageBitmap(bitmap)
            back.translationX = width 
            back.visibility = android.view.View.VISIBLE
            back.bringToFront() // Đưa lên trên

            // 2. Animation đồng thời
            // Trang cũ (front) trượt sang trái
            front.animate()
                .translationX(-width)
                .setDuration(SLIDE_DURATION)
                .start()

            // Trang mới (back) trượt vào giữa
            back.animate()
                .translationX(0f)
                .setDuration(SLIDE_DURATION)
                .withEndAction {
                    // Sau khi trượt xong, reset trang cũ
                    front.translationX = width // Đưa về vị trí chờ bên phải (hoặc reset)
                    // Hoán đổi vai trò
                    val temp = frontImageView
                    frontImageView = backImageView
                    backImageView = temp
                }
                .start()
            
            currentPage = pageIndex
        }
    }
    
    private fun startAutoPageChange(media: Media) {
        stopAutoPageChange()
        if (totalPages <= 1) {
            scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
            scope!!.launch { renderPage(0) }
            return
        }

        val durationString = media.thoiLuongTrinhChieu ?: "00:00:10"
        val totalDuration = try {
            val localTime = LocalTime.parse(durationString)
            (localTime.hour * 3600 + localTime.minute * 60 + localTime.second) * 1000L
        } catch (e: Exception) { 10000L }

        val pageDuration = maxOf(3000L, totalDuration / totalPages)

        scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
        autoPageChangeJob = scope!!.launch {
            var page = 0
            // Render trang đầu tiên ngay lập tức (không cần hiệu ứng)
             if (isReleased || pdfRenderer == null) return@launch
             // Load trang 0 trực tiếp vào front để hiển thị ngay
             val firstBmp = withContext(Dispatchers.IO) {
                 try {
                     val p = pdfRenderer!!.openPage(0)
                     val w = currentContainer?.resources?.displayMetrics?.widthPixels ?: 1080
                     val s = w.toFloat() / p.width
                     val h = (p.height * s).toInt()
                     val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                     b.eraseColor(Color.WHITE)
                     p.render(b, null, Matrix().apply { postScale(s, s) }, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                     p.close()
                     b
                 } catch (e: Exception) { null }
             }
             if (firstBmp != null) {
                 frontImageView?.setImageBitmap(firstBmp)
                 frontImageView?.translationX = 0f
             }
             
             // Đợi rồi bắt đầu loop từ trang 1
             delay(pageDuration)
             page = 1

            while (isActive) {
                renderPage(page)
                delay(pageDuration)
                page++
                if (page >= totalPages) page = 0
            }
        }
    }
    
    private fun stopAutoPageChange() {
        autoPageChangeJob?.cancel()
        autoPageChangeJob = null
        scope?.cancel()
        scope = null
    }

    override suspend fun preload(media: Media): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                PdfCacheManager.cacheFirstPage(media.urlFile ?: "")
                true
            } catch (e: Exception) { false }
        }
    }

    override fun release() {
        isReleased = true
        stopAutoPageChange()
        
        try {
            pdfRenderer?.close()
            pdfFileDescriptor?.close()
        } catch (e: Exception) {}
        
        pdfRenderer = null
        pdfFileDescriptor = null
        
        frontImageView?.setImageBitmap(null)
        backImageView?.setImageBitmap(null)
        frontImageView = null
        backImageView = null
        
        currentContainer?.removeAllViews()
        currentContainer = null
    }

    override fun pause() {}
    override fun resume() {}
    override fun setVolume(volume: Float) {}
}
