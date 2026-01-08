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

        val serverUrl = "https://unittest.gosol.com.vn/slideHub"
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
        Log.d("SignalRClient", "Registering socket callbacks")
        hubConnection?.on(
            "RequestType",
            { message: Any ->
                Log.d("SignalRClient", "RAW EVENT RECEIVED: RequestType with data: $message")
                context.runOnUiThread {
                    try {
                        val jsonString = Gson().toJson(message)
                        Log.d("SignalRClient", "JSON converted message: $jsonString")
                        val json = JSONObject(jsonString)
                        if (json.has("requestType")) {
                            val requestType = json.getInt("requestType")
                            Log.d("SignalRClient", "Parsed requestType: $requestType")
                            when (requestType) {
                                1 -> {
                                    Log.d("SignalRClient", "EVENT MATCHED: Update (1)")
                                    onUpdate.invoke()
                                }

                                2 -> {
                                    Log.d("SignalRClient", "EVENT MATCHED: Capture (2)")
                                    onCapture.invoke()
                                }

                                3 -> {
                                    Log.d("SignalRClient", "EVENT MATCHED: SendInfo (3)")
                                    sendDeviceInfo()
                                }
                                else -> {
                                    Log.w("SignalRClient", "UNKNOWN requestType received: $requestType")
                                }
                            }
                        } else {
                            Log.w("SignalRClient", "Message does not contain 'requestType' field")
                        }
                    } catch (e: java.lang.Exception) {
                        Log.e("SignalRClient", "Exception in processing 'RequestType' callback: ${e.message}", e)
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
            ?.subscribe({
                Log.d("SignalRClient", "Device registered successfully")
            }, { error ->
                Log.e("SignalRClient", "Error registering device: ${error.message}", error)
            })
    }

    @SuppressLint("CheckResult")
    private fun sendDeviceInfo() {
        if (hubConnection?.connectionState != HubConnectionState.CONNECTED) return

        val deviceCode = DeviceUtils.getDeviceId(MainApplication.getApplicationContext())
        val deviceInfo = getDeviceInfo(MainApplication.getApplicationContext())
        val dataRequest = DataRequest(data = deviceInfo)

        Log.d("SignalRClient", "sendDeviceInfo: $deviceInfo")

        hubConnection?.invoke("SendInfoDisplay", deviceCode, dataRequest)
            ?.subscribe({
                Log.d("SignalRClient", "Device info sent successfully")
            }, { error ->
                Log.e("SignalRClient", "Error sending device info: ${error.message}", error)
            })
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