# KẾ HOẠCH IMPLEMENTATION CHI TIẾT

## 📋 KIỂM TRA LẠI KẾ HOẠCH

### ✅ ĐÃ ĐẦY ĐỦ
- ✅ Class structure (MediaPlaybackItem, PlaybackSchedule, PlaybackScheduleCalculator)
- ✅ Tính toán duration, timing, index
- ✅ Validation logic
- ✅ Transition timing
- ✅ Integration points

### ⚠️ CẦN BỔ SUNG
1. **PDF totalPages** - Cần tính async sau khi download
2. **File size** - Cần lấy từ file sau khi download
3. **Error handling** - Cần xử lý lỗi khi tính toán
4. **Memory management** - Cần xem xét memory khi cache
5. **Integration chi tiết** - Cần rõ hơn về cách integrate

---

## 🗂️ CẤU TRÚC FILE MỚI

### **1. Package Structure**
```
com.gosmartsignage.player.playback/
├── MediaPlaybackItem.kt          // Class lưu thông tin tính toán cho 1 media
├── PlaybackSchedule.kt            // Class lưu thông tin tính toán cho playlist
├── PlaybackScheduleCalculator.kt  // Factory/Calculator để tạo PlaybackSchedule
└── PlaybackScheduleUtils.kt       // Utility functions (parse, format, etc.)
```

---

## 📝 CHI TIẾT IMPLEMENTATION

### **Phase 1: Tạo Class Structure**

#### **1.1. MediaPlaybackItem.kt**

**Location**: `app/src/main/java/com/gosmartsignage/player/playback/MediaPlaybackItem.kt`

**Dependencies**:
- `com.gosmartsignage.player.data.model.Media`
- `com.gosmartsignage.player.media.MediaRendererFactory`

**Properties cần implement**:
- ✅ Tất cả properties đã định nghĩa trong kế hoạch
- ⚠️ `totalPages` (PDF) - Có thể null, tính sau khi download
- ⚠️ `fileSizeBytes` - Có thể null, lấy sau khi download
- ⚠️ `localFileUri` - Có thể null, cập nhật sau khi download

**Methods cần implement**:
- ✅ `create()` factory method
- ✅ `calculateDuration()` - Parse HH:mm:ss → ms
- ✅ `calculateTiming()` - Tính start, end, preload, transition timing
- ✅ `calculateIndexes()` - Tính next, previous index
- ✅ `validate()` - Validate media (dùng MediaValidator hiện có)
- ✅ Utility methods (isPDF, isVideo, etc.)

**Lưu ý**:
- `totalPages` và `fileSizeBytes` có thể tính sau (async) sau khi download
- Có thể update properties sau khi download xong

---

#### **1.2. PlaybackSchedule.kt**

**Location**: `app/src/main/java/com/gosmartsignage/player/playback/PlaybackSchedule.kt`

**Dependencies**:
- `MediaPlaybackItem`
- `com.gosmartsignage.player.data.model.Schedule`
- `com.gosmartsignage.player.data.model.Media`

**Properties cần implement**:
- ✅ Tất cả properties đã định nghĩa
- ⚠️ `currentIndex` - Mutable, update khi play
- ⚠️ `progressPercent` - Mutable, update khi play

**Methods cần implement**:
- ✅ `create()` factory method
- ✅ `calculateTotalDuration()` - Sum tất cả duration
- ✅ `validateDurationWithServer()` - So sánh với TongThoiLuongPhat
- ✅ `calculatePlaybackItems()` - Tạo MediaPlaybackItem cho mỗi media
- ✅ `calculateTimings()` - Tính preload, transition timings
- ✅ `validate()` - Validate schedule
- ✅ Query methods (getMediaByIndex, getNextMedia, etc.)
- ✅ Progress tracking methods

**Lưu ý**:
- `currentIndex` và `progressPercent` cần update khi play
- Có thể thêm method `updateProgress(currentIndex: Int)`

---

#### **1.3. PlaybackScheduleCalculator.kt**

**Location**: `app/src/main/java/com/gosmartsignage/player/playback/PlaybackScheduleCalculator.kt`

**Dependencies**:
- `PlaybackSchedule`
- `MediaPlaybackItem`
- `com.gosmartsignage.player.data.model.Schedule`
- `com.gosmartsignage.player.data.model.Media`
- `com.gosmartsignage.player.media.MediaRendererFactory`

