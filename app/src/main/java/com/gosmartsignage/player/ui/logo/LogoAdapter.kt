package com.gosmartsignage.player.ui.logo

import android.graphics.drawable.Drawable
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.gosmartsignage.player.AppPreferences
import com.gosmartsignage.player.MainApplication
import com.gosmartsignage.player.R
import com.gosmartsignage.player.imageloader.ImageLoaderFactory
import com.gosmartsignage.player.model.Logo

class LogoAdapter : RecyclerView.Adapter<LogoAdapter.LogoVH>() {

    var onLogoSelected: ((logo: Logo) -> Unit)? = null

    private var dataSet: MutableList<LogoVHData> = mutableListOf()

    private var imageLoader = ImageLoaderFactory.glide()

    override fun getItemCount(): Int {
        Log.e("TAG", "getItemCount: ${dataSet.size}")
        return dataSet.size
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LogoVH {
        return LogoVH(
            LayoutInflater.from(parent.context).inflate(R.layout.item_logo, parent, false)
        )
    }

    override fun onBindViewHolder(holder: LogoVH, position: Int) {
        holder.onBind(dataSet[position])
    }

    fun getLogoSelected(): Logo? {
        return dataSet.find { it.isSelector }?.logo
    }

    fun resetData(dataList: List<Logo>) {
        var currentLogo = AppPreferences.logo
        dataSet.clear()
        dataSet.addAll(dataList.map { logo ->
            val logoVHData = LogoVHData(logo)
            if(currentLogo?.id == logo.id){
                logoVHData.isSelector = true
            }
            logoVHData
        })

        notifyDataSetChanged()
    }

    private fun selectLogo(positionSelected: Int) {
        val oldPosition = dataSet.indexOfFirst { it.isSelector }

        if (oldPosition > -1) {
            dataSet[oldPosition].isSelector = false

            notifyItemChanged(oldPosition)
        }

        val logoSelected = dataSet[positionSelected]
        logoSelected.isSelector = true

        notifyItemChanged(positionSelected)

        onLogoSelected?.invoke(logoSelected.logo)
    }


    inner class LogoVH(itemView: View) : RecyclerView.ViewHolder(itemView) {

        private val ivLogo: ImageView by lazy {
            itemView.findViewById(R.id.ivLogo)
        }

        private val ivTick: ImageView by lazy {
            itemView.findViewById(R.id.ivSelector)
        }

        init {
            itemView.setOnClickListener {
                selectLogo(adapterPosition)
            }
        }

        fun onBind(data: LogoVHData) {
            if (data.isSelector) {
                ivTick.visibility = View.VISIBLE
            } else {
                ivTick.visibility = View.INVISIBLE
            }
            ivLogo.setImageResource(data.logo.logoResID)
            Log.e("TAG", "onBind: ${data.logo.logoResID}")
//            imageLoader.loadCircleImage(itemView, data.logoDrawable, ivLogo)
        }
    }

    class LogoVHData(val logo: Logo) {
        var isSelector: Boolean = false
        var logoDrawable: Drawable? = null
            get() {
                if (field == null) {
                    field = ContextCompat.getDrawable(
                        MainApplication.getApplicationContext(), logo.logoResID
                    )
                }

                return field
            }
    }

}