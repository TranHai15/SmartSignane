# PHÂN TÍCH DỮ LIỆU TỪ SERVER VÀ TÍNH TOÁN

## 📊 DỮ LIỆU NHẬN TỪ SERVER

### **1. Cấu trúc JSON Response**

```json
{
  "Status": 1,
  "Message": "",
  "Data": {
    "LichPhat": [
      {
        "LichPhatID": 7145,
        "TenLichPhat": "pdf",
        "DanhSachMedia": [
          {
            "MediaID": 9685,
            "TenFile": "14839_2025-12-10-160646_Tài_liệu_hướng_dẫn_sử_dụng_GO_SMARTSIGNAGE.pdf",
            "Loai": 3,
            "mediaType": "unknown",
            "ThoiLuongTrinhChieu": "00:01:00",
            "KichThuoc": "2.53 MB",
            "TrangThai": true,
            "UrlFile": "https://unittest.gosol.com.vn\\\\UploadFiles\\14839_2025-12-10-160646_Tài_liệu_hướng_dẫn_sử_dụng_GO_SMARTSIGNAGE.pdf",
            "ThuTu": 1
          },
          {
            "MediaID": 9686,
            "TenFile": "14839_2025-12-14-101443_videoplayback.mp4",
            "Loai": 2,
            "mediaType": "video",
            "ThoiLuongTrinhChieu": "00:06:06",
            "KichThuoc": "9.39 MB",
            "TrangThai": true,
            "UrlFile": "https://unittest.gosol.com.vn\\\\UploadFiles\\14839_2025-12-14-101443_videoplayback.mp4",
            "ThuTu": 2
          }
        ],
        "ChiaNgay": false,
        "TrangThai": true,
        "TongSoMedia": 6,
        "ThuTu": 1,
        "DanhSachNgayPhats": [],
        "TongThoiLuongPhat": "00:11:06"
      }
    ]
  },
  "TotalRow": 0
}
```

---

## 🔄 LUỒNG XỬ LÝ DỮ LIỆU

### **Phase 1: Nhận dữ liệu từ Server**

#### **1.1. API Call**

**File**: `CmsRepo.kt`

```kotlin
override suspend fun getScheduleInfoList(hardwareKey: String): List<Schedule> {
    val soapService = NetworkFactory.createDeviceServer(ApiService::class.java)
    val response = soapService.getScheduleV2(hardwareKey)
    val scheduleData = response.data
    return scheduleData.lichPhat ?: mutableListOf()
}
```

**Input**: `hardwareKey` (String)
**Output**: `List<Schedule>`

**Dữ liệu nhận được**:

- `ScheduleV2Response` (JSON)
- Parse thành `List<Schedule>`
- Mỗi `Schedule` chứa `List<Media>`

---

#### **1.2. Parse JSON → Model**

**File**: `ScheduleV2Response.kt`

**Mapping**:

```kotlin
@SerializedName("LichPhat") → lichPhat: List<Schedule>
@SerializedName("DanhSachMedia") → listMedia: List<Media>
@SerializedName("TenFile") → tenFile: String
@SerializedName("ThoiLuongTrinhChieu") → thoiLuongTrinhChieu: String  // "00:01:00"
@SerializedName("UrlFile") → urlFile: String
@SerializedName("Loai") → loai: Int  // 1=Image, 2=Video, 3=PDF, 5=PPTX
@SerializedName("mediaType") → mediaType: String  // "image", "video", "pdf", "unknown"
```

**Kết quả**:

- `List<Schedule>` với `List<Media>` bên trong
- Mỗi `Media` có đầy đủ thông tin: `tenFile`, `urlFile`, `loai`, `mediaType`, `thoiLuongTrinhChieu`

---

### **Phase 2: Xử lý và Tính toán**

#### **2.1. Aggregate Media từ tất cả Schedules**

**File**: `MainViewModel.kt` → `getReadyMediaList()`

