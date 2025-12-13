package com.gosmartsignage.player.data.repo

import android.net.Uri
import android.provider.Settings
import android.util.Log
import androidx.core.net.toUri
import androidx.documentfile.provider.DocumentFile
import com.gosmartsignage.player.AppData
import com.gosmartsignage.player.AppPreferences
import com.gosmartsignage.player.BuildConfig
import com.gosmartsignage.player.MainApplication
import com.gosmartsignage.player.data.RegisterDeviceBody
import com.gosmartsignage.player.data.model.BaseResponse
import com.gosmartsignage.player.data.model.Schedule
import com.gosmartsignage.player.data.request.LogSystemRequest
import com.gosmartsignage.player.data.request.RegisterDeviceV2Request
import com.gosmartsignage.player.model.AuthentInfo
import com.gosmartsignage.player.model.DisplayInfo
import com.gosmartsignage.player.model.MediaInfo
import com.gosmartsignage.player.model.RegisterInfo
import com.gosmartsignage.player.model.ScheduleInfo
import com.gosmartsignage.player.network.APIException
import com.gosmartsignage.player.network.ApiConfig
import com.gosmartsignage.player.network.ApiService
import com.gosmartsignage.player.network.NetworkFactory
import com.gosmartsignage.player.network.model.convert.LayoutScheduleDataToScheduleInfo
import com.gosmartsignage.player.network.model.display.DisplayData
import com.gosmartsignage.player.network.model.display.RegisterDisplayRequestBody
import com.gosmartsignage.player.network.model.request.SoapRequest
import com.gosmartsignage.player.network.model.request.SoapRequestBody
import com.gosmartsignage.player.network.model.schedule.GetScheduleRequestBody
import com.gosmartsignage.player.network.model.schedule.ScheduleData
import com.gosmartsignage.player.utils.DeviceUtils
import okhttp3.FormBody
import org.simpleframework.xml.Serializer
import org.simpleframework.xml.core.Persister
import kotlinx.coroutines.delay
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import kotlin.math.max


class CmsRepo : ICmsRepo {
    override suspend fun registerDevice(displayName: String): RegisterInfo {
        val service = NetworkFactory.createDeviceServer(ApiService::class.java)
            ?: throw APIException("error create service!")

        val body = RegisterDeviceBody().apply {
            this.hardwareKey = DeviceUtils.getDeviceId(MainApplication.getApplicationContext())
            this.displayName = displayName
            this.macAddress = DeviceUtils.getMacAddress()
        }

        val registerDeviceResponse = service.registerDevice(body)
        return RegisterInfo().apply {
            this.license = registerDeviceResponse.license
            this.status = registerDeviceResponse.status ?: -1
        }
    }

    override suspend fun registerDeviceV2(displayName: String, licenseCode: String): BaseResponse<String> {
        try {
            val service = NetworkFactory.createDeviceServer(ApiService::class.java)
                ?: throw APIException("error create service!")

            val body = RegisterDeviceV2Request().apply {
                this.hardwareKey = DeviceUtils.getDeviceId(MainApplication.getApplicationContext())
                this.displayName = displayName
                this.macAddress = DeviceUtils.getMacAddress()
                this.licenseCode = licenseCode
            }
            
            // ⭐ HARDCODE CHO TEST (đã comment - uncomment khi cần test nhanh)
            // if (BuildConfig.DEBUG) {
            //     body.displayName = "Màn hình test"
            //     body.macAddress = "123-456-789"
            //     body.licenseCode = "88888888"
            // }

            Log.d("CmsRepo", "=== REGISTER DEVICE V2 ===")
            Log.d("CmsRepo", "DisplayName: ${body.displayName}")
            Log.d("CmsRepo", "HardwareKey: ${body.hardwareKey}")
            Log.d("CmsRepo", "KeyCoQuan: ${body.licenseCode}")
            Log.d("CmsRepo", "MacAddress: ${body.macAddress}")
            Log.d("CmsRepo", "API URL: ${ApiConfig.SERVER_URL}api/v1/ManHinh/DangKy")

            val response = service.registerDeviceV2(body)
            
            Log.d("CmsRepo", "=== REGISTER RESPONSE ===")
            Log.d("CmsRepo", "Status: ${response.status}")
            Log.d("CmsRepo", "Message: ${response.message}")
            Log.d("CmsRepo", "Data: ${response.data?.take(100)}...") // Log first 100 chars
            
            return response
        } catch (e: Exception) {
            Log.e("CmsRepo", "=== REGISTER ERROR ===", e)
            Log.e("CmsRepo", "Error type: ${e.javaClass.simpleName}")
            Log.e("CmsRepo", "Error message: ${e.message}")
            if (e is retrofit2.HttpException) {
                Log.e("CmsRepo", "HTTP Code: ${e.code()}")
                Log.e("CmsRepo", "HTTP Response: ${e.response()?.errorBody()?.string()}")
            }
            throw e
        }
    }

