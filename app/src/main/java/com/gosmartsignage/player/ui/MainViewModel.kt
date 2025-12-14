package com.gosmartsignage.player.ui

import android.net.Uri
import android.util.Log
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.gosmartsignage.player.AppData
import com.gosmartsignage.player.AppPreferences
import com.gosmartsignage.player.MainApplication
import com.gosmartsignage.player.data.model.Media
import com.gosmartsignage.player.data.repo.CmsRepo
import com.gosmartsignage.player.encryptor.LicenseService
import com.gosmartsignage.player.model.*
import com.gosmartsignage.player.utils.DeviceUtils
import com.gosmartsignage.player.utils.FileUtils
import kotlinx.coroutines.*

class MainViewModel : ViewModel() {

    val messageLiveData: MutableLiveData<MessageInfo> = MutableLiveData()
    val registerDeviceSuccess: MutableLiveData<LicenseInfo> = MutableLiveData()

    val suscessLiveData: MutableLiveData<DisplayInfo> = MutableLiveData()

    val newSchedule: MutableLiveData<ScheduleInfo?> = MutableLiveData()

    val displayReadyLiveData: MutableLiveData<Boolean> = MutableLiveData()

    val loading: MutableLiveData<Boolean> = MutableLiveData(false)

    val licenseStringLiveData: MutableLiveData<String> = MutableLiveData()

    private val repo = CmsRepo()

//    val mediaLiveData: MutableLiveData<MediaInfo> = MutableLiveData()

    val mediaListLiveData: MutableLiveData<List<Media>> = MutableLiveData()
    
    // NEW: PlaybackSchedule LiveData
    val playbackScheduleLiveData: MutableLiveData<com.gosmartsignage.player.playback.PlaybackSchedule?> = MutableLiveData()

//    private var scheduleIndex: Int = -1

    private var playScheduleInfoList: MutableList<PlayScheduleInfo> = mutableListOf()

    var currentMedia: MediaInfo? = null

