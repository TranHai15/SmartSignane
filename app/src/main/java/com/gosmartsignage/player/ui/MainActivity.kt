package com.gosmartsignage.player.ui

import android.Manifest
import android.app.Dialog
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.provider.Settings
import android.util.Log
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.RelativeLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import com.bumptech.glide.Glide
import com.gosmartsignage.player.AppData
import com.gosmartsignage.player.AppPreferences
import com.gosmartsignage.player.MainApplication
import com.gosmartsignage.player.R
import com.gosmartsignage.player.base.BaseActivity
import com.gosmartsignage.player.base.OpenChooseFolderResultLauncher
import com.gosmartsignage.player.base.PickFileResultLauncher
import com.gosmartsignage.player.imageloader.GlideImageLoader
import com.gosmartsignage.player.model.DisplayInfo
import com.gosmartsignage.player.model.Logo
import com.gosmartsignage.player.network.APIException
import com.gosmartsignage.player.network.ApiService
import com.gosmartsignage.player.network.NetworkFactory
import com.gosmartsignage.player.network.socket.SignalRClient
import com.gosmartsignage.player.ui.calendar.ScheduleDialog
import com.gosmartsignage.player.ui.cms.CmsLicenseConfigDialog
import com.gosmartsignage.player.ui.logo.LogoDialog
import com.gosmartsignage.player.ui.widget.PlayerView
import com.gosmartsignage.player.utils.DeviceUtils
import com.gosmartsignage.player.utils.DeviceUtils.bitmapToFile
import com.gosmartsignage.player.utils.DeviceUtils.getScreenShotFromView
import com.gosmartsignage.player.utils.LogUtils
import com.gosmartsignage.player.work.ScheduleTimerTask
import com.gosmartsignage.player.work.event.EndSyncDataEvent
import com.gosmartsignage.player.work.event.MessageSyncDataEvent
import com.gosmartsignage.player.work.event.StartSyncDataEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlin.OptIn
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import java.util.Timer


class MainActivity : BaseActivity() {

    private var cmsConfigDialog: CmsLicenseConfigDialog? = null
    private var systemConfigDialog: SystemConfigDialog? = null
    private var logoDialog: LogoDialog? = null
    private var scheduleDialog: ScheduleDialog? = null
    private var signalRClient: SignalRClient? = null

    private var syncDataTimer = Timer()

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.all { it.value }
        if (allGranted) {
            if (AppPreferences.systemPath.isNullOrBlank()) {
                AppPreferences.systemPath = DeviceUtils.getInternalContentUri()
            }
            viewModel.checkDisplayReady()
            GlideImageLoader.loadImage(this, Uri.parse(AppPreferences.logoPath), ivLogo)
            Toast.makeText(this, "Permission granted!", Toast.LENGTH_SHORT).show()
        } else {
            showDialogForcePerm {
                Toast.makeText(this, "Permission not allowed!", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }

    private val permString: Array<String> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
            )
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO
            )
        } else {
            arrayOf(
                Manifest.permission.WRITE_EXTERNAL_STORAGE,
                Manifest.permission.READ_EXTERNAL_STORAGE
            )
        }

    private val viewModel: MainViewModel by lazy {
        ViewModelProvider(this)[MainViewModel::class.java]
    }

    private val ivMenu: ImageView by lazy {
        findViewById(R.id.ivMenu)
    }

    private val tvLog: TextView by lazy {
        findViewById(R.id.tvLog)
    }

    private val ivLogo: ImageView by lazy {
        findViewById(R.id.ivLogo)
    }

    private val rootView: RelativeLayout by lazy {
        findViewById(R.id.rootView)
    }

//    private val videoView: MyVideoView by lazy {
//        findViewById(R.id.videoView)
//    }
//    private val ivImageAds: AppCompatImageView by lazy {
//        findViewById(R.id.ivImageAds)
//    }

