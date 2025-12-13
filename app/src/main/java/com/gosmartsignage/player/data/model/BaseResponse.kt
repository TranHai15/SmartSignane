package com.gosmartsignage.player.data.model

import androidx.annotation.Keep
import com.google.gson.annotations.SerializedName

@Keep
class BaseResponse<T> {
    @SerializedName("Data")
    var data: T? = null

    @SerializedName("Message")
    var message: String? = ""

    @SerializedName("Status")
    var status: Int? = 0

    @SerializedName("TotalRow")
    var totalRow: Int? = 0
}