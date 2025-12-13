package com.gosmartsignage.player.data.model

import androidx.annotation.Keep
import com.google.gson.annotations.Expose
import com.google.gson.annotations.SerializedName

@Keep
class MediaDownloadModel {
    @SerializedName("mediaType")
    @Expose
    var mediaType: String? = ""

    @SerializedName("duration")
    @Expose
    var duration: Long? = 0L

    @SerializedName("nameFile")
    @Expose
    var nameFile: String? = ""

    override fun toString(): String {
        return "MediaDownloadModel(mediaType=$mediaType, duration=$duration, nameFile=$nameFile)"
    }
}