**Methods cần implement**:
- ✅ `createFromMediaList()` - Factory method chính
- ✅ `createFromSchedule()` - Factory từ Schedule
- ✅ `createFromScheduleList()` - Factory từ List<Schedule>
- ✅ `parseDuration()` - Parse HH:mm:ss → ms (dùng LocalTime.parse)
- ✅ `formatDuration()` - Format ms → "X phút Y giây"
- ✅ `calculateTotalDuration()` - Sum duration
- ✅ `validateDuration()` - Validate với server
- ✅ `determineMediaType()` - Dùng MediaRendererFactory.getMediaType()
- ✅ Utility methods (normalizeUrl, extractFileName, formatFileSize)

**Lưu ý**:
- Dùng `MediaRendererFactory.getMediaType()` thay vì implement lại
- Dùng `LocalTime.parse()` để parse duration (như code hiện tại)

---

#### **1.4. PlaybackScheduleUtils.kt** (Optional)

**Location**: `app/src/main/java/com/gosmartsignage/player/playback/PlaybackScheduleUtils.kt`

**Utility functions**:
- `parseDurationString()` - Parse HH:mm:ss → ms
- `formatDurationMs()` - Format ms → "X phút Y giây"
- `formatFileSize()` - Format bytes → "X MB"
- `normalizeUrl()` - Normalize URL (replace backslash)
- `extractFileName()` - Extract filename từ URL

---

### **Phase 2: Integration với Code Hiện Tại**

#### **2.1. MainViewModel.kt**

**File**: `app/src/main/java/com/gosmartsignage/player/ui/MainViewModel.kt`

**Thay đổi**:
```kotlin
// Thay vì:
val mediaList = getReadyMediaList()
mediaListLiveData.postValue(mediaList)

// Thành:
val mediaList = getReadyMediaList()
val schedule = playScheduleInfoList.firstOrNull()?.scheduleInfo
val playbackSchedule = PlaybackScheduleCalculator.createFromMediaList(
    mediaList = mediaList,
    schedule = schedule,
    preloadBeforeEndMs = 10000L
)

// Validate
if (!playbackSchedule.isValid) {
    Log.e(TAG, "PlaybackSchedule invalid: ${playbackSchedule.validationErrors}")
    mediaListLiveData.postValue(emptyList())
    return
}

// Post PlaybackSchedule thay vì List<Media>
playbackScheduleLiveData.postValue(playbackSchedule)
```

**Cần thêm**:
- `val playbackScheduleLiveData: MutableLiveData<PlaybackSchedule> = MutableLiveData()`

---

#### **2.2. MainActivity.kt**

**File**: `app/src/main/java/com/gosmartsignage/player/ui/MainActivity.kt`

**Thay đổi**:
```kotlin
// Thay vì:
viewModel.mediaListLiveData.observe(this) { mediaList ->
    if (mediaList.isNotEmpty()) {
        playerView.setPlayList(mediaList)
    }
}

// Thành:
viewModel.playbackScheduleLiveData.observe(this) { playbackSchedule ->
    if (playbackSchedule != null && playbackSchedule.playbackItems.isNotEmpty()) {
        playerView.setPlaybackSchedule(playbackSchedule)
    }
}
```

---

#### **2.3. PlayerView.kt**

**File**: `app/src/main/java/com/gosmartsignage/player/ui/widget/PlayerView.kt`

**Thay đổi**:
```kotlin
// Thêm method mới:
fun setPlaybackSchedule(playbackSchedule: PlaybackSchedule) {
    Log.d(TAG, "setPlaybackSchedule: ${playbackSchedule.totalMediaCount} items")
    
    // Download tất cả media trước
    val mediaList = playbackSchedule.playbackItems.map { it.originalMedia }
    downloadAllMedia(mediaList) { downloadedMediaList ->
        // Update localFileUri trong PlaybackSchedule sau khi download
        updatePlaybackScheduleWithLocalFiles(playbackSchedule, downloadedMediaList)
        
        if (downloadedMediaList.isNotEmpty()) {
            ivDefault.visibility = View.GONE
            // Bắt đầu play với PlaybackSchedule
            infiniteLoopController?.startPlaybackSchedule(playbackSchedule)
        }
    }
}

private fun updatePlaybackScheduleWithLocalFiles(
    playbackSchedule: PlaybackSchedule,
    downloadedMediaList: List<Media>
) {
    // Update localFileUri và fileSizeBytes cho mỗi MediaPlaybackItem
    for (item in playbackSchedule.playbackItems) {
        val downloadedMedia = downloadedMediaList.find { it.mediaID == item.mediaId }
        if (downloadedMedia != null) {
            item.updateLocalFile(downloadedMedia.urlFile)
            // Có thể lấy file size từ file
            item.updateFileSize(getFileSize(downloadedMedia.urlFile))
        }
    }
}
```