**Logic**:

```kotlin
private suspend fun getReadyMediaList(): List<Media> {
    return withContext(ioScope.coroutineContext) {
        val allMediaList = mutableListOf<Media>()
        if (playScheduleInfoList.isNotEmpty()) {
            var scheduleIndex = 0
            while (scheduleIndex < playScheduleInfoList.size) {
                val mediaList = playScheduleInfoList[scheduleIndex].getAllMedia()
                allMediaList.addAll(mediaList)
                scheduleIndex++
            }
        }
        allMediaList
    }
}
```

**Kết quả**:

- Danh sách media đã được aggregate từ tất cả schedules
- Giữ nguyên thứ tự (`ThuTu`) trong mỗi schedule
- Lấy từ `AppPreferences.readyScheduleList` (schedules đang active)

---

#### **2.2. Tính toán Thời lượng**

**File**: `InfiniteLoopController.kt` → `getDuration()`

**Logic hiện tại** (đã implement):

```kotlin
private fun getDuration(media: Media): Long {
    val durationString = media.thoiLuongTrinhChieu ?: "00:00:05" // Default 5 giây
    return try {
        val localTime = LocalTime.parse(durationString)
        val hours = localTime.hour
        val minutes = localTime.minute
        val seconds = localTime.second
        (hours * 3600 + minutes * 60 + seconds) * 1000L
    } catch (e: Exception) {
        Log.e(TAG, "Error parsing duration: $durationString", e)
        5000L // Default 5 giây nếu parse lỗi
    }
}
```

**Trạng thái**: ✅ **ĐÃ IMPLEMENT ĐÚNG**

**Cách hoạt động**:

- Sử dụng `LocalTime.parse()` để parse `HH:mm:ss`
- Convert sang milliseconds: `(hours * 3600 + minutes * 60 + seconds) * 1000L`
- Default: 5 giây nếu parse lỗi

**Ví dụ**:

- `"00:01:00"` → `60000ms` (1 phút)
- `"00:06:06"` → `366000ms` (6 phút 6 giây)
- `"00:11:06"` → `666000ms` (11 phút 6 giây)

---

#### **2.3. Tính tổng thời lượng Schedule**

**File**: `ScheduleV2Response.kt` hoặc `PlayScheduleInfo.kt`

**Dữ liệu từ server**:

- `TongThoiLuongPhat`: `"00:11:06"` (đã tính sẵn)

**Có thể tính lại**:

```kotlin
fun calculateTotalDuration(schedule: Schedule): Long {
    val mediaList = schedule.listMedia ?: emptyList()
    var totalMs = 0L

    for (media in mediaList) {
        val duration = parseDuration(media.thoiLuongTrinhChieu ?: "00:01:00")
        totalMs += duration
    }

    return totalMs
}

private fun parseDuration(durationStr: String): Long {
    val parts = durationStr.split(":")
    if (parts.size == 3) {
        val hours = parts[0].toIntOrNull() ?: 0
        val minutes = parts[1].toIntOrNull() ?: 0
        val seconds = parts[2].toIntOrNull() ?: 0
        return (hours * 3600L + minutes * 60L + seconds) * 1000L
    }
    return 60000L
}
```

**Ví dụ với dữ liệu mẫu**:

- Media 1: `"00:01:00"` = 60000ms
- Media 2: `"00:06:06"` = 366000ms
- Media 3: `"00:01:00"` = 60000ms
- Media 4: `"00:01:00"` = 60000ms
- Media 5: `"00:01:00"` = 60000ms
- Media 6: `"00:01:00"` = 60000ms
- **Tổng**: 666000ms = `"00:11:06"` ✅

---

### **Phase 3: Download File**

#### **3.1. Download trong PlayerView**

**File**: `PlayerView.kt` → `setPlayList()` → `downloadAllMedia()`

**Luồng**:

