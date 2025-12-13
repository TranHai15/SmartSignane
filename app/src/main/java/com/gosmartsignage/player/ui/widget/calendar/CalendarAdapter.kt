package com.gosmartsignage.player.ui.widget.calendar

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.widget.LinearLayoutCompat
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.gosmartsignage.player.R

class CalendarAdapter() : RecyclerView.Adapter<CalendarAdapter.CalendarVH>() {


    private val dataSet: MutableList<DayInfo> = mutableListOf()


    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CalendarVH {
        return CalendarVH(
            LayoutInflater.from(parent.context).inflate(R.layout.item_calendar, parent, false)
        )
    }

    override fun onBindViewHolder(holder: CalendarVH, position: Int) {
        holder.onBind(dataSet[position])
    }

    override fun getItemCount(): Int {
        return dataSet.size
    }

    fun setMonth(monthInfo: MonthInfo) {
        dataSet.clear()
        dataSet.addAll(monthInfo.dayList)
        notifyDataSetChanged()
    }

    fun getDayOfPosition(position: Int): DayInfo {
        return dataSet[position]
    }

    class CalendarVH(itemView: View) : RecyclerView.ViewHolder(itemView) {

        private val tvDayOfMonth: TextView by lazy {
            itemView.findViewById(R.id.tvDayOfMonth)
        }

        private val tvDayOfWeek: TextView by lazy {
            itemView.findViewById(R.id.tvDayOfWeek)
        }

        private val llBackground: LinearLayoutCompat by lazy {
            itemView.findViewById(R.id.llBackground)
        }

        private val ivVideoList: ImageView by lazy {
            itemView.findViewById(R.id.ivVideoList)
        }


        fun onBind(dayInfo: DayInfo) {
            tvDayOfMonth.text = String.format("%02d", dayInfo.getDayOfMonth())
                val dayOfWeek = dayInfo.getDayOfWeek()
            if(dayOfWeek != 1) {
                tvDayOfWeek.text = String.format("TH %d", dayOfWeek)
            }else{
                tvDayOfWeek.text = "CN"
            }

            if(dayInfo.isToday){
                llBackground.setBackgroundResource(R.drawable.shape_red_background_corner_16)
                tvDayOfMonth.setTextColor(ContextCompat.getColor(itemView.context, R.color.white))
                tvDayOfWeek.setTextColor(ContextCompat.getColor(itemView.context, R.color.white))
            }else{
                llBackground.setBackgroundResource(R.drawable.shape_white_background_gray_stroke_corner_16)
                tvDayOfMonth.setTextColor(ContextCompat.getColor(itemView.context, R.color.black))
                tvDayOfWeek.setTextColor(ContextCompat.getColor(itemView.context, R.color.black))
            }

            if(dayInfo.hasReadySchedule()){
                ivVideoList.visibility = View.VISIBLE
            }else{
                ivVideoList.visibility = View.INVISIBLE
            }
        }
    }
}