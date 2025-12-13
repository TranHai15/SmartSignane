package com.gosmartsignage.player.ui

import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import com.gosmartsignage.player.AppPreferences
import com.gosmartsignage.player.R

class SystemConfigDialog : BaseDialog(R.layout.dialog_system_config) {

    var callback: ISystemConfigDialogCallback? = null

    private var tvChoosePath: TextView? = null
    private var tvChooseLogo: TextView? = null
    private var tvSave: TextView? = null
    private var tvCancel: TextView? = null
    private var edtPath: EditText? = null
    private var edtLogoPath: EditText? = null
    private var ivClose: ImageView? = null

    override fun onInitView(view: View) {
        super.onInitView(view)

        tvChoosePath = view.findViewById(R.id.tvChoosePath)
        tvChooseLogo = view.findViewById(R.id.tvChooseLogo)
        edtLogoPath = view.findViewById(R.id.edtLogoAddress)
        edtPath = view.findViewById(R.id.edtFolderAddress)
        tvSave = view.findViewById(R.id.tvSave)
        tvCancel = view.findViewById(R.id.tvCancel)
        ivClose = view.findViewById(R.id.ivClose)

        ivClose?.setOnClickListener {
            dismiss()
        }

        tvCancel?.setOnClickListener { dismiss() }

        tvChoosePath?.setOnClickListener {
            callback?.onChangePath(edtPath?.text.toString())
        }

        tvChooseLogo?.setOnClickListener {
            callback?.onChangeLogo(edtLogoPath?.text.toString())
        }

        tvSave?.setOnClickListener {
            callback?.onSave()
        }

//        edtPath?.setText(AppPreferences.systemPath)
        setSystemDirectPath(AppPreferences.systemPath)
        setLogoPath(AppPreferences.logoPath)
    }

    fun setSystemDirectPath(path: String?) {
        edtPath?.setText(path)
    }

    fun setLogoPath(path: String?){
        edtLogoPath?.setText(path)
    }

    fun getLogoPath():String{
        return edtLogoPath?.text.toString()
    }

    fun getSystemPath(): String {
        return edtPath?.text.toString()
    }

    interface ISystemConfigDialogCallback {
        fun onChangePath(path: String)
        fun onChangeLogo(path: String)
        fun onSave()
    }
}