```kotlin
fun setPlayList(mediaList: List<Media>) {
    // 1. Download tất cả media trước
    downloadAllMedia(mediaList) { downloadedMediaList ->
        if (downloadedMediaList.isNotEmpty()) {
            // 2. Bắt đầu play sau khi download xong
            infiniteLoopController?.startPlaylist(downloadedMediaList)
        }
    }
}
```

**Logic download**:

```kotlin
private fun downloadAllMedia(
    mediaList: List<Media>,
    onComplete: (List<Media>) -> Unit
) {
    downloadScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    val downloadedMediaList = mutableListOf<Media>()
    val totalMedia = mediaList.size
    val completedCount = AtomicInteger(0)

    downloadScope?.launch {
        for (media in mediaList) {
            // Normalize URL
            val urlDownload = media.urlFile?.replace("\\", "/")
            if (urlDownload.isNullOrBlank()) {
                completedCount.incrementAndGet()
                continue
            }

            // Download từng file (sequential)
            val latch = CountDownLatch(1)
            downloadUrlFile(context, urlDownload) { success ->
                if (success) {
                    // Lấy local file URI
                    val localFileUri = FileUtils.getUrlFromFile(context, urlDownload)
                    if (localFileUri.isNotBlank()) {
                        // Tạo Media mới với local URI
                        val downloadedMedia = Media().apply {
                            kichThuoc = media.kichThuoc
                            loai = media.loai
                            mediaID = media.mediaID
                            this.mediaType = media.mediaType
                            tenFile = media.tenFile
                            thoiLuongTrinhChieu = media.thoiLuongTrinhChieu
                            thuTu = media.thuTu
                            trangThai = media.trangThai
                            urlFile = localFileUri // ← Cập nhật với local path
                        }
                        synchronized(downloadedMediaList) {
                            downloadedMediaList.add(downloadedMedia)
                        }
                    }
                }
                latch.countDown()
            }
            latch.await() // Đợi download xong mới tiếp tục

            // Check nếu đã download hết
            val count = completedCount.incrementAndGet()
            if (count == totalMedia) {
                withContext(Dispatchers.Main) {
                    onComplete(downloadedMediaList)
                }
            }
        }
    }
}
```

**Đặc điểm**:

- ✅ Sequential download (từng file một, dùng `latch.await()`)
- ✅ Normalize URL: `replace("\\", "/")`
- ✅ Tạo Media mới với `urlFile` = local file URI
- ✅ Đợi tất cả download xong mới bắt đầu play

---

#### **3.2. Lưu file**

**File**: `FileUtils.kt` → `saveUrlToFile()`

**Logic**:

```kotlin
fun saveUrlToFile(context: Context, bytes: ByteArray?, fileName: String?) {
    val systemPath = AppPreferences.systemPath

    if (systemPath.startsWith("content://")) {
        // DocumentTree (Android 10+)
        val fileUri = DocumentsContract.createDocument(...)
        context.contentResolver.openOutputStream(fileUri)?.write(bytes)
    } else {
        // File system (Android < 10)
        val file = File(systemPath, fileName)
        FileOutputStream(file).write(bytes)
    }
}
```

**Tên file**: Giữ nguyên từ `media.tenFile` (từ server)

**Vị trí**: `{systemPath}/{tenFile}`

---

### **Phase 4: Xác định Loại Media**

#### **4.1. MediaRendererFactory.getMediaType()**

**File**: `MediaRendererFactory.kt`

**Logic** (đã cải thiện):

