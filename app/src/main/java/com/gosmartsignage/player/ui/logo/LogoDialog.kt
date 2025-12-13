package com.gosmartsignage.player.ui.logo

import android.app.Dialog
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.gosmartsignage.player.R
import com.gosmartsignage.player.model.Logo
import com.gosmartsignage.player.ui.BaseDialog

class LogoDialog : BaseDialog(R.layout.dialog_change_logo) {

    var callback: ILogoDialogCallback? = null

    private var rclvLogo: RecyclerView? = null
    private var tvChangeLogo: TextView? = null
    private var ivClose: ImageView? = null


    private val logoAdapter: LogoAdapter by lazy { LogoAdapter() }

    override fun onInitView(view: View) {
        super.onInitView(view)

        rclvLogo = view.findViewById(R.id.rclvLogo)
        tvChangeLogo =
            view.findViewById(R.id.tvChangeLogo)
        ivClose = view.findViewById(R.id.ivClose)

        rclvLogo?.layoutManager = GridLayoutManager(requireContext(), 4)
        rclvLogo?.adapter = logoAdapter

        tvChangeLogo?.setOnClickListener {
            logoAdapter.getLogoSelected()?.let {
                callback?.onChangeLogo(requireDialog(), it)
            }
        }

        ivClose?.setOnClickListener {
            dismiss()
        }

        logoAdapter.resetData(initData())
    }

    override fun onDestroyView() {
        super.onDestroyView()
        rclvLogo?.adapter = null
        rclvLogo = null
        tvChangeLogo = null
    }

    fun initData(): List<Logo> {
        return listOf(
            Logo("1", R.mipmap.ic_launcher),
            Logo("2",R.mipmap.ic_launcher),
            Logo("3",R.mipmap.ic_launcher),
            Logo("4",R.mipmap.ic_launcher),
            Logo("5",R.mipmap.ic_launcher),
            Logo("6",R.mipmap.ic_launcher),
            Logo("7",R.mipmap.ic_launcher),
            Logo("8",R.mipmap.ic_launcher),
            Logo("9",R.mipmap.ic_launcher),
            Logo("10",R.mipmap.ic_launcher),
            Logo("11",R.mipmap.ic_launcher),
            Logo("12",R.mipmap.ic_launcher),
            Logo("13",R.mipmap.ic_launcher),
            Logo("14",R.mipmap.ic_launcher),
            Logo("15",R.mipmap.ic_launcher)
        )
    }

    interface ILogoDialogCallback {
        fun onChangeLogo(dialog: Dialog,  logo: Logo)
    }
}