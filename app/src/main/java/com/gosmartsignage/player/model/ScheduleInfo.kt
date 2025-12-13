package com.gosmartsignage.player.model

import android.os.Parcel
import com.gosmartsignage.player.base.parcel.IParcelable
import com.gosmartsignage.player.base.parcel.parcelableCreator

class ScheduleInfo() : IParcelable {
    var scheduleId: Long = -1L
    var scheduleStartTime: Long = -1L
    var scheduleEndTime: Long = -1L
    var priority: Int = 0
    var mediaList: List<MediaInfo>? = null

    constructor(parcel: Parcel) : this() {
        scheduleId = parcel.readLong()
        scheduleStartTime = parcel.readLong()
        scheduleEndTime = parcel.readLong()
        priority = parcel.readInt()
        mediaList = parcel.createTypedArrayList(MediaInfo.CREATOR)
    }

    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeLong(scheduleId)
        parcel.writeLong(scheduleStartTime)
        parcel.writeLong(scheduleEndTime)
        parcel.writeInt(priority)
        parcel.writeTypedList(mediaList)
    }

    fun getDisplayTitle(): String?{
        return mediaList?.joinToString { it.mediaName.toString() }
    }

    companion object {
        @JvmField
        val CREATOR = parcelableCreator(::ScheduleInfo)
    }
}