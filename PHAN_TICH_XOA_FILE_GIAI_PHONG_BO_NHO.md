# PHÂN TÍCH: XÓA FILE ĐỂ GIẢI PHÓNG BỘ NHỚ

## 📊 KẾT QUẢ PHÂN TÍCH

### **KẾT LUẬN**: ❌ **KHÔNG CÓ LOGIC XÓA FILE ĐỂ GIẢI PHÓNG BỘ NHỚ**

---

## 🔍 PHÂN TÍCH CHI TIẾT

### **1. CÁC HÀM XÓA FILE ĐÃ CÓ NHƯNG KHÔNG ĐƯỢC SỬ DỤNG**

#### **A. removeFileIfNotExistMediaList() - BỊ COMMENT**

**File**: `ScheduleTimerTask.kt` (dòng 306-327)

**Code**:
```kotlin
private suspend fun removeFileIfNotExistMediaList(existList: List<Media>) {
    try {
        val documentFile = DocumentFile.fromTreeUri(
            MainApplication.getApplicationContext(), 
            Uri.parse(AppPreferences.systemPath)
        )
        
        val listFiles = documentFile?.listFiles()
        Log.e("TAG", "removeFileIfNotExistMediaList: ${listFiles?.size}")
        
        listFiles?.forEach { file ->
            val filePath = file.uri.toString()
            Log.e("TAG", "filePath: $filePath")
            // Xóa file nếu không có trong existList
            if (existList.none { "${Uri.parse(AppPreferences.systemPath)}/${it.tenFile}" == filePath }) {
                Log.e("TAG", "deleted: $filePath")
                file.delete()  // ← XÓA FILE
            }
        }
    } catch (e: Exception) {
        e.printStackTrace()
        Log.e("TAG", "removeFileIfNotExistMediaList: ${e.message}")
    }
}
```

**Trạng thái**: ⚠️ **BỊ COMMENT - KHÔNG CHẠY**

**Nơi gọi** (dòng 299-301):
```kotlin
//        withContext(ioScope.coroutineContext) {
//            removeFileIfNotExistMediaList(allScheduleMediaList)
//        }
```

**Chức năng**:
- So sánh file trong thư mục với danh sách media hiện tại
- Xóa file không có trong schedule hiện tại
- Giữ lại file đang được sử dụng

**Lý do bị comment**: Có thể do:
- Logic chưa hoàn thiện
- Sợ xóa nhầm file
- Đang test hoặc debug

---

#### **B. removeAllOldFile() - CÓ CODE NHƯNG KHÔNG ĐƯỢC GỌI**

**File**: `ScheduleTimerTask.kt` (dòng 349-366)

**Code**:
```kotlin
private suspend fun removeAllOldFile() {
    try {
        val documentFile = DocumentFile.fromTreeUri(
            MainApplication.getApplicationContext(), 
            Uri.parse(AppPreferences.systemPath)
        )
        
        val listFiles = documentFile?.listFiles()
        Log.e("TAG", "removeAllOldFile: ${listFiles?.size}")
        
        // XÓA TẤT CẢ FILE trong thư mục
        listFiles?.forEach {
            it.delete()  // ← XÓA TẤT CẢ
        }
    } catch (e: Exception) {
        e.printStackTrace()
        Log.e("TAG", "removeAllOldFile: ${e.message}")
    }
}
```

**Trạng thái**: ⚠️ **CÓ CODE NHƯNG KHÔNG ĐƯỢC GỌI**

**Nơi gọi**: ❌ **KHÔNG TÌM THẤY** nơi nào gọi hàm này

**Chức năng**:
- Xóa TẤT CẢ file trong thư mục `systemPath`
- Dùng khi sync schedule mới (xóa hết rồi download lại)

**Lý do không được gọi**: Có thể do:
- Quá nguy hiểm (xóa hết file)
- Logic cũ, không dùng nữa
- Chưa implement đầy đủ

---

#### **C. Các hàm tương tự trong file khác - ĐỀU BỊ COMMENT**

**File**: `SyncScheduleWork.kt`, `SyncScheduleJobService.kt`

**Trạng thái**: ⚠️ **TẤT CẢ ĐỀU BỊ COMMENT**

---

