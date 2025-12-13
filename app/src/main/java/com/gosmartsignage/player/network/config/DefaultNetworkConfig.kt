package com.gosmartsignage.player.network.config

import com.gosmartsignage.player.AppData
import com.gosmartsignage.player.network.ApiConfig
import com.gosmartsignage.player.network.config.interceptor.AuthenticateInterceptor
import okhttp3.Authenticator
import okhttp3.Interceptor

open class DefaultNetworkConfig(
    private val accessToken: String?
) : BaseNetworkConfig() {
    override fun getUrl(): String {
        return AppData.getInstance().cmsDomain + "/"
    }

    override fun getAuthenticator(): Authenticator? {
        return TokenAuthenticator(accessToken)
    }

    override fun getInterceptors(): Array<Interceptor>? {
        return arrayOf(
            AuthenticateInterceptor(accessToken)
        )
    }
}