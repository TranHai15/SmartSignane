package com.gosmartsignage.player.data.media


import com.google.gson.annotations.SerializedName

data class MediaData(
    @SerializedName("alwaysCopy")
    var alwaysCopy: Boolean? = null,
    @SerializedName("apiRef")
    var apiRef: Any? = null,
    @SerializedName("cloned")
    var cloned: Boolean? = null,
    @SerializedName("createdDt")
    var createdDt: String? = null,
    @SerializedName("duration")
    var duration: Int? = null,
    @SerializedName("enableStat")
    var enableStat: String? = null,
    @SerializedName("expires")
    var expires: Int? = null,
    @SerializedName("fileName")
    var fileName: String? = null,
    @SerializedName("fileSize")
    var fileSize: Int? = null,
    @SerializedName("fileSizeFormatted")
    var fileSizeFormatted: String? = null,
    @SerializedName("folderId")
    var folderId: Int? = null,
    @SerializedName("groupsWithPermissions")
    var groupsWithPermissions: Any? = null,
    @SerializedName("height")
    var height: Int? = null,
    @SerializedName("isEdited")
    var isEdited: Int? = null,
    @SerializedName("isRemote")
    var isRemote: Any? = null,
    @SerializedName("isSaveRequired")
    var isSaveRequired: Any? = null,
    @SerializedName("md5")
    var md5: String? = null,
    @SerializedName("mediaId")
    var mediaId: Long = -1L,
    @SerializedName("mediaType")
    var mediaType: String? = null,
    @SerializedName("modifiedDt")
    var modifiedDt: String? = null,
    @SerializedName("moduleSystemFile")
    var moduleSystemFile: Int? = null,
    @SerializedName("name")
    var name: String? = null,
    @SerializedName("newExpiry")
    var newExpiry: Any? = null,
    @SerializedName("orientation")
    var orientation: String? = null,
    @SerializedName("owner")
    var owner: String? = null,
    @SerializedName("ownerId")
    var ownerId: Int? = null,
    @SerializedName("parentId")
    var parentId: Int? = null,
    @SerializedName("permissionsFolderId")
    var permissionsFolderId: Int? = null,
    @SerializedName("released")
    var released: Int? = null,
    @SerializedName("retired")
    var retired: Int? = null,
    @SerializedName("revised")
    var revised: Int? = null,
    @SerializedName("storedAs")
    var storedFileName: String? = null,
    @SerializedName("tags")
    var tags: List<Any?>? = null,
    @SerializedName("thumbnail")
    var thumbnail: String? = null,
    @SerializedName("valid")
    var valid: Int? = null,
    @SerializedName("width")
    var width: Int? = null
)