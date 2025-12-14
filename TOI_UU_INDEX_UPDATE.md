# TỐI ƯU INDEX UPDATE

## 🔍 VẤN ĐỀ PHÁT HIỆN

### **Code cũ**:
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

**Vấn đề**: `getNextIndex()` được gọi 2 lần với cùng giá trị (vì `currentIndex` không thay đổi giữa 2 lần gọi).

---

## ✅ GIẢI PHÁP

### **Code mới**:
```kotlin
// Step 6: Tính nextIndex một lần và lưu lại
val oldIndex = getCurrentIndexSafe()
val nextIndex = getNextIndex()  // ← Chỉ gọi 1 lần
Log.d(TAG, "[playLoop] Step 6: Next index calculated: $nextIndex (from current index: $oldIndex)")

// Render next media
val nextMedia = playlist[nextIndex]
renderNextMediaToCurrent(nextMedia)

// Step 7: Sử dụng nextIndex đã tính ở Step 6
setCurrentIndexSafe(nextIndex)  // ← Dùng lại nextIndex đã tính
```

**Lợi ích**:
- ✅ Giảm số lần gọi `getNextIndex()` (từ 2 → 1)
- ✅ Code rõ ràng hơn (nextIndex được tính một lần)
- ✅ Tránh confusion (không có 2 biến `nextIndex` khác nhau)

---

## 🎯 KẾT QUẢ

- ✅ Logic vẫn đúng
- ✅ Code tối ưu hơn
- ✅ Dễ maintain hơn

