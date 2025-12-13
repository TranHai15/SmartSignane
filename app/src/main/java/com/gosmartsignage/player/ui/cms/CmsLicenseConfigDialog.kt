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

class CmsLicenseConfigDialog : BaseDialog(R.layout.dialog_cms_license_config) {

    var callback: ISystemConfigDlgCallback? = null

    private var currentDisplay: DisplayInfo? = null

    private var edtCmsLicenseKey: EditText? = null

    private var edtDisplayName: EditText? = null

    private var tvChooseLicense: TextView? = null

    private var tvConnect: TextView? = null

    private var tvCancel: TextView? = null

    private var tvStatus: TextView? = null

    private var tvDeviceId: TextView? = null

    private var ivClose: ImageView? = null

    override fun onInitView(view: View) {
        super.onInitView(view)

        edtCmsLicenseKey = view.findViewById(R.id.edtCMSLicense)
        edtDisplayName = view.findViewById(R.id.edtDisplayName)

        tvChooseLicense = view.findViewById(R.id.tvChooseLicense)
        tvConnect = view.findViewById(R.id.tvConnect)
        tvCancel = view.findViewById(R.id.tvCancel)
        tvStatus = view.findViewById(R.id.tvDisplayStatus)
        tvDeviceId = view.findViewById(R.id.tvDeviceId)
        ivClose = view.findViewById(R.id.ivClose)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        tvConnect?.setOnClickListener {
//            if (edtCmsLicenseKey?.text.isNullOrBlank()) {
//                callback?.onRegisterDevice(edtDisplayName?.text.toString())
//            } else {
                callback?.onConnectCMS(
                    edtDisplayName?.text.toString(),
                    edtCmsLicenseKey?.text.toString()
                )
//            }
        }

        ivClose?.setOnClickListener {
            dismiss()
        }

        tvCancel?.setOnClickListener {
            dismiss()
        }

        tvChooseLicense?.setOnClickListener {
            callback?.onSelectLicense()
        }

//        edtCmsAddress?.setText(AppData.getInstance().cmsDomain)
//        edtCmsLicenseKey?.setText("ohb2Q8")
        currentDisplay?.let {
            updateDisplayConnectStatus(it)
        }

        tvDeviceId?.text = getString(R.string.device_id, AppData.getInstance().deviceId)
//        tvStatus?.setText()
//        edtCmsKey?.setText(AppData.getInstance().cmsClientID)
//        edtDisplayName?.setText()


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

    fun setLicenseString(licenseString: String) {
        edtCmsLicenseKey?.setText(licenseString)
    }

    interface ISystemConfigDlgCallback {
        fun onRegisterDevice(displayName: String, licenseCode: String)
        fun onChangeFolder(path: String)
        fun onConnectCMS(displayName: String, cmsLicense: String)
        fun onSelectLicense()
    }
}