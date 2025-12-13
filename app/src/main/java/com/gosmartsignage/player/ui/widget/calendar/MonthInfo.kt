package com.gosmartsignage.player.ui.widget.calendar

import android.util.Log
import com.gosmartsignage.player.AppPreferences
import com.gosmartsignage.player.data.model.Schedule
import com.gosmartsignage.player.model.ScheduleInfo
import java.text.SimpleDateFormat
import java.util.*

class MonthInfo(private val month: Int, private val year: Int) {

    var dayList: MutableList<DayInfo> = mutableListOf()

    var calendar: Calendar = Calendar.getInstance()

    init {
        calendar.set(Calendar.YEAR, year)
        calendar.set(Calendar.MONTH, month - 1)
        calculateMonth()

        Log.e("TAG", "day: ${dayList.size}")
    }

    private fun calculateMonth() {
        dayList.clear()
        val totalDayOfMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
        for (i in 1..totalDayOfMonth) {
            calendar.set(Calendar.DAY_OF_MONTH, i)
            calendar.set(Calendar.HOUR_OF_DAY, 0)
            val dayInfo = DayInfo()
            dayInfo.dayDate = calendar.time
            dayList.add(dayInfo)
        }
    }

    fun setScheduleInfo(scheduleInfoList: List<Schedule>){
        for (i in 0 until dayList.size){
            dayList[i].setScheduleInfoList(scheduleInfoList)
        }
    }

    fun getMonthTitle(): String {
        return SimpleDateFormat("MMMM").format(calendar.time)
    }

    fun nextMonth(): MonthInfo {
        calendar.add(Calendar.MONTH, 1)
        calculateMonth()
        setScheduleInfo(AppPreferences.currentScheduleList ?: mutableListOf())
        return this
    }

    fun prevMonth(): MonthInfo {
        calendar.add(Calendar.MONTH, -1)
        calculateMonth()
        setScheduleInfo(AppPreferences.currentScheduleList ?: mutableListOf())
        return this
    }
}