**Lưu ý**:
- Cần thêm method `updateLocalFile()` và `updateFileSize()` vào `MediaPlaybackItem`
- Có thể tính `totalPages` (PDF) sau khi download xong

---

#### **2.4. InfiniteLoopController.kt**

**File**: `app/src/main/java/com/gosmartsignage/player/ui/InfiniteLoopController.kt`

**Thay đổi**:
```kotlin
// Thêm property:
private var playbackSchedule: PlaybackSchedule? = null

// Thêm method mới:
fun startPlaybackSchedule(playbackSchedule: PlaybackSchedule) {
    this.playbackSchedule = playbackSchedule
    this.playlist = playbackSchedule.playbackItems.map { it.originalMedia }
    
    // Reset index
    runBlocking {
        setCurrentIndexSafe(0)
    }
    
    // Cancel job cũ
    loopJob?.cancel()
    
    // Bắt đầu loop
    loopJob = scope.launch {
        playLoop()
    }
    
    Log.d(TAG, "PlaybackSchedule started: ${playbackSchedule.totalDurationFormatted}")
}

// Update playLoop() để dùng PlaybackSchedule:
private suspend fun playLoop() {
    while (coroutineContext.isActive && playlist.isNotEmpty()) {
        val currentIdx = getCurrentIndexSafe()
        val currentItem = playbackSchedule?.getMediaByIndex(currentIdx)
        
        if (currentItem == null) {
            Log.e(TAG, "Current item not found at index $currentIdx")
            setCurrentIndexSafe(getNextIndex())
            continue
        }
        
        // 1. Play current media
        val mediaPlayed = playCurrentMedia()
        if (!mediaPlayed) {
            setCurrentIndexSafe(getNextIndex())
            continue
        }
        
        // 2. Dùng duration đã tính sẵn
        val duration = currentItem.durationMs
        Log.d(TAG, "[playLoop] Media duration: ${duration}ms (from PlaybackSchedule)")
        
        // 3. Dùng preload timing đã tính sẵn
        val preloadTime = currentItem.preloadDelayMs
        if (preloadTime > 0) {
            delay(preloadTime)
            preloadNextMedia()
            delay(PRELOAD_BEFORE_END_MS)
        } else {
            delay(duration)
        }
        
        // 4. Fade out (dùng timing đã tính sẵn)
        fadeOutCurrentMedia()
        
        // 5. Release old renderer
        val oldRenderer = currentRenderer
        oldRenderer?.release()
        
        // 6. Render next media (dùng nextIndex đã tính sẵn)
        val nextIndex = currentItem.nextIndex
        val nextItem = playbackSchedule?.getMediaByIndex(nextIndex)
        if (nextItem != null) {
            renderNextMediaToCurrent(nextItem.originalMedia)
            fadeInCurrentMedia()
        }
        
        // 7. Update index
        setCurrentIndexSafe(nextIndex)
        
        // 8. Update progress trong PlaybackSchedule
        playbackSchedule?.updateProgress(nextIndex)
    }
}
```

**Lưu ý**:
- Giữ nguyên logic hiện tại, chỉ thay thế tính toán bằng giá trị từ PlaybackSchedule
- Dùng `currentItem.durationMs` thay vì `getDuration(playlist[currentIdx])`
- Dùng `currentItem.nextIndex` thay vì `getNextIndex()`
- Dùng `currentItem.preloadDelayMs` thay vì tính lại

---

### **Phase 3: Xử lý PDF totalPages**

#### **3.1. Tính totalPages sau khi download**

**Option 1: Tính trong downloadAllMedia()**
```kotlin
// Trong PlayerView.downloadAllMedia()
if (mediaType == MediaType.PDF) {
    // Sau khi download xong, mở PDF để đếm số trang
    val totalPages = getPdfPageCount(localFileUri)
    playbackSchedule?.getMediaByIndex(index)?.updateTotalPages(totalPages)
}
```

