# BÁO CÁO SO SÁNH PHIÊN BẢN CŨ VÀ PHIÊN BẢN MỚI

## Ứng dụng SmartSignage Player

---

## 1. TỔNG QUAN

### 1.1. Phiên bản cũ (SmartSignage_App_V2)

- **Kiến trúc**: Sử dụng VideoView native của Android cho video playback
- **Image Loading**: Sử dụng Glide
- **Media Rendering**: Render trực tiếp trong ViewPager2/InfinitePagerAdapter
- **PDF Support**: Không có hỗ trợ PDF
- **PPTX Support**: Không có hỗ trợ PPTX

### 1.2. Phiên bản mới (SmartSignage)

- **Kiến trúc**: Kiến trúc mới với MediaRenderer pattern, tách biệt logic render
- **Image Loading**: Thay thế Glide bằng Coil (Kotlin-first, nhẹ hơn)
- **Video Player**: Thay thế VideoView bằng ExoPlayer (Media3) - hiện đại và mạnh mẽ hơn
- **PDF Support**: Hỗ trợ đầy đủ PDF với PdfRenderer native
- **PPTX Support**: Đã có cấu trúc hỗ trợ PPTX (chưa implement đầy đủ do thiếu thư viện)

---

## 2. CÁC THAY ĐỔI CHÍNH

### 2.1. Kiến trúc Media Rendering

#### Phiên bản cũ:

- Render trực tiếp trong `InfinitePagerAdapter`
- Logic render nằm rải rác trong các ViewHolder
- Khó mở rộng và bảo trì

#### Phiên bản mới:

- **MediaRenderer Interface**: Abstract hóa việc render media
- **MediaRendererFactory**: Factory pattern để tạo renderer phù hợp
- **Các Renderer riêng biệt**:
  - `ImageRenderer`: Render hình ảnh
  - `VideoRenderer`: Render video với ExoPlayer
  - `PdfRendererWrapper`: Render PDF với native PdfRenderer
  - `PptxRenderer`: (Chưa implement - cần Apryse SDK)

**Ưu điểm:**

- ✅ Code dễ đọc, dễ bảo trì
- ✅ Dễ mở rộng thêm loại media mới
- ✅ Tách biệt concerns (separation of concerns)
- ✅ Dễ test từng component riêng

**Nhược điểm:**

- ⚠️ Tăng độ phức tạp ban đầu
- ⚠️ Nhiều class hơn (nhưng dễ quản lý hơn)

---

### 2.2. Image Loading Library

#### Phiên bản cũ:

- **Glide**: Thư viện Java, nặng hơn, nhiều dependencies

#### Phiên bản mới:

- **Coil**: Thư viện Kotlin-first, nhẹ hơn, async tốt hơn
- **CoilImageLoader**: Wrapper class để tương thích với interface cũ

**Ưu điểm:**

- ✅ Nhẹ hơn Glide (~200KB vs ~500KB)
- ✅ Kotlin coroutines native support
- ✅ Memory cache và disk cache tốt hơn
- ✅ Hỗ trợ GIF tốt hơn

**Nhược điểm:**

- ⚠️ Ít tính năng transform hơn Glide (nhưng đủ dùng)
- ⚠️ Cộng đồng nhỏ hơn Glide

---

### 2.3. Video Player

#### Phiên bản cũ:

- **VideoView**: Native Android VideoView
- Không hỗ trợ preload
- Không hỗ trợ adaptive bitrate
- Hạn chế về format support

#### Phiên bản mới:

- **ExoPlayer (Media3)**: Thư viện video player hiện đại của Google
- **ExoPlayerManager**: Quản lý ExoPlayer instances
- **VideoRenderer**: Wrapper cho ExoPlayer

**Ưu điểm:**

- ✅ Hỗ trợ preload video (tải trước để smooth playback)
- ✅ Adaptive bitrate streaming
- ✅ Hỗ trợ nhiều format hơn
- ✅ Better error handling
- ✅ Có thể extract thumbnail từ video

**Nhược điểm:**

- ⚠️ Phức tạp hơn VideoView
- ⚠️ Cần quản lý lifecycle tốt hơn

---

### 2.4. PDF Support

#### Phiên bản cũ:

- ❌ Không hỗ trợ PDF

#### Phiên bản mới:

- ✅ **PdfRendererWrapper**: Sử dụng native `android.graphics.pdf.PdfRenderer`
- ✅ **PdfCacheManager**: Cache trang đầu của PDF để preload
- ✅ Auto page change với fade transition
- ✅ Hỗ trợ duration per page

