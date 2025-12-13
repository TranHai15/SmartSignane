package com.gosmartsignage.player.media

import android.content.Context
import com.gosmartsignage.player.data.model.Media

/**
 * Factory để tạo MediaRenderer phù hợp theo media type
 */
object MediaRendererFactory {

    /**
     * Tạo MediaRenderer dựa trên media type
     */
    fun createRenderer(context: Context, media: Media): MediaRenderer {
        val mediaType = getMediaType(media)
        
        return when (mediaType) {
            MediaType.IMAGE -> ImageRenderer()
            MediaType.VIDEO -> VideoRenderer(context)
            MediaType.PDF -> PdfRendererWrapper()
            MediaType.PPTX -> {
                // TODO: Implement PptxRenderer khi có Apryse SDK
                // Tạm thời fallback về ImageRenderer
                ImageRenderer()
            }
        }
    }

    /**
     * Xác định media type từ Media object (public để dùng ở nơi khác)
     */
    fun getMediaType(media: Media): MediaType {
        val fileName = media.urlFile?.lowercase() ?: ""
        val mediaType = media.mediaType?.lowercase() ?: ""
        
        return when {
            // Video
            mediaType == "video" || 
            fileName.endsWith(".mp4") || 
            fileName.endsWith(".avi") || 
            fileName.endsWith(".mov") || 
            fileName.endsWith(".mkv") -> MediaType.VIDEO
            
            // PDF
            mediaType == "pdf" || 
            fileName.endsWith(".pdf") -> MediaType.PDF
            
            // PPTX
            mediaType == "pptx" || 
            mediaType == "ppt" ||
            fileName.endsWith(".pptx") || 
            fileName.endsWith(".ppt") -> MediaType.PPTX
            
            // Image (default)
            else -> MediaType.IMAGE
        }
    }

    enum class MediaType {
        IMAGE, VIDEO, PDF, PPTX
    }
}

