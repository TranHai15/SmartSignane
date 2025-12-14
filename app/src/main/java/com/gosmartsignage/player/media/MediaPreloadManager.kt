package com.gosmartsignage.player.media

import android.content.Context
import android.net.Uri
import android.util.Log
import com.bumptech.glide.Glide
import com.gosmartsignage.player.data.model.Media
import com.gosmartsignage.player.media.MediaRendererFactory.MediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Media Preload Manager - Quản lý preload các loại media
 */
object MediaPreloadManager {

    private const val TAG = "MediaPreloadManager"

    /**
     * Preload media (tự động detect type và preload)
     */
    suspend fun preloadMedia(context: Context, media: Media): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                val mediaType = MediaRendererFactory.getMediaType(media)
                
                when (mediaType) {
                    MediaType.IMAGE -> preloadImage(context, media)
                    MediaType.VIDEO -> preloadVideo(context, media)
                    MediaType.PDF -> preloadPdf(context, media)
                    MediaType.PPTX -> preloadPptx(context, media)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error preloading media: ${e.message}", e)
                MediaErrorHandler.handlePreloadError(media, e)
                false
            }
        }
    }

    /**
     * Preload image bằng Glide (giống code cũ)
     */
    private suspend fun preloadImage(context: Context, media: Media): Boolean {
        return try {
            val mediaFile = com.gosmartsignage.player.utils.FileUtils.getUrlFromFile(
                context, 
                media.urlFile ?: ""
            )
            
            if (mediaFile.isBlank()) {
                Log.e(TAG, "File path is blank for image preload")
                return false
            }
            
            // Preload bằng Glide (giống ImageRenderer.preload())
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

    /**
     * Preload video (code cũ không có preload riêng, chỉ download file)
     */
    private suspend fun preloadVideo(context: Context, media: Media): Boolean {
        return try {
            val mediaFile = com.gosmartsignage.player.utils.FileUtils.getUrlFromFile(
                context,
                media.urlFile ?: ""
            )
            
            if (mediaFile.isBlank()) {
                Log.e(TAG, "File path is blank for video preload")
                return false
            }
            
            // Code cũ không có preload riêng cho video, chỉ download file
            // File đã được download trước đó, nên chỉ cần return true
            Log.d(TAG, "Video preloaded (file already downloaded): ${media.urlFile}")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error preloading video: ${e.message}", e)
            false
        }
    }

    /**
     * Preload PDF - Cache trang đầu
     */
    @Suppress("UNUSED_PARAMETER")
    private suspend fun preloadPdf(context: Context, media: Media): Boolean {
        return try {
            val url = media.urlFile ?: ""
            if (url.isBlank()) {
                Log.e(TAG, "URL is blank for PDF preload")
                return false
            }
            
            // Context is kept for future use but not currently needed
            val bitmap = PdfCacheManager.cacheFirstPage(url)
            if (bitmap != null) {
                Log.d(TAG, "PDF preloaded: $url")
                true
            } else {
                Log.w(TAG, "PDF preload failed: $url")
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error preloading PDF: ${e.message}", e)
            false
        }
    }

    /**
     * Preload PPTX (tạm thời return false - chưa implement)
     */
    @Suppress("UNUSED_PARAMETER")
    private suspend fun preloadPptx(context: Context, media: Media): Boolean {
        // TODO: Implement khi có Apryse SDK
        // Context will be needed when implementing PPTX preload
        Log.w(TAG, "PPTX preload not implemented yet: ${media.urlFile}")
        return false
    }
}
