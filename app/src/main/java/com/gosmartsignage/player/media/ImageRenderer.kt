package com.gosmartsignage.player.media

import android.content.res.Configuration
import android.graphics.Point
import android.graphics.drawable.Drawable
import android.net.Uri
import android.util.Log
import android.view.Display
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.appcompat.widget.AppCompatImageView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.engine.GlideException
import com.bumptech.glide.request.RequestListener
import com.bumptech.glide.request.target.Target
import com.gosmartsignage.player.data.model.Media
import com.gosmartsignage.player.utils.FileUtils.getUrlFromFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Image Renderer - Render image bằng Glide (giống code cũ)
 */
class ImageRenderer : MediaRenderer {

    private var currentImageView: ImageView? = null
    private var currentContainer: ViewGroup? = null

    companion object {
        private const val TAG = "ImageRenderer"
    }

    override fun render(container: ViewGroup, media: Media) {
        Log.d(TAG, "========== IMAGE RENDER START ==========")
        Log.d(TAG, "[render] Media URL: ${media.urlFile}")
        Log.d(TAG, "[render] Container child count BEFORE: ${container.childCount}")
        Log.d(TAG, "[render] Container visibility: ${container.visibility}")
        
        currentContainer = container
        
        // Xóa views cũ
        Log.d(TAG, "[render] Removing old views...")
        container.removeAllViews()
        Log.d(TAG, "[render] Container child count AFTER removeAllViews: ${container.childCount}")
        
        // Tạo ImageView mới với wrap_content để tính toán kích thước sau
        Log.d(TAG, "[render] Creating ImageView...")
        val imageView = AppCompatImageView(container.context).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = android.view.Gravity.CENTER
            }
            scaleType = ImageView.ScaleType.FIT_CENTER
            setBackgroundColor(android.graphics.Color.WHITE) // Background trắng để thấy image
        }
        
        Log.d(TAG, "[render] Adding ImageView to container...")
        container.addView(imageView)
        currentImageView = imageView
        Log.d(TAG, "[render] Container child count AFTER addView: ${container.childCount}")
        
        // Load image bằng Glide với RequestListener để lấy kích thước
        val mediaFile = getUrlFromFile(container.context, media.urlFile ?: "")
        if (mediaFile.isNotBlank()) {
            Log.d(TAG, "[render] Loading image from: $mediaFile")
            Glide.with(container.context)
                .load(Uri.parse(mediaFile))
                .listener(object : RequestListener<Drawable> {
                    override fun onLoadFailed(
                        e: GlideException?,
                        model: Any?,
                        target: Target<Drawable>?,
                        isFirstResource: Boolean
                    ): Boolean {
                        Log.e(TAG, "[render] Image load failed: ${e?.message}")
                        return false
                    }

                    override fun onResourceReady(
                        resource: Drawable?,
                        model: Any?,
                        target: Target<Drawable>?,
                        dataSource: DataSource?,
                        isFirstResource: Boolean
                    ): Boolean {
                        // Lấy kích thước ảnh và tính toán layout
                        resource?.let { drawable ->
                            val imageWidth = drawable.intrinsicWidth
                            val imageHeight = drawable.intrinsicHeight
                            Log.d(TAG, "[render] Image loaded: ${imageWidth}x${imageHeight}")
                            
                            if (imageWidth > 0 && imageHeight > 0) {
                                adjustImageSize(imageView, imageWidth, imageHeight)
                            }
                        }
                        return false // Cho phép Glide tiếp tục xử lý
                    }
                })
                .into(imageView)
            Log.d(TAG, "[render] Image load request sent")
            Log.d(TAG, "========== IMAGE RENDER COMPLETE ==========")
        } else {
            Log.e(TAG, "[render] ERROR: File path is blank for: ${media.urlFile}")
            Log.d(TAG, "========== IMAGE RENDER FAILED ==========")
        }
    }

    override suspend fun preload(media: Media): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                val context = com.gosmartsignage.player.MainApplication.getApplicationContext()
                val mediaFile = getUrlFromFile(context, media.urlFile ?: "")
                
                if (mediaFile.isBlank()) {
                    Log.e(TAG, "File path is blank for preload: ${media.urlFile}")
                    return@withContext false
                }
                
                // Preload bằng Glide (giống code cũ)
                Glide.with(context)
                    .load(Uri.parse(mediaFile))
                    .preload()
                
                Log.d(TAG, "Image preloaded: ${media.urlFile}")
                true
            } catch (e: Exception) {
                Log.e(TAG, "Error preloading image: ${e.message}", e)
                false
            }
        }
    }

    override fun release() {
        Log.d(TAG, "========== IMAGE RELEASE START ==========")
        Log.d(TAG, "[release] Container child count BEFORE release: ${currentContainer?.childCount ?: 0}")
        Log.d(TAG, "[release] Container reference: ${currentContainer?.javaClass?.simpleName}")
        
        currentImageView?.setImageDrawable(null)
        currentImageView = null
        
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
        Log.d(TAG, "========== IMAGE RELEASE COMPLETE ==========")
    }

    override fun pause() {
        // Image không cần pause
    }

    override fun resume() {
        // Image không cần resume
    }
    
    /**
     * Tính toán và điều chỉnh kích thước ảnh để fit vào màn hình nhưng giữ tỷ lệ
     * Ảnh sẽ luôn ở giữa màn hình với khoảng trắng xung quanh nếu cần
     */
    private fun adjustImageSize(imageView: ImageView, imageWidth: Int, imageHeight: Int) {
        try {
            // Lấy kích thước màn hình
            val windowManager = imageView.context.getSystemService(android.content.Context.WINDOW_SERVICE) as WindowManager
            val display: Display = windowManager.defaultDisplay
            val screenSize = Point()
            display.getSize(screenSize)
            val screenWidth = screenSize.x
            val screenHeight = screenSize.y
            
            // Kiểm tra orientation
            val orientation = imageView.context.resources.configuration.orientation
            val isPortrait = orientation == Configuration.ORIENTATION_PORTRAIT
            
            Log.d(TAG, "[adjustImageSize] Image size: ${imageWidth}x${imageHeight}")
            Log.d(TAG, "[adjustImageSize] Screen size: ${screenWidth}x${screenHeight}, Orientation: ${if (isPortrait) "PORTRAIT" else "LANDSCAPE"}")
            
            // Tính toán tỷ lệ ảnh
            val imageAspectRatio = imageWidth.toFloat() / imageHeight.toFloat()
            val screenAspectRatio = screenWidth.toFloat() / screenHeight.toFloat()
            
            // Tính toán kích thước hiển thị để fit vào màn hình nhưng giữ tỷ lệ
            val displayWidth: Int
            val displayHeight: Int
            
            if (imageAspectRatio > screenAspectRatio) {
                // Ảnh rộng hơn màn hình -> fit theo width
                displayWidth = screenWidth
                displayHeight = (screenWidth / imageAspectRatio).toInt()
            } else {
                // Ảnh cao hơn màn hình -> fit theo height
                displayHeight = screenHeight
                displayWidth = (screenHeight * imageAspectRatio).toInt()
            }
            
            Log.d(TAG, "[adjustImageSize] Calculated display size: ${displayWidth}x${displayHeight}")
            
            // Cập nhật layoutParams của ImageView
            val layoutParams = imageView.layoutParams as FrameLayout.LayoutParams
            layoutParams.width = displayWidth
            layoutParams.height = displayHeight
            layoutParams.gravity = android.view.Gravity.CENTER
            imageView.layoutParams = layoutParams
            
            Log.d(TAG, "[adjustImageSize] ImageView size adjusted to: ${displayWidth}x${displayHeight}")
            
        } catch (e: Exception) {
            Log.e(TAG, "[adjustImageSize] Error adjusting image size: ${e.message}", e)
        }
    }
}

