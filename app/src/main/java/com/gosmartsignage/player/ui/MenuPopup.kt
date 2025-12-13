package com.gosmartsignage.player.ui

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.util.Log
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup.LayoutParams
import android.widget.PopupWindow
import android.widget.TextView
import com.gosmartsignage.player.R

class MenuPopup(context: Context) : PopupWindow(context) {

    private val tvConfigCMS: TextView by lazy {
        contentView.findViewById(R.id.tvConfigCMS)
    }

    private val tvPresentCalendar: TextView by lazy {
        contentView.findViewById(R.id.tvPresentCalendar)
    }

    private val tvSystemConfig: TextView by lazy {
        contentView.findViewById(R.id.tvSystemConfig)
    }

    private val tvAppUpdate: TextView by lazy {
        contentView.findViewById(R.id.tvAppUpdate)
    }


    var callback: IMenuPopupCallback? = null

    init {
        contentView = LayoutInflater.from(context).inflate(R.layout.layout_popup_menu, null)
        contentView.measure(
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        width = LayoutParams.WRAP_CONTENT
        height = LayoutParams.WRAP_CONTENT
        isOutsideTouchable = true
        isFocusable = true
        onViewCreated(contentView)
    }

    fun onViewCreated(view: View){

        tvConfigCMS.setOnClickListener {
            callback?.onConfigCMS()
        }

        tvPresentCalendar.setOnClickListener {
            callback?.onPresentCalendar()
        }

        tvSystemConfig.setOnClickListener {
            callback?.onSystemConfig()
        }

        tvAppUpdate.setOnClickListener {
            callback?.onAppUpdate()
        }
    }

    fun showAboveView(anchorView: View) {
        val rootView = anchorView.rootView
        Log.e(
            "TAG",
            "showAboveView: ${contentView.measuredWidth} ${contentView.measuredHeight} ${anchorView.x} ${anchorView.y}"
        )
        val anchorX = (anchorView.x + anchorView.measuredWidth) - contentView.measuredWidth
        val anchorY = anchorView.y - contentView.measuredHeight
        Log.e(
            "TAG",
            "location: ${anchorX} ${anchorY}"
        )
        showAtLocation(rootView, Gravity.NO_GRAVITY, anchorX.toInt(), anchorY.toInt())
    }

    interface IMenuPopupCallback{
        fun onChangeLogo()
        fun onConfigCMS()
        fun onPresentCalendar()
        fun onSystemConfig()
        fun onAppUpdate()
    }
}