**Ưu điểm:**

- ✅ Native API, không cần thư viện bên ngoài
- ✅ Hiệu năng tốt
- ✅ Tự động chuyển trang theo thời gian
- ✅ Smooth transition animation

**Nhược điểm:**

- ⚠️ Chỉ hỗ trợ từ Android API 21+ (project minSdk 28 → ✅ OK)
- ⚠️ Không hỗ trợ PDF có password

---

### 2.5. PPTX Support (Hạn chế)

#### Tình trạng hiện tại:

- ✅ **MediaRendererFactory** đã nhận diện PPTX (Loai=5 hoặc extension .pptx/.ppt)
- ❌ **PptxRenderer** chưa được implement (fallback về ImageRenderer)
- ⚠️ **Apryse SDK** được comment trong build.gradle (cần download manual)

#### Hạn chế về PPTX:

1. **Không có thư viện hỗ trợ trực tiếp**:

   - Android không có native API cho PPTX như PDF
   - Cần thư viện bên ngoài (Apryse SDK, Apache POI, etc.)
   - Apryse SDK là commercial, cần license

2. **Giải pháp đề xuất** (theo yêu cầu):

   - **Option 1: Chuyển PPTX thành hình ảnh** (mỗi slide = 1 ảnh)

     - ✅ Dễ implement
     - ✅ Hiệu năng tốt
     - ❌ Mất animation/transition trong PPTX
     - ❌ File size lớn hơn

   - **Option 2: Chuyển PPTX thành video**
     - ✅ Giữ được animation/transition
     - ✅ Playback mượt mà
     - ❌ Cần convert trên server hoặc dùng thư viện convert
     - ❌ File size rất lớn

3. **Validation**:
   - `MediaValidator` đã có check PPTX và trả về error nếu chưa implement

---

### 2.6. File Download Management

#### Phiên bản cũ:

- Download file mà không check file đã tồn tại
- Có thể download lại file đã có → lãng phí bandwidth

#### Phiên bản mới:

- ✅ **Check file tồn tại trước khi download**:
  - Trong `downLoadAllMediaForScheduleList()`:
    ```kotlin
    val localMedia = localAvailableMediaList?.find { it.tenFile == mediaInfo.tenFile }
    if (localMedia != null) {
        mediaInfoListInput[index] = localMedia  // Reuse file đã có
    }
    ```
  - Logic này check `tenFile` để xác định file đã tồn tại

**Ưu điểm:**

- ✅ Tiết kiệm bandwidth
- ✅ Tăng tốc độ sync
- ✅ Giảm tải cho server

**Nhược điểm:**

- ⚠️ Cần đảm bảo `tenFile` là unique và consistent
- ⚠️ Nếu file bị corrupt, vẫn reuse file cũ (cần thêm validation)

---

### 2.7. File Cleanup (Xóa file không còn trong list)

#### Tình trạng hiện tại:

- ✅ **Function `removeFileIfNotExistMediaList()`** đã được implement trong `ScheduleTimerTask.kt`
- ⚠️ **Đang bị comment** trong code:
  ```kotlin
  // withContext(Dispatchers.IO) {
  //     removeFileIfNotExistMediaList(allScheduleMediaList)
  // }
  ```

#### Logic xóa file:

```kotlin
private suspend fun removeFileIfNotExistMediaList(existList: List<Media>) {
    val documentFile = DocumentFile.fromTreeUri(...)
    val listFiles = documentFile?.listFiles()

    listFiles?.forEach { file ->
        val filePath = file.uri.toString()
        // Check nếu file không có trong existList
        if (existList.none { "${Uri.parse(AppPreferences.systemPath)}/${it.tenFile}" == filePath }) {
            file.delete()  // Xóa file không còn trong list
        }
    }
}
```

**Ưu điểm:**

- ✅ Tự động dọn dẹp file không còn dùng
- ✅ Tiết kiệm storage

**Nhược điểm:**

- ⚠️ Đang bị disable (comment)
- ⚠️ Cần test kỹ để tránh xóa nhầm file quan trọng
- ⚠️ Logic so sánh dựa trên `tenFile` - cần đảm bảo chính xác

**Khuyến nghị:**

- Uncomment và test kỹ function này
- Thêm logging để track file bị xóa
- Có thể thêm whitelist cho file quan trọng

---

### 2.8. SignalR Socket Connection