//    private val progressBar: ProgressBar by lazy {
//        findViewById(R.id.progressBar)
//    }

    private val rlPlayer: RelativeLayout by lazy {
        findViewById(R.id.rlPlayer)
    }

    private val ivBackground: ImageView by lazy {
        findViewById(R.id.ivBackground)
    }

    private val playerView: PlayerView by lazy {
        findViewById(R.id.playerView)
    }

//    var playTimer: PlayTimer? = null

    private val chooseFolderResultLauncher = OpenChooseFolderResultLauncher()
    private val chooseImageResultLauncher = PickFileResultLauncher("image/*")
    private val chooseLicenseResultLauncher = PickFileResultLauncher("*/*")

    private val touchHandler by lazy {
        Handler(mainLooper)
    }

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContentView(R.layout.activity_main)

        chooseFolderResultLauncher.register(this)
        chooseImageResultLauncher.register(this)
        chooseLicenseResultLauncher.register(this)


        Glide.with(this).load(R.drawable.ic_background).into(ivBackground)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                eventBackPress()
            }
        })

        ivMenu.setOnClickListener {
            touchHandler.removeCallbacksAndMessages(null)
            showMenuPopup()

            //test
//            val deviceInfo = getDeviceInfo(MainApplication.getApplicationContext())
//            Log.d("scp", "sendDeviceInfo: $deviceInfo")

//            val service = NetworkFactory.createDeviceServer(ApiService::class.java)
//                ?: throw APIException("error create service!")
//            val hardwareKey = DeviceUtils.getDeviceId(MainApplication.getApplicationContext())
//            // capture image
//            val bitmap = getScreenShotFromView(rootView)
//            if (bitmap != null) {
//                val file = bitmapToFile(bitmap, this)
//                Log.d("scp device", "bitmapToFile: $file")
//                CoroutineScope(Dispatchers.IO).launch {
//                    try {
//                        val requestFile = file.asRequestBody("image/jpeg".toMediaTypeOrNull())
//                        val body =
//                            MultipartBody.Part.createFormData("files", file.name, requestFile)
//                        val hardwareKeyRequestBody =
//                            hardwareKey.toRequestBody("text/plain".toMediaTypeOrNull())
//                        val response = service.captureDisplay(body, hardwareKeyRequestBody)
//                        Log.d("scp device", "captureDisplay: ${response.message}")
//                    } catch (e: Exception) {
//                        e.printStackTrace()
//                    }
//                }
//            }
        }

        rlPlayer.setOnClickListener {
            showMenuIcon()
        }

        ivBackground.setOnClickListener {
            showMenuIcon()
        }

