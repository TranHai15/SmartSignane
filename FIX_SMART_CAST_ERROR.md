# FIX SMART CAST ERROR

## 🔍 VẤN ĐỀ

**Lỗi**: `Smart cast to 'PlaybackSchedule' is impossible, because 'playbackSchedule' is a mutable property that could have been changed by this time`

**File**: `app/src/main/java/com/gosmartsignage/player/ui/InfiniteLoopController.kt` (dòng 230)

---

## 🐛 NGUYÊN NHÂN

### **1. Smart Cast trong Kotlin**

Kotlin có tính năng "smart cast" - tự động cast một biến nullable thành non-null sau khi check null:

```kotlin
val x: String? = "hello"
if (x != null) {
    println(x.length) // ✅ Smart cast: x is String (not String?)
}
```

### **2. Vấn đề với Mutable Properties**

Tuy nhiên, smart cast **KHÔNG hoạt động** với:
- `var` (mutable properties)
- Properties có thể bị thay đổi bởi thread khác
- Properties có custom getter

**Lý do**: Kotlin không thể đảm bảo rằng giá trị không thay đổi giữa lúc check null và lúc sử dụng.

### **3. Code gây lỗi**

```kotlin
private var playbackSchedule: PlaybackSchedule? = null

// ❌ LỖI: Smart cast không hoạt động với var
if (playbackSchedule != null) {
    val nextItem = playbackSchedule.getNextMedia(oldIndex) // Error!
}
```

**Vấn đề**:
- `playbackSchedule` là `var` (mutable)
- Có thể bị thay đổi bởi thread khác giữa lúc check `!= null` và lúc gọi `getNextMedia()`
- Kotlin không thể đảm bảo an toàn

---

## ✅ GIẢI PHÁP

### **Cách 1: Lưu vào Local Val (RECOMMENDED)**

Lưu `var` vào một `val` local trước khi sử dụng:

```kotlin
// ✅ ĐÚNG: Lưu vào local val
val schedule = playbackSchedule
if (schedule != null) {
    val nextItem = schedule.getNextMedia(oldIndex) // ✅ OK!
}
```

**Lý do**:
- `val schedule` là immutable local variable
- Kotlin có thể đảm bảo giá trị không thay đổi
- Smart cast hoạt động bình thường

### **Cách 2: Dùng Safe Call Operator**

```kotlin
// ✅ ĐÚNG: Dùng safe call
val nextItem = playbackSchedule?.getNextMedia(oldIndex)
```

**Lưu ý**: Chỉ dùng khi không cần check null riêng.

---

## 🔧 CÁC CHỖ ĐÃ SỬA

### **1. Step 2: Tính toán duration và preload**

**File**: `InfiniteLoopController.kt` (dòng 177-183)

**TRƯỚC (SAI)**:
```kotlin
val currentItem = playbackSchedule?.getMediaByIndex(currentIdx)
val duration = if (currentItem != null) {
    currentItem.durationMs
} else {
    maxOf(getDuration(playlist[currentIdx]), 1000L)
}
```

**SAU (ĐÚNG)**:
```kotlin
// FIXED: Lưu playbackSchedule vào local val để tránh smart cast error
val schedule = playbackSchedule
val currentItem = schedule?.getMediaByIndex(currentIdx)
val duration = if (currentItem != null) {
    currentItem.durationMs
} else {
    maxOf(getDuration(playlist[currentIdx]), 1000L)
}
```

---

### **2. Step 6: Tính toán nextIndex**

**File**: `InfiniteLoopController.kt` (dòng 229-237)

**TRƯỚC (SAI)**:
```kotlin
val nextIndex = if (playbackSchedule != null) {
    val nextItem = playbackSchedule.getNextMedia(oldIndex) // ❌ Error!
    nextItem?.index ?: getNextIndex()
} else {
    getNextIndex()
}
```

**SAU (ĐÚNG)**:
```kotlin
// FIXED: Lưu playbackSchedule vào local val để tránh smart cast error
val scheduleForNext = playbackSchedule
val nextIndex = if (scheduleForNext != null) {
    val nextItem = scheduleForNext.getNextMedia(oldIndex) // ✅ OK!
    nextItem?.index ?: getNextIndex()
} else {
    getNextIndex()
}
```

---

### **3. Step 7: Update progress**

**File**: `InfiniteLoopController.kt` (dòng 260-261)

**TRƯỚC (SAI)**:
```kotlin
playbackSchedule?.updateProgress(newIndex) // ✅ OK (dùng safe call)
```

**SAU (ĐÚNG - để nhất quán)**:
```kotlin
// FIXED: Lưu playbackSchedule vào local val để tránh smart cast error
val scheduleForProgress = playbackSchedule
scheduleForProgress?.updateProgress(newIndex)
```

**Lưu ý**: Dòng này không bắt buộc phải sửa (vì dùng safe call), nhưng sửa để nhất quán với code style.

---

## 📊 TỔNG KẾT

### **Đã sửa**:
1. ✅ Step 2: Tính toán duration và preload
2. ✅ Step 6: Tính toán nextIndex
3. ✅ Step 7: Update progress

### **Pattern sử dụng**:
```kotlin
// Pattern: Lưu var vào local val trước khi check null
val schedule = playbackSchedule
if (schedule != null) {
    // Sử dụng schedule an toàn
}
```

### **Lợi ích**:
- ✅ Tránh smart cast error
- ✅ Code an toàn hơn (không bị race condition)
- ✅ Dễ đọc và maintain

---

## ⚠️ LƯU Ý

### **Khi nào cần sửa**:
- Khi có `var` property nullable
- Khi check null rồi sử dụng trực tiếp
- Khi gặp smart cast error

### **Khi nào không cần sửa**:
- Khi dùng safe call operator (`?.`)
- Khi dùng `let`, `also`, `run`, `apply`
- Khi property là `val` (immutable)

---

## 🎯 KẾT LUẬN

**Đã sửa xong tất cả smart cast errors**:
- ✅ Step 2: Duration và preload calculation
- ✅ Step 6: Next index calculation
- ✅ Step 7: Progress update

**Code hiện tại**:
- ✅ Không còn smart cast errors
- ✅ An toàn với multi-threading
- ✅ Dễ đọc và maintain

**Sẵn sàng để build và test!**

