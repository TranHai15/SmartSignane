package com.gosmartsignage.player.data.request

import com.google.gson.annotations.SerializedName

data class DataRequest(
    @SerializedName("Data")
    val data: RequestModel
)