**Option 2: Tính async sau khi download xong**
```kotlin
// Trong updatePlaybackScheduleWithLocalFiles()
for (item in playbackSchedule.playbackItems) {
    if (item.mediaType == MediaType.PDF && item.localFileUri != null) {
        // Tính totalPages async
        scope.launch(Dispatchers.IO) {
            val totalPages = getPdfPageCount(item.localFileUri)
            item.updateTotalPages(totalPages)
            // Recalculate pageDurationMs
            item.recalculatePageDuration()
        }
    }
}
```

**Cần thêm vào MediaPlaybackItem**:
```kotlin
fun updateTotalPages(totalPages: Int) {
    this.totalPages = totalPages
    recalculatePageDuration()
}

private fun recalculatePageDuration() {
    if (mediaType == MediaType.PDF && totalPages != null && totalPages!! > 0) {
        pageDurationMs = durationMs / totalPages!!
        pageChangeIntervalMs = pageDurationMs
    }
}
```

---

### **Phase 4: Error Handling**

#### **4.1. Xử lý lỗi khi tính toán**

**Trong PlaybackScheduleCalculator**:
```kotlin
fun createFromMediaList(...): PlaybackSchedule {
    try {
        // Tính toán...
    } catch (e: Exception) {
        Log.e(TAG, "Error creating PlaybackSchedule: ${e.message}", e)
        // Return PlaybackSchedule với validationErrors
        return PlaybackSchedule(
            playbackItems = emptyList(),
            validationErrors = listOf("Error creating schedule: ${e.message}")
        )
    }
}
```

**Trong MediaPlaybackItem.create()**:
```kotlin
try {
    val durationMs = parseDurationString(durationString)
    // ...
} catch (e: Exception) {
    Log.e(TAG, "Error parsing duration: $durationString", e)
    // Dùng default duration
    val durationMs = DEFAULT_DURATION_MS
}
```

---

### **Phase 5: Testing**

#### **5.1. Unit Tests**

**File**: `app/src/test/java/com/gosmartsignage/player/playback/`

- `PlaybackScheduleCalculatorTest.kt` - Test parse duration, calculate total duration
- `MediaPlaybackItemTest.kt` - Test tính toán timing, index
- `PlaybackScheduleTest.kt` - Test validate, query methods

#### **5.2. Integration Tests**

- Test với dữ liệu thật từ server
- Test validate với server (TongThoiLuongPhat)
- Test transition timing
- Test progress tracking

---

## 📋 CHECKLIST IMPLEMENTATION CHI TIẾT

### **Step 1: Tạo Package và Class Structure**
- [ ] Tạo package `com.gosmartsignage.player.playback`
- [ ] Tạo `MediaPlaybackItem.kt` với tất cả properties
- [ ] Tạo `PlaybackSchedule.kt` với tất cả properties
- [ ] Tạo `PlaybackScheduleCalculator.kt` với tất cả methods
- [ ] Tạo `PlaybackScheduleUtils.kt` (optional)

### **Step 2: Implement MediaPlaybackItem**
- [ ] Implement `create()` factory method
- [ ] Implement `calculateDuration()` - Parse HH:mm:ss → ms
- [ ] Implement `calculateTiming()` - Tính start, end, preload, transition
- [ ] Implement `calculateIndexes()` - Tính next, previous
- [ ] Implement `validate()` - Dùng MediaValidator
- [ ] Implement utility methods (isPDF, isVideo, etc.)
- [ ] Implement `updateLocalFile()` - Update sau khi download
- [ ] Implement `updateFileSize()` - Update sau khi download
- [ ] Implement `updateTotalPages()` - Update cho PDF

### **Step 3: Implement PlaybackSchedule**
- [ ] Implement `create()` factory method
- [ ] Implement `calculateTotalDuration()` - Sum duration
- [ ] Implement `validateDurationWithServer()` - Validate với TongThoiLuongPhat
- [ ] Implement `calculatePlaybackItems()` - Tạo MediaPlaybackItem
- [ ] Implement `calculateTimings()` - Tính preload, transition
- [ ] Implement `validate()` - Validate schedule
- [ ] Implement query methods (getMediaByIndex, getNextMedia, etc.)
- [ ] Implement `updateProgress()` - Update khi play

