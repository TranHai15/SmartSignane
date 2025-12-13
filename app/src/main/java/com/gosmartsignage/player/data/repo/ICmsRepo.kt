package com.gosmartsignage.player.data.repo

import com.gosmartsignage.player.data.model.BaseResponse
import com.gosmartsignage.player.data.model.Schedule
import com.gosmartsignage.player.model.AuthentInfo
import com.gosmartsignage.player.model.DisplayInfo
import com.gosmartsignage.player.model.MediaInfo
import com.gosmartsignage.player.model.RegisterInfo

interface ICmsRepo {
    suspend fun registerDevice(displayName: String): RegisterInfo
    suspend fun registerDeviceV2(displayName: String, licenseCode: String): BaseResponse<String>

    suspend fun connectCMS(
        domain: String
    ): AuthentInfo

    suspend fun registerDisplay(
        cmsUrl: String?,
        cmsKey: String?,
        displayName: String,
        hardwareKey: String
    ): DisplayInfo

    suspend fun getScheduleInfoList(hardwareKey: String): List<Schedule>

    suspend fun getListMedia(): List<MediaInfo>

    suspend fun downLoadMedia(mediaInfo: MediaInfo): String?

    suspend fun logSystem(hardwareKey: String, logInfo: String, type: Int): BaseResponse<String>
}