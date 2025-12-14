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
     * 
     * Thứ tự ưu tiên:
     * 1. Loai (int code) - CHÍNH XÁC NHẤT (1=Image, 2=Video, 3=PDF, 5=PPTX)
     * 2. File extension (từ TenFile hoặc UrlFile) - khi Loai = 0 hoặc không có
     * 3. mediaType (string) - chỉ khi Loai = 0 và không có extension
     * 4. Default: Image
     * 
     * Lưu ý: Dựa vào Loai làm nguồn chính xác nhất, không phụ thuộc vào mediaType
     */
    fun getMediaType(media: Media): MediaType {
        val fileName = getFileName(media)?.lowercase() ?: ""
        val mediaType = media.mediaType?.lowercase() ?: ""
        val loai = media.loai ?: 0
        
        android.util.Log.d("MediaRendererFactory", "Determining media type for MediaID=${media.mediaID}:")
        android.util.Log.d("MediaRendererFactory", "  - Loai: $loai")
        android.util.Log.d("MediaRendererFactory", "  - mediaType: $mediaType")
        android.util.Log.d("MediaRendererFactory", "  - fileName: $fileName")
        
        return when {
            // ✅ Ưu tiên 1: Loai (int code) - CHÍNH XÁC NHẤT
            loai == 1 -> {
                android.util.Log.d("MediaRendererFactory", "  → Determined: IMAGE (from Loai=1)")
                MediaType.IMAGE
            }
            loai == 2 -> {
                android.util.Log.d("MediaRendererFactory", "  → Determined: VIDEO (from Loai=2)")
                MediaType.VIDEO
            }
            loai == 3 -> {
                android.util.Log.d("MediaRendererFactory", "  → Determined: PDF (from Loai=3)")
                MediaType.PDF
            }
            loai == 5 -> {
                android.util.Log.d("MediaRendererFactory", "  → Determined: PPTX (from Loai=5)")
                MediaType.PPTX
            }
            
            // ✅ Ưu tiên 2: mediaType (nếu != "unknown")
            mediaType == "video" -> {
                android.util.Log.d("MediaRendererFactory", "  → Determined: VIDEO (from mediaType)")
                MediaType.VIDEO
            }
            mediaType == "image" -> {
                android.util.Log.d("MediaRendererFactory", "  → Determined: IMAGE (from mediaType)")
                MediaType.IMAGE
            }
            mediaType == "pdf" -> {
                android.util.Log.d("MediaRendererFactory", "  → Determined: PDF (from mediaType)")
                MediaType.PDF
            }
            mediaType == "pptx" || mediaType == "ppt" -> {
                android.util.Log.d("MediaRendererFactory", "  → Determined: PPTX (from mediaType)")
                MediaType.PPTX
            }
            
            // ✅ Ưu tiên 3: File extension
            fileName.endsWith(".mp4") || 
            fileName.endsWith(".avi") || 
            fileName.endsWith(".mov") || 
            fileName.endsWith(".mkv") -> {
                android.util.Log.d("MediaRendererFactory", "  → Determined: VIDEO (from extension)")
                MediaType.VIDEO
            }
            
            fileName.endsWith(".pdf") -> {
                android.util.Log.d("MediaRendererFactory", "  → Determined: PDF (from extension)")
                MediaType.PDF
            }
            
            fileName.endsWith(".pptx") || 
            fileName.endsWith(".ppt") -> {
                android.util.Log.d("MediaRendererFactory", "  → Determined: PPTX (from extension)")
                MediaType.PPTX
            }
            
            // ✅ Fallback: Image (default)
            else -> {
                android.util.Log.w("MediaRendererFactory", "  → Determined: IMAGE (default fallback)")
                MediaType.IMAGE
            }
        }
    }
    
    /**
     * Get file name từ TenFile hoặc UrlFile
     * Ưu tiên TenFile (chính xác hơn)
     */
    private fun getFileName(media: Media): String? {
        // Ưu tiên TenFile (chính xác hơn)
        if (!media.tenFile.isNullOrBlank()) {
            return media.tenFile
        }
        
        // Fallback: Extract từ UrlFile
        val urlFile = media.urlFile ?: return null
        // Normalize URL: replace backslash với forward slash
        val normalizedUrl = urlFile.replace("\\", "/")
        return normalizedUrl.substringAfterLast("/")
    }

    enum class MediaType {
        IMAGE, VIDEO, PDF, PPTX
    }
}

