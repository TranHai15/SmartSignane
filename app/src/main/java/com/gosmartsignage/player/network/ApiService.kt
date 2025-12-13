package com.gosmartsignage.player.network

import com.gosmartsignage.player.data.AccessTokenResponse
import com.gosmartsignage.player.data.RegisterDeviceBody
import com.gosmartsignage.player.data.RegisterDeviceResponse
import com.gosmartsignage.player.data.media.GetMediaListResponse
import com.gosmartsignage.player.data.model.BaseResponse
import com.gosmartsignage.player.data.model.ScheduleV2Response
import com.gosmartsignage.player.data.request.LogSystemRequest
import com.gosmartsignage.player.data.request.RegisterDeviceV2Request
import com.gosmartsignage.player.network.model.request.SoapRequest
import com.gosmartsignage.player.network.model.response.SoapResponse
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {
    @POST("Displaymanage/Register")
    suspend fun registerDevice(@Body body: RegisterDeviceBody): RegisterDeviceResponse

    @POST("api/authorize/index.php/access_token")
    suspend fun getAccessToken(@Body body: RequestBody): AccessTokenResponse

    @GET("api/index.php/library/download/{mediaId}")
    suspend fun downloadMedia(@Path("mediaId") mediaId: Long): ResponseBody

//    @GET("api/index.php/library")
//    suspend fun getMediaById(@Query("mediaId") mediaId: Int): GetMediaByIdResponse

    @GET("api/index.php/library")
    suspend fun getMediaList(
        @Query("start") startIndex: Int,
        @Query("length") length: Int
    ): GetMediaListResponse

    //    @POST("?v=4&method=registerDisplay")
    @POST("web//xmds.php?v=4&method=registerDisplay")
    suspend fun registerDisplay(
        @Body body: SoapRequest
    ): SoapResponse

    @POST("web//xmds.php?v=4&method=schedule")
    suspend fun getSchedule(
        @Body body: SoapRequest
    ): SoapResponse

    @POST("api/v1/ManHinh/DangKy")
    suspend fun registerDeviceV2(@Body body: RegisterDeviceV2Request): BaseResponse<String>

    @GET("api/v1/ManHinh/LichPhat")
    suspend fun getScheduleV2(@Query("hardwareKey") hardwareKey: String): BaseResponse<ScheduleV2Response>

    @POST("api/v2/SystemLog/Insert")
    suspend fun logSystem(@Body body: LogSystemRequest): BaseResponse<String>

    @Multipart
    @POST("api/v1/ManHinh/ReceiveFiles")
    suspend fun captureDisplay(
        @Part files: MultipartBody.Part,
        @Part("hardwareKey") hardwareKey: RequestBody,
    ): BaseResponse<String>

}