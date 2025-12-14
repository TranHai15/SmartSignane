# PHÂN TÍCH DỮ LIỆU SERVER VÀ KẾ HOẠCH CẢI THIỆN

## 📊 PHÂN TÍCH DỮ LIỆU TỪ SERVER

### **Dữ liệu mẫu từ API**:

```json
{
  "LichPhat": [
    {
      "LichPhatID": 7145,
      "TenLichPhat": "pdf",
      "DanhSachMedia": [
        {
          "MediaID": 9685,
          "TenFile": "14839_2025-12-10-160646_Tài_liệu_hướng_dẫn_sử_dụng_GO_SMARTSIGNAGE.pdf",
          "Loai": 3,
          "mediaType": "unknown", // ⚠️ VẤN ĐỀ: PDF nhưng mediaType = "unknown"
          "ThoiLuongTrinhChieu": "00:01:00",
          "UrlFile": "https://unittest.gosol.com.vn\\\\UploadFiles\\14839_2025-12-10-160646_Tài_liệu_hướng_dẫn_sử_dụng_GO_SMARTSIGNAGE.pdf"
        },
        {
          "MediaID": 9686,
          "TenFile": "14839_2025-12-14-101443_videoplayback.mp4",
          "Loai": 2,
          "mediaType": "video", // ✅ ĐÚNG
          "ThoiLuongTrinhChieu": "00:06:06",
          "UrlFile": "https://unittest.gosol.com.vn\\\\UploadFiles\\14839_2025-12-14-101443_videoplayback.mp4"
        },
        {
          "MediaID": 9680,
          "TenFile": "14839_2025-12-03-165323_Screenshot 2025-11-29 223618.png",
          "Loai": 1,
          "mediaType": "image", // ✅ ĐÚNG
          "ThoiLuongTrinhChieu": "00:01:00",
          "UrlFile": "https://unittest.gosol.com.vn\\\\UploadFiles\\14839_2025-12-03-165323_Screenshot 2025-11-29 223618.png"
        },
        {
          "MediaID": 9681,
          "TenFile": "14839_2025-12-03-165506_Screenshot 2025-11-29 191519.png",
          "Loai": 1,
          "mediaType": "image", // ✅ ĐÚNG
          "ThoiLuongTrinhChieu": "00:01:00",
          "UrlFile": "https://unittest.gosol.com.vn\\\\UploadFiles\\14839_2025-12-03-165506_Screenshot 2025-11-29 191519.png"
        },
        {
          "MediaID": 9684,
          "TenFile": "14839_2025-12-10-100609_Bài 1_Thành phần nguyên tử.pdf",
          "Loai": 3,
          "mediaType": "unknown", // ⚠️ VẤN ĐỀ: PDF nhưng mediaType = "unknown"
          "ThoiLuongTrinhChieu": "00:01:00",
          "UrlFile": "https://unittest.gosol.com.vn\\\\UploadFiles\\14839_2025-12-10-100609_Bài 1_Thành phần nguyên tử.pdf"
        }
      ]
    }
  ]
}
```

---

## 🔍 PHÂN TÍCH CHI TIẾT

### **1. Cấu trúc dữ liệu**

| Field                 | Mô tả                   | Ví dụ                                                                      |
| --------------------- | ----------------------- | -------------------------------------------------------------------------- |
| `MediaID`             | ID media                | `9685`                                                                     |
| `TenFile`             | Tên file (có extension) | `"14839_2025-12-10-160646_Tài_liệu_hướng_dẫn_sử_dụng_GO_SMARTSIGNAGE.pdf"` |
| `Loai`                | Loại media (int code)   | `1` = Image, `2` = Video, `3` = PDF                                        |
| `mediaType`           | Loại media (string)     | `"image"`, `"video"`, `"pdf"`, `"unknown"`                                 |
| `ThoiLuongTrinhChieu` | Thời lượng trình chiếu  | `"00:01:00"` (HH:mm:ss)                                                    |
| `UrlFile`             | URL để download         | `"https://unittest.gosol.com.vn\\\\UploadFiles\\..."`                      |
| `ThuTu`               | Thứ tự trong schedule   | `1, 2, 3, 4, 5`                                                            |

---

### **2. Mapping Loai (int) → MediaType**

| Loai | Mô tả                     | mediaType thường gặp        |
| ---- | ------------------------- | --------------------------- |
| `1`  | Image                     | `"image"`                   |
| `2`  | Video                     | `"video"`                   |
| `3`  | PDF                       | `"pdf"` hoặc `"unknown"` ⚠️ |
| `?`  | PPTX (chưa có trong data) | `"pptx"` hoặc `"ppt"`       |

---

### **3. VẤN ĐỀ PHÁT HIỆN**

#### **Vấn đề 1: mediaType = "unknown" cho PDF**

