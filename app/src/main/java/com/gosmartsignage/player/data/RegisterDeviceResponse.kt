package com.gosmartsignage.player.data


import com.google.gson.annotations.SerializedName

data class RegisterDeviceResponse(
    @SerializedName("Data")
    var license: String?,
    @SerializedName("Mess")
    var mess: String?,
    @SerializedName("Status")
    var status: Int?
)