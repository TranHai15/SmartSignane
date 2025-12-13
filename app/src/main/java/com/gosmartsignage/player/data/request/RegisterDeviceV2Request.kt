package com.gosmartsignage.player.data.request

import com.google.gson.annotations.SerializedName

class RegisterDeviceV2Request {
    @SerializedName("HardwareKey")
    var hardwareKey: String? = null

    @SerializedName("DisplayName")
    var displayName: String? = null

    @SerializedName("MacAddress")
    var macAddress: String? = null

    @SerializedName("KeyCoQuan")
    var licenseCode: String? = null
}