```kotlin
fun getMediaType(media: Media): MediaType {
    val fileName = getFileName(media)?.lowercase() ?: ""
    val mediaType = media.mediaType?.lowercase() ?: ""
    val loai = media.loai ?: 0

    return when {
        // ✅ Ưu tiên 1: Loai (int code)
        loai == 1 -> MediaType.IMAGE
        loai == 2 -> MediaType.VIDEO
        loai == 3 -> MediaType.PDF
        loai == 5 -> MediaType.PPTX

        // ✅ Ưu tiên 2: File extension
        fileName.endsWith(".pdf") -> MediaType.PDF
        fileName.endsWith(".mp4") -> MediaType.VIDEO
        fileName.endsWith(".pptx") -> MediaType.PPTX
        // ...

        // ✅ Ưu tiên 3: mediaType
        mediaType == "pdf" -> MediaType.PDF
        mediaType == "video" -> MediaType.VIDEO
        // ...

        // ✅ Fallback: Image
        else -> MediaType.IMAGE
    }
}
```

**Ví dụ với dữ liệu mẫu**:

- Media 1: `Loai=3`, `mediaType="unknown"`, `TenFile="...pdf"` → **PDF** ✅
- Media 2: `Loai=2`, `mediaType="video"`, `TenFile="...mp4"` → **VIDEO** ✅
- Media 3: `Loai=5`, `mediaType="unknown"`, `TenFile="...pptx.pptx"` → **PPTX** ✅

---

### **Phase 5: Render**

#### **5.1. Tạo Renderer**

**File**: `MediaRendererFactory.kt` → `createRenderer()`

**Logic**:

```kotlin
fun createRenderer(context: Context, media: Media): MediaRenderer {
    val mediaType = getMediaType(media)

    return when (mediaType) {
        MediaType.IMAGE -> ImageRenderer()
        MediaType.VIDEO -> VideoRenderer(context)
        MediaType.PDF -> PdfRendererWrapper()
        MediaType.PPTX -> ImageRenderer()  // Fallback
    }
}
```

---

#### **5.2. Render vào Container**

**File**: `InfiniteLoopController.kt` → `playCurrentMedia()`

**Logic**:

```kotlin
private suspend fun playCurrentMedia(): Boolean {
    val media = playlist[currentIndex]

    // Validate media
    val validation = MediaValidator.validateMedia(context, media)
    if (!validation.isValid) return false

    // Create renderer
    currentRenderer = MediaRendererFactory.createRenderer(context, media)

    // Render vào currentContainer
    currentRenderer?.render(currentContainer, media)

    return true
}
```

---

#### **5.3. Render theo loại**

**A. Image Renderer**

- Layout: `AppCompatImageView` (full screen)
- Loader: Coil Image Loader
- File: Local file path

**B. Video Renderer**

- Layout: `PlayerView` (ExoPlayer)
- Player: ExoPlayer (Media3)
- File: Local file path

**C. PDF Renderer**

- Layout: `AppCompatImageView` (full screen)
- Renderer: Android PdfRenderer (native)
- Auto page change: Theo `thoiLuongTrinhChieu`
- File: Local file path

---

## 📊 SƠ ĐỒ LUỒNG HOÀN CHỈNH

