package com.gosmartsignage.player.data.request

import com.google.gson.annotations.SerializedName

data class RequestModel(
    @SerializedName("Temperature")
    val temperature: String,

    @SerializedName("Ram")
    val ram: String,

    @SerializedName("SSD")
    val ssd: String
)
