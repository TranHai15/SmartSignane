package com.gosmartsignage.player.network.config

import android.util.Log
import com.gosmartsignage.player.AppData
import com.gosmartsignage.player.network.ApiConfig
import okhttp3.Interceptor
import okhttp3.Response
import javax.net.ssl.HostnameVerifier
import javax.net.ssl.HttpsURLConnection

class RegisterDeviceNetworkConfig: BaseNetworkConfig() {
    override fun getUrl(): String {
        return ApiConfig.SERVER_URL
    }

    override fun getInterceptors(): Array<Interceptor> {
        return arrayOf(RegisterDeviceInterceptor())
    }

    override fun getHostNameVerifier(): HostnameVerifier? {
        return null
    }

    class RegisterDeviceInterceptor: Interceptor{
        override fun intercept(chain: Interceptor.Chain): Response {
            val request = chain.request()

            Log.d("RegisterDevice", "=== REQUEST ===")
            Log.d("RegisterDevice", "URL: ${request.url}")
            Log.d("RegisterDevice", "Method: ${request.method}")
            Log.d("RegisterDevice", "Headers before: ${request.headers}")

            val builder = request.newBuilder().addHeader("apiKey", ApiConfig.API_KEY)

            val newRequest = builder.build()
            Log.d("RegisterDevice", "Headers after: ${newRequest.headers}")
            Log.d("RegisterDevice", "API Key: ${ApiConfig.API_KEY}")

            val response = chain.proceed(newRequest)
            
            Log.d("RegisterDevice", "=== RESPONSE ===")
            Log.d("RegisterDevice", "Code: ${response.code}")
            Log.d("RegisterDevice", "Message: ${response.message}")
            Log.d("RegisterDevice", "Headers: ${response.headers}")

            return response
        }
    }
}