//        videoView.setOnPreparedListener {
//            Log.e("TAG", "videoView: setOnPreparedListener")
//            videoView.start()
//        }
//
//        videoView.setOnPlayerStateChange(object : MyVideoView.IOnPlayerStateChange {
//            override fun onStarted() {
////                Toast.makeText(this@MainActivity, "onStarted: ", Toast.LENGTH_SHORT).show()
//                Log.e("TAG", "videoView: onStarted")
//                ivImageAds.visibility = View.GONE
//            }
//        })
//
//        videoView.setOnCompletionListener {
////            Toast.makeText(this, "onComplete: ", Toast.LENGTH_SHORT).show()
//            Log.e("TAG", "videoView: onComplete Video ")
//            viewModel.nextMedia()
//        }

        viewModel.messageLiveData.observe(this) {
            Toast.makeText(this, it.message, Toast.LENGTH_SHORT).show()
        }

        // NEW: Observe PlaybackSchedule
        viewModel.playbackScheduleLiveData.observe(this) { playbackSchedule ->
            if (playbackSchedule != null && playbackSchedule.playbackItems.isNotEmpty()) {
                Log.d("MainActivity", "playbackScheduleLiveData observed: ${playbackSchedule.totalMediaCount} items, duration: ${playbackSchedule.totalDurationFormatted}")
                rlPlayer.visibility = View.VISIBLE
                playerView.setPlaybackSchedule(playbackSchedule)
            } else {
                Log.w("MainActivity", "playbackScheduleLiveData is null or empty, hiding player")
                rlPlayer.visibility = View.GONE
            }
        }
        
        // Keep backward compatibility
        viewModel.mediaListLiveData.observe(this) {
            Log.e("MainActivity", "mediaListLiveData observed: size = ${it.size}")
            // Note: PlaybackSchedule sẽ được ưu tiên, mediaListLiveData chỉ để backward compatibility
            if (it.isNotEmpty() && viewModel.playbackScheduleLiveData.value == null) {
                rlPlayer.visibility = View.VISIBLE
                playerView.setPlayList(it)
            } else if (it.isEmpty()) {
                Log.w("MainActivity", "mediaListLiveData is empty, hiding player")
                rlPlayer.visibility = View.GONE
            }
        }

        viewModel.suscessLiveData.observe(this) {
            cmsConfigDialog?.setCurrentDisplay(it)
            cmsConfigDialog?.updateDisplayConnectStatus(it)
            if (it.getDisplayStatus() == DisplayInfo.DISPLAY_STATUS.CONNECTED) {
                cmsConfigDialog?.dismiss()
                showSystemConfigDialog()
            }
        }

        viewModel.registerDeviceSuccess.observe(this) {
            AppData.getInstance().licenseInfo = it
            AppPreferences.licenseInfo = AppData.getInstance().licenseInfo
            showSystemConfigDialog()
        }

        viewModel.licenseStringLiveData.observe(this) {
            Log.e("TAG", "licenseString: $it")
            cmsConfigDialog?.setLicenseString(it)
        }

//        viewModel.newSchedule.observe(this) {
////            startActivity(Intent(this, PlayAdsActivity::class.java))
////            initSyncDataWork()
//            viewModel.getPlaySchedule(isNewSchedule)
//        }

        viewModel.displayReadyLiveData.observe(this) {
            if (it) {
                initSyncDataWork()
            } else {
                showDialogConfigCms()
            }
        }

//        viewModel.loading.observe(this) {
//            if (it) {
//                progressBar.visibility = View.VISIBLE
//            } else {
//                progressBar.visibility = View.GONE
//            }
//        }

