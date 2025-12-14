# PHÂN TÍCH: LƯU FILE VÀ XÁC ĐỊNH LOẠI FILE ĐỂ RENDER

## 📋 TÓM TẮT

Bạn đúng! Hiện tại hệ thống:
1. ✅ Lấy danh sách media từ API
2. ✅ Tải file về và lưu với tên file
3. ✅ Xác định loại file (Image/Video/PDF)
4. ✅ Render layout tương ứng

---

## 🔍 CHI TIẾT LUỒNG XỬ LÝ

### **1. CẤU TRÚC DỮ LIỆU MEDIA**

#### **Media Model (từ Schedule API)**

```kotlin
class Media {
    var tenFile: String? = ""           // Tên file (ví dụ: "image.jpg", "video.mp4")
    var urlFile: String? = ""           // URL để download (ví dụ: "http://.../image.jpg")
    var mediaType: String? = ""         // Loại media: "video", "image", "pdf", "pptx"
    var loai: Int? = 0                  // Loại (int code)
    var mediaID: Int? = 0               // ID media
    var thoiLuongTrinhChieu: String? = "" // Thời lượng (HH:mm:ss)
    // ... các field khác
}
```

**Ví dụ dữ liệu từ API**:
```json
{
  "TenFile": "presentation.pdf",
  "UrlFile": "http://cms.example.com/media/presentation.pdf",
  "mediaType": "pdf",
  "loai": 3,
  "MediaID": 12345,
  "ThoiLuongTrinhChieu": "00:05:00"
}
```

---

### **2. LUỒNG DOWNLOAD VÀ LƯU FILE**

#### **A. Download trong PlayerView (downloadAllMedia)**

**File**: `PlayerView.kt`

```kotlin
downloadAllMedia(mediaList) {
    for (media in mediaList) {
        val urlDownload = media.urlFile?.replace("\\", "/")
        
        // Download file
        downloadUrlFile(context, urlDownload) { success ->
            if (success) {
                // Lấy local file path sau khi download
                val localFileUri = FileUtils.getUrlFromFile(context, urlDownload)
                
                // Tạo Media mới với local file URI
                val downloadedMedia = Media().apply {
                    urlFile = localFileUri  // ← Cập nhật với local path
                    tenFile = media.tenFile
                    mediaType = media.mediaType
                    // ... copy các field khác
                }
            }
        }
    }
}
```

**Cách lưu file**:
1. Extract filename từ URL: `urlDownload.substringAfterLast("/")`
2. Decode URL encoding: `URLDecoder.decode(filename, "UTF-8")`
3. Lưu vào `AppPreferences.systemPath` với tên file gốc

**Ví dụ**:
- URL: `http://cms.example.com/media/presentation.pdf`
- Filename: `presentation.pdf`
- Lưu tại: `{systemPath}/presentation.pdf`

---

#### **B. Download trong CmsRepo (downLoadMedia)**

**File**: `CmsRepo.kt`

```kotlin
override suspend fun downLoadMedia(mediaInfo: MediaInfo): String? {
    // Download bytes từ API
    val bytes = resfulService.downloadMedia(mediaInfo.mediaId).bytes()
    
    // Lấy tên file từ mediaInfo.mediaName
    val mediaName = mediaInfo.mediaName  // ← Tên file từ API
    
    // Lưu file
    if (isDocumentTree) {
        // DocumentTree (Android 10+)
        val documentFile = DocumentFile.fromTreeUri(context, Uri.parse(systemPath))
        val createFile = documentFile?.createFile(
            mediaInfo.getMineType(),  // MIME type: "image/jpeg", "video/mp4", etc.
            mediaName                  // ← Tên file
        )
        filePath = createFile.uri.toString()
    } else {
        // File system (Android < 10)
        val createFile = File(systemPath, mediaName)  // ← Lưu với tên file
        createFile.createNewFile()
        FileOutputStream(createFile).write(bytes)
        filePath = createFile.toUri().toString()
    }
    
    return filePath
}
```

**Cách lưu file**:
- Tên file: `mediaInfo.mediaName` (từ API, ví dụ: `"presentation.pdf"`)
- Vị trí: `AppPreferences.systemPath`
- Kết quả: `{systemPath}/{mediaName}`

---

### **3. XÁC ĐỊNH LOẠI FILE**

#### **MediaRendererFactory.getMediaType()**

**File**: `MediaRendererFactory.kt`

```kotlin
fun getMediaType(media: Media): MediaType {
    val fileName = media.urlFile?.lowercase() ?: ""  // ← Lấy từ urlFile
    val mediaType = media.mediaType?.lowercase() ?: ""  // ← Lấy từ mediaType
    
    return when {
        // Video
        mediaType == "video" || 
        fileName.endsWith(".mp4") || 
        fileName.endsWith(".avi") || 
        fileName.endsWith(".mov") || 
        fileName.endsWith(".mkv") -> MediaType.VIDEO
        
        // PDF
        mediaType == "pdf" || 
        fileName.endsWith(".pdf") -> MediaType.PDF
        
        // PPTX
        mediaType == "pptx" || 
        mediaType == "ppt" ||
        fileName.endsWith(".pptx") || 
        fileName.endsWith(".ppt") -> MediaType.PPTX
        
        // Image (default)
        else -> MediaType.IMAGE
    }
}
```

