package com.gosmartsignage.player.ui.cms

import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import com.gosmartsignage.player.AppData
import com.gosmartsignage.player.R
import com.gosmartsignage.player.model.DisplayInfo
import com.gosmartsignage.player.ui.BaseDialog

class CmsConfigDialog : BaseDialog(R.layout.dialog_config) {

    var callback: ISystemConfigDlgCallback? = null

    private var currentDisplay: DisplayInfo? = null

    private var edtCmsKey: EditText? = null

    private var edtDisplayName: EditText? = null

    private var edtCmsAddress: EditText? = null

    private var tvConnect: TextView? = null

    private var tvCancel: TextView? = null

    private var tvStatus: TextView? = null

    private var ivClose: ImageView? = null

    override fun onInitView(view: View) {
        super.onInitView(view)

        edtCmsKey = view.findViewById(R.id.edtCMSKey)
        edtDisplayName = view.findViewById(R.id.edtDisplayName)
        edtCmsAddress = view.findViewById(R.id.edtCMSAddress)
        tvConnect = view.findViewById(R.id.tvConnect)
        tvCancel = view.findViewById(R.id.tvCancel)
        tvStatus = view.findViewById(R.id.tvDisplayStatus)
        ivClose = view.findViewById(R.id.ivClose)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        tvConnect?.setOnClickListener {
            callback?.onConnectCMS(
                edtCmsAddress?.text.toString(),
                edtCmsKey?.text.toString(),
                edtDisplayName?.text.toString()
            )
        }

        ivClose?.setOnClickListener {
            dismiss()
        }

        tvCancel?.setOnClickListener {
            dismiss()
        }

        edtCmsAddress?.setText(AppData.getInstance().cmsDomain)
        edtCmsKey?.setText("ohb2Q8")
        currentDisplay?.let {
            updateDisplayConnectStatus(it)
        }
//        tvStatus?.setText()
//        edtCmsKey?.setText(AppData.getInstance().cmsClientID)
//        edtDisplayName?.setText(AppData.getInstance().cmsClientSecret)
    }

    fun updateDisplayConnectStatus(displayInfo: DisplayInfo) {
        edtDisplayName?.setText(displayInfo.displayName)
        when (displayInfo.getDisplayStatus()) {
            DisplayInfo.DISPLAY_STATUS.CONNECTED -> {
                tvStatus?.text = context?.resources?.getString(R.string.connected)
                tvStatus?.setBackgroundResource(R.drawable.shape_blue_background_corner_32)
            }
            DisplayInfo.DISPLAY_STATUS.ADDED,
            DisplayInfo.DISPLAY_STATUS.WAITING -> {
                tvStatus?.text = context?.resources?.getString(R.string.waiting)
                tvStatus?.setBackgroundResource(R.drawable.shape_yellow_background_corner_32)
            }
            DisplayInfo.DISPLAY_STATUS.UN_CONNECT -> {
                tvStatus?.text = context?.resources?.getString(R.string.un_connect)
                tvStatus?.setBackgroundResource(R.drawable.shape_red_background_corner_32)
            }
        }
    }

    fun setCurrentDisplay(displayInfo: DisplayInfo?) {
        this.currentDisplay = displayInfo
    }

    interface ISystemConfigDlgCallback {
        fun onChangeFolder(path: String)
        fun onConnectCMS(domain: String, cmsKey: String, displayName: String)
    }
}