    private val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
        throwable.printStackTrace()
        loading.postValue(false)
        if (throwable is Exception) {
            messageLiveData.postValue(
                MessageInfo(
                    "Error: ${throwable.message}", MessageInfo.MESSAGE_TYPE.ERROR
                )
            )
        }
    }

    private val mainScope =
        CoroutineScope(Dispatchers.Main.immediate + SupervisorJob() + exceptionHandler)

    private val ioScope = CoroutineScope(Dispatchers.IO + SupervisorJob() + exceptionHandler)


    fun connectCMS(cmsLicense: String, displayName: String) {
        mainScope.launch {
            loading.postValue(true)

            val licenseInfo = getLicenseInfo(cmsLicense)

            var registerDisplay: DisplayInfo?
            withContext(ioScope.coroutineContext) {
                registerDisplay = AppPreferences.currentDisplay

                val authentInfo = repo.connectCMS(licenseInfo?.cmsAddress ?: "")
                AppData.getInstance().authentInfo = authentInfo

                Log.e("TAG", "connectCMS: ${authentInfo.accessToken}")

                registerDisplay = repo.registerDisplay(
                    licenseInfo?.cmsAddress,
                    licenseInfo?.cmsSecretKey,
                    displayName,
                    licenseInfo?.hardwareKey
                        ?: DeviceUtils.getDeviceId(MainApplication.getApplicationContext())
                )

                AppPreferences.currentDisplay = registerDisplay
            }

            suscessLiveData.postValue(registerDisplay)

            messageLiveData.postValue(
                MessageInfo(
                    "Register Success!", MessageInfo.MESSAGE_TYPE.SUCCESS
                )
            )

            loading.postValue(false)
        }
    }

    private suspend fun getLicenseInfo(cmsLicense: String): LicenseInfo? {
        return withContext(ioScope.coroutineContext) {
            val licenseService = LicenseService()

            val licenseInfo = if (cmsLicense.isNotBlank()) {
                AppData.getInstance().licenseInfo = licenseService.loadLicense(cmsLicense)
                AppPreferences.licenseInfo = AppData.getInstance().licenseInfo
                AppData.getInstance().licenseInfo
            } else {
                AppData.getInstance().licenseInfo
            }

            try {
                licenseService.verifyLicense(licenseInfo)
            } catch (e: LicenseService.LicenseException) {
                e.printStackTrace()
                if (e.licenseInfo != null) {
                    messageLiveData.postValue(
                        MessageInfo(
                            "${e.message}", MessageInfo.MESSAGE_TYPE.ERROR
                        )
                    )
                } else {
                    throw e
                }
            }

            licenseInfo
        }
    }

    override fun onCleared() {
        super.onCleared()
        mainScope.cancel()
    }

    fun checkDisplayReady() {
        mainScope.launch {
            val isReady = withContext(ioScope.coroutineContext) {
                val display = AppPreferences.currentDisplay
                val systemPath = AppPreferences.systemPath

                (display?.getDisplayStatus() == DisplayInfo.DISPLAY_STATUS.CONNECTED && !systemPath.isNullOrBlank()) || AppPreferences.licenseInfo != null
            }

            displayReadyLiveData.postValue(isReady)
        }
    }

    fun startSyncData() {
        loading.postValue(true)
//        scheduleIndex = -1
        playScheduleInfoList.clear()
    }

    fun endSyncData(isNewSchedule: Boolean) {
        Log.e("TAG", "[endSyncData] Called with isNewSchedule=$isNewSchedule")
//        if (isNewSchedule) {
//            this.newSchedule.postValue(null)
//        }
        getPlaySchedule(isNewSchedule)

        loading.postValue(false)
    }

    fun getPlaySchedule(isNewSchedule: Boolean) {
        mainScope.launch {
            Log.e("TAG", "[getPlaySchedule] Called with isNewSchedule=$isNewSchedule, playScheduleInfoList.size=${playScheduleInfoList.size}")
            if (playScheduleInfoList.isNotEmpty() && !isNewSchedule) {
                Log.d("TAG", "[getPlaySchedule] Early return: playScheduleInfoList is not empty and !isNewSchedule")
                return@launch
            }

            playScheduleInfoList = withContext(ioScope.coroutineContext) {
                AppPreferences.readyScheduleList
            }?.map {
                PlayScheduleInfo(it)
            }?.toMutableList() ?: mutableListOf()

            Log.e("TAG", "getPlaySchedule: ${playScheduleInfoList.size}")
            if (playScheduleInfoList.isNotEmpty()) {
                val mediaList = getReadyMediaList()
                Log.e("TAG", "getPlaySchedule: mediaList size = ${mediaList.size}")
                if (mediaList.isNotEmpty()) {
                    // NEW: Tạo PlaybackSchedule từ mediaList
                    Log.d("TAG", "========== CREATE PlaybackSchedule IN MainViewModel ==========")
                    Log.d("TAG", "[getPlaySchedule] Step 1: Getting schedule from AppPreferences...")
                    
                    // Lấy Schedule từ AppPreferences.readyScheduleList
                    val schedule = withContext(ioScope.coroutineContext) {
                        AppPreferences.readyScheduleList?.firstOrNull()
                    }
                    Log.d("TAG", "[getPlaySchedule] Step 1: Schedule: ${schedule?.lichPhatID} - ${schedule?.tenLichPhat}")
                    
                    Log.d("TAG", "[getPlaySchedule] Step 2: Creating PlaybackSchedule from ${mediaList.size} media items...")
                    val playbackSchedule = com.gosmartsignage.player.playback.PlaybackScheduleCalculator.createFromMediaList(
                        mediaList = mediaList,
                        schedule = schedule,
                        preloadBeforeEndMs = 10000L
                    )
                    
                    // Validate
                    Log.d("TAG", "[getPlaySchedule] Step 3: Validating PlaybackSchedule...")
                    Log.d("TAG", "[getPlaySchedule] Step 3: Valid media: ${playbackSchedule.validMediaCount}, Invalid media: ${playbackSchedule.invalidMediaCount}")
                    
                    // FIXED: Cho phép phát nếu có ít nhất 1 media valid
                    if (playbackSchedule.validMediaCount == 0) {
                        Log.e("TAG", "[getPlaySchedule] Step 3: NO VALID MEDIA - Cannot play anything")
                        Log.e("TAG", "[getPlaySchedule] Step 3: Validation errors: ${playbackSchedule.validationErrors}")
                        playbackScheduleLiveData.postValue(null)
                        mediaListLiveData.postValue(emptyList())
                    } else if (!playbackSchedule.isValid) {
                        // Có media valid nhưng có một số invalid (như PPTX)
                        Log.w("TAG", "[getPlaySchedule] Step 3: PlaybackSchedule has ${playbackSchedule.invalidMediaCount} invalid media (will skip them)")
                        Log.w("TAG", "[getPlaySchedule] Step 3: Validation errors: ${playbackSchedule.validationErrors}")
                        // Vẫn post PlaybackSchedule để phát các media valid
                        // InfiniteLoopController sẽ tự động skip invalid media
                        Log.d("TAG", "[getPlaySchedule] Step 3: Posting PlaybackSchedule with ${playbackSchedule.validMediaCount} valid media...")
                        playbackScheduleLiveData.postValue(playbackSchedule)
                        // Filter mediaList để chỉ giữ valid media
                        val validMediaList = mediaList.filterIndexed { index, _ ->
                            playbackSchedule.playbackItems.getOrNull(index)?.isValid == true
                        }
                        mediaListLiveData.postValue(validMediaList)
                        Log.d("TAG", "[getPlaySchedule] Step 3: Posted ${validMediaList.size} valid media to mediaListLiveData")
                    } else {
                        Log.d("TAG", "[getPlaySchedule] Step 3: PlaybackSchedule VALID")
                        Log.d("TAG", "[getPlaySchedule] Summary:")
                        Log.d("TAG", "  - Total media: ${playbackSchedule.totalMediaCount}")
                        Log.d("TAG", "  - Total duration: ${playbackSchedule.totalDurationFormatted}")
                        Log.d("TAG", "  - Valid media: ${playbackSchedule.validMediaCount}")
                        Log.d("TAG", "  - Invalid media: ${playbackSchedule.invalidMediaCount}")
                        Log.d("TAG", "  - Duration match with server: ${playbackSchedule.durationMatch}")
                        if (playbackSchedule.durationDifferenceMs > 0) {
                            Log.w("TAG", "  - Duration difference: ${playbackSchedule.durationDifferenceMs}ms")
                        }
                        Log.d("TAG", "  - Media types: Image=${playbackSchedule.getMediaTypeCount(com.gosmartsignage.player.media.MediaRendererFactory.MediaType.IMAGE)}, Video=${playbackSchedule.getMediaTypeCount(com.gosmartsignage.player.media.MediaRendererFactory.MediaType.VIDEO)}, PDF=${playbackSchedule.getMediaTypeCount(com.gosmartsignage.player.media.MediaRendererFactory.MediaType.PDF)}, PPTX=${playbackSchedule.getMediaTypeCount(com.gosmartsignage.player.media.MediaRendererFactory.MediaType.PPTX)}")
                        Log.d("TAG", "[getPlaySchedule] Step 4: Posting PlaybackSchedule to LiveData...")
                        playbackScheduleLiveData.postValue(playbackSchedule)
                        // Giữ mediaListLiveData để backward compatibility
                        mediaListLiveData.postValue(mediaList)
                        Log.d("TAG", "========== CREATE PlaybackSchedule IN MainViewModel END ==========")
                    }
                } else {
                    Log.w("TAG", "getPlaySchedule: mediaList is empty, not updating UI")
                    playbackScheduleLiveData.postValue(null)
                    mediaListLiveData.postValue(emptyList())
                }
            } else {
                Log.w("TAG", "getPlaySchedule: playScheduleInfoList is empty")
                playbackScheduleLiveData.postValue(null)
                mediaListLiveData.postValue(emptyList())
            }
        }
    }

