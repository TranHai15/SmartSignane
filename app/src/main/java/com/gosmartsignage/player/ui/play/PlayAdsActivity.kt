package com.gosmartsignage.player.ui.play

import android.net.Uri
import android.os.Bundle
import android.os.CountDownTimer
import android.view.View
import android.widget.VideoView
import androidx.appcompat.widget.AppCompatImageView
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import com.gosmartsignage.player.R
import com.gosmartsignage.player.base.BaseActivity
import com.gosmartsignage.player.data.model.Media
import com.gosmartsignage.player.model.MediaInfo
import com.gosmartsignage.player.work.PlayTimer
import com.gosmartsignage.player.work.event.StartSyncDataEvent
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import java.time.LocalTime

class PlayAdsActivity : BaseActivity() {

    companion object {
        val EXTRA_SCHEDULE_KEY = "EXTRA_SCHEDULE_KEY"
    }

    private val videoView: VideoView by lazy {
        findViewById(R.id.videoView)
    }
    private val ivImageAds: AppCompatImageView by lazy {
        findViewById(R.id.ivImageAds)
    }
    private val ivPrev: AppCompatImageView by lazy {
        findViewById(R.id.ivPrev)
    }
    private val ivPlay: AppCompatImageView by lazy {
        findViewById(R.id.ivPlay)
    }
    private val ivNext: AppCompatImageView by lazy {
        findViewById(R.id.ivNext)
    }

    private val viewModel by lazy {
        ViewModelProvider(this)[PlayAdsViewModel::class.java]
    }

    var playTimer: CountDownTimer? = null

    var currentMedia: Media? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_play_ads)



        ivPlay.setOnClickListener {
            playPauseVideo()
        }

        ivNext.setOnClickListener {
            viewModel.nextVideo()
        }

        ivPrev.setOnClickListener {
            viewModel.prevVideo()
        }

        videoView.setOnCompletionListener {
            viewModel.nextVideo()
        }

        viewModel.mediaLiveData.observe(this) {
            currentMedia = it
//            if(it?.mediaPath != null){
                if (it.mediaType.equals("video", true)) {
                    ivImageAds.visibility = View.INVISIBLE
                    videoView.visibility = View.VISIBLE

                    videoView.setVideoURI(Uri.parse(it.urlFile))

                    videoView.start()
                } else {
                    ivImageAds.visibility = View.VISIBLE
                    videoView.visibility = View.INVISIBLE

                    playTimer?.cancel()

                    val localTime = LocalTime.parse(it.thoiLuongTrinhChieu?:"00:00:00");
                    val hours = localTime.hour
                    val minutes = localTime.minute
                    val seconds = localTime.second
                    val timestamp = hours * 3600 + minutes * 60 + seconds * 1L

                    playTimer = PlayTimer(timestamp) {
                        viewModel.nextVideo()
                    }

                    playTimer?.start()

                    ivImageAds.setImageURI(Uri.parse(it.urlFile))

                }
                ivPlay.setImageDrawable(ContextCompat.getDrawable(this, R.drawable.ic_resume))
//            }
        }

        viewModel.getPlaySchedule()
    }

    override fun onStart() {
        super.onStart()
        EventBus.getDefault().register(this)
    }

    override fun onPause() {
        super.onPause()
        if(currentMedia!=null && currentMedia?.urlFile != null){
            if (currentMedia?.mediaType.equals("video", true))
                playPauseVideo()
//            if (currentMedia!!.getMediaType() == MediaInfo.MEDIA_TYPE.VIDEO) {
//                playPauseVideo()
//            }
        }
    }

    override fun onResume() {
        super.onResume()
        if(currentMedia!=null && currentMedia?.urlFile != null){
            if (currentMedia?.mediaType.equals("video", true))
                playPauseVideo()
//            if (currentMedia!!.getMediaType() == MediaInfo.MEDIA_TYPE.VIDEO) {
//                playPauseVideo()
//            }
        }
    }

    override fun onStop() {
        super.onStop()
        EventBus.getDefault().unregister(this)
    }

    override fun onDestroy() {
        playTimer?.cancel()
        super.onDestroy()
    }


    private fun playPauseVideo() {
        if (videoView.isPlaying) {
            videoView.pause()
            ivPlay.setImageDrawable(ContextCompat.getDrawable(this, R.drawable.ic_play))
        } else {
            val currentPosition = videoView.currentPosition
            videoView.seekTo(currentPosition)
            videoView.start()
            ivPlay.setImageDrawable(ContextCompat.getDrawable(this, R.drawable.ic_resume))
        }
    }

    @Subscribe(sticky = true)
    fun onStartSyncEvent(event: StartSyncDataEvent){
        finish()
    }

}