//        viewModel.mediaLiveData.observe(this) {
//            handlePlayMedia(it)
//        }

        Log.e("TAG", "onCreate: $isChangingConfigurations $savedInstanceState")
        if (savedInstanceState == null) {
            checkPerm()
        }

        Log.e("TAG", "onCreate: DeviceID ${DeviceUtils.getDeviceId(this)}")

        touchHandler.postDelayed(
            {
                ivMenu.visibility = View.GONE
            }, 1500L
        )

        signalRClient = SignalRClient(this,
            onUpdate = {
                syncDataTimer.cancel()
                viewModel.checkDisplayReady()
            }, onCapture = {
                val service = NetworkFactory.createDeviceServer(ApiService::class.java)
                    ?: throw APIException("error create service!")
                val hardwareKey = DeviceUtils.getDeviceId(MainApplication.getApplicationContext())
                val bitmap = getScreenShotFromView(rootView)
                if (bitmap != null) {
                    val file = bitmapToFile(bitmap, this)
                    Log.d("scp", "onCapture bitmapToFile: $file")
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            val requestFile = file.asRequestBody("image/jpeg".toMediaTypeOrNull())
                            val body =
                                MultipartBody.Part.createFormData("files", file.name, requestFile)
                            val hardwareKeyRequestBody =
                                hardwareKey.toRequestBody("text/plain".toMediaTypeOrNull())
                            val response = service.captureDisplay(body, hardwareKeyRequestBody)
                            Log.d("scp", "onCapture captureDisplay: ${response.message}")
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                }
            }
        )
    }

    private fun showMenuIcon() {
        ivMenu.visibility = View.VISIBLE
        touchHandler.removeCallbacksAndMessages(null)
        touchHandler.postDelayed(
            {
                ivMenu.visibility = View.GONE
            }, 1500L
        )
    }

    override fun onPause() {
        super.onPause()
//        if (viewModel.currentMedia != null && viewModel.currentMedia?.mediaPath != null) {
//            if (viewModel.currentMedia!!.getMediaType() == MediaInfo.MEDIA_TYPE.VIDEO) {
//                playPauseVideo()
//            }
//        }
        playerView.pauseMedia()
    }

    override fun onResume() {
        super.onResume()
//        if (viewModel.currentMedia != null && viewModel.currentMedia?.mediaPath != null) {
//            if (viewModel.currentMedia!!.getMediaType() == MediaInfo.MEDIA_TYPE.VIDEO) {
//                playPauseVideo()
//            }
//        }

        if (isGoSetting) {
            val permissions = permString
            val allPermissionsGranted = permissions.all { permission ->
                ContextCompat.checkSelfPermission(
                    this,
                    permission
                ) == PackageManager.PERMISSION_GRANTED
            }
            if (!allPermissionsGranted) {
                Toast.makeText(this, "Permission not allowed!", Toast.LENGTH_SHORT).show()
                finish()
            }
        }

        playerView.resumeMedia()
    }

    override fun onStart() {
        super.onStart()
        EventBus.getDefault().register(this)
    }

    override fun onStop() {
        super.onStop()
        EventBus.getDefault().unregister(this)
    }

    override fun onDestroy() {
        syncDataTimer.cancel()
        signalRClient?.disconnect()
        releasePlayer()
        playerView.release() // NEW: Release PlayerView resources
        super.onDestroy()
    }

    fun eventBackPress() {
        Log.e("TAG", "onBackPressed: pressed")
    }

    @Subscribe(sticky = true)
    fun onStartSyncDataEvent(event: StartSyncDataEvent) {
        viewModel.startSyncData()
        releasePlayer()
        EventBus.getDefault().removeStickyEvent(event)
    }


    @Subscribe(sticky = true)
    fun onEndSyncDataEvent(event: EndSyncDataEvent) {
//        Toast.makeText(this, "Sync done! Time: ${System.currentTimeMillis()}", Toast.LENGTH_SHORT)
//            .show()
        if (event.isSuccess) {
            viewModel.endSyncData(event.isNewSchedule)
        }
        LogUtils.saveLogsToTxtFile()
        EventBus.getDefault().removeStickyEvent(event)
    }

    @Subscribe(sticky = true)
    fun onMessageSyncDataEvent(event: MessageSyncDataEvent) {
        Toast.makeText(this, event.message, Toast.LENGTH_SHORT).show()
        EventBus.getDefault().removeStickyEvent(event)
    }

    private fun releasePlayer() {
        rlPlayer.visibility = View.GONE
//        adapter.setData(mutableListOf())
//        infinitePagerAdapter.notifyDataSetChanged()
//        videoView.stopPlayback()
//        videoView.setVideoURI(null)
//        ivImageAds.setImageDrawable(null)
//        playTimer?.cancel()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun initSyncDataWork() {
        syncDataTimer.cancel()
        syncDataTimer = Timer() // Tạo một Timer mới sau khi hủy Timer cũ
        syncDataTimer.schedule(ScheduleTimerTask(), 0)
//        syncDataTimer.schedule(ScheduleTimerTask(), 0, 1 * 60 * 1000)

        signalRClient?.connect()
    }

    private fun showMenuPopup() {
        val menuPopup = MenuPopup(this)
        menuPopup.callback = object : MenuPopup.IMenuPopupCallback {
            override fun onChangeLogo() {
                menuPopup.dismiss()
                showLogoDialog()
            }

            override fun onConfigCMS() {
                menuPopup.dismiss()
                showDialogConfigCms()
            }

            override fun onPresentCalendar() {
                menuPopup.dismiss()
                showScheduleDialog()
            }

            override fun onSystemConfig() {
                menuPopup.dismiss()
                showSystemConfigDialog()
            }

            override fun onAppUpdate() {
                menuPopup.dismiss()
                val url =
                    "https://drive.google.com/file/d/1DCpxXPgrplKx3dnXu7hK46vma5gOcXgW/view?usp=sharing"
                val i = Intent(Intent.ACTION_VIEW)
                i.setData(Uri.parse(url))
                startActivity(i)
            }

        }
        menuPopup.setOnDismissListener {
            showMenuIcon()
        }
        menuPopup.showAboveView(ivMenu)
    }

    private fun showScheduleDialog() {
        if (scheduleDialog == null) {
            scheduleDialog = ScheduleDialog()
        }

        scheduleDialog?.show(supportFragmentManager, "schedule-dialog")
    }

    private fun checkPerm() {
        val permissions = permString

        val allPermissionsGranted = permissions.all { permission ->
            ContextCompat.checkSelfPermission(
                this,
                permission
            ) == PackageManager.PERMISSION_GRANTED
        }

        if (allPermissionsGranted) {
            if (AppPreferences.systemPath.isNullOrBlank()) {
                AppPreferences.systemPath = DeviceUtils.getInternalContentUri()
            }
            viewModel.checkDisplayReady()
            GlideImageLoader.loadImage(this, Uri.parse(AppPreferences.logoPath), ivLogo)
//                    ivLogo.setImageURI()
        } else {
            requestPermissionLauncher.launch(permissions)
        }
    }

    private var isGoSetting = false
    private fun showDialogForcePerm(onCancel: (() -> Unit)) {
        val builder = AlertDialog.Builder(this)
        builder.setMessage(R.string.force_user_perm).setPositiveButton(
            R.string.go_setting
        ) { _, _ ->
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            val uri = Uri.fromParts("package", packageName, null)
            intent.data = uri
            startActivity(intent)
            isGoSetting = true
        }.setNegativeButton(
            R.string.cancel
        ) { _, _ ->
            // User cancelled the dialog
            onCancel.invoke()
        }
        // Create the AlertDialog object and return it
        val alertDialog = builder.create()
        alertDialog.show()
    }


    fun showDialogConfigCms() {
        Log.e("TAG", "showDialogConfigCms: $cmsConfigDialog")
        if (cmsConfigDialog == null) {
            val displayInfo = AppPreferences.currentDisplay
            cmsConfigDialog = CmsLicenseConfigDialog()
            cmsConfigDialog?.setCurrentDisplay(displayInfo)
            cmsConfigDialog?.callback =
                object : CmsLicenseConfigDialog.ISystemConfigDlgCallback {
                    override fun onRegisterDevice(displayName: String, licenseCode: String) {
                        viewModel.registerDevice(displayName, licenseCode)
                    }

                    override fun onChangeFolder(path: String) {
//                    dirRequest.launch(null)
                    }

                    override fun onConnectCMS(displayName: String, cmsLicense: String) {
//                    viewModel.connectCMS(cmsLicense, displayName)
                        viewModel.registerDevice(displayName, cmsLicense)
                    }

                    override fun onSelectLicense() {
                        chooseLicenseResultLauncher.launch { uri ->
                            uri?.let {
                                // do your stuff
                                viewModel.getLicenseString(uri.toString())
                            }
                        }
                    }
                }
        }
        if (cmsConfigDialog?.isAdded == false) {
            cmsConfigDialog?.show(supportFragmentManager, "config")
        }
    }

    fun showLogoDialog() {
        if (logoDialog == null) {
            logoDialog = LogoDialog()
            logoDialog?.callback = object : LogoDialog.ILogoDialogCallback {
                override fun onChangeLogo(dialog: Dialog, logo: Logo) {
                    dialog.dismiss()
                    AppPreferences.logo = logo
                    ivLogo.setImageResource(logo.logoResID)
                }
            }
        }
        if (logoDialog?.isAdded == false) {
            logoDialog?.show(supportFragmentManager, "logo-dialog")
        }
    }

    fun showSystemConfigDialog() {
        if (systemConfigDialog == null) {
            systemConfigDialog = SystemConfigDialog()
            systemConfigDialog?.callback =
                object : SystemConfigDialog.ISystemConfigDialogCallback {
                    override fun onChangePath(path: String) {
                        chooseFolderResultLauncher.launch(Uri.parse(path)) { uri ->
                            uri?.let {
                                contentResolver.takePersistableUriPermission(
                                    uri,
                                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION
                                )
                                grantUriPermission(
                                    MainApplication.getApplicationContext().packageName,
                                    it,
                                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION
                                )
                                // do your stuff
                                systemConfigDialog?.setSystemDirectPath(uri.toString())
                            }
                        }
                    }

                    override fun onChangeLogo(path: String) {
                        chooseImageResultLauncher.launch(Uri.parse(path)) { uri ->
                            uri?.let {
                                contentResolver.takePersistableUriPermission(
                                    uri,
                                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION
                                )
                                grantUriPermission(
                                    MainApplication.getApplicationContext().packageName,
                                    it,
                                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION
                                )
                                systemConfigDialog?.setLogoPath(uri.toString())
                            }
                        }
                    }

                    override fun onSave() {
                        systemConfigDialog?.dismiss()
                        cmsConfigDialog?.dismiss()
                        AppPreferences.systemPath = systemConfigDialog?.getSystemPath()
                        AppPreferences.logoPath = systemConfigDialog?.getLogoPath()
//                    ivLogo.setImageURI(Uri.parse(systemConfigDialog?.getLogoPath()))
                        GlideImageLoader.loadImage(
                            this@MainActivity, Uri.parse(AppPreferences.logoPath), ivLogo
                        )
                        initSyncDataWork()
                    }
                }
        }
        if (systemConfigDialog?.isAdded == false) {
            systemConfigDialog?.show(supportFragmentManager, "system-dialog")
        }
//        systemConfigDialog?.show(supportFragmentManager, "system-dialog")
    }