//    private suspend fun getReadyMedia(): MediaInfo? {
//        var mediaInfo: MediaInfo? = null
//
//        withContext(ioScope.coroutineContext) {
//            if (playScheduleInfoList.isNotEmpty()) {
//
//                while (mediaInfo == null && scheduleIndex < playScheduleInfoList.size && playScheduleInfoList.getOrNull(
//                        scheduleIndex
//                    )?.hasNextMedia() != true
//                ) {
//                    scheduleIndex++
//                }
//                mediaInfo = playScheduleInfoList.getOrNull(scheduleIndex)?.nextMedia()
//            }
//        }
//        Log.e("TAG", "readyMedia: $scheduleIndex ${mediaInfo?.mediaName}")
//        return mediaInfo
//    }

    private suspend fun getReadyMediaList(): List<Media> {
        return withContext(ioScope.coroutineContext) {
            val allMediaList = mutableListOf<Media>()
            if (playScheduleInfoList.isNotEmpty()) {

                var scheduleIndex = 0

                while (scheduleIndex < playScheduleInfoList.size) {
                    val mediaList = playScheduleInfoList[scheduleIndex].getAllMedia()

                    allMediaList.addAll(mediaList)
                    scheduleIndex++
                }
            }

            allMediaList
        }
    }

//    fun nextMedia() {
//
//        mainScope.launch {
//            if (playScheduleInfoList.isEmpty()) {
//                return@launch
//            }
//
//            if (playScheduleInfoList.getOrNull(scheduleIndex)?.hasNextMedia() != true) {
//                playScheduleInfoList.getOrNull(scheduleIndex)?.resetPlay()
//                scheduleIndex++
//            }
//
//            if (scheduleIndex >= playScheduleInfoList.size) {
//                scheduleIndex = -1
//            }
//
//            Log.e("TAG", "nextMedia: $scheduleIndex")
//
//            currentMedia = getReadyMedia()
//
//            Log.e("TAG", "postMedia: ${currentMedia?.mediaPath}")
//            if (currentMedia != null) {
//                mediaLiveData.postValue(currentMedia)
//            }
//        }
//
//    }

    fun getLicenseString(licenseFilePath: String) {
        mainScope.launch {
            val licenseString = withContext(ioScope.coroutineContext) {
                val inputStream =
                    MainApplication.getApplicationContext().contentResolver.openInputStream(
                        Uri.parse(licenseFilePath)
                    )

                FileUtils.convertStreamToString(inputStream)
            }

            licenseStringLiveData.postValue(licenseString)
        }
    }

    fun registerDevice(displayName: String, licenseCode: String) {
        mainScope.launch {
            val registerInfo = withContext(ioScope.coroutineContext) {
                val repo = CmsRepo()
                repo.registerDeviceV2(displayName, licenseCode)
            }

            if (registerInfo.status == 1) {
                val licenseInfo = LicenseService().loadLicense(registerInfo.data?:"")
                registerDeviceSuccess.postValue(licenseInfo)
//                messageLiveData.postValue(
//                    MessageInfo(
//                        "Đăng ký thiết bị thành công!", MessageInfo.MESSAGE_TYPE.SUCCESS
//                    )
//                )
            } else {
                messageLiveData.postValue(
                    MessageInfo(
                        "Đã có lỗi xảy ra (${registerInfo.status})",
                        MessageInfo.MESSAGE_TYPE.ERROR
                    )
                )
            }
        }
    }

    fun logSystem(displayName: String, logInfo: String, type: Int){
        mainScope.launch {
            val registerInfo = withContext(ioScope.coroutineContext) {
                val repo = CmsRepo()
                repo.logSystem(displayName, logInfo, type)
            }

            if (registerInfo.status == 1) {
                messageLiveData.postValue(
                    MessageInfo(
                        "Log thành công!", MessageInfo.MESSAGE_TYPE.SUCCESS
                    )
                )
            } else {
                messageLiveData.postValue(
                    MessageInfo(
                        "Đã có lỗi xảy ra (${registerInfo.status})",
                        MessageInfo.MESSAGE_TYPE.ERROR
                    )
                )
            }
        }
    }
}