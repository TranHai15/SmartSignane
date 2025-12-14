# KIỂM TRA KỸ LOGIC INDEX UPDATE VÀ FLOW

## 🔍 PHÂN TÍCH CHI TIẾT

### **1. Logic getNextIndex()**

```kotlin
private suspend fun getNextIndex(): Int = indexMutex.withLock {
    (currentIndex + 1) % playlist.size
}
```

**Với playlist.size = 2**:
- `currentIndex = 0` → `nextIndex = (0 + 1) % 2 = 1` ✅
- `currentIndex = 1` → `nextIndex = (1 + 1) % 2 = 0` ✅

**Kết luận**: Logic đúng, loop vô hạn hoạt động đúng.

---

### **2. Flow trong playLoop() - ITERATION 1 (PDF 1 → PDF 2)**

```
Step 1: Play current media (index 0) → currentIndex = 0
Step 2: Wait duration, preload next
Step 3: Fade out
Step 4: Save oldRenderer (PDF 1)
Step 5: Release oldRenderer (PDF 1)
Step 6: Render next media
   - getNextIndex() → (0 + 1) % 2 = 1 ✅
   - Render PDF 2 (index 1)
Step 7: Update index
   - oldIndex = getCurrentIndexSafe() → 0
   - nextIndex = getNextIndex() → (0 + 1) % 2 = 1 ✅
   - setCurrentIndexSafe(1) → currentIndex = 1 ✅
```

**Kết luận**: Flow đúng, index update từ 0 → 1.

---

### **3. Flow trong playLoop() - ITERATION 2 (PDF 2 → PDF 1)**

```
Step 1: Play current media (index 1) → currentIndex = 1
Step 2: Wait duration, preload next
Step 3: Fade out
Step 4: Save oldRenderer (PDF 2)
Step 5: Release oldRenderer (PDF 2)
Step 6: Render next media
   - getNextIndex() → (1 + 1) % 2 = 0 ✅
   - Render PDF 1 (index 0)
Step 7: Update index
   - oldIndex = getCurrentIndexSafe() → 1
   - nextIndex = getNextIndex() → (1 + 1) % 2 = 0 ✅
   - setCurrentIndexSafe(0) → currentIndex = 0 ✅
```

**Kết luận**: Flow đúng, index update từ 1 → 0, loop vô hạn.

---

### **4. VẤN ĐỀ TIỀM ẨN**

#### **4.1. getNextIndex() được gọi 2 lần trong Step 6 và Step 7**

```kotlin
// Step 6
val nextIndex = getNextIndex()  // ← Lần 1
val nextMedia = playlist[nextIndex]
renderNextMediaToCurrent(nextMedia)

// Step 7
val oldIndex = getCurrentIndexSafe()
val nextIndex = getNextIndex()  // ← Lần 2 (cùng giá trị)
setCurrentIndexSafe(nextIndex)
```

**Vấn đề**: Không sai, nhưng không tối ưu (gọi 2 lần cùng giá trị).

**Giải pháp**: Lưu `nextIndex` từ Step 6 để dùng lại ở Step 7.

---

#### **4.2. renderNextMediaToCurrent() có update currentRenderer**

Cần kiểm tra xem `renderNextMediaToCurrent()` có làm gì với `currentRenderer` không.

---

### **5. KIỂM TRA renderNextMediaToCurrent()**

Cần xem code của `renderNextMediaToCurrent()` để đảm bảo:
- `currentRenderer` được update đúng
- Không có side effect nào ảnh hưởng đến index

---

## 🛠️ ĐỀ XUẤT CẢI THIỆN

1. **Tối ưu**: Lưu `nextIndex` từ Step 6 để dùng lại ở Step 7
2. **Kiểm tra**: Đảm bảo `renderNextMediaToCurrent()` không ảnh hưởng đến index
3. **Logging**: Thêm log để track index changes rõ ràng hơn

