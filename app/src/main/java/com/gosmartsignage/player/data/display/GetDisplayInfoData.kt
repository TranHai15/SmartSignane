package com.gosmartsignage.player.data.display


import com.google.gson.annotations.SerializedName

data class GetDisplayInfoData(
//    @SerializedName("address")
//    var address: Any? = null,
    @SerializedName("alertTimeout")
    var alertTimeout: Int? = null,
    @SerializedName("auditingUntil")
    var auditingUntil: Int? = null,
    @SerializedName("bandwidthLimit")
    var bandwidthLimit: Int? = null,
    @SerializedName("bandwidthLimitFormatted")
    var bandwidthLimitFormatted: Int? = null,
//    @SerializedName("broadCastAddress")
//    var broadCastAddress: Any? = null,
//    @SerializedName("cidr")
//    var cidr: Any? = null,
    @SerializedName("clientAddress")
    var clientAddress: String? = null,
    @SerializedName("clientCode")
    var clientCode: Int? = null,
    @SerializedName("clientType")
    var clientType: String? = null,
    @SerializedName("clientVersion")
    var clientVersion: String? = null,
//    @SerializedName("commercialLicence")
//    var commercialLicence: Any? = null,
//    @SerializedName("costPerPlay")
//    var costPerPlay: Any? = null,
    @SerializedName("countFaults")
    var countFaults: Int? = null,
    @SerializedName("createdDt")
    var createdDt: String? = null,
//    @SerializedName("currentLayout")
//    var currentLayout: Any? = null,
//    @SerializedName("currentLayoutId")
//    var currentLayoutId: Any? = null,
    @SerializedName("currentMacAddress")
    var currentMacAddress: String? = null,
    @SerializedName("customId")
    var customId: Any? = null,
//    @SerializedName("defaultLayout")
//    var defaultLayout: Any? = null,
    @SerializedName("defaultLayoutId")
    var defaultLayoutId: Int? = null,
//    @SerializedName("description")
//    var description: Any? = null,
//    @SerializedName("deviceName")
//    var deviceName: Any? = null,
    @SerializedName("display")
    var display: String? = null,
    @SerializedName("displayGroupId")
    var displayGroupId: Int? = null,
    @SerializedName("displayId")
    var displayId: Long? = null,
    @SerializedName("displayProfileId")
    var displayProfileId: Int? = null,
//    @SerializedName("displayType")
//    var displayType: Any? = null,
    @SerializedName("displayTypeId")
    var displayTypeId: Int? = null,
    @SerializedName("emailAlert")
    var emailAlert: Int? = null,
    @SerializedName("folderId")
    var folderId: Int? = null,
//    @SerializedName("groupsWithPermissions")
//    var groupsWithPermissions: Any? = null,
//    @SerializedName("impressionsPerPlay")
//    var impressionsPerPlay: Any? = null,
    @SerializedName("incSchedule")
    var incSchedule: Int? = null,
    @SerializedName("isMobile")
    var isMobile: Int? = null,
    @SerializedName("isOutdoor")
    var isOutdoor: Int? = null,
//    @SerializedName("lanIpAddress")
//    var lanIpAddress: Any? = null,
//    @SerializedName("languages")
//    var languages: Any? = null,
    @SerializedName("lastAccessed")
    var lastAccessed: String? = null,
    @SerializedName("lastChanged")
    var lastChanged: Int? = null,
    @SerializedName("lastCommandSuccess")
    var lastCommandSuccess: Int? = null,
    @SerializedName("lastWakeOnLanCommandSent")
    var lastWakeOnLanCommandSent: Int? = null,
//    @SerializedName("latitude")
//    var latitude: Any? = null,
    @SerializedName("license")
    var license: String? = null,
    @SerializedName("licensed")
    var licensed: Int? = null,
    @SerializedName("loggedIn")
    var loggedIn: Int? = null,
//    @SerializedName("longitude")
//    var longitude: Any? = null,
    @SerializedName("macAddress")
    var macAddress: String? = null,
    @SerializedName("mediaInventoryStatus")
    var mediaInventoryStatus: Int? = null,
    @SerializedName("modifiedDt")
    var modifiedDt: String? = null,
    @SerializedName("newCmsAddress")
    var newCmsAddress: Any? = null,
//    @SerializedName("newCmsKey")
//    var newCmsKey: Any? = null,
    @SerializedName("numberOfMacAddressChanges")
    var numberOfMacAddressChanges: Int? = null,
//    @SerializedName("orientation")
//    var orientation: Any? = null,
    @SerializedName("overrideConfig")
    var overrideConfig: List<Any?>? = null,
    @SerializedName("permissionsFolderId")
    var permissionsFolderId: Int? = null,

//    @SerializedName("resolution")
//    var resolution: Any? = null,
    @SerializedName("screenShotRequested")
    var screenShotRequested: Int? = null,
//    @SerializedName("screenSize")
//    var screenSize: Any? = null,
//    @SerializedName("secureOn")
//    var secureOn: Any? = null,
    @SerializedName("storageAvailableSpace")
    var storageAvailableSpace: Int? = null,
    @SerializedName("storageTotalSpace")
    var storageTotalSpace: Int? = null,
    @SerializedName("syncGroupId")
    var syncGroupId: Int? = null,
    @SerializedName("tags")
    var tags: List<Any?>? = null,
//    @SerializedName("teamViewerSerial")
//    var teamViewerSerial: Any? = null,
//    @SerializedName("timeZone")
//    var timeZone: Any? = null,
    @SerializedName("venueId")
    var venueId: Int? = null,
    @SerializedName("wakeOnLanEnabled")
    var wakeOnLanEnabled: Int? = null,
//    @SerializedName("wakeOnLanTime")
//    var wakeOnLanTime: Any? = null,
//    @SerializedName("webkeySerial")
//    var webkeySerial: Any? = null,
//    @SerializedName("xmrChannel")
//    var xmrChannel: Any? = null,
    @SerializedName("xmrPubKey")
    var xmrPubKey: String? = null
)