package com.gosmartsignage.player.data.request

import com.google.gson.annotations.SerializedName

class LogSystemRequest {
    @SerializedName("HardwareKey")
    var hardwareKey: String? = null

    @SerializedName("LogInfo")
    var logInfo: String? = null

    @SerializedName("Type")
    var type: Int = 1
}