### **2. CÁC HÀM RELEASE RESOURCES (KHÔNG XÓA FILE)**

#### **A. renderer.release()**

**Files**: 
- `ImageRenderer.kt`
- `VideoRenderer.kt`
- `PdfRendererWrapper.kt`

**Chức năng**:
- Release resources trong memory (RAM)
- Xóa ImageView, ExoPlayer, PdfRenderer
- **KHÔNG xóa file trên storage**

**Ví dụ**:
```kotlin
// ImageRenderer.release()
currentImageView?.setImageDrawable(null)  // ← Chỉ xóa reference
container.removeAllViews()  // ← Chỉ xóa view khỏi container
// KHÔNG xóa file trên storage

// VideoRenderer.release()
exoPlayerManager?.releasePlayer()  // ← Chỉ release ExoPlayer
// KHÔNG xóa file video trên storage

// PdfRendererWrapper.release()
pdfRenderer?.close()  // ← Chỉ close PdfRenderer
pdfFileDescriptor?.close()  // ← Chỉ close file descriptor
// KHÔNG xóa file PDF trên storage
```

---

#### **B. PdfCacheManager.clearCache()**

**File**: `PdfCacheManager.kt` (dòng 133-137)

**Code**:
```kotlin
fun clearCache() {
    firstPageCache.values.forEach { it.recycle() }  // ← Recycle bitmap
    firstPageCache.clear()  // ← Xóa cache trong memory
    Log.d(TAG, "All cache cleared")
}
```

**Chức năng**:
- Xóa cache bitmap trong memory (RAM)
- **KHÔNG xóa file PDF trên storage**

---

#### **C. MediaMemoryManager**

**File**: `MediaMemoryManager.kt`

**Chức năng**:
- Quản lý memory (RAM)
- Kiểm tra memory usage
- Force GC nếu cần
- **KHÔNG xóa file trên storage**

---

### **3. KẾT QUẢ**

| Hàm | Trạng thái | Chức năng | Xóa file? |
|-----|-----------|-----------|-----------|
| `removeFileIfNotExistMediaList()` | ⚠️ Bị comment | Xóa file không có trong schedule | ✅ Có (nhưng không chạy) |
| `removeAllOldFile()` | ⚠️ Không được gọi | Xóa tất cả file | ✅ Có (nhưng không chạy) |
| `renderer.release()` | ✅ Đang chạy | Release resources (RAM) | ❌ Không |
| `PdfCacheManager.clearCache()` | ✅ Đang chạy | Xóa cache bitmap (RAM) | ❌ Không |
| `MediaMemoryManager` | ✅ Đang chạy | Quản lý memory (RAM) | ❌ Không |

---

## ⚠️ VẤN ĐỀ PHÁT HIỆN

### **1. File không bao giờ bị xóa**

**Hậu quả**:
- ❌ File tích lũy theo thời gian
- ❌ Tốn bộ nhớ storage
- ❌ Với schedule lớn (50-100 media) → Tốn nhiều GB
- ❌ Có thể đầy bộ nhớ sau vài tháng

**Ví dụ**:
- Mỗi ngày sync schedule mới với 20 media × 5MB = 100MB
- Sau 30 ngày = 3GB
- Sau 1 năm = 36GB (nếu không xóa)

---

### **2. Logic xóa file đã có nhưng không dùng**

**Nguyên nhân**:
- ⚠️ `removeFileIfNotExistMediaList()` bị comment
- ⚠️ `removeAllOldFile()` không được gọi
- ⚠️ Có thể do logic chưa hoàn thiện hoặc sợ xóa nhầm

---

## 📋 KẾ HOẠCH CẢI THIỆN

### **Priority 1: Critical (Phải làm ngay)**

#### **1.1. Kích hoạt lại removeFileIfNotExistMediaList()**

**Mục tiêu**: Xóa file không còn trong schedule

**Thay đổi**:
- Uncomment hàm `removeFileIfNotExistMediaList()`
- Gọi trong `syncDataSchedule()` sau khi có schedule mới
- Đảm bảo logic so sánh file chính xác

**Lợi ích**:
- ✅ Tự động xóa file cũ khi schedule thay đổi
- ✅ Tiết kiệm bộ nhớ storage

---

#### **1.2. Cải thiện logic so sánh file**

