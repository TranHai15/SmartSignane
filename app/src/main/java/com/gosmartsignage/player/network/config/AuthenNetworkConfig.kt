package com.gosmartsignage.player.network.config

import com.gosmartsignage.player.AppData
import com.gosmartsignage.player.network.ApiConfig
import okhttp3.Interceptor

open class AuthenNetworkConfig : BaseNetworkConfig() {
    override fun getUrl(): String {
        return AppData.getInstance().cmsDomain + "/"
    }

    override fun getInterceptors(): Array<Interceptor>? {
        return emptyArray()
    }
}