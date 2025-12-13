package com.gosmartsignage.player.network

import android.util.Log
import com.gosmartsignage.player.AppData
import com.gosmartsignage.player.network.config.AuthenNetworkConfig
import com.gosmartsignage.player.network.config.DefaultNetworkConfig
import com.gosmartsignage.player.network.config.RegisterDeviceNetworkConfig
import com.gosmartsignage.player.network.config.SoapNetworkConfig
import retrofit2.Retrofit
import java.util.concurrent.ConcurrentHashMap

object NetworkFactory {
    private const val DEFAULT_SERVER_CONFIG = "BOT_SERVER_CONFIG"
    private const val AUTHENT_SERVER_CONFIG = "AUTHENT_SERVER_CONFIG"
    private const val SOAP_SERVER_CONFIG = "SOAP_SERVER_CONFIG"
    private const val DEVICE_SERVER_CONFIG = "DEVICE_SERVER_CONFIG"

    private val builderMap = ConcurrentHashMap<String, NetworkBuilderInfo>()

    fun <T> createDefaultService(service: Class<T>): T? {
        synchronized(NetworkBuilderInfo::class.java) {
            var builderInfo = builderMap[DEFAULT_SERVER_CONFIG]

            if (builderInfo == null || !builderInfo.valid()) {
                Log.e(
                    "RetrofitFactory",
                    "Create new domain retrofit builder for ${ApiConfig.getServerDomain()}"
                )

                builderInfo = NetworkBuilderInfo()
                builderInfo.builder =
                    DefaultNetworkConfig(AppData.getInstance().authentInfo?.accessToken).getRetrofitBuilder()
                builderInfo.accessToken = "masterToken"
                builderMap[DEFAULT_SERVER_CONFIG] = builderInfo
            } else {
                Log.e(
                    "RetrofitFactory",
                    "Reuse domain retrofit builder for ${ApiConfig.getServerDomain()}"
                )
            }

            return builderInfo.builder?.build()?.create(service)
        }
    }

    fun <T> createDeviceServer(service: Class<T>): T? {
        synchronized(NetworkBuilderInfo::class.java) {
            var builderInfo = builderMap[DEVICE_SERVER_CONFIG]

            if (builderInfo == null || !builderInfo.valid()) {
                Log.e(
                    "RetrofitFactory",
                    "Create new domain retrofit builder for ${ApiConfig.SERVER_URL}"
                )

                builderInfo = NetworkBuilderInfo()
                builderInfo.builder =
                    RegisterDeviceNetworkConfig().getRetrofitBuilder()
                builderInfo.accessToken = "masterToken"
                builderMap[DEVICE_SERVER_CONFIG] = builderInfo
            } else {
                Log.e(
                    "RetrofitFactory",
                    "Reuse domain retrofit builder for ${ApiConfig.SERVER_URL}"
                )
            }

            return builderInfo.builder?.build()?.create(service)
        }
    }

    fun <T> createAuthenSevice(service: Class<T>): T? {
        synchronized(NetworkBuilderInfo::class.java) {
            var builderInfo = builderMap[AUTHENT_SERVER_CONFIG]

//            val accessToken = VNTAPStorage.g().getString(EncryptTags.JW_K) ?: ""
//            val secretKeyData = VNTAPStorage.g().getString(EncryptTags.SES_K) ?: ""
//            val sessionId = VNTAPStorage.g().getString(EncryptTags.XSES_K)
//            val ivParam = VNTAPStorage.g().getString(EncryptTags.IV_K)

            if (builderInfo == null || !builderInfo.valid()) {

                builderInfo = NetworkBuilderInfo()
                builderInfo.builder =
                    AuthenNetworkConfig().getRetrofitBuilder()
//                builderInfo.accessToken = accessToken

                builderMap[AUTHENT_SERVER_CONFIG] = builderInfo
            } else {
                Log.e(
                    "RetrofitFactory",
                    "Reuse domain retrofit builder for ${ApiConfig.getServerDomain()}"
                )
            }

            return builderInfo.builder?.build()?.create(service)
        }
    }

    fun <T> createSoapService(service: Class<T>): T? {
        synchronized(NetworkBuilderInfo::class.java) {
            var builderInfo = builderMap[SOAP_SERVER_CONFIG]

            if (builderInfo == null || !builderInfo.valid()) {

                builderInfo = NetworkBuilderInfo()
                builderInfo.builder =
                    SoapNetworkConfig().getRetrofitBuilder()
//                builderInfo.accessToken = accessToken

                builderMap[SOAP_SERVER_CONFIG] = builderInfo
            } else {
                Log.e(
                    "RetrofitFactory",
                    "Reuse domain retrofit builder for ${ApiConfig.getServerDomain()}"
                )
            }

            return builderInfo.builder?.build()?.create(service)
        }
    }

    class NetworkBuilderInfo {
        var builder: Retrofit.Builder? = null
        var accessToken: String? = null

        fun valid(): Boolean {
            return false
        }
    }
}