package com.gosmartsignage.player.ui.calendar

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.gosmartsignage.player.AppPreferences
import com.gosmartsignage.player.ui.widget.calendar.MonthInfo
import kotlinx.coroutines.*
import java.util.*

class ScheduleViewModel : ViewModel() {

    private val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
        throwable.printStackTrace()
    }

    val readyMonth: MutableLiveData<MonthInfo> = MutableLiveData()

    private val mainScope =
        CoroutineScope(Dispatchers.Main.immediate + SupervisorJob() + exceptionHandler)

    private val ioScope = CoroutineScope(Dispatchers.IO + SupervisorJob() + exceptionHandler)

    fun getMonthCalendar() {
        mainScope.launch {
            val month = withContext(ioScope.coroutineContext) {
                getCurrentMonth()
            }

            readyMonth.postValue(month)
        }
    }

    private suspend fun getCurrentMonth(): MonthInfo {
        val calendar = Calendar.getInstance()

        val monthInfo = MonthInfo(calendar.get(Calendar.MONTH) + 1, calendar.get(Calendar.YEAR))

        monthInfo.setScheduleInfo(AppPreferences.currentScheduleList ?: mutableListOf())

        return monthInfo
    }
}