    override suspend fun connectCMS(
        domain: String
    ): AuthentInfo {
        val service = NetworkFactory.createAuthenSevice(ApiService::class.java)
            ?: throw APIException("error create service!")

        val body = FormBody.Builder().addEncoded("grant_type", "client_credentials")
            .addEncoded("scope", "all").addEncoded("client_id", AppData.getInstance().cmsClientID)
            .addEncoded("client_secret", AppData.getInstance().cmsClientSecret).build()

        val accessTokenResponse = service.getAccessToken(body = body)

        return AuthentInfo().apply {
            this.accessToken = accessTokenResponse.accessToken
        }
    }

    override suspend fun registerDisplay(
        cmsUrl: String?, cmsKey: String?, displayName: String, hardwareKey: String
    ): DisplayInfo {

        val soapService = NetworkFactory.createSoapService(ApiService::class.java)
            ?: throw APIException("error create soap service!")

        val macAddress = DeviceUtils.getMacAddress()
        val registerDisplayData = RegisterDisplayRequestBody().apply {
            this.serverKey = "ohb2Q8"
            this.hardwareKey = hardwareKey
            this.displayName = displayName
            this.clientType = "android"
            this.clientVersion = "4 R401.0"
            this.clientCode = "401"
            this.operatingSystem = "Android"
            this.macAddress = macAddress
        }

        val registerRequestBody = SoapRequest().apply {
            this.body = SoapRequestBody()
            this.body!!.registerDisplayData = registerDisplayData
        }

        val responseBody = soapService.registerDisplay(registerRequestBody)
        Log.e("TAG", "connectCMS: ${responseBody.body?.registerDisplayData?.activationMessage}")

        val serializer: Serializer = Persister()
        val displayData = serializer.read(
            DisplayData::class.java, responseBody.body?.registerDisplayData?.activationMessage
        )
//
//        val resfulService = NetworkFactory.createDefaultService(ApiService::class.java)
//            ?: throw APIException("error create res service!")
//
//        val displayInfoData = resfulService.getDisplayInfo(hardwareKey).firstOrNull()

        return DisplayInfo().apply {
            this.displayName = displayName
//            this.displayId = displayInfoData?.displayId ?: -1L
            this.displayStatus = displayData.status?.toIntOrNull() ?: -1
            this.hardwareKey = hardwareKey
            this.severKey = cmsKey
            this.macAddress = macAddress
        }
    }

    override suspend fun getScheduleInfoList(hardwareKey: String
    ): List<Schedule> {
        val soapService = NetworkFactory.createDeviceServer(ApiService::class.java)
            ?: throw APIException("error create soap service!")

        // FIXED: Validate data before accessing lichPhat
        val response = soapService.getScheduleV2(hardwareKey)
        // FIXED: Smart cast - lưu response.data vào biến local để tránh lỗi smart cast
        val scheduleData = response.data
        if (scheduleData == null) {
            Log.w("CmsRepo", "Schedule data is null for hardwareKey: $hardwareKey")
            return mutableListOf()
        }
        return scheduleData.lichPhat ?: mutableListOf()
    }

