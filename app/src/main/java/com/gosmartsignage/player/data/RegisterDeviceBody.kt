package com.gosmartsignage.player.data

import com.google.gson.annotations.SerializedName

class RegisterDeviceBody {
    @SerializedName("HardwareKey")
    var hardwareKey: String? = null

    @SerializedName("DisplayName")
    var displayName: String? = null

    @SerializedName("MacAddress")
    var macAddress: String? = null
}