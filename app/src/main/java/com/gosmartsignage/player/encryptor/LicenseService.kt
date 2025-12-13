package com.gosmartsignage.player.encryptor

import android.util.Base64
import android.util.Log
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import com.gosmartsignage.player.AppData
import com.gosmartsignage.player.BuildConfig
import com.gosmartsignage.player.MainApplication
import com.gosmartsignage.player.R
import com.gosmartsignage.player.model.LicenseInfo
import com.gosmartsignage.player.utils.DeviceUtils
import java.security.InvalidKeyException
import java.security.NoSuchAlgorithmException
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec

class LicenseService {

    private val gson = Gson()

    private val ALGORITHM = "HmacSHA256"

    fun loadLicense(licenseStringEncoded: String): LicenseInfo? {
        try {
            val licenseJson = String(Base64.decode(licenseStringEncoded, Base64.NO_WRAP))

            val licenseData = gson.fromJson(licenseJson, LicenseData::class.java)

            val signature = DeviceUtils.getDeviceId(MainApplication.getApplicationContext()) + licenseData.license + licenseData.dataKey + licenseData.issueDate?.toLong().toString()

            Log.e("TAG", "rawSignature: $signature\n${licenseData.signatureKey}")

            val verifySig = Base64.encodeToString(
                createMac(
                    signature.toByteArray(), licenseData.signatureKey?.toByteArray()
                ), Base64.NO_WRAP
            )

            Log.e("TAG", "loadLicense: ${verifySig}\n${licenseData.signature}")

//            if (verifySig != licenseData.signature) {
//                throw LicenseException(
//                    MainApplication.getApplicationContext().getString(R.string.license_invalid)
//                )
//            }

            val licenseInfoJson =
                AESService.instance?.decrypt(licenseData?.dataKey ?: "", licenseData.license)

            Log.e("TAG", "licenseInfoJson: $licenseInfoJson")

            return gson.fromJson(licenseInfoJson, LicenseInfo::class.java)
        } catch (e: Exception) {
            e.printStackTrace()
            Log.e("TAG", "loadLicense: ${e.message}")
            throw LicenseException(e.message ?: "")
        }
    }

    fun loadCurrentLicense(): LicenseInfo? {

        return AppData.getInstance().licenseInfo
    }

    fun verifyLicense(licenseInfo: LicenseInfo?): Boolean {
        if (BuildConfig.DEBUG) {
            return true
        }
        val licenseExpiredAlertTime: Long = 30 * 24 * 60 * 60 * 1000L
        if (licenseInfo != null) {
            val expiredDate = licenseInfo.getExpiredTimeMillis()

            if (AppData.getInstance().deviceId != licenseInfo.hardwareKey) {
                throw LicenseException(
                    MainApplication.getApplicationContext().getString(R.string.hardware_key_invalid)
                )
            }

            if (expiredDate < System.currentTimeMillis()) {
                throw LicenseException(
                    MainApplication.getApplicationContext().getString(R.string.license_expired)
                )
            }

            Log.e("TAG", "verifyLicense: ${expiredDate - System.currentTimeMillis()} $licenseExpiredAlertTime ${expiredDate - System.currentTimeMillis() <= licenseExpiredAlertTime}")
            if (expiredDate - System.currentTimeMillis() <= licenseExpiredAlertTime){
                throw LicenseException(
                    MainApplication.getApplicationContext().getString(R.string.license_expired_less_than)
                ).apply {
                    this.licenseInfo = licenseInfo
                }
            }
        } else {
            throw LicenseException("License không tồn tại!")
        }
        return true
    }


    @Throws(NoSuchAlgorithmException::class, InvalidKeyException::class)
    fun createMac(bData: ByteArray?, keybyte: ByteArray?): ByteArray? {
        val mac = Mac.getInstance(ALGORITHM)
        val key: SecretKey = SecretKeySpec(keybyte, ALGORITHM)
        mac.init(key)
        mac.update(bData)
        return mac.doFinal()
    }

    data class LicenseData(
        @SerializedName("DataKey") var dataKey: String?,
        @SerializedName("IssueDate") var issueDate: Double?,
        @SerializedName("License") var license: String?,
        @SerializedName("Signature") var signature: String?,
        @SerializedName("SignatureKey") var signatureKey: String?
    )

    class LicenseException(message: String) : Exception(message) {
        var licenseInfo: LicenseInfo? = null
    }
}