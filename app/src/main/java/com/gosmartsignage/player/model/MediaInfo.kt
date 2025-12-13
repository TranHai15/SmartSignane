package com.gosmartsignage.player.model

import android.os.Parcel
import com.gosmartsignage.player.base.parcel.IParcelable
import com.gosmartsignage.player.base.parcel.parcelableCreator

class MediaInfo() : IParcelable {
    var mediaId: Long = -1L
    var mediaName: String? = null
    var mediaType: String? = null
    var mediaPath: String? = null
    var mediaDuration: Long = -1L

    constructor(parcel: Parcel) : this() {
        mediaId = parcel.readLong()
        mediaName = parcel.readString()
        mediaType = parcel.readString()
        mediaPath = parcel.readString()
        mediaDuration = parcel.readLong()
    }

    fun getMineType(): String {
        val mineType = mediaType + "/" + mediaName?.split(".")?.lastOrNull()
//        Log.e("TAG", "getMineType: $mineType")
        return mineType
    }

    fun getMediaType(): MEDIA_TYPE {
        return when (mediaType) {
            "video" -> {
                MEDIA_TYPE.VIDEO
            }
            "image" -> {
                MEDIA_TYPE.IMAGE
            }
            else -> {
                MEDIA_TYPE.UN_KNOW
            }
        }
    }

    enum class MEDIA_TYPE {
        VIDEO, IMAGE, UN_KNOW
    }

    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeLong(mediaId)
        parcel.writeString(mediaName)
        parcel.writeString(mediaType)
        parcel.writeString(mediaPath)
        parcel.writeLong(mediaDuration)
    }

    companion object {
        @JvmField
        val CREATOR = parcelableCreator(::MediaInfo)
    }
}