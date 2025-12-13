package com.gosmartsignage.player.ui.calendar

import android.view.View
import android.widget.ImageView
import androidx.lifecycle.ViewModelProvider
import com.gosmartsignage.player.R
import com.gosmartsignage.player.ui.BaseDialog
import com.gosmartsignage.player.ui.widget.calendar.CalendarView

class ScheduleDialog: BaseDialog(R.layout.dialog_schedule) {

    private var cvCalendar: CalendarView? = null

    private var ivClose: ImageView? = null

    private val viewModel: ScheduleViewModel by lazy {
        ViewModelProvider(this)[ScheduleViewModel::class.java]
    }

    override fun onInitView(view: View) {
        super.onInitView(view)
        cvCalendar = view.findViewById(R.id.cvCalendar)
        ivClose = view.findViewById(R.id.ivClose)

        ivClose?.setOnClickListener {
            dismiss()
        }

//        cvCalendar?.setMonth(MonthInfo(12, 2023))
        viewModel.readyMonth.observe(this) {
            it?.let {
                cvCalendar?.setMonth(it)
            }
        }
        viewModel.getMonthCalendar()
    }
}