**Logic xác định**:
1. **Ưu tiên 1**: `media.mediaType` (từ API)
2. **Ưu tiên 2**: File extension từ `media.urlFile`

**Ví dụ**:
- `mediaType = "pdf"` → `MediaType.PDF`
- `urlFile = "file:///path/video.mp4"` → `MediaType.VIDEO`
- `urlFile = "file:///path/image.jpg"` → `MediaType.IMAGE`

---

### **4. RENDER LAYOUT TƯƠNG ỨNG**

#### **A. Tạo Renderer**

**File**: `MediaRendererFactory.kt`

```kotlin
fun createRenderer(context: Context, media: Media): MediaRenderer {
    val mediaType = getMediaType(media)  // ← Xác định loại
    
    return when (mediaType) {
        MediaType.IMAGE -> ImageRenderer()      // ← Render image
        MediaType.VIDEO -> VideoRenderer(context) // ← Render video
        MediaType.PDF -> PdfRendererWrapper()    // ← Render PDF
        MediaType.PPTX -> ImageRenderer()        // ← Fallback (chưa có PPTX renderer)
    }
}
```

---

#### **B. Render Image**

**File**: `ImageRenderer.kt`

```kotlin
override fun render(container: ViewGroup, media: Media) {
    // 1. Clear container
    container.removeAllViews()
    
    // 2. Tạo ImageView
    val imageView = AppCompatImageView(container.context).apply {
        layoutParams = ViewGroup.LayoutParams(MATCH_PARENT, MATCH_PARENT)
        scaleType = ImageView.ScaleType.CENTER_INSIDE
        setBackgroundColor(Color.WHITE)
    }
    
    // 3. Add ImageView vào container
    container.addView(imageView)
    
    // 4. Load image từ local file
    val filePath = FileUtils.getUrlFromFile(context, media.urlFile ?: "")
    ImageLoaderFactory.coil().loadImage(container, filePath, imageView, ...)
}
```

**Layout**: `AppCompatImageView` (full screen, center inside)

---

#### **C. Render Video**

**File**: `VideoRenderer.kt`

```kotlin
override fun render(container: ViewGroup, media: Media) {
    // 1. Clear container
    container.removeAllViews()
    
    // 2. Tạo ExoPlayerManager
    exoPlayerManager = ExoPlayerManager(context)
    val player = exoPlayerManager!!.createPlayer()
    
    // 3. Tạo PlayerView
    val playerView = PlayerView(context).apply {
        layoutParams = ViewGroup.LayoutParams(MATCH_PARENT, MATCH_PARENT)
        useController = false  // Ẩn controls
    }
    
    // 4. Add PlayerView vào container
    container.addView(playerView)
    exoPlayerManager!!.attachToView(playerView)
    
    // 5. Load và play video từ local file
    val filePath = FileUtils.getUrlFromFile(context, media.urlFile ?: "")
    exoPlayerManager!!.loadVideo(filePath)
    exoPlayerManager!!.play()
}
```

**Layout**: `PlayerView` (ExoPlayer, full screen, no controls)

---

#### **D. Render PDF**

**File**: `PdfRendererWrapper.kt`

```kotlin
override fun render(container: ViewGroup, media: Media) {
    // 1. Clear container
    container.removeAllViews()
    
    // 2. Tạo ImageView để hiển thị PDF pages
    val imageView = AppCompatImageView(container.context).apply {
        layoutParams = ViewGroup.LayoutParams(MATCH_PARENT, MATCH_PARENT)
        scaleType = ImageView.ScaleType.CENTER_INSIDE
        setBackgroundColor(Color.WHITE)
    }
    
    // 3. Add ImageView vào container
    container.addView(imageView)
    
    // 4. Mở PDF từ local file
    val filePath = FileUtils.getUrlFromFile(context, media.urlFile ?: "")
    val file = File(filePath.removePrefix("file://"))
    pdfFileDescriptor = ParcelFileDescriptor.open(file, MODE_READ_ONLY)
    pdfRenderer = PdfRenderer(pdfFileDescriptor!!)
    totalPages = pdfRenderer!!.pageCount
    
    // 5. Bắt đầu auto page change (tự động chuyển trang)
    startAutoPageChange(media)
}

private fun renderPage(pageIndex: Int) {
    // Render một trang PDF thành Bitmap
    val page = pdfRenderer!!.openPage(pageIndex)
    val bitmap = Bitmap.createBitmap(page.width, page.height, Bitmap.Config.ARGB_8888)
    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
    page.close()
    
    // Set Bitmap vào ImageView
    imageView.setImageBitmap(bitmap)
}
```

**Layout**: `AppCompatImageView` (full screen, center inside, auto page change)

