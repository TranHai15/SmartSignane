package com.gosmartsignage.player.ui.widget

/**
 * @deprecated Đã thay thế bằng InfiniteLoopController + MediaRenderer system
 * Xem CLEANUP_OLD_FILES.md để biết thêm chi tiết
 * File này sẽ bị xóa sau khi test xong
 */

import android.annotation.SuppressLint
import android.net.Uri
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.widget.FrameLayout
import android.widget.ImageView
import kotlinx.coroutines.*
import androidx.core.content.FileProvider
import androidx.core.view.doOnAttach
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.RecyclerView.ViewHolder
import com.bumptech.glide.Glide
import com.gosmartsignage.player.R
import com.gosmartsignage.player.data.model.MediaDownloadModel
import com.gosmartsignage.player.ui.MyVideoView
import com.gosmartsignage.player.utils.FileUtils.getUrlFromFile
import java.io.File

class InfinitePagerAdapter : RecyclerView.Adapter<ViewHolder>() {

    companion object {
        const val IMAGE = 0
        const val VIDEO = 1
        const val PDF = 2
        const val PLAY_MEDIA_PAYLOAD = "PLAY_MEDIA_PAYLOAD"
        const val PAUSE_MEDIA_PAYLOAD = "PAUSE_MEDIA_PAYLOAD"
        const val RESUME_MEDIA_PAYLOAD = "RESUME_MEDIA_PAYLOAD"
    }

    var callback: IPlayerCallback? = null

    private val dataSet: MutableList<MediaDownloadModel> = mutableListOf()

    private val actuallyDataSet: MutableList<MediaDownloadModel> = mutableListOf()

    @SuppressLint("NotifyDataSetChanged")
    fun resetData(mediaList: MutableList<MediaDownloadModel>) {
        Log.d(
            "scp",
            "size: ${mediaList.size}\n" +
                    "data: $mediaList"
        )
        dataSet.clear()
        dataSet.addAll(mediaList)
        actuallyDataSet.clear()
        actuallyDataSet.addAll(dataSet)
        notifyDataSetChanged()
    }

    private fun getItemAtPosition(position: Int): MediaDownloadModel {
        val realPosition = position % actuallyDataSet.size
        return actuallyDataSet[realPosition]
    }