//    private fun handlePlayMedia(it: MediaInfo?) {
//        Log.e("TAG", "handlePlayMedia: ${it?.mediaId} ${it?.mediaPath}")
//        if (it?.mediaPath != null) {
//            rlPlayer.visibility = View.VISIBLE
//            if (it.getMediaType() == MediaInfo.MEDIA_TYPE.VIDEO) {
//                ivImageAds.visibility = View.INVISIBLE
//                videoView.visibility = View.VISIBLE
//
//                videoView.setVideoURI(Uri.parse(it.mediaPath))
//
////                videoView.start()
//            } else if (it.getMediaType() == MediaInfo.MEDIA_TYPE.IMAGE) {
////                progressBar.visibility = View.VISIBLE
//                ivImageAds.visibility = View.VISIBLE
//                videoView.visibility = View.INVISIBLE
//
//                playTimer?.cancel()
//
//                playTimer = PlayTimer(it.mediaDuration) {
//                    viewModel.nextMedia()
//                }
//
//                playTimer?.start()
//
//                ImageLoaderFactory.glide()
//                    .loadImage(ivImageAds, Uri.parse(it.mediaPath), ivImageAds, onError = {
//                        Log.e("TAG", "ImageLoaderFactory: loadImage error ${it.mediaName}")
//                    }, onComplete = {
////                        progressBar.visibility = View.GONE
//                    })
//
////                ivImageAds.setImageURI(Uri.parse(it.mediaPath))
//
//            }
////                ivPlay.setImageDrawable(ContextCompat.getDrawable(this, R.drawable.ic_resume))
//        } else {
//            releasePlayer()
//        }
//    }
//
//    private fun playPauseVideo() {
//        if (videoView.isPlaying()) {
//            videoView.pause()
////            ivPlay.setImageDrawable(ContextCompat.getDrawable(this, R.drawable.ic_play))
//        } else {
////            val currentPosition = videoView.currentPosition
////            videoView.seekTo(currentPosition)
////            videoView.start()
////            ivPlay.setImageDrawable(ContextCompat.getDrawable(this, R.drawable.ic_resume))
//            videoView.resume()
//        }
//    }
}