#### Phiên bản cũ:

- ✅ **SignalRClient**: Kết nối real-time với server qua SignalR
- ✅ **Chức năng**:
  - Connect/Disconnect
  - Register device
  - Send device info định kỳ (30 phút/lần)
  - Nhận request từ server:
    - `requestType = 1`: Update (trigger sync data)
    - `requestType = 2`: Capture (chụp màn hình và gửi lên server)
    - `requestType = 3`: SendInfo (gửi device info ngay lập tức)
  - Auto reconnect khi mất kết nối (tối đa 10 lần, sau đó đợi 5 phút)

#### Phiên bản mới:

- ✅ **SignalRClient**: **GIỐNG HỆT** phiên bản cũ
- ✅ **Code hoàn toàn giống nhau**: Không có thay đổi gì
- ✅ **Tất cả chức năng được giữ nguyên**:
  - Connect/Disconnect
  - Register device
  - Send device info định kỳ
  - Nhận và xử lý request từ server
  - Auto reconnect

**So sánh chi tiết:**

| Chức năng                      | Phiên bản cũ                               | Phiên bản mới                              | Ghi chú            |
| ------------------------------ | ------------------------------------------ | ------------------------------------------ | ------------------ |
| **SignalRClient class**        | ✅ Có                                      | ✅ Có                                      | **Giống hệt nhau** |
| **Connect/Disconnect**         | ✅                                         | ✅                                         | **Giống hệt nhau** |
| **Register Device**            | ✅                                         | ✅                                         | **Giống hệt nhau** |
| **Send Device Info**           | ✅ (30 phút/lần)                           | ✅ (30 phút/lần)                           | **Giống hệt nhau** |
| **RequestType = 1 (Update)**   | ✅                                         | ✅                                         | **Giống hệt nhau** |
| **RequestType = 2 (Capture)**  | ✅                                         | ✅                                         | **Giống hệt nhau** |
| **RequestType = 3 (SendInfo)** | ✅                                         | ✅                                         | **Giống hệt nhau** |
| **Auto Reconnect**             | ✅ (10 lần, sau đó 5 phút)                 | ✅ (10 lần, sau đó 5 phút)                 | **Giống hệt nhau** |
| **Server URL**                 | `https://displaycms.gosol.com.vn/slideHub` | `https://displaycms.gosol.com.vn/slideHub` | **Giống hệt nhau** |
| **Usage trong MainActivity**   | ✅                                         | ✅                                         | **Giống hệt nhau** |

**Kết luận về Socket:**

- ✅ **KHÔNG BỊ MẤT**: Socket vẫn còn đầy đủ
- ✅ **KHÔNG BỊ SỬA**: Code hoàn toàn giống nhau
- ✅ **KHÔNG SAI LOGIC**: Logic xử lý giữ nguyên
- ✅ **TẤT CẢ CHỨC NĂNG ĐƯỢC GIỮ NGUYÊN**

**Chi tiết chức năng Socket:**

1. **Connect**:

   - Kết nối đến SignalR Hub: `https://displaycms.gosol.com.vn/slideHub`
   - Sử dụng `TransportEnum.ALL` (hỗ trợ tất cả transport methods)
   - Sau khi connect thành công:
     - Register device với server
     - Bắt đầu gửi device info định kỳ (30 phút/lần)

2. **Register Device**:

   - Gửi device ID lên server qua method `RegisterDevice`
   - Device ID lấy từ `DeviceUtils.getDeviceId()`

3. **Send Device Info**:

   - Gửi thông tin device lên server qua method `SendInfoDisplay`
   - Bao gồm: device code, device info (từ `DeviceUtils.getDeviceInfo()`)
   - Gửi định kỳ mỗi 30 phút
   - Có thể gửi ngay khi nhận requestType = 3

4. **Nhận Request từ Server**:

   - Lắng nghe event `RequestType` từ server
   - Xử lý 3 loại request:
     - **requestType = 1 (Update)**:
       - Hủy sync timer
       - Gọi `viewModel.checkDisplayReady()` để sync data mới
     - **requestType = 2 (Capture)**:
       - Chụp màn hình (`getScreenShotFromView(rootView)`)
       - Convert bitmap thành file
       - Upload lên server qua API `captureDisplay`
     - **requestType = 3 (SendInfo)**:
       - Gửi device info ngay lập tức (không đợi 30 phút)

