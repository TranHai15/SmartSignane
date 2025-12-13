//package com.ads.xiboadsmanage.work
//
//import android.app.job.JobParameters
//import android.app.job.JobService
//import android.net.Uri
//import android.util.Log
//import androidx.documentfile.provider.DocumentFile
//import com.google.gson.Gson
//import com.ads.xiboadsmanage.AppPreferences
//import com.ads.xiboadsmanage.MainApplication
//import com.ads.xiboadsmanage.data.repo.CmsRepo
//import com.ads.xiboadsmanage.model.MediaInfo
//import com.ads.xiboadsmanage.model.ScheduleInfo
//import com.ads.xiboadsmanage.work.event.EndSyncDataEvent
//import com.ads.xiboadsmanage.work.event.StartSyncDataEvent
//import kotlinx.coroutines.CoroutineExceptionHandler
//import kotlinx.coroutines.CoroutineScope
//import kotlinx.coroutines.Dispatchers
//import kotlinx.coroutines.SupervisorJob
//import kotlinx.coroutines.launch
//import kotlinx.coroutines.withContext
//import org.greenrobot.eventbus.EventBus
//
//class SyncScheduleJobService : JobService() {
//
//    companion object {
//        val EXTRA_RESCHEDULE_KEY = "EXTRA_RESCHEDULE_KEY"
//    }
//
//    private val repo = CmsRepo()
//
//    private val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
//        throwable.printStackTrace()
//        val isReschedule = params?.extras?.getBoolean(EXTRA_RESCHEDULE_KEY) ?: false
//        Log.e("TAG", "error: isSchedule $isReschedule")
//        jobFinished(params, isReschedule)
//        EventBus.getDefault().postSticky(EndSyncDataEvent(false))
//    }
//
//    private val ioScope = CoroutineScope(Dispatchers.IO + SupervisorJob() + exceptionHandler)
//    private val mainScope = CoroutineScope(Dispatchers.Main + SupervisorJob() + exceptionHandler)
//
//    private var params: JobParameters? = null
//
//    override fun onStartJob(p0: JobParameters?): Boolean {
//        val isReschedule = p0?.extras?.getBoolean(EXTRA_RESCHEDULE_KEY)
//        Log.e("TAG", "onStartJob: $isReschedule")
//        this.params = p0
//
//        syncDataSchedule()
//
//        return true
//    }
//
//    override fun onStopJob(p0: JobParameters?): Boolean {
//        Log.e("TAG", "onStopJob: ")
//        return true
//    }
//
//    private fun syncDataSchedule() {
//        mainScope.launch {
//            Log.e("TAG", "syncDataJob start: ${System.currentTimeMillis()}")
//
//
//            val scheduleInfoList: MutableList<ScheduleInfo> =
//                withContext(ioScope.coroutineContext) {
//                    val currentDisplay = AppPreferences.currentDisplay
//                    repo.getScheduleInfoList(
//                        currentDisplay?.severKey!!, currentDisplay.hardwareKey!!
//                    ).toMutableList()
//                }
//
//            val gson = Gson()
//            val hasModified = withContext(ioScope.coroutineContext) {
//                val result = gson.toJson(scheduleInfoList) != gson.toJson(AppPreferences.rawScheduleList)
//                if(result){
//                    AppPreferences.rawScheduleList = scheduleInfoList
//                }
//                result
//            }
//
//            Log.e("TAG", "syncDataSchedule hasModified: $hasModified")
//
//            if (hasModified) {
//                EventBus.getDefault().postSticky(StartSyncDataEvent())
//
//                removeAllOldFile()
//
//                val allScheduleMediaList = downLoadAllMediaForScheduleList(scheduleInfoList)
//
//                Log.e("TAG", "syncDataSchedule: media ${gson.toJson(scheduleInfoList)}")
//
//                withContext(ioScope.coroutineContext) {
//
//                    for (i in 0 until scheduleInfoList.size) {
//                        val mediaList = scheduleInfoList[i].mediaList
//                        scheduleInfoList[i].mediaList =
//                            mapMediaListFromAllScheduleMediaList(mediaList, allScheduleMediaList)
//                    }
//
//                    Log.e("TAG", "syncDataSchedule: schedule ${gson.toJson(scheduleInfoList)}")
//
//                    AppPreferences.currentScheduleList = scheduleInfoList
//                }
//            }
//            EventBus.getDefault().postSticky(EndSyncDataEvent(true))
//            val isReschedule = params?.extras?.getBoolean(EXTRA_RESCHEDULE_KEY) ?: false
//            Log.e("TAG", "finish: isSchedule $isReschedule")
//            jobFinished(params, isReschedule)
//
//            Log.e("TAG", "syncDataJob end: ${System.currentTimeMillis()}")
//        }
//    }
//
//    private suspend fun removeAllOldFile() {
//        val documentFile = DocumentFile.fromTreeUri(
//            MainApplication.getApplicationContext(), Uri.parse(AppPreferences.systemPath)
//        )
//
//        val listFiles = documentFile?.listFiles()
//        Log.e("TAG", "removeAllOldFile: ${listFiles?.size}")
//
//        listFiles?.forEach {
//            it.delete()
//        }
//    }
//
//    private suspend fun downLoadAllMediaForScheduleList(scheduleInfoList: List<ScheduleInfo>): List<MediaInfo> {
//        var mediaInfoList: MutableList<MediaInfo>
//
//        withContext(ioScope.coroutineContext) {
//
//            mediaInfoList =
//                scheduleInfoList.flatMap { it.mediaList ?: mutableListOf() }.toMutableList()
//                    .distinctBy { it.mediaName }.toMutableList()
//
//            val allMediaList = repo.getListMedia()
//
//            for (i in 0 until mediaInfoList.size) {
//                launch {
//                    val mediaItemName = mediaInfoList[i].mediaName
//                    val mediaInfo = allMediaList.find { it.mediaName == mediaItemName }
//                    if (mediaInfo != null) {
//                        mediaInfo.mediaPath = repo.downLoadMedia(mediaInfo)
//                        mediaInfoList[i] = mediaInfo
//                        Log.e(
//                            "TAG",
//                            "loadMediaIndex: $i ${mediaInfo.mediaId}-${mediaInfo.mediaName} ${mediaInfo.mediaPath}"
//                        )
//                    }
//                }
//            }
//        }
//
//        return mediaInfoList
//    }
//
//    private fun mapMediaListFromAllScheduleMediaList(
//        mediaList: List<MediaInfo>?, allScheduleMediaList: List<MediaInfo>
//    ): List<MediaInfo>? {
//        return mediaList?.map { mediaInfo ->
//            val newMediaInfo = allScheduleMediaList.find { mediaInfo.mediaName == it.mediaName }
//            newMediaInfo ?: mediaInfo
//        }
//    }
//
//}