package com.gosmartsignage.player.network.socket

import android.annotation.SuppressLint
import android.app.Activity
import android.util.Log
import com.google.gson.Gson
import com.gosmartsignage.player.MainApplication
import com.gosmartsignage.player.data.request.DataRequest
import com.gosmartsignage.player.utils.DeviceUtils
import com.gosmartsignage.player.utils.DeviceUtils.getDeviceInfo
import com.microsoft.signalr.HubConnection
import com.microsoft.signalr.HubConnectionBuilder
import com.microsoft.signalr.HubConnectionState
import com.microsoft.signalr.TransportEnum
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject

class SignalRClient(
    private val context: Activity,
    private val onUpdate: () -> Unit,
    private val onCapture: () -> Unit
) {
    private var hubConnection: HubConnection? = null
    private var sendDeviceInfoJob: Job? = null
    private var reconnectJob: Job? = null

    @ExperimentalCoroutinesApi
    private val scope = CoroutineScope(
        Dispatchers.IO.limitedParallelism(
            minOf(
                Runtime.getRuntime().availableProcessors(), 4
            )
        )
    )

    @ExperimentalCoroutinesApi
    @SuppressLint("CheckResult")
    fun connect() {
        if (hubConnection != null && hubConnection?.connectionState == HubConnectionState.CONNECTED) return
        if (hubConnection != null) hubConnection?.stop()

        val serverUrl = "https://displaycms.gosol.com.vn/slideHub"
        hubConnection = HubConnectionBuilder.create(serverUrl).withTransport(TransportEnum.ALL)
            .build()

        registerCallbacks()

        try {
            hubConnection?.start()?.blockingAwait()

            if (hubConnection?.connectionState == HubConnectionState.CONNECTED) {
                Log.d("SignalRClient", "Connection started successfully")
                registerDevice()
                startSendingDeviceInfo()

                hubConnection?.onClosed { error ->
                    Log.e("SignalRClient", "Connection closed: ${error?.message}")
                    startReconnect()
                }
            } else {
                Log.e("SignalRClient", "Not connected: ${hubConnection?.connectionState}")
            }
        } catch (e: java.lang.Exception) {
            e.printStackTrace()
            Log.e("SignalRClient", "Error starting connection: ${e.message}")
        }
    }

    private fun registerCallbacks() {
        hubConnection?.on(
            "RequestType",
            { message: Any ->
                context.runOnUiThread {
                    try {
                        print("SignalRClient RequestType event received: $message")
                        val json = JSONObject(Gson().toJson(message))
                        if (json.has("requestType")) {
                            val requestType = json.getInt("requestType")
                            when (requestType) {
                                1 -> {
                                    Log.d("SignalRClient", "Update received")
                                    onUpdate.invoke()
                                }

                                2 -> {
                                    Log.d("SignalRClient", "Capture received")
                                    onCapture.invoke()
                                }

                                3 -> {
                                    Log.d("SignalRClient", "SendInfo received")
                                    sendDeviceInfo()
                                }
                            }
                        }
                        val receivedMessage = "Received message: $message\n"
                        Log.d("SignalRClient", receivedMessage)
                    } catch (e: java.lang.Exception) {
                        Log.e("SignalRClient", "Exception in on callback: ${e.message}")
                    }
                }
            },
            Any::class.java
        )
    }

    fun disconnect() {
        if (hubConnection?.connectionState == HubConnectionState.CONNECTED) {
            hubConnection?.stop()
            sendDeviceInfoJob?.cancel()
            reconnectJob?.cancel()
            Log.d("SignalRClient", "Connection stopped")
        }
    }

    @ExperimentalCoroutinesApi
    private fun startReconnect() {
        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            var attempt = 0
            while (isActive && attempt < 10) {
                if (hubConnection?.connectionState != HubConnectionState.CONNECTED) {
                    Log.d("SignalRClient", "Reconnecting attempt: $attempt")
                    try {
                        connect()
                        if (hubConnection?.connectionState == HubConnectionState.CONNECTED) {
                            Log.d("SignalRClient", "Reconnected successfully")
                            return@launch
                        }
                    } catch (e: Exception) {
                        Log.e("SignalRClient", "Reconnection failed: ${e.message}")
                    }
                }
                attempt++
                delay(minOf(attempt * 2000L, 30000L))
            }
            Log.e("SignalRClient", "Max reconnection attempts reached, waiting 5 minutes")
            delay(5 * 60 * 1000)
            if (isActive) startReconnect()
        }
    }

    @SuppressLint("CheckResult")
    private fun registerDevice() {
        val deviceId = DeviceUtils.getDeviceId(MainApplication.getApplicationContext())
        Log.d("SignalRClient", "registerDevice: $deviceId")
        hubConnection?.invoke("RegisterDevice", deviceId)
            ?.doOnError { error ->
                Log.e("SignalRClient", "Error registering device: ${error.message}")
            }
            ?.subscribe {
                Log.d("SignalRClient", "Device registered successfully")
            }
    }

    @SuppressLint("CheckResult")
    private fun sendDeviceInfo() {
        if (hubConnection?.connectionState != HubConnectionState.CONNECTED) return

        val deviceCode = DeviceUtils.getDeviceId(MainApplication.getApplicationContext())
        val deviceInfo = getDeviceInfo(MainApplication.getApplicationContext())
        val dataRequest = DataRequest(data = deviceInfo)

        Log.d("SignalRClient", "sendDeviceInfo: $deviceInfo")

        hubConnection?.invoke("SendInfoDisplay", deviceCode, dataRequest)
            ?.doOnError { error ->
                Log.e("SignalRClient", "Error sending device info: ${error.message}")
            }
            ?.subscribe {
                Log.d("SignalRClient", "Device info sent successfully")
            }
    }

    @ExperimentalCoroutinesApi
    private fun startSendingDeviceInfo() {
        if (sendDeviceInfoJob?.isActive == true) return
        sendDeviceInfoJob = scope.launch {
            while (isActive && hubConnection?.connectionState == HubConnectionState.CONNECTED) {
                sendDeviceInfo()
                delay(30 * 60 * 1000)
            }
        }
    }
}