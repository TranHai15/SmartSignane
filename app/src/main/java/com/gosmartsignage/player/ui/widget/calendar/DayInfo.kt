package com.gosmartsignage.player.ui.widget.calendar

import android.util.Log
import com.gosmartsignage.player.data.model.Schedule
import com.gosmartsignage.player.model.ScheduleInfo
import java.util.*

class DayInfo {
    var dayDate: Date = Date()
        set(value) {
            field = value
            calendar.time = value
            calendar.firstDayOfWeek = Calendar.MONDAY

            val today = Calendar.getInstance()
            isToday = calendar.get(Calendar.MONTH) == today.get(Calendar.MONTH) && calendar.get(Calendar.DAY_OF_MONTH) == today.get(Calendar.DAY_OF_MONTH)
        }

    private var calendar = Calendar.getInstance()

    private var readyScheduleList: MutableList<Schedule> = mutableListOf()

    var isToday: Boolean = false
    private set

    fun getDayOfMonth(): Int {
        return calendar.get(Calendar.DAY_OF_MONTH)
    }


    fun getDayOfWeek(): Int {

        return calendar.get(Calendar.DAY_OF_WEEK)
    }

    fun getIndexOfDayInWeek(): Int {
        val dayOfWeek = getDayOfWeek()
        return if (dayOfWeek >= calendar.firstDayOfWeek) {
            dayOfWeek - calendar.firstDayOfWeek
        } else {
            7 - (calendar.firstDayOfWeek - dayOfWeek)
        }
    }

    fun setScheduleInfoList(scheduleInfoList: List<Schedule>) {
        val startTimeOfDay = if (isToday) {
            System.currentTimeMillis()
        } else {
            calendar.set(Calendar.HOUR_OF_DAY, 0)
            calendar.set(Calendar.MINUTE, 0)
            calendar.time.time
        }

        calendar.set(Calendar.HOUR_OF_DAY, 23)
        calendar.set(Calendar.MINUTE, 59)
        val endTimeOfDay = calendar.time.time

        readyScheduleList.clear()
//        readyScheduleList.addAll(
//            scheduleInfoList.filter {
//                Log.e("DAY_TAG", "dayInfo: scheduleTime: ${it.scheduleStartTime} ${it.scheduleEndTime}")
//                Log.e("DAY_TAG", "day: toDay $isToday: ${startTimeOfDay} ${endTimeOfDay}")
//                val result = ((it.scheduleStartTime in startTimeOfDay..endTimeOfDay)
//                        || (it.scheduleEndTime in startTimeOfDay..endTimeOfDay)
//                        || (it.scheduleStartTime <= startTimeOfDay && it.scheduleEndTime >= endTimeOfDay))
//                result
//            }
//        )
        readyScheduleList.addAll(scheduleInfoList)
    }

    fun hasReadySchedule(): Boolean {
        return readyScheduleList.isNotEmpty()
    }

    fun getScheduleTitle(): String {
        return readyScheduleList.joinToString { it.tenLichPhat ?:"" }
    }
}