**Trường hợp**:

- Media 1: `TenFile = "...pdf"`, `Loai = 3`, `mediaType = "unknown"`
- Media 5: `TenFile = "...pdf"`, `Loai = 3`, `mediaType = "unknown"`

**Nguyên nhân**: Server không set `mediaType` đúng cho PDF

**Giải pháp**: Cần fallback logic:

1. Check `mediaType` (nếu có và != "unknown")
2. Check `Loai` (int code)
3. Check file extension từ `TenFile` hoặc `UrlFile`

---

#### **Vấn đề 2: URL có backslash**

**Trường hợp**:

```
"UrlFile": "https://unittest.gosol.com.vn\\\\UploadFiles\\14839_2025-12-10-160646_Tài_liệu_hướng_dẫn_sử_dụng_GO_SMARTSIGNAGE.pdf"
```

**Vấn đề**:

- Có `\\\\` (double backslash) và `\` (single backslash)
- Cần normalize thành `/` (forward slash)

**Giải pháp**: Đã có trong code (`urlFile?.replace("\\", "/")`)

---

#### **Vấn đề 3: Tên file có ký tự đặc biệt**

**Trường hợp**:

```
"TenFile": "14839_2025-12-10-160646_Tài_liệu_hướng_dẫn_sử_dụng_GO_SMARTSIGNAGE.pdf"
```

**Vấn đề**:

- Có ký tự tiếng Việt (dấu)
- Có thể bị encode trong URL

**Giải pháp**: Đã có URL decode trong `FileUtils.getUrlFromFile()`

---

## 🎯 KẾ HOẠCH CẢI THIỆN

### **1. Cải thiện logic xác định MediaType**

#### **A. Thêm check `Loai` (int code)**

**File**: `MediaRendererFactory.kt`

**Logic mới**:

```kotlin
fun getMediaType(media: Media): MediaType {
    val fileName = media.urlFile?.lowercase() ?: media.tenFile?.lowercase() ?: ""
    val mediaType = media.mediaType?.lowercase() ?: ""
    val loai = media.loai ?: 0

    return when {
        // ✅ Ưu tiên 1: Check Loai (int code) - CHÍNH XÁC NHẤT
        loai == 1 -> MediaType.IMAGE
        loai == 2 -> MediaType.VIDEO
        loai == 3 -> MediaType.PDF
        loai == 4 -> MediaType.PPTX  // Giả định

        // ✅ Ưu tiên 2: Check mediaType (nếu != "unknown")
        mediaType == "video" -> MediaType.VIDEO
        mediaType == "image" -> MediaType.IMAGE
        mediaType == "pdf" -> MediaType.PDF
        mediaType == "pptx" || mediaType == "ppt" -> MediaType.PPTX

        // ✅ Ưu tiên 3: Check file extension từ TenFile hoặc UrlFile
        fileName.endsWith(".mp4") ||
        fileName.endsWith(".avi") ||
        fileName.endsWith(".mov") ||
        fileName.endsWith(".mkv") -> MediaType.VIDEO

        fileName.endsWith(".pdf") -> MediaType.PDF

        fileName.endsWith(".pptx") ||
        fileName.endsWith(".ppt") -> MediaType.PPTX

        // ✅ Fallback: Image (default)
        else -> MediaType.IMAGE
    }
}
```

**Thứ tự ưu tiên**:

1. **Loai** (int code) - CHÍNH XÁC NHẤT
2. **mediaType** (nếu != "unknown")
3. **File extension** (từ TenFile hoặc UrlFile)
4. **Default**: Image

---

#### **B. Thêm helper function để extract file extension**

**File**: `MediaRendererFactory.kt`

```kotlin
/**
 * Extract file extension từ TenFile hoặc UrlFile
 */
private fun getFileExtension(media: Media): String {
    val tenFile = media.tenFile?.lowercase() ?: ""
    val urlFile = media.urlFile?.lowercase() ?: ""

    // Ưu tiên TenFile (chính xác hơn)
    val fileName = if (tenFile.isNotBlank()) {
        tenFile
    } else {
        urlFile.substringAfterLast("/")
    }

    return fileName.substringAfterLast(".", "")
}
```

---

### **2. Cải thiện xử lý URL**

#### **A. Normalize URL trong Media model**

**File**: `ScheduleV2Response.kt` hoặc converter

```kotlin
// Khi parse JSON → Media
class Media {
    @SerializedName("UrlFile")
    @Expose
    var urlFile: String? = ""
        set(value) {
            // Normalize URL: replace backslash với forward slash
            field = value?.replace("\\", "/")
        }
}
```

---

#### **B. Validate và normalize trong FileUtils**

**File**: `FileUtils.kt`

```kotlin
fun downloadUrlFile(context: Context, url: String, onComplete: (Boolean) -> Unit) {
    // Normalize URL: replace backslash với forward slash
    val normalizedUrl = url.replace("\\", "/")

    // Extract filename
    var filename = normalizedUrl.substringAfterLast("/")

    // Decode URL encoding
    try {
        filename = java.net.URLDecoder.decode(filename, "UTF-8")
    } catch (e: Exception) {
        Log.w("FileUtils", "Failed to decode filename: $filename", e)
    }

    // Download...
}
```

---

### **3. Cải thiện tính toán thời lượng**

#### **A. Parse ThoiLuongTrinhChieu (HH:mm:ss)**

**File**: `InfiniteLoopController.kt`

```kotlin
/**
 * Convert duration string (HH:mm:ss) sang milliseconds
 */
