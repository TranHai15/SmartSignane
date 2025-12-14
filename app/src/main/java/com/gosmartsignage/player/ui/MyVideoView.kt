package com.gosmartsignage.player.ui

/**
 * @deprecated Đã thay thế bằng VideoRenderer + ExoPlayerManager
 * Xem CLEANUP_OLD_FILES.md để biết thêm chi tiết
 * File này sẽ bị xóa sau khi test xong
 */

import android.animation.LayoutTransition
import android.content.Context
import android.content.res.Configuration
import android.graphics.Point
import android.media.MediaPlayer
import android.media.MediaPlayer.OnCompletionListener
import android.media.MediaPlayer.OnInfoListener
import android.media.MediaPlayer.OnPreparedListener
import android.net.Uri
import android.util.AttributeSet
import android.util.Log
import android.view.Display
import android.view.LayoutInflater
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.VideoView
import com.gosmartsignage.player.R
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers


class MyVideoView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {

    private val vvVideo: VideoView by lazy {
        findViewById(R.id.vvVideo)
    }

    private val ivVideoThumb: ImageView by lazy {
        findViewById(R.id.ivVideoThumb)
    }

    private val pbLoading: ProgressBar by lazy {
        findViewById(R.id.pbLoading)
    }

    private var onPreparedListener: OnPreparedListener? = null

    private var onCompletionListener: OnCompletionListener? = null

    private var onPlayerStateChangeListener: IOnPlayerStateChange? = null

    private var exceptionHandler = CoroutineExceptionHandler { coroutineContext, throwable ->
        Log.e("TAG", "videoView CoroutineExceptionHandler: ${throwable.message}")
    }

    private var mainScope = CoroutineScope(Dispatchers.Main + exceptionHandler)

    init {
        LayoutInflater.from(context).inflate(R.layout.layout_video_view, this, true)

        vvVideo.setOnPreparedListener { mediaPlayer ->
//            ivVideoThumb.visibility = View.GONE
            Log.e("TAG", "setOnPreparedListener: ")
            
            // Tính toán kích thước video để fit vào màn hình nhưng giữ tỷ lệ
            adjustVideoSize(mediaPlayer)
            
            onPreparedListener?.onPrepared(mediaPlayer)
        }

        vvVideo.setOnInfoListener(object : OnInfoListener{
            override fun onInfo(mediaPlayer: MediaPlayer?, what: Int, extra: Int): Boolean {
                Log.e("TAG", "setOnInfoListener: $what")
                if(what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START){

//                    ivVideoThumb.visibility = View.INVISIBLE
//                    onPreparedListener?.onPrepared(mediaPlayer)
                    pbLoading.visibility = VideoView.GONE
                    onPlayerStateChangeListener?.onStarted()
                    return true
                }

                return false
            }

        })

        vvVideo.setOnCompletionListener {
//            ivVideoThumb.visibility = View.VISIBLE
            onCompletionListener?.onCompletion(it)
        }

    }

    fun setVideoURI(uri: Uri?) {
        Log.e("TAG", "setVideoURI: ${uri?.path}")
//        ivVideoThumb.visibility = View.VISIBLE
//        pbLoading.visibility = VideoView.VISIBLE
        vvVideo.setVideoURI(uri)

//        CoroutineScope(mainScope.coroutineContext).launch {
//            val bitmapThumb = withContext(Dispatchers.IO){
//                var bitmap: Bitmap? = try {
//                    Glide.with(context).asBitmap().load(uri).centerCrop().submit().get()
//                    null
//                }catch (e: Exception){
//                    Log.e("TAG", "load thumbnail: ${e.message}")
//                    null
//                }
//                if(bitmap == null){
//                    bitmap = getThumbnail(context, uri)
//                }
//                Log.e("TAG", "onResourceReady: ${bitmap != null}")
//                bitmap
//            }
//
//            ivVideoThumb.setImageBitmap(bitmapThumb)
//        }

//        Glide.with(context).asBitmap().load(uri).centerCrop().addListener(object : RequestListener<Bitmap> {
//            override fun onLoadFailed(
//                e: GlideException?,
//                model: Any?,
//                target: com.bumptech.glide.request.target.Target<Bitmap>?,
//                isFirstResource: Boolean
//            ): Boolean {
//                e?.printStackTrace()
//                Log.e("TAG", "onLoadFailed: ${e?.message}")
//                ivVideoThumb.setImageBitmap(getThumbnail())
//                return false
//            }
//
//            override fun onResourceReady(
//                resource: Bitmap?,
//                model: Any?,
//                target: com.bumptech.glide.request.target.Target<Bitmap>?,
//                dataSource: DataSource?,
//                isFirstResource: Boolean
//            ): Boolean {
//                Log.e("TAG", "onResourceReady: ")
//                ivVideoThumb.setImageBitmap(resource)
//
//                return false
//            }
//        }).preload()
    }

//    fun getThumbnail(
//        context: Context, uri: Uri?
//    ): Bitmap? {
//        var bitmap: Bitmap? = null
////
//        var mmr: FFmpegMediaMetadataRetriever? = null
//        try {
//            mmr = FFmpegMediaMetadataRetriever()
//            mmr.setDataSource(context, uri)
//            mmr.extractMetadata(FFmpegMediaMetadataRetriever.METADATA_KEY_ALBUM)
//            mmr.extractMetadata(FFmpegMediaMetadataRetriever.METADATA_KEY_ARTIST)
//            bitmap = mmr.getFrameAtTime(
//                2_000_000,
//                FFmpegMediaMetadataRetriever.OPTION_CLOSEST
//            ) // frame at 2 seconds
//
////            val artwork = mmr.embeddedPicture
//        }catch (e: Exception){
//            e.printStackTrace()
//            Log.e("TAG", "getThumbnail: ${e.message}")
//        }finally {
//            mmr?.release()
//        }
//
//        return bitmap
//    }