5. **Auto Reconnect**:

   - Khi connection bị đóng, tự động reconnect
   - Thử tối đa 10 lần với delay tăng dần (2s, 4s, 6s... tối đa 30s)
   - Sau 10 lần thất bại, đợi 5 phút rồi thử lại

6. **Disconnect**:
   - Gọi trong `onDestroy()` của MainActivity
   - Dừng tất cả jobs (sendDeviceInfoJob, reconnectJob)
   - Đóng connection

**Usage trong MainActivity:**

**Phiên bản cũ:**

```kotlin
// Line 310-337
signalRClient = SignalRClient(this,
    onUpdate = {
        syncDataTimer.cancel()
        viewModel.checkDisplayReady()
    }, onCapture = {
        // Capture và upload screenshot
    }
)

// Line 397
signalRClient?.disconnect()

// Line 447
signalRClient?.connect()
```

**Phiên bản mới:**

```kotlin
// Line 332-359
signalRClient = SignalRClient(this,
    onUpdate = {
        syncDataTimer.cancel()
        viewModel.checkDisplayReady()
    }, onCapture = {
        // Capture và upload screenshot
    }
)

// Line 419
signalRClient?.disconnect()

// Line 471
signalRClient?.connect()
```

**Kết luận**: Code socket ở cả 2 phiên bản **HOÀN TOÀN GIỐNG NHAU**, không có thay đổi gì về logic, chức năng, hay cách sử dụng.

---

## 3. SO SÁNH CHI TIẾT

### 3.1. Dependencies

| Thư viện      | Phiên bản cũ       | Phiên bản mới            | Ghi chú                             |
| ------------- | ------------------ | ------------------------ | ----------------------------------- |
| Image Loading | Glide 4.12.0       | Coil 2.5.0               | Nhẹ hơn, Kotlin-first               |
| Video Player  | VideoView (native) | ExoPlayer (Media3) 1.4.1 | Hiện đại, mạnh mẽ hơn               |
| PDF Support   | ❌ Không có        | ✅ PdfRenderer (native)  | Native API, không cần thư viện      |
| PPTX Support  | ❌ Không có        | ⚠️ Chưa implement        | Cần Apryse SDK hoặc giải pháp khác  |
| Coroutines    | ✅ Có              | ✅ Có                    | Giữ nguyên                          |
| Retrofit      | ✅ Có              | ✅ Có                    | Giữ nguyên                          |
| SignalR       | ✅ Có              | ✅ Có                    | **Giữ nguyên, code giống hệt nhau** |

### 3.2. Kiến trúc Code

| Khía cạnh             | Phiên bản cũ             | Phiên bản mới                   |
| --------------------- | ------------------------ | ------------------------------- |
| **Media Rendering**   | Logic trong Adapter      | MediaRenderer pattern (Factory) |
| **Code Organization** | Rải rác trong ViewHolder | Tách biệt theo responsibility   |
| **Extensibility**     | Khó thêm media type mới  | Dễ thêm media type mới          |
| **Testability**       | Khó test                 | Dễ test từng component          |
| **Maintainability**   | Trung bình               | Tốt hơn                         |

### 3.3. Tính năng

| Tính năng                | Phiên bản cũ   | Phiên bản mới                 |
| ------------------------ | -------------- | ----------------------------- | ---------------------------------- |
| **Image Playback**       | ✅             | ✅ (với Coil)                 |
| **Video Playback**       | ✅ (VideoView) | ✅ (ExoPlayer - tốt hơn)      |
| **PDF Playback**         | ❌             | ✅                            |
| **PPTX Playback**        | ❌             | ⚠️ Chưa implement             |
| **Video Preload**        | ❌             | ✅                            |
| **PDF Auto Page Change** | ❌             | ✅                            |
| **File Download Check**  | ❌             | ✅                            |
| **File Cleanup**         | ❌             | ⚠️ Có code nhưng đang disable |
| **SignalR Socket**       | ✅             | ✅                            | **Giống hệt nhau, không thay đổi** |

---

## 4. ƯU ĐIỂM PHIÊN BẢN MỚI

1. ✅ **Kiến trúc tốt hơn**: MediaRenderer pattern, dễ mở rộng và bảo trì
2. ✅ **Hỗ trợ PDF**: Native PDF renderer, auto page change
3. ✅ **Video player tốt hơn**: ExoPlayer với preload, adaptive bitrate
4. ✅ **Image loading nhẹ hơn**: Coil thay thế Glide
5. ✅ **File download thông minh**: Check file tồn tại trước khi download
6. ✅ **Code organization tốt hơn**: Tách biệt concerns, dễ đọc
7. ✅ **Better error handling**: MediaValidator, MediaErrorHandler
8. ✅ **Memory management**: MediaMemoryManager, PdfCacheManager