private fun getDuration(media: Media): Long {
    val durationStr = media.thoiLuongTrinhChieu ?: "00:01:00"

    try {
        val parts = durationStr.split(":")
        if (parts.size == 3) {
            val hours = parts[0].toIntOrNull() ?: 0
            val minutes = parts[1].toIntOrNull() ?: 0
            val seconds = parts[2].toIntOrNull() ?: 0

            return (hours * 3600L + minutes * 60L + seconds) * 1000L
        }
    } catch (e: Exception) {
        Log.e(TAG, "Error parsing duration: $durationStr", e)
    }

    // Default: 1 phút
    return 60000L
}
```

**Ví dụ**:

- `"00:01:00"` → `60000ms` (1 phút)
- `"00:06:06"` → `366000ms` (6 phút 6 giây)
- `"00:10:06"` → `606000ms` (10 phút 6 giây)

---

#### **B. Tính tổng thời lượng schedule**

**File**: `MainViewModel.kt` hoặc `PlayScheduleInfo.kt`

```kotlin
/**
 * Tính tổng thời lượng của schedule
 */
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
    return 60000L // Default 1 phút
}
```

---

### **4. Cải thiện xử lý PDF với mediaType = "unknown"**

#### **A. Validate PDF trước khi render**

**File**: `MediaValidator.kt`

```kotlin
fun validateMedia(context: Context, media: Media): ValidationResult {
    // Check file exists
    val filePath = FileUtils.getUrlFromFile(context, media.urlFile ?: "")
    if (filePath.isBlank()) {
        return ValidationResult(false, "File not found: ${media.urlFile}")
    }

    // Check media type
    val mediaType = MediaRendererFactory.getMediaType(media)

    // Special check for PDF
    if (mediaType == MediaRendererFactory.MediaType.PDF) {
        // Validate PDF file
        try {
            val file = File(filePath.removePrefix("file://"))
            if (!file.exists() || !file.canRead()) {
                return ValidationResult(false, "PDF file not accessible: ${file.absolutePath}")
            }

            // Try to open PDF
            val pdfFileDescriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            val pdfRenderer = PdfRenderer(pdfFileDescriptor)
            val pageCount = pdfRenderer.pageCount

            if (pageCount <= 0) {
                pdfRenderer.close()
                pdfFileDescriptor.close()
                return ValidationResult(false, "PDF has no pages")
            }

            pdfRenderer.close()
            pdfFileDescriptor.close()
        } catch (e: Exception) {
            return ValidationResult(false, "Invalid PDF file: ${e.message}")
        }
    }

    return ValidationResult(true, "")
}
```

---

## 📋 CHECKLIST CẢI THIỆN

### **Priority 1: Critical (Phải làm ngay)**

- [ ] **1.1. Cải thiện `getMediaType()` để check `Loai` trước**

  - File: `MediaRendererFactory.kt`
  - Thêm check `Loai` (int code) làm ưu tiên 1
  - Fallback: `mediaType` → file extension → default

- [ ] **1.2. Normalize URL trong Media model**

  - File: `ScheduleV2Response.kt`
  - Replace backslash với forward slash khi set `urlFile`

- [ ] **1.3. Validate PDF với mediaType = "unknown"**
  - File: `MediaValidator.kt`
  - Check file extension và `Loai` để xác định PDF

---

### **Priority 2: Important (Nên làm)**

- [ ] **2.1. Cải thiện parse duration**

  - File: `InfiniteLoopController.kt`
  - Parse `ThoiLuongTrinhChieu` (HH:mm:ss) chính xác

- [ ] **2.2. Tính tổng thời lượng schedule**

  - File: `MainViewModel.kt` hoặc `PlayScheduleInfo.kt`
  - Tính tổng thời lượng để hiển thị

- [ ] **2.3. Logging chi tiết**
  - Log `Loai`, `cc`, file extension khi xác định MediaType
  - Log duration parse để debug

---

### **Priority 3: Nice to have (Có thể làm sau)**

- [ ] **3.1. Cache MediaType sau khi xác định**

  - Tránh tính toán lại nhiều lần

- [ ] **3.2. Support PPTX (khi có)**

  - Thêm `Loai = 4` cho PPTX
  - Implement PPTX renderer

- [ ] **3.3. Error handling tốt hơn**
  - Hiển thị lỗi rõ ràng khi không xác định được loại file

---

## 🔧 CODE IMPLEMENTATION

### **1. Cải thiện MediaRendererFactory.getMediaType()**

```kotlin
object MediaRendererFactory {

