//package com.ads.xiboadsmanage.work
//
//import android.content.Context
//import android.net.Uri
//import android.util.Log
//import androidx.documentfile.provider.DocumentFile
//import androidx.work.Worker
//import androidx.work.WorkerParameters
//import com.ads.xiboadsmanage.AppPreferences
//import com.ads.xiboadsmanage.MainApplication
//import com.ads.xiboadsmanage.data.repo.CmsRepo
//import com.ads.xiboadsmanage.model.MediaInfo
//import com.ads.xiboadsmanage.model.ScheduleInfo
//import com.ads.xiboadsmanage.work.event.EndSyncDataEvent
//import com.ads.xiboadsmanage.work.event.StartSyncDataEvent
//import com.google.gson.Gson
//import kotlinx.coroutines.*
//import org.greenrobot.eventbus.EventBus
//
//class SyncScheduleWork(applicationContext: Context, workerParams: WorkerParameters): Worker(applicationContext, workerParams) {
//
//    private val repo = CmsRepo()
//
//    private val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
//        throwable.printStackTrace()
//        Result.failure()
//        EventBus.getDefault().postSticky(EndSyncDataEvent(false))
//    }
//
//    private val ioScope = CoroutineScope(Dispatchers.IO + SupervisorJob() + exceptionHandler)
//    private val mainScope = CoroutineScope(Dispatchers.Main + SupervisorJob() + exceptionHandler)
//
//    override fun doWork(): Result {
//        syncDataSchedule()
//
//        return Result.success()
//    }
//
//    fun syncDataSchedule() {
//        mainScope.launch {
//            Log.e("TAG", "syncDataWork start: ${System.currentTimeMillis()}")
//
//            EventBus.getDefault().postSticky(StartSyncDataEvent())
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
//                gson.toJson(scheduleInfoList) != gson.toJson(AppPreferences.currentScheduleList)
//            }
//
//            Log.e("TAG", "syncDataSchedule hasModified: $hasModified")
//
//            if (hasModified) {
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
//
//                    val currentTimeMillis = System.currentTimeMillis()
//                    AppPreferences.readyScheduleList =
//                        scheduleInfoList.filter { currentTimeMillis in it.scheduleStartTime..it.scheduleEndTime }
//                }
//            }
//
//            EventBus.getDefault().postSticky(EndSyncDataEvent(true))
//
//            Log.e("TAG", "syncDataWork end: ${System.currentTimeMillis()}")
//        }
//    }
//
//    private suspend fun removeAllOldFile(){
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
//            mediaInfoList = scheduleInfoList.flatMap { it.mediaList ?: mutableListOf() }.toMutableList()
//                .distinctBy { it.mediaName }.toMutableList()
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
//    override fun onStopped() {
//        ioScope.cancel()
//        super.onStopped()
//    }
//}