---

## 5. NHƯỢC ĐIỂM VÀ HẠN CHẾ

### 5.1. PPTX Support

- ❌ **Chưa implement đầy đủ**: Chỉ có cấu trúc, chưa có renderer
- ⚠️ **Cần thư viện bên ngoài**: Apryse SDK (commercial) hoặc giải pháp khác
- 💡 **Giải pháp đề xuất**:
  - **Option 1**: Convert PPTX → Images (mỗi slide = 1 ảnh)
  - **Option 2**: Convert PPTX → Video (giữ animation)
  - **Option 3**: Dùng Apache POI để extract slides → convert thành images

### 5.2. File Cleanup

- ⚠️ **Đang bị disable**: Function `removeFileIfNotExistMediaList()` bị comment
- ⚠️ **Cần test kỹ**: Tránh xóa nhầm file quan trọng

### 5.3. File Download Check

- ⚠️ **Chỉ check `tenFile`**: Nếu file bị corrupt, vẫn reuse
- 💡 **Cải thiện**: Thêm check file size hoặc checksum

### 5.4. Complexity

- ⚠️ **Tăng độ phức tạp**: Nhiều class hơn, nhưng dễ quản lý hơn

---

## 6. KHUYẾN NGHỊ

### 6.1. PPTX Implementation

1. **Ngắn hạn**: Implement PptxRenderer với giải pháp convert PPTX → Images

   - Dùng Apache POI hoặc thư viện tương tự
   - Extract mỗi slide thành image
   - Lưu vào cache
   - Render như ImageRenderer

2. **Dài hạn**: Nếu cần animation, convert PPTX → Video trên server
   - Server convert PPTX thành video
   - Client download và play như video thông thường

### 6.2. File Management

1. **Enable file cleanup**: Uncomment `removeFileIfNotExistMediaList()`
2. **Thêm logging**: Log file bị xóa để debug
3. **Thêm validation**: Check file size/checksum trước khi reuse

### 6.3. Testing

1. Test PDF playback với nhiều loại PDF
2. Test file download/cleanup logic
3. Test video preload performance
4. Test memory usage với nhiều media

---

## 7. KẾT LUẬN

### 7.1. Tổng kết

Phiên bản mới có nhiều cải tiến đáng kể so với phiên bản cũ:

- ✅ Kiến trúc tốt hơn, dễ mở rộng
- ✅ Hỗ trợ PDF đầy đủ
- ✅ Video player hiện đại hơn
- ✅ Image loading nhẹ hơn
- ✅ File management thông minh hơn

### 7.2. Cần hoàn thiện

- ⚠️ PPTX support (cần implement)
- ⚠️ File cleanup (cần enable và test)
- ⚠️ File validation (cần thêm checksum)

### 7.3. Đánh giá tổng thể

**Phiên bản mới vượt trội hơn phiên bản cũ** về:

- Kiến trúc code
- Tính năng
- Hiệu năng
- Khả năng mở rộng

**Điểm số**: 8.5/10 (trừ điểm do PPTX chưa implement và file cleanup đang disable)

---

## 8. PHỤ LỤC

### 8.1. Cấu trúc thư mục mới

```
media/
├── MediaRenderer.kt (interface)
├── MediaRendererFactory.kt
├── ImageRenderer.kt
├── VideoRenderer.kt
├── PdfRendererWrapper.kt
├── ExoPlayerManager.kt
├── MediaValidator.kt
├── MediaPreloadManager.kt
├── MediaErrorHandler.kt
├── MediaMemoryManager.kt
└── PdfCacheManager.kt

imageloader/
├── IImageLoader.kt (interface)
├── GlideImageLoader.kt (legacy)
├── CoilImageLoader.kt (new)
└── ImageLoaderFactory.kt
```

### 8.2. Flow xử lý PPTX (đề xuất)

```
PPTX File
    ↓
Check file exists? → Yes → Skip download
    ↓ No
Download PPTX
    ↓
Extract slides (Apache POI)
    ↓
Convert each slide → Image
    ↓
Save images to cache
    ↓
Render as ImageRenderer
```

---

**Ngày tạo báo cáo**: $(date)
**Người tạo**: AI Assistant
**Phiên bản**: 1.0
