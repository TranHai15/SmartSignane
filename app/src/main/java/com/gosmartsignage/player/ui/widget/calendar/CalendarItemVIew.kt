package com.gosmartsignage.player.ui.widget.calendar

import android.content.Context
import android.util.AttributeSet
import androidx.appcompat.widget.LinearLayoutCompat
import kotlin.math.roundToInt

class CalendarItemVIew(context: Context, attrs: AttributeSet?) :
    LinearLayoutCompat(context, attrs) {

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(widthMeasureSpec, (widthMeasureSpec * 2.4).roundToInt())
    }


}