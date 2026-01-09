package com.gosmartsignage.player.work

import android.net.Uri
import android.util.Log
import androidx.documentfile.provider.DocumentFile
import com.google.gson.Gson
import com.gosmartsignage.player.AppData
import com.gosmartsignage.player.AppPreferences
import com.gosmartsignage.player.MainApplication
import com.gosmartsignage.player.data.model.Media
import com.gosmartsignage.player.data.model.Schedule
import com.gosmartsignage.player.data.model.ScheduleDate
import com.gosmartsignage.player.data.repo.CmsRepo
import com.gosmartsignage.player.encryptor.LicenseService
import com.gosmartsignage.player.model.MediaInfo
import com.gosmartsignage.player.work.event.EndSyncDataEvent
import com.gosmartsignage.player.work.event.MessageSyncDataEvent
import com.gosmartsignage.player.work.event.StartSyncDataEvent
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.greenrobot.eventbus.EventBus
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.TimerTask

class ScheduleTimerTask : TimerTask() {
    private val repo = CmsRepo()

    private val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
        throwable.printStackTrace()
        Log.e("TAG", "exceptionHandler: ${throwable.message}")
//        val isReschedule = params?.extras?.getBoolean(SyncScheduleJobService.EXTRA_RESCHEDULE_KEY) ?: false
//        Log.e("TAG", "error: isSchedule $isReschedule")
//        jobFinished(params, isReschedule)
        EventBus.getDefault().postSticky(MessageSyncDataEvent(throwable.message ?: ""))
        EventBus.getDefault().postSticky(EndSyncDataEvent(isSuccess = false, isNewSchedule = false))
    }

    private val ioScope = CoroutineScope(Dispatchers.IO + SupervisorJob() + exceptionHandler)
    private val mainScope = CoroutineScope(Dispatchers.Main + SupervisorJob() + exceptionHandler)

    private var job: Job? = null
    private val gson = Gson()
    
    // FIXED: Synchronization lock to prevent race condition
    private val syncLock = Any()

    override fun run() {
        try {
            Log.e("TAG", "TimerTick: ${System.currentTimeMillis()}")
            // FIXED: Thread-safe check and launch
            synchronized(syncLock) {
                if (job?.isActive != true) {
                    syncDataSchedule()
                } else {
                    Log.w("TAG", "TimerTick: Previous job is still active, skipping.")
                }
            }
            Log.e("TAG", "${hashCode()} ScheduleTimerTask: ${Thread.currentThread().name}")
        } catch (e: Throwable) {
            Log.e("TAG", "CRITICAL ERROR in TimerTask run: ${e.message}")
            e.printStackTrace()
        }
    }

    private fun syncDataSchedule() {
        job = mainScope.launch {
            // Fix: Global timeout for the entire sync job to prevent indefinite hanging
            // This ensures job.isActive eventually becomes false even if something hangs
            try {
                kotlinx.coroutines.withTimeout(60000L) {
                    val currentTimeMillis = System.currentTimeMillis()
                    Log.e("TAG", "syncDataTask start: $currentTimeMillis")
                    val licenseService = LicenseService()
                    val licenseInfo = licenseService.loadCurrentLicense()

                    try {
                        licenseService.verifyLicense(licenseInfo)
                    } catch (e: LicenseService.LicenseException) {
                        if (e.licenseInfo != null) {
                            EventBus.getDefault().postSticky(MessageSyncDataEvent(e.message ?: ""))
                        } else {
                            throw e
                        }
                    }

                    // FIXED: Validate hardwareKey before API call
                    val hardwareKey = AppPreferences.licenseInfo?.hardwareKey
                    if (hardwareKey.isNullOrBlank()) {
                        Log.e("ScheduleTimerTask", "HardwareKey is null or blank, cannot sync schedule")
                        EventBus.getDefault().postSticky(EndSyncDataEvent(isSuccess = false, isNewSchedule = false))
                        return@withTimeout
                    }

                    val scheduleInfoList: MutableList<Schedule> =
                        withContext(ioScope.coroutineContext) {
                            try {
                                repo.getScheduleInfoList(hardwareKey).toMutableList()
                            } catch (e: Exception) {
                                e.printStackTrace()
                                Log.e("ScheduleTimerTask", "Error getting schedule list: ${e.message}")
                                AppPreferences.rawScheduleList?.toMutableList() ?: mutableListOf()
                            }
                        }

                    val hasModified = withContext(ioScope.coroutineContext) {
                        val result =
                            gson.toJson(scheduleInfoList) != gson.toJson(AppPreferences.rawScheduleList)
                        if (result) {
                            AppPreferences.rawScheduleList = scheduleInfoList
                        }
                        result
                    }

                    Log.e("TAG", "syncDataSchedule hasModified: $hasModified")

                    var isReadyScheduleHasUpdate = false

                    if (hasModified) {
                        EventBus.getDefault().postSticky(StartSyncDataEvent())

                        AppData.getInstance().clearAccessToken()

                        val newScheduleInfoList = syncNewSchedule(scheduleInfoList, currentTimeMillis)

                        withContext(ioScope.coroutineContext) {
                            AppPreferences.currentScheduleList = newScheduleInfoList
                        }
                        isReadyScheduleHasUpdate = true
                    } else {
                        val mediaCurrentScheduleErrorList = getMediaErrorListInCurrentSchedule()

                        if (mediaCurrentScheduleErrorList.isNotEmpty()) {
                            EventBus.getDefault().postSticky(StartSyncDataEvent())

                            AppData.getInstance().clearAccessToken()

        //                    val newMediaList = downLoadAllMediaFromMediaList(mediaCurrentScheduleErrorList)
                            val newMediaList = mediaCurrentScheduleErrorList

                            withContext(ioScope.coroutineContext) {

                                val currentScheduleList =
                                    AppPreferences.currentScheduleList ?: mutableListOf()

                                for (i in currentScheduleList.indices) {
                                    val mediaList = currentScheduleList[i].listMedia
                                    currentScheduleList[i].listMedia =
                                        mapMediaListFromAllScheduleMediaList(mediaList, newMediaList)
                                }

                                Log.e(
                                    "TAG", "syncDataSchedule: schedule ${gson.toJson(currentScheduleList)}"
                                )

                                AppPreferences.currentScheduleList = currentScheduleList
                            }

                            isReadyScheduleHasUpdate = true
                        }
                    }

                    withContext(ioScope.coroutineContext) {

                        val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss")

                        val readyTimestamp = System.currentTimeMillis()

                        val readyZonedDateTime = ZonedDateTime.ofInstant(
                            Instant.ofEpochMilli(readyTimestamp),
                            ZoneId.systemDefault()
                        )

                        val formattedReadyTime = readyZonedDateTime.format(formatter)
                        Log.e("TAG", "formattedReadyTime: $formattedReadyTime")

                        val readyParsedDateTime = LocalDateTime.parse(formattedReadyTime, formatter)

                        val systemZoneOffset = ZoneOffset.from(readyZonedDateTime)
                        val readyParsedTimestamp =
                            readyParsedDateTime.atZone(systemZoneOffset).toEpochSecond() * 1000L
                        Log.e(
                            "TAG",
                            "readyParsedDateTime: $readyParsedDateTime, readyParsedTimestamp: $readyParsedTimestamp"
                        )

                        // Capture old list for comparison
                        val oldReadyList = AppPreferences.readyScheduleList ?: emptyList()

                        val listReady = mutableListOf<Schedule>()
                        try {
                            AppPreferences.currentScheduleList?.forEach { schedule ->
                                if (schedule.chiaNgay == false) {
                                    listReady.addAll(AppPreferences.currentScheduleList ?: mutableListOf())
                                    return@forEach
                                } else {
                                    schedule.listScheduleDate?.forEach { scheduleTime ->
                                        if (scheduleTime.ngayPhat?.isNotEmpty() == true && (scheduleTime.ngayPhat?.length
                                                ?: 0) >= 11
                                        ) {

                                            val startTime = scheduleTime.ngayPhat?.substring(
                                                0,
                                                11
                                            ) + scheduleTime.gioBatDau
                                            val startDateTime = LocalDateTime.parse(startTime, formatter)
                                            val startZonedDateTime = startDateTime.atZone(systemZoneOffset)
                                            val startTimestamp = startZonedDateTime.toEpochSecond() * 1000L

                                            val endTime = scheduleTime.ngayPhat?.substring(
                                                0,
                                                11
                                            ) + scheduleTime.gioKetThuc
                                            val endDateTime = LocalDateTime.parse(endTime, formatter)
                                            val endZonedDateTime = endDateTime.atZone(systemZoneOffset)
                                            val endTimestamp = endZonedDateTime.toEpochSecond() * 1000L

                                            Log.e("ScheduleDebug", "--- Check Schedule: ${schedule.tenLichPhat} ---")
                                            Log.e("ScheduleDebug", "Current Time: $formattedReadyTime | Timestamp: $readyParsedTimestamp")
                                            Log.e("ScheduleDebug", "Range Start:  $startTime | Timestamp: $startTimestamp")
                                            Log.e("ScheduleDebug", "Range End:    $endTime | Timestamp: $endTimestamp")
                                            
                                            val marginBuffer = 5000
                                            val isMatch = readyParsedTimestamp in (startTimestamp - marginBuffer)..(endTimestamp + marginBuffer)
                                            Log.e("ScheduleDebug", "Check Result: $isMatch (Zone: $systemZoneOffset)")

                                            if (isMatch) {
                                                listReady.add(schedule)
                                                Log.e("ScheduleDebug", ">>> ADDED TO READY LIST <<<")
                                                return@forEach
                                            }
                                        }
                                    }
                                }
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }

                        // Check if ready list has changed
                        val isReadyChanged = oldReadyList.size != listReady.size || 
                                !oldReadyList.map { it.lichPhatID }.containsAll(listReady.map { it.lichPhatID }) ||
                                !listReady.map { it.lichPhatID }.containsAll(oldReadyList.map { it.lichPhatID })

                        if (isReadyChanged) {
                            if (listReady.isEmpty() && oldReadyList.isNotEmpty()) {
                                 Log.e("ScheduleTimerTask", "Schedule ENDED! Switching to empty playlist.")
                            } else {
                                 Log.e("ScheduleTimerTask", "Ready schedule list changed! Updating UI...")
                            }
                            isReadyScheduleHasUpdate = true
                        }

                        AppPreferences.readyScheduleList = listReady
                        
                        Log.e("TAG", "syncDataSchedule: listReady size = ${listReady.size}")
                        if (listReady.isNotEmpty()) {
                            Log.e("TAG", "syncDataSchedule: listReady[0].listMedia size = ${listReady[0].listMedia?.size ?: 0}")
                        }
                    }

                    EventBus.getDefault().postSticky(EndSyncDataEvent(true, isReadyScheduleHasUpdate))
                    Log.e("TAG", "syncDataTask end: ${System.currentTimeMillis()}")
                }
            } catch (e: Exception) {
                Log.e("ScheduleTimerTask", "syncDataSchedule timeout or error: ${e.message}")
                e.printStackTrace()
                // Ensure we post end event even on error/timeout so UI/Logs know what happened
                EventBus.getDefault().postSticky(EndSyncDataEvent(isSuccess = false, isNewSchedule = false))
            }
        }
    }

    private suspend fun getMediaErrorListInCurrentSchedule(): List<Media> {
        return withContext(ioScope.coroutineContext) {
            val currentScheduleInfoList = AppPreferences.currentScheduleList

            // FIXED: Use mediaID for distinct instead of tenFile (which can be null/blank)
            currentScheduleInfoList?.flatMap {
                it.listMedia?.filter { mediaInfo -> mediaInfo.tenFile.isNullOrBlank() }
                    ?: mutableListOf()
            }?.toMutableList()?.distinctBy { it.mediaID } ?: mutableListOf()
        }
    }

    private suspend fun syncNewSchedule(
        scheduleInfoListInput: List<Schedule>, currentTimeMillis: Long
    ): List<Schedule> {
        val scheduleInfoList = scheduleInfoListInput.toMutableList()

        val localAvailableMediaList = withContext(ioScope.coroutineContext) {
            getCurrentMediaList()
        }

        withContext(ioScope.coroutineContext) {
            AppPreferences.readyScheduleList = emptyList()
        }

//        scheduleInfoList.removeIf { it.scheduleEndTime <= currentTimeMillis }

        val allScheduleMediaList =
            downLoadAllMediaForScheduleList(scheduleInfoList, localAvailableMediaList)

        Log.e("TAG", "syncDataSchedule: media ${gson.toJson(scheduleInfoList)}")

        withContext(ioScope.coroutineContext) {

            for (i in 0 until scheduleInfoList.size) {
                val mediaList = scheduleInfoList[i].listMedia
                scheduleInfoList[i].listMedia =
                    mapMediaListFromAllScheduleMediaList(mediaList, allScheduleMediaList)
            }

            Log.e("TAG", "syncDataSchedule: schedule ${gson.toJson(scheduleInfoList)}")
        }

        withContext(ioScope.coroutineContext) {
            removeFileIfNotExistMediaList(allScheduleMediaList)
        }

        return scheduleInfoList
    }

    private suspend fun removeFileIfNotExistMediaList(existList: List<Media>) {
        try {
            val documentFile = DocumentFile.fromTreeUri(
                MainApplication.getApplicationContext(), Uri.parse(AppPreferences.systemPath)
            )

            val listFiles = documentFile?.listFiles()
            Log.e("TAG", "removeFileIfNotExistMediaList: ${listFiles?.size}")

            listFiles?.forEach { file ->
                val filePath = file.uri.toString()
                Log.e("TAG", "filePath: $filePath")
                if (existList.none { "${Uri.parse(AppPreferences.systemPath)}/${it.tenFile}" == filePath }) {
                    Log.e("TAG", "deleted: $filePath")
                    file.delete()
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Log.e("TAG", "removeFileIfNotExistMediaList: ${e.message}")
        }
    }

    private suspend fun getOldMediaCanDelete(
        allScheduleMediaList: List<MediaInfo>, localAvailableMediaList: List<MediaInfo>?
    ): List<MediaInfo> {
        val result = mutableListOf<MediaInfo>()

        localAvailableMediaList?.forEach { localMedia ->
            if (allScheduleMediaList.none { it.mediaName == localMedia.mediaName }) {
                result.add(localMedia)
            }
        }

        return result
    }

    private suspend fun getCurrentMediaList(): List<Media>? {
        return AppPreferences.currentScheduleList?.flatMap { it ->
            it.listMedia ?: emptyList()
        }?.distinctBy { it.tenFile }
    }

    private suspend fun removeAllOldFile() {
        try {
            val documentFile = DocumentFile.fromTreeUri(
                MainApplication.getApplicationContext(), Uri.parse(AppPreferences.systemPath)
            )

            val listFiles = documentFile?.listFiles()
            Log.e("TAG", "removeAllOldFile: ${listFiles?.size}")

            listFiles?.forEach {
                it.delete()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Log.e("TAG", "removeAllOldFile: ${e.message}")
        }

    }

    private suspend fun downLoadAllMediaForScheduleList(
        scheduleInfoList: List<Schedule>, localAvailableMediaList: List<Media>?
    ): List<Media> {

        val mediaInfoList: MutableList<Media> = withContext(Dispatchers.IO) {

            val mediaInfoListInput =
                scheduleInfoList.flatMap { it.listMedia ?: mutableListOf() }.toMutableList()
                    .distinctBy { it.tenFile }.toMutableList()

            mediaInfoListInput.forEachIndexed { index, mediaInfo ->
                val localMedia =
                    localAvailableMediaList?.find { it.tenFile == mediaInfo.tenFile }
                if (localMedia != null) {
                    mediaInfoListInput[index] = localMedia
                }
            }

            downLoadAllMediaFromMediaList(mediaInfoListInput)
        }.toMutableList()

        return mediaInfoList
    }

    private suspend fun downLoadAllMediaFromMediaList(mediaInfoListInput: List<Media>): List<Media> {
        val mediaInfoList = mediaInfoListInput.toMutableList()
        withContext(ioScope.coroutineContext) {
            val allMediaList = repo.getListMedia()

            Log.e("TAG", "downLoadAllMediaFromMediaList: allMediaList-${allMediaList.size}")
            Log.e("TAG", "save path: ${AppPreferences.systemPath}")

            for (i in 0 until mediaInfoList.size) {
                if (mediaInfoList[i].mediaPath.isNullOrBlank()) {
                    launch {
                        Log.e("TAG", "download start ${mediaInfoList[i].tenFile}")
                        try {
                            val mediaItemName = mediaInfoList[i].tenFile
                            val mediaInfo = allMediaList.find { it.mediaName == mediaItemName }
                            if (mediaInfo != null) {
                                mediaInfo.mediaPath = repo.downLoadMedia(mediaInfo)
                                mediaInfoList[i].mediaPath = mediaInfo.mediaPath
                                Log.e(
                                    "TAG",
                                    "loadMediaIndex: $i ${mediaInfo.mediaId}-${mediaInfo.mediaName} ${mediaInfo.mediaPath}"
                                )
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                            Log.e(
                                "TAG", "download fail: ${mediaInfoList[i].tenFile} ${e.message}"
                            )
                        }
                    }
                } else {
                    Log.e("TAG", "re-use media: ${mediaInfoList[i].tenFile}")
                }
            }
        }

        withContext(Dispatchers.IO) {
            mediaInfoList.removeIf { it.mediaID == -1 }
        }

        return mediaInfoList
    }

    private fun mapMediaListFromAllScheduleMediaList(
        mediaList: List<Media>?, allScheduleMediaList: List<Media>
    ): List<Media>? {
        return mediaList?.map { mediaInfo ->
            val newMediaInfo = allScheduleMediaList.find { mediaInfo.mediaID == it.mediaID }
            newMediaInfo ?: mediaInfo
        }
    }

    /**
     * Tạo mock Schedule với PDF để test
     */
    private fun createMockScheduleWithPdf(): Schedule {
        return Schedule().apply {
            lichPhatID = 999
            tenLichPhat = "Demo Schedule - PDF Test"
            chiaNgay = false
            thuTu = 1
            tongSoMedia = 1
            tongThoiLuongPhat = "00:00:30"
            trangThai = true

            listMedia = listOf(
                Media().apply {
                    mediaID = 1001
                    mediaType = "pdf"
                    tenFile = "14839_2025-12-10-100609_Bài 1_Thành phần nguyên tử.pdf"
                    urlFile = "https://unittest.gosol.com.vn/UploadFiles/14839_2025-12-10-100609_B%C3%A0i%201_Th%C3%A0nh%20ph%E1%BA%A7n%20nguy%C3%AAn%20t%E1%BB%AD.pdf"
                    thoiLuongTrinhChieu = "00:00:30"
                    thuTu = 1
                    kichThuoc = "1920x1080"
                    loai = 3
                    trangThai = true
                }
            )

            listScheduleDate = listOf(
                ScheduleDate().apply {
                    ngayPhat = "2024-01-15"
                    gioBatDau = "08:00:00"
                    gioKetThuc = "18:00:00"
                }
            )
        }
    }
}