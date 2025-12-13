package com.gosmartsignage.player.network

import com.gosmartsignage.player.AppData
import java.net.URI

object ApiConfig {

    const val SERVER_URL = "https://unittest.gosol.com.vn/"
    const val SOAP_URL = "https://devicemn.gosol.com.vn/"
    const val CLIENT_ID = "e4cca6faa26e777e753cc11dfbfc55cf0ccfef11"
    const val CLIENT_SECRET = "8ab048f83791a9ed285d32827af8f088a285e7a004143ea42f0791a0c6d62ee4bfecd4621ed67fdb047327a9cbe7faee5875cae02481da8d28d39c869515c3503b589f5a4fc81c843449c3548ff1dec64ea55580b308d6b4121dbe80fda6da8b4b713d68c56626b659d159692f9ac42206055cfc90b703d247ba3e9bb642b6"
    const val API_KEY = "ADBBE756-1627-49E2-841D-4901B401B9E6"

//    const val API_LOGIN_ENDPOINT = "v1/login"
//    const val API_REQUIRE_LOGIN_ACTIVE = "v1/required_login_active"

    fun getServerDomain(): String {
        return URI(AppData.getInstance().cmsDomain).host
    }

    //    fun getToken() = AppData.g().token
//    fun getServerCertPinner(): ServerCertPinner {
//        return ServerCertPinner()
//    }
}

//abstract class CertPinnerConfig() {
//    abstract fun getCertPattern(): String
//    abstract fun getCertPinList(): List<String>
//
//    fun getShaFormat(pinner: String): String {
//        return if (pinner.startsWith("sha256/")) pinner else "sha256/$pinner"
//    }
//}
//
//class ServerCertPinner : CertPinnerConfig() {
//
//    private val certPinList = arrayListOf(
//        "Mv0if6ciSZN2GpzpVTD3uuncd2OdGW+2NsP++GSlXvY=",
//        "hETpgVvaLC0bvcGG3t0cuqiHvr4XyP2MTwCiqhgRWwU=",
//        "cGuxAXyFXFkWm61cF4HPWX8S0srS9j0aSqN0k4AP+4A="
//    )
//
//    override fun getCertPattern(): String {
//        return ApiConfig.getServerDomain()
//    }
//
//    override fun getCertPinList(): List<String> {
//        return certPinList.map {
//            getShaFormat(it)
//        }
//    }
//
//
//}