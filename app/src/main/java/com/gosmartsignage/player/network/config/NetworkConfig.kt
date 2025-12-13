package com.gosmartsignage.player.network.config

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.gosmartsignage.player.BuildConfig
import com.gosmartsignage.player.network.ApiConfig
import com.gosmartsignage.player.network.config.interceptor.HandleExceptionInterceptor
import okhttp3.Authenticator
import okhttp3.CertificatePinner
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.net.ssl.HostnameVerifier
import javax.net.ssl.HttpsURLConnection

abstract class BaseNetworkConfig {

    abstract fun getUrl(): String
    abstract fun getInterceptors(): Array<Interceptor>?
    open fun getAuthenticator(): Authenticator? = null

    open fun getHostNameVerifier(): HostnameVerifier? {
        return HostnameVerifier { hostname, session ->
            val hv = HttpsURLConnection.getDefaultHostnameVerifier()
            return@HostnameVerifier hv.verify(
                ApiConfig.getServerDomain(), session
            ) && hostname == ApiConfig.getServerDomain()
        }
    }

    open fun getCertificatePinner(): CertificatePinner? {
//        val serverCertPinner = ApiConfig.getServerCertPinner()
//
//        return CertificatePinner.Builder().add(
//            serverCertPinner.getCertPattern(), *serverCertPinner.getCertPinList().toTypedArray()
//        ).build()
        return null
    }

    fun getRetrofit(): Retrofit {
        return getRetrofitBuilder().build()
    }

    open fun getRetrofitBuilder(): Retrofit.Builder {
        return Retrofit.Builder().baseUrl(getUrl())
            .addConverterFactory(GsonConverterFactory.create())
            .client(provideOkHttpClient())
    }

    protected fun provideOkHttpClient(): OkHttpClient {
        val logging = HttpLoggingInterceptor()
        if (BuildConfig.DEBUG) {
            logging.level = HttpLoggingInterceptor.Level.BODY
        } else {
            logging.level = HttpLoggingInterceptor.Level.NONE
        }

        val builder = OkHttpClient.Builder()
            .addInterceptor(logging)
            .addInterceptor(HandleExceptionInterceptor())

        getHostNameVerifier()?.let {
            builder.hostnameVerifier(it)
        }


        getInterceptors()?.let {
            it.forEach { interceptor ->
                builder.addInterceptor(interceptor)
            }
        }

        getAuthenticator()?.let {
            builder.authenticator(it)
        }

        getCertificatePinner()?.let {
            builder.certificatePinner(it)
        }

        builder.connectTimeout(60, TimeUnit.SECONDS).readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)

        return builder.build()
    }

    private fun getGson(): Gson {
        return GsonBuilder()
            .setLenient()
            .disableHtmlEscaping()
            .create()
//            .registerTypeAdapter(java.util.Date::class.java, GsonUtcDateAdapter())
    }
}





