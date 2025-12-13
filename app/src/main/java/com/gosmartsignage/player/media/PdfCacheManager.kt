package com.gosmartsignage.player.media

import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.Log
import com.gosmartsignage.player.AppPreferences
import com.gosmartsignage.player.utils.FileUtils.getUrlFromFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * PDF Cache Manager - Cache trang đầu của PDF để hiển thị nhanh
 * Dùng PdfRenderer native (không cần dependency)
 */
object PdfCacheManager {

    private const val TAG = "PdfCacheManager"
    
    // Cache map: URL -> Bitmap của trang đầu
    private val firstPageCache = mutableMapOf<String, Bitmap>()

    /**
     * Cache trang đầu của PDF từ URL
     * @return Bitmap của trang đầu, hoặc null nếu lỗi
     */
    suspend fun cacheFirstPage(url: String): Bitmap? {
        return withContext(Dispatchers.IO) {
            try {
                // Kiểm tra cache trước
                firstPageCache[url]?.let {
                    Log.d(TAG, "Cache hit for: $url")
                    return@withContext it
                }

                // Lấy file path từ URL
                val context = com.gosmartsignage.player.MainApplication.getApplicationContext()
                val filePath = getUrlFromFile(context, url)
                
                if (filePath.isBlank()) {
                    Log.e(TAG, "File path is blank for: $url")
                    return@withContext null
                }

                val file = if (filePath.startsWith("file://")) {
                    File(filePath.removePrefix("file://"))
                } else if (filePath.startsWith("content://")) {
                    // Content URI - cần xử lý khác
                    Log.w(TAG, "Content URI not fully supported for PDF cache: $filePath")
                    return@withContext null
                } else {
                    File(filePath)
                }

                if (!file.exists() || !file.canRead()) {
                    Log.e(TAG, "File not found or cannot read: ${file.absolutePath}")
                    return@withContext null
                }

                // Mở PDF với PdfRenderer
                val fileDescriptor = ParcelFileDescriptor.open(
                    file,
                    ParcelFileDescriptor.MODE_READ_ONLY
                )

                val pdfRenderer = PdfRenderer(fileDescriptor)
                
                if (pdfRenderer.pageCount == 0) {
                    Log.e(TAG, "PDF has no pages: $url")
                    pdfRenderer.close()
                    fileDescriptor.close()
                    return@withContext null
                }

                // Render trang đầu
                val page = pdfRenderer.openPage(0)
                val displayMetrics = context.resources.displayMetrics
                val screenWidth = displayMetrics.widthPixels
                
                // Scale để fit width, giữ aspect ratio
                val scale = screenWidth.toFloat() / page.width.toFloat()
                val scaledWidth = screenWidth
                val scaledHeight = (page.height * scale).toInt()
                
                val bitmap = Bitmap.createBitmap(
                    scaledWidth,
                    scaledHeight,
                    Bitmap.Config.ARGB_8888
                )
                
                val matrix = Matrix().apply {
                    postScale(scale, scale)
                }
                
                page.render(bitmap, null, matrix, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                page.close()
                pdfRenderer.close()
                fileDescriptor.close()

                // Cache bitmap
                firstPageCache[url] = bitmap
                Log.d(TAG, "First page cached for: $url (${bitmap.width}x${bitmap.height})")
                
                bitmap
            } catch (e: Exception) {
                Log.e(TAG, "Error caching first page: ${e.message}", e)
                null
            }
        }
    }

    /**
     * Lấy cached bitmap của trang đầu
     */
    fun getCachedFirstPage(url: String): Bitmap? {
        return firstPageCache[url]
    }

    /**
     * Xóa cache cho một URL
     */
    fun removeCache(url: String) {
        firstPageCache[url]?.recycle()
        firstPageCache.remove(url)
        Log.d(TAG, "Cache removed for: $url")
    }

    /**
     * Xóa toàn bộ cache
     */
    fun clearCache() {
        firstPageCache.values.forEach { it.recycle() }
        firstPageCache.clear()
        Log.d(TAG, "All cache cleared")
    }

    /**
     * Get cache size
     */
    fun getCacheSize(): Int {
        return firstPageCache.size
    }
}

