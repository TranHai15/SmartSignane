package com.gosmartsignage.player.media

import android.content.Context
import android.util.Log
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
     * Preload image bằng Coil
     */
    private suspend fun preloadImage(context: Context, media: Media): Boolean {
        return try {
            val filePath = com.gosmartsignage.player.utils.FileUtils.getUrlFromFile(
                context, 
                media.urlFile ?: ""
            )
            
            if (filePath.isBlank()) {
                Log.e(TAG, "File path is blank for image preload")
                return false
            }
            
            val imageLoader = com.gosmartsignage.player.imageloader.ImageLoaderFactory.coil()
            if (imageLoader is com.gosmartsignage.player.imageloader.CoilImageLoader) {
                imageLoader.preloadImage(filePath)
                Log.d(TAG, "Image preloaded: ${media.urlFile}")
                true
            } else {
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error preloading image: ${e.message}", e)
            false
        }
    }

    /**
     * Preload video bằng ExoPlayer
     */
    private suspend fun preloadVideo(context: Context, media: Media): Boolean {
        return try {
            val filePath = com.gosmartsignage.player.utils.FileUtils.getUrlFromFile(
                context,
                media.urlFile ?: ""
            )
            
            if (filePath.isBlank()) {
                Log.e(TAG, "File path is blank for video preload")
                return false
            }
            
            val manager = ExoPlayerManager(context)
            manager.preloadVideo(filePath)
            Log.d(TAG, "Video preloaded: ${media.urlFile}")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error preloading video: ${e.message}", e)
            false
        }
    }

    /**
     * Preload PDF - Cache trang đầu
     */
    private suspend fun preloadPdf(_context: Context, media: Media): Boolean {
        // context parameter kept for future use
        return try {
            val url = media.urlFile ?: ""
            if (url.isBlank()) {
                Log.e(TAG, "URL is blank for PDF preload")
                return false
            }
            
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
    private suspend fun preloadPptx(_context: Context, media: Media): Boolean {
        // context parameter kept for future use
        // TODO: Implement khi có Apryse SDK
        Log.w(TAG, "PPTX preload not implemented yet: ${media.urlFile}")
        return false
    }
}
