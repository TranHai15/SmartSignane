package com.gosmartsignage.player.network.config

import com.gosmartsignage.player.AppData
import com.gosmartsignage.player.network.ApiConfig
import okhttp3.Interceptor
import org.simpleframework.xml.Serializer
import org.simpleframework.xml.convert.AnnotationStrategy
import org.simpleframework.xml.core.Persister
import org.simpleframework.xml.strategy.Strategy
import retrofit2.Retrofit
import retrofit2.converter.simplexml.SimpleXmlConverterFactory
import java.net.URL
import javax.net.ssl.HostnameVerifier


class SoapNetworkConfig: BaseNetworkConfig() {

    override fun getUrl(): String {
        val url = URL(AppData.getInstance().cmsDomain)
        return url.protocol+"://"+url.host
    }

    override fun getInterceptors(): Array<Interceptor>? {
        return emptyArray()
    }

    override fun getRetrofitBuilder(): Retrofit.Builder {
        return Retrofit.Builder().baseUrl(getUrl())
            .addConverterFactory(getXmlConverterFactory())
            .client(provideOkHttpClient())
    }

    override fun getHostNameVerifier(): HostnameVerifier? {
        return null
    }

    fun getXmlConverterFactory(): SimpleXmlConverterFactory {
        val strategy: Strategy = AnnotationStrategy()

        val serializer: Serializer = Persister(strategy)

        return SimpleXmlConverterFactory.create(serializer)
    }
}