    fun setOnPreparedListener(onPreparedListener: OnPreparedListener) {
        this.onPreparedListener = onPreparedListener
    }

    fun setOnCompletionListener(onCompletionListener: OnCompletionListener) {
        this.onCompletionListener = onCompletionListener
    }

    fun setOnPlayerStateChange(onPlayerStateChange: IOnPlayerStateChange){
        this.onPlayerStateChangeListener = onPlayerStateChange
    }

    fun start() {
//        ivVideoThumb.visibility = View.GONE
//        vvVideo.setZOrderOnTop(true)
        vvVideo.start()
    }

    fun stopPlayback(){
        vvVideo.stopPlayback()
    }

    fun isPlaying(): Boolean{
        return vvVideo.isPlaying
    }

    fun pause(){
        return vvVideo.pause()
    }

    fun resume(){
        val currentPosition = vvVideo.currentPosition
        vvVideo.seekTo(currentPosition)
        vvVideo.start()
    }

    /**
     * Tính toán và điều chỉnh kích thước video để fit vào màn hình nhưng giữ tỷ lệ
     * Video sẽ luôn ở giữa màn hình với khoảng trắng xung quanh nếu cần
     */
    private fun adjustVideoSize(mediaPlayer: MediaPlayer) {
        try {
            // Lấy kích thước video
            val videoWidth = mediaPlayer.videoWidth
            val videoHeight = mediaPlayer.videoHeight
            
            if (videoWidth <= 0 || videoHeight <= 0) {
                Log.e("TAG", "Invalid video size: ${videoWidth}x${videoHeight}")
                return
            }
            
            // Lấy kích thước màn hình
            val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            val display: Display = windowManager.defaultDisplay
            val screenSize = Point()
            display.getSize(screenSize)
            val screenWidth = screenSize.x
            val screenHeight = screenSize.y
            
            // Kiểm tra orientation
            val orientation = context.resources.configuration.orientation
            val isPortrait = orientation == Configuration.ORIENTATION_PORTRAIT
            
            Log.d("TAG", "Video size: ${videoWidth}x${videoHeight}")
            Log.d("TAG", "Screen size: ${screenWidth}x${screenHeight}, Orientation: ${if (isPortrait) "PORTRAIT" else "LANDSCAPE"}")
            
            // Tính toán tỷ lệ video
            val videoAspectRatio = videoWidth.toFloat() / videoHeight.toFloat()
            
            // Tính toán kích thước hiển thị để fit vào màn hình nhưng giữ tỷ lệ
            val displayWidth: Int
            val displayHeight: Int
            
            val screenAspectRatio = screenWidth.toFloat() / screenHeight.toFloat()
            
            if (videoAspectRatio > screenAspectRatio) {
                // Video rộng hơn màn hình -> fit theo width
                displayWidth = screenWidth
                displayHeight = (screenWidth / videoAspectRatio).toInt()
            } else {
                // Video cao hơn màn hình -> fit theo height
                displayHeight = screenHeight
                displayWidth = (screenHeight * videoAspectRatio).toInt()
            }
            
            Log.d("TAG", "Calculated display size: ${displayWidth}x${displayHeight}")
            
            // Cập nhật layoutParams của VideoView
            val layoutParams = vvVideo.layoutParams as FrameLayout.LayoutParams
            layoutParams.width = displayWidth
            layoutParams.height = displayHeight
            layoutParams.gravity = android.view.Gravity.CENTER
            vvVideo.layoutParams = layoutParams
            
            Log.d("TAG", "VideoView size adjusted to: ${displayWidth}x${displayHeight}")
            
        } catch (e: Exception) {
            Log.e("TAG", "Error adjusting video size: ${e.message}", e)
        }
    }

    interface IOnPlayerStateChange{
        fun onStarted()
    }
}