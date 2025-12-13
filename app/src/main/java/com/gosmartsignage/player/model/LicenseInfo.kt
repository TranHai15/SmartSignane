package com.gosmartsignage.player.model


import com.google.gson.annotations.SerializedName

data class LicenseInfo(
    @SerializedName("CMSAddress")
    var cmsAddress: String? = null,
    @SerializedName("CMSSecretKey")
    var cmsSecretKey: String? = null,
    @SerializedName("ClientID")
    var clientID: String? = null,
    @SerializedName("ClientSecret")
    var clientSecret: String? = null,
    @SerializedName("DisplayName")
    var displayName: String? = null,
    @SerializedName("ExpirDate")
    var expirDate: Double? = null,
    @SerializedName("HardwareKey")
    var hardwareKey: String? = null,
    @SerializedName("IssueDate")
    var issueDate: Double? = null
) {
    fun getExpiredTimeMillis(): Long {
        return expirDate?.toLong()?.times(1000L) ?: 0L
    }
}