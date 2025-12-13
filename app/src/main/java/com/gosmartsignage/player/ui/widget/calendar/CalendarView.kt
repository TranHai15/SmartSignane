package com.gosmartsignage.player.ui.widget.calendar

import android.content.Context
import android.util.AttributeSet
import android.util.Log
import android.view.LayoutInflater
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.widget.LinearLayoutCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.GridLayoutManager.SpanSizeLookup
import androidx.recyclerview.widget.RecyclerView
import com.gosmartsignage.player.R

class CalendarView(context: Context, attrs: AttributeSet?) : LinearLayoutCompat(context, attrs) {

    private val rclvCalendar: RecyclerView by lazy {
        findViewById(R.id.rclvCalendar)
    }

    private val tvCalendarMonth: TextView by lazy {
        findViewById(R.id.tvCalendarMonth)
    }

    private val ivNext: ImageView by lazy {
        findViewById(R.id.ivNext)
    }

    private val ivPrev: ImageView by lazy {
        findViewById(R.id.ivPrev)
    }

    private val calendarAdapter = CalendarAdapter()

    private var currentMonth: MonthInfo? = null

    init {
        LayoutInflater.from(context).inflate(R.layout.layout_calendar, this, true)

        orientation = VERTICAL
//        layoutParams.width = LayoutParams.MATCH_PARENT
//        layoutParams.height = LayoutParams.WRAP_CONTENT


        val gridLayoutManager = GridLayoutManager(context, 7)
        gridLayoutManager.spanSizeLookup = object : SpanSizeLookup() {
            override fun getSpanSize(position: Int): Int {
                return when (position) {
                    0 -> {
                        val dayInfo = calendarAdapter.getDayOfPosition(position)
//                        Log.e("TAG", "getSpanSize: $position index: ${dayInfo.getIndexOfDayInWeek()}")
                        dayInfo.getIndexOfDayInWeek() + 1
                    }
                    calendarAdapter.itemCount - 1 -> {
                        val dayInfo = calendarAdapter.getDayOfPosition(position)
//                        Log.e("TAG", "getSpanSize: $position index: ${dayInfo.getIndexOfDayInWeek()}")
                        7 - dayInfo.getIndexOfDayInWeek()
                    }
                    else -> {
//                        Log.e("TAG", "getSpanSize: $position index: ")
                        1
                    }
                }
            }
        }
        rclvCalendar.layoutManager = gridLayoutManager
        rclvCalendar.adapter = calendarAdapter

        ivNext.setOnClickListener {
            currentMonth = currentMonth?.nextMonth()
            setMonth(currentMonth!!)
        }

        ivPrev.setOnClickListener {
            currentMonth = currentMonth?.prevMonth()
            setMonth(currentMonth!!)
        }
    }

    fun setMonth(monthInfo: MonthInfo) {
        this.currentMonth = monthInfo
        tvCalendarMonth.text = monthInfo.getMonthTitle()
        calendarAdapter.setMonth(monthInfo)
    }


}