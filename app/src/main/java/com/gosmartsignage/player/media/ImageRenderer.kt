package com.gosmartsignage.player.media

import android.util.Log
import android.view.ViewGroup
import android.widget.ImageView
import androidx.appcompat.widget.AppCompatImageView
import com.gosmartsignage.player.data.model.Media
import com.gosmartsignage.player.imageloader.ImageLoaderFactory
import com.gosmartsignage.player.utils.FileUtils.getUrlFromFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Image Renderer - Render image bằng Coil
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
        
        // Tạo ImageView mới
        Log.d(TAG, "[render] Creating ImageView...")
        val imageView = AppCompatImageView(container.context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setBackgroundColor(android.graphics.Color.BLACK) // Background đen
        }
        
        Log.d(TAG, "[render] Adding ImageView to container...")
        container.addView(imageView)
        currentImageView = imageView
        Log.d(TAG, "[render] Container child count AFTER addView: ${container.childCount}")
        
        // Load image
        val filePath = getUrlFromFile(container.context, media.urlFile ?: "")
        if (filePath.isNotBlank()) {
            Log.d(TAG, "[render] Loading image from: $filePath")
            // Dùng String URL thay vì Uri
            ImageLoaderFactory.coil().loadImage(
                container,
                filePath,  // String URL
                imageView,
                null,
                false
            )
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
                val filePath = getUrlFromFile(context, media.urlFile ?: "")
                
                if (filePath.isBlank()) {
                    Log.e(TAG, "File path is blank for preload: ${media.urlFile}")
                    return@withContext false
                }
                
                // Preload bằng Coil
                val coilLoader = ImageLoaderFactory.coil()
                if (coilLoader is com.gosmartsignage.player.imageloader.CoilImageLoader) {
                    coilLoader.preloadImage(filePath)
                }
                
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

    override fun setVolume(volume: Float) {
        // Image không có tiếng
    }
}

