package com.gosmartsignage.player.network.config.interceptor

import okhttp3.Interceptor
import okhttp3.Response

open class HandleExceptionInterceptor : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val response: Response

        try {
            response = chain.proceed(request)

//            if (!response.isSuccessful) {
//                throw APIException("${response.code}")
//            } else {
//                return response
//            }
            return response
        } catch (e: Exception) {
            e.printStackTrace()

            throw e
        }
    }

}