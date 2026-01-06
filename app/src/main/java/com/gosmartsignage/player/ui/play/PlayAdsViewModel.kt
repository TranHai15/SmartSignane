package com.gosmartsignage.player.ui.play

import android.util.Log
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.gosmartsignage.player.AppPreferences
import com.gosmartsignage.player.data.model.Media
import com.gosmartsignage.player.model.MediaInfo
import com.gosmartsignage.player.model.PlayScheduleInfo
import kotlinx.coroutines.*

class PlayAdsViewModel: ViewModel() {

    val mediaLiveData: MutableLiveData<Media> = MutableLiveData()
    val playlistLiveData: MutableLiveData<List<Media>> = MutableLiveData() // New LiveData

    private var scheduleIndex: Int = -1

    private var playScheduleInfoList: List<PlayScheduleInfo> = mutableListOf()

    private val vmScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    fun getPlaySchedule() {
        vmScope.launch {
            playScheduleInfoList = withContext(Dispatchers.IO) {
                AppPreferences.readyScheduleList
            }?.map {
                PlayScheduleInfo(it)
            } ?: mutableListOf()

            // Prepare flat playlist for InfiniteLoopController
            val allMedia = mutableListOf<Media>()
            playScheduleInfoList.forEach { schedule ->
                allMedia.addAll(schedule.getAllMedia())
            }
            playlistLiveData.postValue(allMedia)

            val mediaInfo = getReadyMedia()

            if (mediaInfo != null) {
                mediaLiveData.postValue(mediaInfo)
            }
        }
    }

    private suspend fun getReadyMedia(): Media? {
        var mediaInfo: Media? = null

        withContext(Dispatchers.Default) {
            if (playScheduleInfoList.isNotEmpty()) {

                while (mediaInfo == null && scheduleIndex < playScheduleInfoList.size && playScheduleInfoList.getOrNull(
                        scheduleIndex
                    )?.hasNextMedia() != true
                ) {
                    scheduleIndex++
                }
                mediaInfo = playScheduleInfoList.getOrNull(scheduleIndex)?.nextMedia()
            }
        }
        Log.e("TAG", "readyMedia: $scheduleIndex ${mediaInfo?.tenFile}")
        return mediaInfo
    }

    fun nextVideo() {

        vmScope.launch {
            if (playScheduleInfoList.getOrNull(scheduleIndex)?.hasNextMedia() != true) {
                playScheduleInfoList.getOrNull(scheduleIndex)?.resetPlay()
                scheduleIndex++
            }

            if (scheduleIndex >= playScheduleInfoList.size) {
                scheduleIndex = -1
            }

            Log.e("TAG", "nextVideo: $scheduleIndex")

            val mediaInfo = getReadyMedia()

//            Log.e("TAG", "getImageUriList: $scheduleIndex ${mediaInfo?.mediaName}")
            if (mediaInfo != null) {
                mediaLiveData.postValue(mediaInfo)
            }
        }

    }

    fun prevVideo() {
//        mediaIndex--
//        if (mediaIndex < 0 && mediaList.isNotEmpty()) {
//            mediaIndex = mediaList.lastIndex
//        }
//        mediaList.getOrNull(mediaIndex)?.let {
//            Log.e("TAG", "getImageUriList: ${it.mediaName} ${it.mediaPath}")
//            mediaLiveData.postValue(it)
//        }
    }
}