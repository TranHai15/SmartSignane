package com.gosmartsignage.player.data.model


import com.google.gson.annotations.SerializedName
import androidx.annotation.Keep
import com.google.gson.annotations.Expose

@Keep
class ScheduleV2Response {
    @SerializedName("LichPhat")
    @Expose
    var lichPhat: List<Schedule>? = mutableListOf()
}

@Keep
class Schedule {
    @SerializedName("ChiaNgay")
    @Expose
    var chiaNgay: Boolean? = false
    @SerializedName("DanhSachMedia")
    @Expose
    var listMedia: List<Media>? = mutableListOf()
    @SerializedName("DanhSachNgayPhats")
    @Expose
    var listScheduleDate: List<ScheduleDate>? = mutableListOf()
    @SerializedName("LichPhatID")
    @Expose
    var lichPhatID: Int? = 0
    @SerializedName("TenLichPhat")
    @Expose
    var tenLichPhat: String? = ""
    @SerializedName("ThuTu")
    @Expose
    var thuTu: Int? = 0
    @SerializedName("TongSoMedia")
    @Expose
    var tongSoMedia: Int? = 0
    @SerializedName("TongThoiLuongPhat")
    @Expose
    var tongThoiLuongPhat: String? = ""
    @SerializedName("TrangThai")
    @Expose
    var trangThai: Boolean? = false
}


@Keep
class Media {
    @SerializedName("KichThuoc")
    @Expose
    var kichThuoc: String? = ""

    @SerializedName("Loai")
    @Expose
    var loai: Int? = 0

    @SerializedName("MediaID")
    @Expose
    var mediaID: Int? = 0

    @SerializedName("mediaType")
    @Expose
    var mediaType: String? = ""

    @SerializedName("TenFile")
    @Expose
    var tenFile: String? = ""

    @SerializedName("ThoiLuongTrinhChieu")
    @Expose
    var thoiLuongTrinhChieu: String? = ""

    @SerializedName("ThuTu")
    @Expose
    var thuTu: Int? = 0

    @SerializedName("TrangThai")
    @Expose
    var trangThai: Boolean? = false

    @SerializedName("UrlFile")
    @Expose
    var urlFile: String? = ""

    var mediaPath: String? = ""
}

@Keep
class ScheduleDate {
    @SerializedName("GioBatDau")
    @Expose
    var gioBatDau: String? = ""

    @SerializedName("GioKetThuc")
    @Expose
    var gioKetThuc: String? = ""

    @SerializedName("NgayPhat")
    @Expose
    var ngayPhat: String? = ""
}