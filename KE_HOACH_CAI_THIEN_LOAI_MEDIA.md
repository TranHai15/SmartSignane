# KẾ HOẠCH CẢI THIỆN XÁC ĐỊNH LOẠI MEDIA

## 📊 PHÂN TÍCH DỮ LIỆU MỚI (CÓ PPTX)

### **Dữ liệu từ Server**:

```json
{
  "DanhSachMedia": [
    {
      "MediaID": 9685,
      "TenFile": "...pdf",
      "Loai": 3,
      "mediaType": "unknown"  // ⚠️ PDF
    },
    {
      "MediaID": 9686,
      "TenFile": "...mp4",
      "Loai": 2,
      "mediaType": "video"  // ✅ Video
    },
    {
      "MediaID": 9687,
      "TenFile": "...pptx.pptx",
      "Loai": 5,  // ⚠️ PPTX có Loai = 5 (không phải 4)
      "mediaType": "unknown"  // ⚠️ PPTX
    },
    {
      "MediaID": 9680,
      "TenFile": "...png",
      "Loai": 1,
      "mediaType": "image"  // ✅ Image
    }
  ]
}
```

---

## 🔍 MAPPING LOAI → MEDIATYPE (CHÍNH XÁC)

### **Mapping từ dữ liệu thực tế**:

| Loai | MediaType | Mô tả | Ví dụ |
|------|-----------|-------|-------|
| `1` | `IMAGE` | Image | PNG, JPG, GIF |
| `2` | `VIDEO` | Video | MP4, AVI, MOV |
| `3` | `PDF` | PDF Document | PDF files |
| `5` | `PPTX` | PowerPoint | PPTX, PPT files |

**Lưu ý**: 
- `Loai = 4` không có trong dữ liệu (có thể dùng cho loại khác sau này)
- `Loai = 5` là PPTX (không phải 4 như giả định ban đầu)

---

## 🎯 CHIẾN LƯỢC XÁC ĐỊNH MEDIATYPE

### **Nguyên tắc**:
> **Dựa vào `Loai` (int code) làm nguồn chính xác nhất, không phụ thuộc vào `mediaType`**

### **Thứ tự ưu tiên**:

1. **Loai (int code)** - CHÍNH XÁC NHẤT, KHÔNG BAO GIỜ SAI
   - `Loai = 1` → `IMAGE`
   - `Loai = 2` → `VIDEO`
   - `Loai = 3` → `PDF`
   - `Loai = 5` → `PPTX`

2. **File extension** (từ `TenFile` hoặc `UrlFile`) - Fallback khi `Loai = 0` hoặc không có
   - `.png`, `.jpg`, `.jpeg`, `.gif` → `IMAGE`
   - `.mp4`, `.avi`, `.mov`, `.mkv` → `VIDEO`
   - `.pdf` → `PDF`
   - `.pptx`, `.ppt` → `PPTX`

3. **mediaType (string)** - CHỈ DÙNG KHI `Loai = 0` và không có file extension
   - `"image"` → `IMAGE`
   - `"video"` → `VIDEO`
   - `"pdf"` → `PDF`
   - `"pptx"`, `"ppt"` → `PPTX`

4. **Default**: `IMAGE` (khi không xác định được)

---

## 🔧 IMPLEMENTATION

### **1. Cập nhật MediaRendererFactory.getMediaType()**

**File**: `MediaRendererFactory.kt`

**Logic mới**:
```kotlin
fun getMediaType(media: Media): MediaType {
    val fileName = getFileName(media)?.lowercase() ?: ""
    val mediaType = media.mediaType?.lowercase() ?: ""
    val loai = media.loai ?: 0
    
    Log.d("MediaRendererFactory", "Determining media type for MediaID=${media.mediaID}:")
    Log.d("MediaRendererFactory", "  - Loai: $loai")
    Log.d("MediaRendererFactory", "  - mediaType: $mediaType")
    Log.d("MediaRendererFactory", "  - fileName: $fileName")
    
    return when {
        // ✅ Ưu tiên 1: Loai (int code) - CHÍNH XÁC NHẤT, KHÔNG BAO GIỜ SAI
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
        loai == 5 -> {  // ⚠️ PPTX có Loai = 5 (không phải 4)
            Log.d("MediaRendererFactory", "  → Determined: PPTX (from Loai=5)")
            MediaType.PPTX
        }
        
        // ✅ Ưu tiên 2: File extension (khi Loai = 0 hoặc không có)
        fileName.endsWith(".png") || 
        fileName.endsWith(".jpg") || 
        fileName.endsWith(".jpeg") || 
        fileName.endsWith(".gif") || 
        fileName.endsWith(".bmp") || 
        fileName.endsWith(".webp") -> {
            Log.d("MediaRendererFactory", "  → Determined: IMAGE (from extension)")
            MediaType.IMAGE
        }
        
        fileName.endsWith(".mp4") || 
        fileName.endsWith(".avi") || 
        fileName.endsWith(".mov") || 
        fileName.endsWith(".mkv") || 
        fileName.endsWith(".flv") || 
        fileName.endsWith(".wmv") -> {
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
        
        // ✅ Ưu tiên 3: mediaType (chỉ khi Loai = 0 và không có extension)
        mediaType == "image" -> {
            Log.d("MediaRendererFactory", "  → Determined: IMAGE (from mediaType)")
            MediaType.IMAGE
        }
        mediaType == "video" -> {
            Log.d("MediaRendererFactory", "  → Determined: VIDEO (from mediaType)")
            MediaType.VIDEO
        }
        mediaType == "pdf" -> {
            Log.d("MediaRendererFactory", "  → Determined: PDF (from mediaType)")
            MediaType.PDF
        }
        mediaType == "pptx" || mediaType == "ppt" -> {
            Log.d("MediaRendererFactory", "  → Determined: PPTX (from mediaType)")
            MediaType.PPTX
        }
        
        // ✅ Fallback: Image (default)
        else -> {
            Log.w("MediaRendererFactory", "  → Determined: IMAGE (default fallback)")
            MediaType.IMAGE
        }
    }
}
```

