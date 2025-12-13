package com.gosmartsignage.player.network.model.convert

import android.util.Log
import com.gosmartsignage.player.model.MediaInfo
import com.gosmartsignage.player.model.ScheduleInfo
import com.gosmartsignage.player.network.model.schedule.LayoutScheduleData
import java.text.SimpleDateFormat
import kotlin.math.max

class LayoutScheduleDataToScheduleInfo : IConverter<LayoutScheduleData?, ScheduleInfo> {
    override fun convert(source: LayoutScheduleData?): ScheduleInfo {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss")
        val scheduleInfo = ScheduleInfo().apply {
            this.scheduleId = source?.scheduleid?.toLongOrNull() ?: -1L

            val mediaNameList = mutableListOf<String>()
            mediaNameList.addAll(source?.dependents?.split(",") ?: emptyList())
            mediaNameList.addAll(source?.dependentData?.fileList ?: emptyList())
            mediaNameList.distinct()

            this.mediaList = mediaNameList.map {
                val mediaInfo = MediaInfo()
                mediaInfo.mediaName = it
                mediaInfo
            }

            val sourceFromDt = source?.fromdt?.let {
                dateFormat.parse(it)?.time
            } ?: 0

            Log.e("TAG", "convert: sourceFromDt ${source?.fromdt} - $scheduleStartTime")

            this.scheduleStartTime = sourceFromDt

            source?.todt?.let { toDate ->
                this.scheduleEndTime = dateFormat.parse(toDate)?.time ?: -1L
            }

            Log.e("TAG", "convert: sourceToDt ${source?.todt} - $scheduleEndTime")
        }

        return scheduleInfo
    }
}