```
┌─────────────────────────────────────────────────────────────┐
│ 1. NHẬN DỮ LIỆU TỪ SERVER                                   │
│    CmsRepo.getScheduleInfoList(hardwareKey)                 │
│    → API: getScheduleV2()                                    │
│    → Parse JSON → ScheduleV2Response                         │
│    → Extract: List<Schedule> với List<Media>                 │
└────────────────────┬────────────────────────────────────────┘
                     │
                     ▼
┌─────────────────────────────────────────────────────────────┐
│ 2. XỬ LÝ VÀ TÍNH TOÁN                                        │
│    MainViewModel.getPlaySchedule()                            │
│    → getReadyMediaList()                                     │
│    → Aggregate media từ tất cả schedules                     │
│    → Tính toán:                                              │
│      - Parse ThoiLuongTrinhChieu (HH:mm:ss → ms)            │
│      - Tính tổng thời lượng schedule                         │
│    → mediaListLiveData.postValue(mediaList)                  │
└────────────────────┬────────────────────────────────────────┘
                     │
                     ▼
┌─────────────────────────────────────────────────────────────┐
│ 3. DOWNLOAD FILE                                             │
│    PlayerView.setPlayList(mediaList)                         │
│    → downloadAllMedia(mediaList)                             │
│    → For each media:                                         │
│      - downloadUrlFile(urlFile)                             │
│      - saveUrlToFile(bytes, tenFile)                         │
│      - Update media.urlFile = localFileUri                  │
│    → onComplete(downloadedMediaList)                         │
└────────────────────┬────────────────────────────────────────┘
                     │
                     ▼
┌─────────────────────────────────────────────────────────────┐
│ 4. XÁC ĐỊNH LOẠI MEDIA                                      │
│    InfiniteLoopController.startPlaylist(playlist)            │
│    → playCurrentMedia()                                      │
│    → MediaRendererFactory.getMediaType(media)                │
│    → Check: Loai → File extension → mediaType → Default     │
│    → Return: IMAGE | VIDEO | PDF | PPTX                      │
└────────────────────┬────────────────────────────────────────┘
                     │
                     ▼
┌─────────────────────────────────────────────────────────────┐
│ 5. RENDER                                                     │
│    MediaRendererFactory.createRenderer(context, media)        │
│    → Create: ImageRenderer | VideoRenderer | PdfRenderer    │
│    → renderer.render(container, media)                      │
│    → Get local file path: FileUtils.getUrlFromFile()         │
│    → Render vào container:                                  │
│      - Image: ImageView + Coil                               │
│      - Video: PlayerView + ExoPlayer                         │
│      - PDF: ImageView + PdfRenderer (auto page change)       │
└─────────────────────────────────────────────────────────────┘
```

---

## 🔍 PHÂN TÍCH CHI TIẾT TỪNG BƯỚC

### **Bước 1: Nhận dữ liệu**

**Input từ Server**:

```json
{
  "MediaID": 9685,
  "TenFile": "14839_2025-12-10-160646_Tài_liệu_hướng_dẫn_sử_dụng_GO_SMARTSIGNAGE.pdf",
  "Loai": 3,
  "mediaType": "unknown",
  "ThoiLuongTrinhChieu": "00:01:00",
  "UrlFile": "https://unittest.gosol.com.vn\\\\UploadFiles\\...pdf",
  "ThuTu": 1
}
```

**Parse thành Media object**:

```kotlin
Media {
    mediaID = 9685
    tenFile = "14839_2025-12-10-160646_Tài_liệu_hướng_dẫn_sử_dụng_GO_SMARTSIGNAGE.pdf"
    loai = 3
    mediaType = "unknown"
    thoiLuongTrinhChieu = "00:01:00"
    urlFile = "https://unittest.gosol.com.vn\\\\UploadFiles\\...pdf"
    thuTu = 1
}
```

---

### **Bước 2: Tính toán**

#### **2.1. Parse ThoiLuongTrinhChieu**

**Input**: `"00:01:00"` (HH:mm:ss)

**Parse**:

```kotlin
val parts = "00:01:00".split(":")  // ["00", "01", "00"]
val hours = 0
val minutes = 1
val seconds = 0
val milliseconds = (0 * 3600 + 1 * 60 + 0) * 1000 = 60000ms
```

**Output**: `60000ms` (1 phút)

---

#### **2.2. Tính tổng thời lượng**

**Input**: List<Media> với `thoiLuongTrinhChieu`

**Tính toán**:

```kotlin
var totalMs = 0L
for (media in mediaList) {
    val duration = parseDuration(media.thoiLuongTrinhChieu)
    totalMs += duration
}
```

**Ví dụ**:

- Media 1: 60000ms
- Media 2: 366000ms
- Media 3: 60000ms
- Media 4: 60000ms
- Media 5: 60000ms
- Media 6: 60000ms
- **Tổng**: 666000ms = `"00:11:06"` ✅

---