    fun getMediaType(media: Media): MediaType {
        val fileName = getFileName(media)?.lowercase() ?: ""
        val mediaType = media.mediaType?.lowercase() ?: ""
        val loai = media.loai ?: 0

        Log.d("MediaRendererFactory", "Determining media type:")
        Log.d("MediaRendererFactory", "  - Loai: $loai")
        Log.d("MediaRendererFactory", "  - mediaType: $mediaType")
        Log.d("MediaRendererFactory", "  - fileName: $fileName")

        return when {
            // ✅ Ưu tiên 1: Loai (int code) - CHÍNH XÁC NHẤT
            loai == 1 -> {
                Log.d("MediaRendererFactory", "  → Determined: IMAGE (from Loai=1)")
                MediaType.IMAGE
            }
            loai == 2 -> {
                Log.d("MediaRendererFactory", "  → Determined: VIDEO (from Loai=2)")
                MediaType.VIDEO
            }
            loai == 3 -> {
                Log.d("MediaRendererFactory", "  → Determined: PDF (from Loai=3)")
                MediaType.PDF
            }
            loai == 4 -> {
                Log.d("MediaRendererFactory", "  → Determined: PPTX (from Loai=4)")
                MediaType.PPTX
            }

            // ✅ Ưu tiên 2: mediaType (nếu != "unknown")
            mediaType == "video" -> {
                Log.d("MediaRendererFactory", "  → Determined: VIDEO (from mediaType)")
                MediaType.VIDEO
            }
            mediaType == "image" -> {
                Log.d("MediaRendererFactory", "  → Determined: IMAGE (from mediaType)")
                MediaType.IMAGE
            }
            mediaType == "pdf" -> {
                Log.d("MediaRendererFactory", "  → Determined: PDF (from mediaType)")
                MediaType.PDF
            }
            mediaType == "pptx" || mediaType == "ppt" -> {
                Log.d("MediaRendererFactory", "  → Determined: PPTX (from mediaType)")
                MediaType.PPTX
            }

            // ✅ Ưu tiên 3: File extension
            fileName.endsWith(".mp4") ||
            fileName.endsWith(".avi") ||
            fileName.endsWith(".mov") ||
            fileName.endsWith(".mkv") -> {
                Log.d("MediaRendererFactory", "  → Determined: VIDEO (from extension)")
                MediaType.VIDEO
            }

            fileName.endsWith(".pdf") -> {
                Log.d("MediaRendererFactory", "  → Determined: PDF (from extension)")
                MediaType.PDF
            }

            fileName.endsWith(".pptx") ||
            fileName.endsWith(".ppt") -> {
                Log.d("MediaRendererFactory", "  → Determined: PPTX (from extension)")
                MediaType.PPTX
            }

            // ✅ Fallback: Image (default)
            else -> {
                Log.w("MediaRendererFactory", "  → Determined: IMAGE (default fallback)")
                MediaType.IMAGE
            }
        }
    }

    /**
     * Get file name từ TenFile hoặc UrlFile
     */
    private fun getFileName(media: Media): String? {
        // Ưu tiên TenFile (chính xác hơn)
        if (!media.tenFile.isNullOrBlank()) {
            return media.tenFile
        }

        // Fallback: Extract từ UrlFile
        val urlFile = media.urlFile ?: return null
        return urlFile.substringAfterLast("/")
    }

    enum class MediaType {
        IMAGE, VIDEO, PDF, PPTX
    }
}
```

---

## ✅ KẾT LUẬN

**Vấn đề chính**:

1. ⚠️ PDF có `mediaType = "unknown"` → Cần check `Loai` hoặc file extension
2. ⚠️ URL có backslash → Cần normalize
3. ⚠️ Tên file có ký tự đặc biệt → Cần URL decode

**Giải pháp**:

1. ✅ Check `Loai` (int code) làm ưu tiên 1
2. ✅ Normalize URL (replace backslash)
3. ✅ Fallback: file extension nếu `mediaType = "unknown"`
4. ✅ Parse duration chính xác (HH:mm:ss)

**Kế hoạch**:

- Priority 1: Cải thiện `getMediaType()` và normalize URL
- Priority 2: Cải thiện parse duration và logging
- Priority 3: Cache và error handling