---

## 📊 SƠ ĐỒ LUỒNG HOÀN CHỈNH

```
┌─────────────────────────────────────────────────────────────┐
│ 1. LẤY DỮ LIỆU TỪ API                                       │
│    Schedule API → Media {                                   │
│      tenFile: "presentation.pdf"                            │
│      urlFile: "http://.../presentation.pdf"                 │
│      mediaType: "pdf"                                        │
│    }                                                         │
└────────────────────┬────────────────────────────────────────┘
                     │
                     ▼
┌─────────────────────────────────────────────────────────────┐
│ 2. DOWNLOAD FILE                                            │
│    downloadUrlFile(urlFile)                                 │
│    → Extract filename: "presentation.pdf"                   │
│    → Save to: {systemPath}/presentation.pdf                 │
│    → Update media.urlFile = "file://{systemPath}/presentation.pdf" │
└────────────────────┬────────────────────────────────────────┘
                     │
                     ▼
┌─────────────────────────────────────────────────────────────┐
│ 3. XÁC ĐỊNH LOẠI FILE                                       │
│    MediaRendererFactory.getMediaType(media)                 │
│    → Check media.mediaType = "pdf"                          │
│    → Check urlFile.endsWith(".pdf")                         │
│    → Return: MediaType.PDF                                  │
└────────────────────┬────────────────────────────────────────┘
                     │
                     ▼
┌─────────────────────────────────────────────────────────────┐
│ 4. TẠO RENDERER                                             │
│    MediaRendererFactory.createRenderer(context, media)      │
│    → when (mediaType):                                      │
│      PDF → PdfRendererWrapper()                             │
│      VIDEO → VideoRenderer(context)                          │
│      IMAGE → ImageRenderer()                                 │
└────────────────────┬────────────────────────────────────────┘
                     │
                     ▼
┌─────────────────────────────────────────────────────────────┐
│ 5. RENDER LAYOUT                                            │
│    renderer.render(container, media)                        │
│    → Get local file path: FileUtils.getUrlFromFile()        │
│    → Render vào container:                                  │
│      - PDF: ImageView + PdfRenderer (auto page change)      │
│      - VIDEO: PlayerView + ExoPlayer                        │
│      - IMAGE: ImageView + Coil                              │
└─────────────────────────────────────────────────────────────┘
```

---

## 🔑 CÁC ĐIỂM QUAN TRỌNG

### **1. Tên File**

**Nguồn tên file**:
- **Từ API Schedule**: `media.tenFile` (ví dụ: `"presentation.pdf"`)
- **Từ API Media List**: `mediaInfo.mediaName` (ví dụ: `"presentation.pdf"`)
- **Từ URL**: Extract từ `urlFile.substringAfterLast("/")`

**Lưu file**:
- Tên file giữ nguyên từ API/URL (không đổi tên)
- Lưu tại: `{systemPath}/{filename}`
- Ví dụ: `{systemPath}/presentation.pdf`

---

### **2. Xác Định Loại File**

**Cách 1: Từ `media.mediaType`** (từ API)
- `"video"` → Video
- `"image"` → Image
- `"pdf"` → PDF
- `"pptx"` → PPTX

**Cách 2: Từ File Extension** (từ `urlFile`)
- `.mp4`, `.avi`, `.mov`, `.mkv` → Video
- `.pdf` → PDF
- `.pptx`, `.ppt` → PPTX
- `.jpg`, `.png`, `.gif`, etc. → Image

**Ưu tiên**: `mediaType` > File extension

---

### **3. Render Layout**

**Image**:
- Layout: `AppCompatImageView` (full screen)
- Loader: Coil Image Loader
- File: Local file path

**Video**:
- Layout: `PlayerView` (ExoPlayer, full screen, no controls)
- Player: ExoPlayer (Media3)
- File: Local file path

**PDF**:
- Layout: `AppCompatImageView` (full screen)
- Renderer: Android PdfRenderer (native)
- Auto page change: Tự động chuyển trang theo `thoiLuongTrinhChieu`
- File: Local file path

---

## ✅ KẾT LUẬN

**Luồng hoàn chỉnh**:
1. ✅ Lấy danh sách media từ API (có `tenFile`, `urlFile`, `mediaType`)
2. ✅ Download file về và lưu với tên file gốc
3. ✅ Xác định loại file từ `mediaType` hoặc file extension
4. ✅ Tạo renderer phù hợp (Image/Video/PDF)
5. ✅ Render layout tương ứng vào container

**Điểm mạnh**:
- ✅ Giữ nguyên tên file từ API
- ✅ Xác định loại file chính xác (2 cách: `mediaType` + extension)
- ✅ Render layout phù hợp cho từng loại

**Có thể cải thiện**:
- ⚠️ Nếu `mediaType` không đúng, dựa vào extension (đã có)
- ⚠️ Nếu file extension không có, dựa vào `mediaType` (đã có)
- ⚠️ Nếu cả 2 đều không có → fallback về Image (đã có)