### **Bước 3: Download**

#### **3.1. Normalize URL**

**Input**: `"https://unittest.gosol.com.vn\\\\UploadFiles\\...pdf"`

**Normalize**:

```kotlin
val normalizedUrl = urlFile.replace("\\", "/")
// → "https://unittest.gosol.com.vn//UploadFiles/...pdf"
```

---

#### **3.2. Extract filename**

**Input**: Normalized URL

**Extract**:

```kotlin
var filename = normalizedUrl.substringAfterLast("/")
// → "14839_2025-12-10-160646_Tài_liệu_hướng_dẫn_sử_dụng_GO_SMARTSIGNAGE.pdf"

// Decode URL encoding
filename = URLDecoder.decode(filename, "UTF-8")
// → "14839_2025-12-10-160646_Tài_liệu_hướng_dẫn_sử_dụng_GO_SMARTSIGNAGE.pdf"
```

---

#### **3.3. Download và lưu**

**Download**:

```kotlin
downloadUrlFile(context, normalizedUrl) { success ->
    if (success) {
        // File đã được lưu tại: {systemPath}/{filename}
    }
}
```

**Lưu file**:

- Vị trí: `{AppPreferences.systemPath}/{filename}`
- Tên file: Giữ nguyên từ `tenFile` (từ server)

---

#### **3.4. Update media.urlFile**

**Sau khi download**:

```kotlin
val localFileUri = FileUtils.getUrlFromFile(context, urlDownload)
// → "file:///storage/emulated/0/GoSmartSignage/14839_2025-12-10-160646_Tài_liệu_hướng_dẫn_sử_dụng_GO_SMARTSIGNAGE.pdf"

downloadedMedia.urlFile = localFileUri  // ← Cập nhật với local path
```

---

### **Bước 4: Xác định loại**

#### **4.1. getMediaType()**

**Input**: Media object

**Logic**:

```kotlin
val loai = media.loai ?: 0  // 3
val mediaType = media.mediaType?.lowercase() ?: ""  // "unknown"
val fileName = getFileName(media)?.lowercase() ?: ""  // "...pdf"

// Check Loai trước
if (loai == 3) return MediaType.PDF  // ✅
```

**Output**: `MediaType.PDF`

---

### **Bước 5: Render**

#### **5.1. Create Renderer**

**Input**: `MediaType.PDF`

**Logic**:

```kotlin
when (mediaType) {
    MediaType.PDF -> PdfRendererWrapper()
}
```

**Output**: `PdfRendererWrapper` instance

---

#### **5.2. Render PDF**

**File**: `PdfRendererWrapper.kt` → `render()`

**Logic**:

```kotlin
override fun render(container: ViewGroup, media: Media) {
    // 1. Get local file path
    val filePath = FileUtils.getUrlFromFile(context, media.urlFile ?: "")
    // → "file:///storage/emulated/0/GoSmartSignage/...pdf"

    // 2. Open PDF
    val file = File(filePath.removePrefix("file://"))
    pdfFileDescriptor = ParcelFileDescriptor.open(file, MODE_READ_ONLY)
    pdfRenderer = PdfRenderer(pdfFileDescriptor!!)
    totalPages = pdfRenderer!!.pageCount

    // 3. Start auto page change
    startAutoPageChange(media)
}
```

---

#### **5.3. Auto Page Change**

**File**: `PdfRendererWrapper.kt` → `startAutoPageChange()`

**Logic**:

```kotlin
private fun startAutoPageChange(media: Media) {
    // Parse duration
    val durationStr = media.thoiLuongTrinhChieu ?: "00:01:00"
    val totalDurationMs = parseDuration(durationStr)  // 60000ms

    // Calculate page duration
    val pageDuration = totalDurationMs / totalPages  // 60000ms / 37 pages

    // Auto change page
    while (isActive && !isReleased) {
        renderPage(currentPage)
        delay(pageDuration)
        currentPage++
        if (currentPage >= totalPages) currentPage = 0
    }
}
```