**Vấn đề hiện tại**:
```kotlin
if (existList.none { "${Uri.parse(AppPreferences.systemPath)}/${it.tenFile}" == filePath }) {
    file.delete()
}
```

**Vấn đề**:
- So sánh URI có thể không chính xác
- Cần normalize path trước khi so sánh

**Cải thiện**:
- Extract filename từ URI
- So sánh filename (không phải full path)
- Xử lý cả DocumentTree và File system

---

### **Priority 2: Important (Nên làm)**

#### **2.1. Xóa file sau khi play xong**

**Mục tiêu**: Xóa file cũ khi đã play xong và không cần nữa

**Logic**:
- Khi đã play xong Media[i] và đã chuyển sang Media[i+2]
- Xóa file local của Media[i]
- Giữ lại Media[i+1] và Media[i+2] (để có thể quay lại)

**Lợi ích**:
- ✅ Tiết kiệm bộ nhớ ngay lập tức
- ✅ Không cần đợi sync schedule mới

---

#### **2.2. Cache management với giới hạn**

**Mục tiêu**: Giới hạn số lượng file cache

**Logic**:
- Giới hạn số lượng file cache (ví dụ: 20 file)
- Xóa file cũ nhất khi vượt quá giới hạn
- Ưu tiên giữ file sẽ play sớm

**Lợi ích**:
- ✅ Cân bằng giữa sẵn sàng và bộ nhớ
- ✅ Tự động quản lý cache

---

### **Priority 3: Nice to have (Có thể làm sau)**

#### **3.1. Xóa file theo thời gian**

**Mục tiêu**: Xóa file cũ hơn X ngày

**Logic**:
- Lưu timestamp khi download file
- Xóa file cũ hơn 7 ngày (hoặc configurable)
- Chỉ xóa file không còn trong schedule hiện tại

**Lợi ích**:
- ✅ Tự động cleanup file cũ
- ✅ Tránh tích lũy file lâu ngày

---

#### **3.2. Xóa file khi memory thấp**

**Mục tiêu**: Xóa file khi storage sắp đầy

**Logic**:
- Kiểm tra storage available
- Nếu < 10% → Xóa file cũ nhất
- Ưu tiên giữ file sẽ play sớm

**Lợi ích**:
- ✅ Tránh đầy bộ nhớ
- ✅ Tự động cleanup khi cần

---

## 🎯 KẾT LUẬN

### **Tình trạng hiện tại**:

1. ❌ **KHÔNG có logic xóa file đang hoạt động**
   - Các hàm xóa file đều bị comment hoặc không được gọi
   - File tích lũy theo thời gian

2. ✅ **Có release resources (RAM)**
   - `renderer.release()` - Release ExoPlayer, PdfRenderer, ImageView
   - `PdfCacheManager.clearCache()` - Xóa cache bitmap
   - **KHÔNG xóa file trên storage**

3. ⚠️ **Có code xóa file nhưng không dùng**
   - `removeFileIfNotExistMediaList()` - Bị comment
   - `removeAllOldFile()` - Không được gọi

---

### **Đề xuất**:

1. **Kích hoạt lại `removeFileIfNotExistMediaList()`**
   - Uncomment và gọi trong `syncDataSchedule()`
   - Cải thiện logic so sánh file

2. **Thêm logic xóa file sau khi play xong**
   - Xóa file cũ khi đã chuyển sang media xa hơn
   - Giữ lại buffer (2-3 file phía trước)

3. **Thêm cache management**
   - Giới hạn số lượng file cache
   - Tự động xóa file cũ nhất khi vượt quá

---

## 📊 TÓM TẮT

| Vấn đề | Trạng thái | Giải pháp |
|--------|-----------|-----------|
| File không bao giờ bị xóa | ❌ Đang xảy ra | Kích hoạt lại `removeFileIfNotExistMediaList()` |
| Logic xóa file đã có nhưng không dùng | ⚠️ Có code | Uncomment và cải thiện |
| Tốn bộ nhớ storage | ❌ Đang xảy ra | Thêm cache management |
| Release resources (RAM) | ✅ Đang hoạt động | Giữ nguyên |

**Kết luận**: Cần kích hoạt lại logic xóa file và thêm cache management để tránh đầy bộ nhớ!