    override suspend fun getListMedia(): List<MediaInfo> {
        val resfulService = NetworkFactory.createDefaultService(ApiService::class.java)
            ?: throw APIException("error create res service!")

        var start = 0
        val length = 50
        val maxRetries = 3
        var consecutiveErrors = 0

        val result: MutableList<MediaInfo> = mutableListOf()

        // FIXED: Add try-catch and retry logic, prevent infinite loop
        while (consecutiveErrors < maxRetries) {
            try {
                val mediaList = resfulService.getMediaList(start, length)
                
                // Break if no more data
                if (mediaList.isEmpty()) {
                    Log.d("CmsRepo", "No more media to fetch, breaking loop")
                    break
                }
                
                result.addAll(mediaList.map {
                    MediaInfo().apply {
                        this.mediaId = it.mediaId
                        this.mediaType = it.mediaType
                        this.mediaName = it.storedFileName
                        this.mediaDuration = it.duration?.times(1000L) ?: 0L
                    }
                })
                
                start += length
                consecutiveErrors = 0 // Reset error count on success
                
                // Break if we got less than requested (no more data)
                if (mediaList.size < length) {
                    Log.d("CmsRepo", "Fetched ${mediaList.size} items (less than $length), no more data")
                    break
                }
                
            } catch (e: Exception) {
                consecutiveErrors++
                Log.e("CmsRepo", "Error fetching media list (attempt $consecutiveErrors/$maxRetries): ${e.message}", e)
                
                if (consecutiveErrors >= maxRetries) {
                    Log.e("CmsRepo", "Failed to get media list after $maxRetries retries, returning partial result")
                    break
                }
                
                // Wait before retry (exponential backoff)
                kotlinx.coroutines.delay(1000L * consecutiveErrors)
            }
        }

        Log.d("CmsRepo", "getListMedia completed: fetched ${result.size} items")
        return result
    }

    override suspend fun downLoadMedia(mediaInfo: MediaInfo): String? {
        val resfulService = NetworkFactory.createDefaultService(ApiService::class.java)
            ?: throw APIException("error create res service!")

        val systemPath =AppPreferences.systemPath


        val isDocumentTree = systemPath?.contains("content:") == true

        Log.e(
            "TAG",
            "downLoadMedia: systemPath ${systemPath}"
        )

        val bytes = resfulService.downloadMedia(mediaInfo.mediaId).bytes()

        // FIXED: Validate mediaName before using
        val mediaName = mediaInfo.mediaName
        if (mediaName.isNullOrBlank()) {
            Log.e("CmsRepo", "Media name is null or blank for mediaId: ${mediaInfo.mediaId}")
            return null
        }

        var filePath: String?

        val fos = if(isDocumentTree){
            val documentFile = DocumentFile.fromTreeUri(
                MainApplication.getApplicationContext(), Uri.parse(systemPath)
            )

            val createFile = documentFile?.createFile(mediaInfo.getMineType(), mediaName)
            if (createFile == null) {
                Log.e("CmsRepo", "Failed to create file in document tree: $mediaName")
                return null
            }
            filePath = createFile.uri.toString()

             MainApplication.getApplicationContext().contentResolver.openOutputStream(createFile.uri)
        }else{
            val createFile = File(systemPath, mediaName)

            createFile.createNewFile()

            filePath = createFile.toUri().toString()

            FileOutputStream(createFile, false)
        }



//        Log.e("TAG", "downLoadMedia: ${documentFile?.uri?.path} ${mediaInfo.mediaName}")

//        val file = File(AppPreferences.systemPath, mediaInfo.mediaName!!)
//        val contentUri =
//            FileProvider.getUriForFile(MainApplication.getApplicationContext(), "${MainApplication.getApplicationContext().packageName}.provider", file)

        Log.e(
            "TAG",
            "downLoadMedia: createMedia ${systemPath} ${mediaInfo.mediaName}"
        )

//        Log.e("TAG", "file: ${createFile?.uri?.path}")

        fos?.write(bytes)

        fos?.flush()

        return filePath
    }

    override suspend fun logSystem(hardwareKey: String, logInfo: String, type: Int): BaseResponse<String> {
        val service = NetworkFactory.createDeviceServer(ApiService::class.java)
            ?: throw APIException("error create service!")

        val body = LogSystemRequest().apply {
            this.hardwareKey = DeviceUtils.getDeviceId(MainApplication.getApplicationContext())
            this.logInfo = "Test lỗi api"
            this.type = 1
        }

        return service.logSystem(body)
    }
}