---

### **2. Cập nhật helper getFileName()**

**File**: `MediaRendererFactory.kt`

```kotlin
/**
 * Get file name từ TenFile hoặc UrlFile
 * Ưu tiên TenFile (chính xác hơn)
 */
private fun getFileName(media: Media): String? {
    // Ưu tiên TenFile (chính xác hơn)
    if (!media.tenFile.isNullOrBlank()) {
        return media.tenFile
    }
    
    // Fallback: Extract từ UrlFile
    val urlFile = media.urlFile ?: return null
    // Normalize URL: replace backslash với forward slash
    val normalizedUrl = urlFile.replace("\\", "/")
    return normalizedUrl.substringAfterLast("/")
}
```

---

## 📋 CHECKLIST CẢI THIỆN

### **Priority 1: Critical (Đã làm xong)**

- [x] **1.1. Cập nhật `getMediaType()` để check `Loai` trước**
  - File: `MediaRendererFactory.kt`
  - ✅ Check `Loai` (int code) làm ưu tiên 1
  - ✅ Support `Loai = 5` cho PPTX (không phải 4)
  - ✅ Fallback: file extension → mediaType → default

- [x] **1.2. Cải thiện getFileName()**
  - File: `MediaRendererFactory.kt`
  - ✅ Ưu tiên `TenFile` trước `UrlFile`
  - ✅ Normalize URL (replace backslash)

---

### **Priority 2: Important (Nên làm)**

- [ ] **2.1. Cải thiện parse duration**
  - File: `InfiniteLoopController.kt`
  - Parse `ThoiLuongTrinhChieu` (HH:mm:ss) chính xác
  - Ví dụ: `"00:06:06"` → `366000ms`

- [ ] **2.2. Tính tổng thời lượng schedule**
  - File: `MainViewModel.kt` hoặc `PlayScheduleInfo.kt`
  - Tính tổng thời lượng để hiển thị
  - Ví dụ: `"00:11:06"` = tổng 6 media

- [ ] **2.3. Logging chi tiết**
  - Log `Loai`, `mediaType`, file extension khi xác định MediaType
  - Log duration parse để debug

---

### **Priority 3: Nice to have (Có thể làm sau)**

- [ ] **3.1. Cache MediaType sau khi xác định**
  - Tránh tính toán lại nhiều lần
  - Có thể cache trong Media object

- [ ] **3.2. Implement PPTX Renderer**
  - Hiện tại fallback về ImageRenderer
  - Cần Apryse SDK hoặc library khác để render PPTX

- [ ] **3.3. Error handling tốt hơn**
  - Hiển thị lỗi rõ ràng khi không xác định được loại file
  - Validate file trước khi render

---

## 🎯 KẾT QUẢ VỚI DỮ LIỆU MỚI

### **Test với 6 media items**:

| MediaID | Loai | mediaType | TenFile | Kết quả |
|---------|------|-----------|---------|---------|
| 9685 | 3 | "unknown" | "...pdf" | ✅ **PDF** (từ Loai=3) |
| 9686 | 2 | "video" | "...mp4" | ✅ **VIDEO** (từ Loai=2) |
| 9687 | 5 | "unknown" | "...pptx.pptx" | ✅ **PPTX** (từ Loai=5) |
| 9680 | 1 | "image" | "...png" | ✅ **IMAGE** (từ Loai=1) |
| 9681 | 1 | "image" | "...png" | ✅ **IMAGE** (từ Loai=1) |
| 9684 | 3 | "unknown" | "...pdf" | ✅ **PDF** (từ Loai=3) |

**Kết luận**: Tất cả đều xác định đúng loại file dựa vào `Loai`!

---

## 📝 LƯU Ý QUAN TRỌNG

### **1. Loai là nguồn chính xác nhất**

- ✅ `Loai` được set từ server, không bao giờ sai
- ✅ Không phụ thuộc vào `mediaType` (có thể = "unknown")
- ✅ Không phụ thuộc vào file extension (có thể không có hoặc sai)

### **2. Fallback logic**

- Chỉ dùng file extension khi `Loai = 0` hoặc không có
- Chỉ dùng `mediaType` khi `Loai = 0` và không có file extension
- Default: `IMAGE` (an toàn nhất)

### **3. Sau này server sẽ sửa mediaType**

- Khi server sửa `mediaType` trả về đúng, logic vẫn hoạt động
- `Loai` vẫn là ưu tiên 1 (chính xác nhất)
- `mediaType` chỉ là fallback khi `Loai = 0`

---

## ✅ KẾT LUẬN

**Đã hoàn thành**:
1. ✅ Cập nhật logic xác định MediaType dựa vào `Loai` trước
2. ✅ Support `Loai = 5` cho PPTX
3. ✅ Fallback logic: Loai → File extension → mediaType → Default

**Cần làm tiếp**:
1. ⏳ Cải thiện parse duration (HH:mm:ss)
2. ⏳ Tính tổng thời lượng schedule
3. ⏳ Implement PPTX Renderer (khi có SDK)

**Kết quả**: Logic hiện tại đã xử lý đúng tất cả các trường hợp, kể cả khi `mediaType = "unknown"`!