**Ví dụ**:

- PDF có 37 trang
- Thời lượng: `"00:01:00"` = 60000ms
- Mỗi trang: 60000ms / 37 = ~1621ms/trang

---

## 📋 TÓM TẮT CÁC BƯỚC

| Bước                 | Input                            | Xử lý                    | Output                             |
| -------------------- | -------------------------------- | ------------------------ | ---------------------------------- |
| **1. Nhận dữ liệu**  | JSON từ API                      | Parse → Model            | `List<Schedule>` với `List<Media>` |
| **2. Tính toán**     | `thoiLuongTrinhChieu` (HH:mm:ss) | Parse → milliseconds     | `Long` (milliseconds)              |
| **3. Download**      | `urlFile` (URL)                  | Download → Save          | `localFileUri` (file://)           |
| **4. Xác định loại** | `Loai`, `mediaType`, `tenFile`   | Check priority           | `MediaType` enum                   |
| **5. Render**        | `MediaType` + `localFileUri`     | Create renderer → Render | Hiển thị trên màn hình             |

---

## ⚠️ VẤN ĐỀ CẦN CẢI THIỆN

### **1. Parse ThoiLuongTrinhChieu** ✅ **ĐÃ ĐÚNG**

**Hiện tại** (đã implement):

```kotlin
private fun getDuration(media: Media): Long {
    val durationString = media.thoiLuongTrinhChieu ?: "00:00:05"
    return try {
        val localTime = LocalTime.parse(durationString)
        val hours = localTime.hour
        val minutes = localTime.minute
        val seconds = localTime.second
        (hours * 3600 + minutes * 60 + seconds) * 1000L
    } catch (e: Exception) {
        Log.e(TAG, "Error parsing duration: $durationString", e)
        5000L // Default 5 giây
    }
}
```

**Trạng thái**: ✅ **ĐÃ IMPLEMENT ĐÚNG** - Sử dụng `LocalTime.parse()` để parse `HH:mm:ss`

---

### **2. Tính tổng thời lượng chưa có**

**Cần thêm**:

- Hàm `calculateTotalDuration(schedule: Schedule): Long`
- Tính tổng thời lượng của tất cả media trong schedule
- So sánh với `TongThoiLuongPhat` từ server (để validate)

---

### **3. Normalize URL chưa đầy đủ**

**Hiện tại**:

- Chỉ replace backslash trong `PlayerView.downloadAllMedia()`
- Chưa normalize trong Media model khi parse JSON

**Cần cải thiện**:

- Normalize URL ngay khi parse JSON (trong Media model)
- Hoặc normalize trong `FileUtils.downloadUrlFile()`

---

## ✅ KẾT LUẬN

**Luồng hoàn chỉnh**:

1. ✅ Nhận dữ liệu từ server → Parse JSON → Model
2. ⚠️ Tính toán thời lượng → **Cần cải thiện parse HH:mm:ss**
3. ✅ Download file → Lưu với tên file gốc
4. ✅ Xác định loại media → Dựa vào `Loai` (ưu tiên 1)
5. ✅ Render → Tạo renderer phù hợp → Hiển thị

**Vấn đề chính**:

- ⚠️ Parse `ThoiLuongTrinhChieu` chưa đúng (luôn return 1 phút)
- ⚠️ Chưa có hàm tính tổng thời lượng schedule
- ✅ Logic xác định loại media đã đúng (dựa vào `Loai`)

**Cần làm**:

1. ✅ `getDuration()` đã parse HH:mm:ss đúng (dùng `LocalTime.parse()`)
2. ⚠️ Thêm hàm tính tổng thời lượng schedule (có thể validate với `TongThoiLuongPhat` từ server)
3. ✅ Normalize URL đã có trong `downloadAllMedia()` (replace backslash)
