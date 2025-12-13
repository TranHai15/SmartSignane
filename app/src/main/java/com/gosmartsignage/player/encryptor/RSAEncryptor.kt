package com.gosmartsignage.player.encryptor

import android.util.Base64
import com.google.gson.Gson
import com.gosmartsignage.player.model.LicenseInfo
import com.gosmartsignage.player.network.model.display.DisplayData
import org.simpleframework.xml.Serializer
import org.simpleframework.xml.core.Persister
import java.math.BigInteger
import java.security.KeyFactory
import java.security.PrivateKey
import java.security.spec.RSAPrivateKeySpec
import javax.crypto.Cipher

class RSAEncryptor {

    private var privateKey: PrivateKey? = null

    fun loadPrivateKey(xmlPrivateKey: String){
        val serializer: Serializer = Persister()
        val rsaKeyData = serializer.read(
            RSAKeyData::class.java, xmlPrivateKey
        )

        val modulus = rsaKeyData.modulus

        val exponent = rsaKeyData.dValue

        val modulusBytes = BigInteger(1, Base64.decode(modulus, Base64.NO_WRAP))

        val exponentBytes = BigInteger(1, Base64.decode(exponent, Base64.NO_WRAP))

        val factory = KeyFactory.getInstance("RSA")

        privateKey = factory.generatePrivate(RSAPrivateKeySpec(modulusBytes, exponentBytes))
    }

    fun loadLicense(licenseString: String): LicenseInfo{
        val cipher = Cipher.getInstance("RSA/None/PKCS1Padding")
        cipher.init(Cipher.DECRYPT_MODE, privateKey)

        val decryptedBytes = cipher.doFinal(Base64.decode(licenseString, Base64.NO_WRAP))

        val licenseJson = String(decryptedBytes)

        return Gson().fromJson(licenseJson, LicenseInfo::class.java)
    }
}