    override fun getItemViewType(position: Int): Int {
        val realPosition = position % actuallyDataSet.size
        val mediaInfo = actuallyDataSet[realPosition]
        val mediaType = mediaInfo.mediaType?.lowercase() ?: ""
        val fileName = mediaInfo.nameFile?.lowercase() ?: ""
        
        // Kiểm tra file extension nếu mediaType không đúng
        val isPdfByExtension = fileName.endsWith(".pdf", ignoreCase = true)
        val isVideoByExtension = fileName.endsWith(".mp4", ignoreCase = true) || 
                                 fileName.endsWith(".avi", ignoreCase = true) ||
                                 fileName.endsWith(".mov", ignoreCase = true) ||
                                 fileName.endsWith(".mkv", ignoreCase = true)
        
        Log.d("scp", "getItemViewType: mediaType=$mediaType, fileName=$fileName, isPdfByExtension=$isPdfByExtension")
        
        return when {
            mediaType == "video" || isVideoByExtension -> VIDEO
            mediaType == "pdf" || isPdfByExtension -> PDF  // ✅ Kiểm tra extension nếu mediaType sai
            else -> IMAGE
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
//        parent.layoutTransition.setAnimateParentHierarchy(false)
        return when (viewType) {
            VIDEO -> {
                val view = LayoutInflater.from(parent.context)
                    .inflate(R.layout.item_play_video, parent, false)
                VideoVH(view)
            }
            PDF -> {
                val view = LayoutInflater.from(parent.context)
                    .inflate(R.layout.item_play_pdf, parent, false)
                PdfVH(view)
            }
            else -> {  // IMAGE
                val view = LayoutInflater.from(parent.context)
                    .inflate(R.layout.item_play_image, parent, false)
                ImageVH(view)
            }
        }
    }

    override fun getItemCount(): Int {
        val count = if (actuallyDataSet.size == 0) {
            0
        } else {
            Int.MAX_VALUE - (Int.MAX_VALUE % actuallyDataSet.size)
        }
        Log.e("PlayerView", "getItemCount: $count")
        return count
//        return actuallyDataSet.size
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        Log.e("PlayerView", "onBindViewHolder: $position")
        when (holder) {
            is ImageVH -> holder.onBind(getItemAtPosition(position))
            is VideoVH -> holder.onBind(getItemAtPosition(position))
            is PdfVH -> holder.onBind(getItemAtPosition(position))
        }
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int, payloads: MutableList<Any>) {
        super.onBindViewHolder(holder, position, payloads)
        when (holder) {
            is ImageVH -> holder.onBind(getItemAtPosition(position), payloads)
            is VideoVH -> holder.onBind(getItemAtPosition(position), payloads)
            is PdfVH -> holder.onBind(getItemAtPosition(position), payloads)
        }
    }

    override fun onViewAttachedToWindow(holder: ViewHolder) {
        super.onViewAttachedToWindow(holder)
        Log.e("PlayerView", "onViewAttachedToWindow: ${holder.adapterPosition}")
        when (holder) {
            is VideoVH -> holder.startVideo()
            is PdfVH -> {
                // PDF chỉ cần hiển thị, không cần play
            }
        }
    }

    override fun onViewDetachedFromWindow(holder: ViewHolder) {
        super.onViewDetachedFromWindow(holder)
        Log.e("PlayerView", "onViewDetachedFromWindow: ${holder.adapterPosition}")
        // Cleanup PDF auto-scroll khi ViewHolder bị detach
        if (holder is PdfVH) {
            holder.onViewRecycled()
        }
        when (holder) {
            is VideoVH -> holder.stopVideo()
            is PdfVH -> holder.onViewRecycled() // Dừng auto-scroll khi detach
        }
    }

    fun playMedia(currentItem: Int) {
        notifyItemChanged(currentItem, PLAY_MEDIA_PAYLOAD)
        callback?.onPlayerStart(currentItem, getItemAtPosition(currentItem))
    }

    fun pauseMedia(currentItem: Int) {
        notifyItemChanged(currentItem, PAUSE_MEDIA_PAYLOAD)

    }

    fun resumeMedia(currentItem: Int) {
        notifyItemChanged(currentItem, RESUME_MEDIA_PAYLOAD)
    }

    inner class ImageVH(itemView: View) : ViewHolder(itemView) {

        val ivImage: ImageView = itemView.findViewById(R.id.ivImageAds)

        init {
            itemView.doOnAttach {
                val flView = itemView.findViewById<FrameLayout>(R.id.flImageView)
                flView.layoutTransition?.setAnimateParentHierarchy(false)
                Log.e("PlayerView", "layoutTransition ${(flView as ViewGroup).layoutTransition}")
            }
        }

        fun onBind(mediaInfo: MediaDownloadModel) {
            val mediaFile = getUrlFromFile(ivImage.context, mediaInfo.nameFile ?: "")
            Log.d("scp", "mediaFile Image: $mediaFile")
            Glide.with(ivImage.context)
                .load(Uri.parse(mediaFile))
                .centerInside()  // ✅ Fit màn hình, giữ tỷ lệ, không cắt
                .into(ivImage)
        }

        fun onBind(mediaInfo: MediaDownloadModel, payloads: MutableList<Any>) {
//            ImageLoaderFactory.glide()
//                .loadImage(itemView, Uri.parse(mediaInfo.mediaPath), ivImage, onError = {
//                    Log.e("TAG", "ImageLoaderFactory: loadImage error ${mediaInfo.mediaName}")
//                }, onComplete = {
////                        progressBar.visibility = View.GONE
//                    Log.e("TAG", "ImageLoaderFactory: loadImage success ${mediaInfo.mediaName}")
//                })

//            if (payloads.firstOrNull() == PLAY_MEDIA_PAYLOAD) {
//                callback?.onPlayerStart(actuallyDataSet.indexOf(mediaInfo), mediaInfo)
//            }
        }
    }

    inner class VideoVH(itemView: View) : ViewHolder(itemView) {

        val videoView: MyVideoView = itemView.findViewById(R.id.videoView)

        init {
            itemView.doOnAttach {
                val flView = itemView.findViewById<FrameLayout>(R.id.flVideoView)
                flView.layoutTransition?.setAnimateParentHierarchy(false)
//                Log.e("TAG", "layoutTransition ${(flView as ViewGroup).layoutTransition}")
            }

            videoView.setOnCompletionListener {
                Log.e("PlayerView", "videoView: setOnCompletionListener")
                val position = adapterPosition
                if (position == RecyclerView.NO_POSITION || position >= actuallyDataSet.size) {
                    Log.e("PlayerView", "Invalid adapterPosition: $position, dataset size: ${actuallyDataSet.size}")
                    return@setOnCompletionListener
                }
                callback?.onPlayerStop(
                    adapterPosition,
                    mediaInfo = actuallyDataSet[position]
                )
            }
        }

        fun onBind(mediaInfo: MediaDownloadModel) {
            Log.e("PlayerView", "VideoVH onBind: $adapterPosition")
            val mediaFile = getUrlFromFile(videoView.context, mediaInfo.nameFile ?: "")
            Log.d("scp", "mediaFile Video: $mediaFile")
            videoView.setVideoURI(Uri.parse(mediaFile))
        }

        fun onBind(mediaInfo: MediaDownloadModel, payloads: MutableList<Any>) {
            Log.e(
                "PlayerView",
                "VideoVH onBind payloads: $adapterPosition ${payloads.firstOrNull()}"
            )
            if (payloads.firstOrNull() == PLAY_MEDIA_PAYLOAD) {
//                videoView.setVideoURI(Uri.parse(mediaInfo.mediaPath))
                videoView.start()

//                callback?.onPlayerStart(actuallyDataSet.indexOf(mediaInfo), mediaInfo)

            } else if (payloads.firstOrNull() == PAUSE_MEDIA_PAYLOAD) {
                videoView.pause()
            } else if (payloads.firstOrNull() == RESUME_MEDIA_PAYLOAD) {
                videoView.resume()
            }
        }

        fun startVideo() {
//            Log.e("PlayerView", "VideoVH startVideo: $adapterPosition")
//            videoView.start()
//            callback?.onPlayerStart(adapterPosition)
        }

        fun stopVideo() {
//            Log.e("PlayerView", "VideoVH stopVideo: $adapterPosition")
//            videoView.stopPlayback()
////            videoView.setVideoURI(null)
//            callback?.onPlayerStop(adapterPosition)
        }

    }

    inner class PdfVH(itemView: View) : ViewHolder(itemView) {
        // Thay PDFView bằng ImageView để dùng native PdfRenderer
        val pdfImageView: ImageView = itemView.findViewById(R.id.pdfImageView)
        private var pdfRenderer: PdfRenderer? = null
        private var pdfFileDescriptor: ParcelFileDescriptor? = null
        private var currentPage = 0
        private var totalPages = 0
        private var pdfDuration: Long = 30000L // Default 30 giây
        private var autoPageChangeJob: Job? = null

        fun onBind(mediaInfo: MediaDownloadModel) {
            // Dừng auto page change cũ nếu có
            stopAutoPageChange()
            
            // Cleanup resources cũ
            pdfRenderer?.close()
            pdfFileDescriptor?.close()
            pdfRenderer = null
            pdfFileDescriptor = null
            
            // Lưu duration để dùng cho auto page change
            pdfDuration = mediaInfo.duration ?: 30000L // Default 30 giây nếu không có
            
            val originalUrl = mediaInfo.nameFile ?: ""
            Log.d("PlayerView", "PDF onBind - originalUrl: $originalUrl, duration: ${pdfDuration}ms")
            
            // Reset về trang đầu
            currentPage = 0
            totalPages = 0
            
            // Lấy file path từ URL
            val pdfFile = getFileFromUrl(pdfImageView.context, originalUrl)
            
            if (pdfFile != null && pdfFile.exists() && pdfFile.canRead()) {
                try {
                    Log.d("PlayerView", "Loading PDF file: ${pdfFile.absolutePath}")
                    
                    // Mở PDF file với native PdfRenderer
                    pdfFileDescriptor = ParcelFileDescriptor.open(
                        pdfFile,
                        ParcelFileDescriptor.MODE_READ_ONLY
                    )
                    
                    pdfRenderer = PdfRenderer(pdfFileDescriptor!!)
                    totalPages = pdfRenderer!!.pageCount
                    
                    Log.d("PlayerView", "PDF loaded successfully: $totalPages pages")
                    
                    // Render trang đầu
                    renderPage(0)
                    
                    // Bắt đầu auto page change sau 1 giây
                    pdfImageView.postDelayed({
                        startAutoPageChange()
                    }, 1000)
                        
                } catch (e: Exception) {
                    Log.e("PlayerView", "Error loading PDF: ${e.message}", e)
                }
            } else {
                Log.e("PlayerView", "PDF file not found or cannot read: ${pdfFile?.absolutePath}")
            }
        }
        
        /**
         * Render page vào ImageView với scaling để fit màn hình
         */
        private fun renderPage(pageIndex: Int) {
            try {
                val page = pdfRenderer?.openPage(pageIndex) ?: return
                val displayMetrics = pdfImageView.context.resources.displayMetrics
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
                
                pdfImageView.setImageBitmap(bitmap)
                currentPage = pageIndex
                
                Log.d("PlayerView", "PDF page rendered: ${pageIndex + 1}/$totalPages")
                
            } catch (e: Exception) {
                Log.e("PlayerView", "Render page failed: ${e.message}", e)
            }
        }
        
        /**
         * Start auto page change với Coroutines
         */
        private fun startAutoPageChange() {
            if (totalPages <= 0) return
            
            val pageDuration = pdfDuration / totalPages
            
            autoPageChangeJob = CoroutineScope(Dispatchers.Main).launch {
                var page = 0
                while (isActive && page < totalPages) {
                    renderPage(page)
                    delay(pageDuration)
                    page++
                }
                // Loop lại
                if (isActive) {
                    currentPage = 0
                    startAutoPageChange()
                }
            }
        }
        
        /**
         * Lấy file từ URL
         */
        private fun getFileFromUrl(context: android.content.Context, url: String): File? {
            try {
                val filename = url.substringAfterLast("/")
                val cacheDir = context.externalCacheDir ?: context.cacheDir
                val file = File(cacheDir, filename)
                
                if (file.exists() && file.canRead()) {
                    return file
                }
                
                // Thử tìm trong các thư mục khác nếu cần
                Log.w("PlayerView", "PDF file not found in cache: ${file.absolutePath}")
                return null
            } catch (e: Exception) {
                Log.e("PlayerView", "Error getting file from URL: ${e.message}", e)
                return null
            }
        }
        
        /**
         * Stop auto page change và cleanup resources
         */
        private fun stopAutoPageChange() {
            autoPageChangeJob?.cancel()
            autoPageChangeJob = null
        }
        
        /**
         * Cleanup khi view bị recycle
         */
        fun cleanup() {
            stopAutoPageChange()
            pdfRenderer?.close()
            pdfFileDescriptor?.close()
            pdfRenderer = null
            pdfFileDescriptor = null
        }
        
        /**
         * Cleanup khi ViewHolder bị recycle
         */
        fun onViewRecycled() {
            cleanup()
        }

        fun onBind(mediaInfo: MediaDownloadModel, payloads: MutableList<Any>) {
            // PDF không cần xử lý payloads
        }
    }

    interface IPlayerCallback {
        fun onPlayerStart(mediaPosition: Int, mediaInfo: MediaDownloadModel)
        fun onPlayerStop(mediaPosition: Int, mediaInfo: MediaDownloadModel)
    }
}
