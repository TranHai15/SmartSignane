package com.gosmartsignage.player

import android.util.Log
import com.gosmartsignage.player.encryptor.RSAEncryptor
import com.gosmartsignage.player.model.AuthentInfo
import com.gosmartsignage.player.model.LicenseInfo
import com.gosmartsignage.player.network.ApiConfig
import com.gosmartsignage.player.utils.DeviceUtils

class AppData {

    companion object{
        private var instance: AppData? = null

        fun getInstance(): AppData{
            if(instance == null){
                synchronized(AppData::class.java){
                    instance = AppData()
                }
            }

            return instance!!
        }
    }

    var cmsDomain: String = ""

    var cmsClientID: String = ""

    var cmsClientSecret: String = ""

    var authentInfo: AuthentInfo? = null

    var deviceId: String = ""

    var licenseInfo: LicenseInfo? = null
        set(value) {
            field = value
            authentInfo?.accessToken = null
            cmsDomain = value?.cmsAddress ?: ""
            cmsClientID = value?.clientID ?: ""
            cmsClientSecret = value?.clientSecret ?: ""
            Log.e("TAG", "client: ${cmsClientID}\n${cmsClientSecret}")
        }

//    val rsaEncryptor = RSAEncryptor()

    init {
//        rsaEncryptor.loadPrivateKey(AppConfig.key)
    }

    fun loadData() {
        licenseInfo = AppPreferences.licenseInfo
        deviceId = DeviceUtils.getDeviceId(MainApplication.getApplicationContext())
//        cmsDomain = ApiConfig.SERVER_URL
//        cmsClientID = ApiConfig.CLIENT_ID
//        cmsClientSecret = ApiConfig.CLIENT_SECRET
    }

    fun clearAccessToken() {
        authentInfo?.accessToken = null
    }
}