### **Step 4: Implement PlaybackScheduleCalculator**
- [ ] Implement `createFromMediaList()` - Factory method chính
- [ ] Implement `createFromSchedule()` - Factory từ Schedule
- [ ] Implement `createFromScheduleList()` - Factory từ List<Schedule>
- [ ] Implement `parseDuration()` - Parse HH:mm:ss → ms
- [ ] Implement `formatDuration()` - Format ms → "X phút Y giây"
- [ ] Implement `calculateTotalDuration()` - Sum duration
- [ ] Implement `validateDuration()` - Validate với server
- [ ] Implement `determineMediaType()` - Dùng MediaRendererFactory
- [ ] Implement utility methods (normalizeUrl, formatFileSize, etc.)

### **Step 5: Integration với MainViewModel**
- [ ] Thêm `playbackScheduleLiveData: MutableLiveData<PlaybackSchedule>`
- [ ] Update `getPlaySchedule()` để tạo PlaybackSchedule
- [ ] Post PlaybackSchedule thay vì List<Media>
- [ ] Xử lý validation errors

### **Step 6: Integration với MainActivity**
- [ ] Update observer để nhận PlaybackSchedule
- [ ] Gọi `playerView.setPlaybackSchedule()` thay vì `setPlayList()`

### **Step 7: Integration với PlayerView**
- [ ] Thêm method `setPlaybackSchedule(PlaybackSchedule)`
- [ ] Update `downloadAllMedia()` để update PlaybackSchedule sau khi download
- [ ] Implement `updatePlaybackScheduleWithLocalFiles()`
- [ ] Tính totalPages cho PDF sau khi download

### **Step 8: Integration với InfiniteLoopController**
- [ ] Thêm property `playbackSchedule: PlaybackSchedule?`
- [ ] Thêm method `startPlaybackSchedule(PlaybackSchedule)`
- [ ] Update `playLoop()` để dùng PlaybackSchedule
- [ ] Dùng `currentItem.durationMs` thay vì `getDuration()`
- [ ] Dùng `currentItem.nextIndex` thay vì `getNextIndex()`
- [ ] Dùng `currentItem.preloadDelayMs` thay vì tính lại
- [ ] Update progress trong PlaybackSchedule

### **Step 9: Xử lý PDF totalPages**
- [ ] Implement `getPdfPageCount()` - Đếm số trang PDF
- [ ] Update `updatePlaybackScheduleWithLocalFiles()` để tính totalPages
- [ ] Implement `updateTotalPages()` trong MediaPlaybackItem
- [ ] Recalculate pageDurationMs sau khi có totalPages

### **Step 10: Error Handling**
- [ ] Xử lý lỗi trong PlaybackScheduleCalculator
- [ ] Xử lý lỗi parse duration (dùng default)
- [ ] Xử lý lỗi validate (log và skip media)
- [ ] Xử lý lỗi tính toán (return PlaybackSchedule với errors)

### **Step 11: Testing**
- [ ] Test parse duration với các format khác nhau
- [ ] Test calculate total duration
- [ ] Test validate với server
- [ ] Test timing calculations
- [ ] Test index calculations
- [ ] Test progress tracking
- [ ] Test với dữ liệu thật từ server

---

## ⚠️ LƯU Ý QUAN TRỌNG

### **1. Backward Compatibility**
- Giữ nguyên `startPlaylist(List<Media>)` trong InfiniteLoopController
- Thêm method mới `startPlaybackSchedule(PlaybackSchedule)`
- Có thể dùng cả 2 cách (migration dần dần)

### **2. PDF totalPages**
- Có thể null ban đầu (chưa download)
- Tính sau khi download xong
- Có thể tính async để không block UI

### **3. File Size**
- Có thể null ban đầu
- Lấy từ file sau khi download
- Có thể tính async

### **4. Memory Management**
- PlaybackSchedule cache tất cả tính toán
- Với playlist lớn (100+ media) có thể tốn memory
- Cân nhắc lazy loading hoặc chỉ cache những gì cần

### **5. Performance**
- Tính toán một lần khi nhận dữ liệu
- Không tính lại mỗi lần play
- Query nhanh (getMediaByIndex, getNextMedia)

---

## ✅ KẾT LUẬN

**Kế hoạch này đã đầy đủ và chi tiết**, bao gồm:
- ✅ Class structure
- ✅ Implementation chi tiết từng class
- ✅ Integration với code hiện tại
- ✅ Xử lý edge cases (PDF totalPages, file size)
- ✅ Error handling
- ✅ Testing plan

**Sẵn sàng để bắt đầu implementation!**

