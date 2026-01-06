package com.gosmartsignage.player.ui.play

import android.os.Bundle
import android.util.Log
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.lifecycle.ViewModelProvider
import com.gosmartsignage.player.R
import com.gosmartsignage.player.base.BaseActivity
import com.gosmartsignage.player.ui.InfiniteLoopController
import com.gosmartsignage.player.work.event.StartSyncDataEvent
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe

class PlayAdsActivity : BaseActivity() {

    companion object {
        private const val TAG = "PlayAdsActivity"
    }

    private lateinit var loopController: InfiniteLoopController
    private var isPlaylistStarted = false

    private val viewModel by lazy {
        ViewModelProvider(this)[PlayAdsViewModel::class.java]
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Sử dụng layout mới hỗ trợ Double Buffering
        setContentView(R.layout.layout_player_new)

        // Init views từ layout_player_new.xml
        val rootLayout = findViewById<FrameLayout>(R.id.rootLayout)
        val currentContainer = findViewById<FrameLayout>(R.id.currentContainer)
        val nextContainer = findViewById<FrameLayout>(R.id.nextContainer)

        // Init Controller
        loopController = InfiniteLoopController(
            rootLayout = rootLayout,
            currentContainer = currentContainer,
            nextContainer = nextContainer
        )

        // Observe Playlist
        viewModel.playlistLiveData.observe(this) { mediaList ->
            if (mediaList.isNotEmpty() && !isPlaylistStarted) {
                Log.d(TAG, "Received playlist with ${mediaList.size} items")
                loopController.startPlaylist(mediaList)
                isPlaylistStarted = true
            } else if (mediaList.isEmpty()) {
                Log.w(TAG, "Received empty playlist")
                // Có thể hiện ảnh default hoặc thông báo
            }
        }

        // Fetch data
        viewModel.getPlaySchedule()
    }

    override fun onStart() {
        super.onStart()
        EventBus.getDefault().register(this)
    }

    override fun onResume() {
        super.onResume()
        // Resume playback (quan trọng khi quay lại từ PPTX external app)
        loopController.resume()
    }

    override fun onPause() {
        super.onPause()
        loopController.pause()
    }

    override fun onStop() {
        super.onStop()
        EventBus.getDefault().unregister(this)
    }

    override fun onDestroy() {
        loopController.stop()
        super.onDestroy()
    }

    @Subscribe(sticky = true)
    fun onStartSyncEvent(event: StartSyncDataEvent){
        finish()
    }
}
