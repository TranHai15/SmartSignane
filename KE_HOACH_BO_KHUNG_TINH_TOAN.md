# KẾ HOẠCH: BỘ KHUNG TÍNH TOÁN TỪ ĐẦU

## 📋 MỤC TIÊU

Tạo một bộ khung (framework) với các class, thuộc tính và phương thức để:

1. **Tính toán từ đầu** khi nhận dữ liệu từ CMS
2. **Tạo object mới** chứa tất cả thông tin tính toán
3. **Trình chiếu** theo tính toán đã tính sẵn

---

## 🏗️ KIẾN TRÚC BỘ KHUNG

### **1. CLASS HIERARCHY**

```
PlaybackScheduleCalculator (Factory/Calculator)
    ↓
PlaybackSchedule (Main Schedule Object)
    ↓
List<MediaPlaybackItem> (List of calculated media items)
    ↓
MediaPlaybackItem (Single media with calculated properties)
```

---

## 📦 CLASS 1: MediaPlaybackItem

### **Mục đích**: Lưu trữ thông tin tính toán cho 1 media item

### **Thuộc tính (Properties)**:

#### **A. Thông tin Media gốc**

```kotlin
val originalMedia: Media  // Media object từ server
val mediaId: Int           // MediaID từ server
val mediaName: String      // TenFile từ server
val mediaType: MediaType   // Đã xác định (IMAGE, VIDEO, PDF, PPTX)
val originalUrl: String?   // UrlFile từ server (chưa normalize)
```

#### **B. Thông tin tính toán Duration**

```kotlin
val durationString: String        // ThoiLuongTrinhChieu từ server (HH:mm:ss)
val durationMs: Long              // Duration đã parse (milliseconds)
val durationSeconds: Int          // Duration (seconds) - để hiển thị
val durationFormatted: String     // Duration formatted (ví dụ: "1 phút 30 giây")
```

#### **C. Thông tin tính toán Timing**

```kotlin
val startTimeMs: Long             // Thời điểm bắt đầu play (tính từ đầu playlist)
val endTimeMs: Long               // Thời điểm kết thúc play
val preloadStartTimeMs: Long      // Thời điểm bắt đầu preload (trước khi hết X giây)
val preloadDelayMs: Long          // Delay trước khi preload (duration - PRELOAD_BEFORE_END_MS)
```

#### **C.1. Thông tin tính toán Transition (Chuyển cảnh mượt)**

```kotlin
val fadeOutStartTimeMs: Long      // Thời điểm bắt đầu fade out (endTimeMs - FADE_DURATION_MS)
val fadeOutEndTimeMs: Long        // Thời điểm kết thúc fade out (= endTimeMs)
val fadeInStartTimeMs: Long       // Thời điểm bắt đầu fade in (= endTimeMs của media trước)
val fadeInEndTimeMs: Long         // Thời điểm kết thúc fade in (fadeInStartTimeMs + FADE_DURATION_MS)
val transitionDurationMs: Long    // Thời lượng transition (FADE_OUT + FADE_IN = 2 * CROSSFADE_DURATION_MS)
val shouldPreloadBeforeTransition: Boolean  // Có cần preload trước khi transition không
```

#### **D. Thông tin tính toán Index & Order**

```kotlin
val index: Int                     // Index trong playlist (0-based)
val playOrder: Int                 // Thứ tự play (1-based, theo ThuTu)
val nextIndex: Int                 // Index của media tiếp theo (tính sẵn)
val previousIndex: Int             // Index của media trước đó (tính sẵn)
```

#### **E. Thông tin tính toán File**

```kotlin
val localFileUri: String?          // Local file URI sau khi download
val isDownloaded: Boolean          // Đã download chưa
val fileSizeBytes: Long?           // Kích thước file (bytes)
val fileSizeFormatted: String?     // Kích thước file formatted (ví dụ: "2.53 MB")
```

#### **F. Thông tin tính toán PDF (nếu là PDF)**

```kotlin
val totalPages: Int?                // Tổng số trang PDF (nếu là PDF)
val pageDurationMs: Long?           // Thời lượng mỗi trang (durationMs / totalPages)
val pageChangeIntervalMs: Long?     // Interval giữa các lần đổi trang
```

#### **G. Thông tin tính toán Validation**

```kotlin
val isValid: Boolean                // Media có hợp lệ không
val validationErrors: List<String>  // Danh sách lỗi validation (nếu có)
val canPlay: Boolean                // Có thể play được không
```

#### **H. Thông tin tính toán Progress**

```kotlin
val progressPercent: Float         // Progress của media này trong playlist (0-100)
val cumulativeDurationMs: Long      // Tổng duration từ đầu đến media này
```

---

### **Phương thức (Methods)**:

#### **A. Constructor/Factory**

```kotlin
companion object {
    fun create(
        media: Media,
        index: Int,
        cumulativeDurationMs: Long,
        totalPlaylistDurationMs: Long,
        preloadBeforeEndMs: Long = 10000L
    ): MediaPlaybackItem
}
```

#### **B. Tính toán Duration**

```kotlin
private fun calculateDuration(): Long
private fun parseDurationString(durationStr: String): Long
private fun formatDuration(durationMs: Long): String
```

#### **C. Tính toán Timing**

```kotlin
private fun calculateTiming(
    cumulativeDurationMs: Long,
    durationMs: Long,
    preloadBeforeEndMs: Long
)
```

#### **D. Tính toán Index**

```kotlin
private fun calculateIndexes(
    index: Int,
    playlistSize: Int
)
```

#### **E. Validation**

```kotlin
fun validate(): ValidationResult
private fun validateMedia(): Boolean
private fun validateFile(): Boolean
```

#### **F. Utility**

```kotlin
fun getMediaType(): MediaType
fun isPDF(): Boolean
fun isVideo(): Boolean
fun isImage(): Boolean
fun isPPTX(): Boolean
```

---

## 📦 CLASS 2: PlaybackSchedule

### **Mục đích**: Lưu trữ thông tin tính toán cho toàn bộ schedule/playlist

### **Thuộc tính (Properties)**:

#### **A. Thông tin Schedule gốc**

```kotlin
val originalSchedule: Schedule?     // Schedule object từ server (nếu có)
val scheduleId: Int?                // LichPhatID từ server
val scheduleName: String?           // TenLichPhat từ server
val originalMediaList: List<Media>  // List Media gốc từ server
```

#### **B. Thông tin tính toán Playlist**

```kotlin
val playbackItems: List<MediaPlaybackItem>  // List MediaPlaybackItem đã tính toán
val totalMediaCount: Int                    // Tổng số media
val totalDurationMs: Long                   // Tổng thời lượng playlist (milliseconds)
val totalDurationSeconds: Int                // Tổng thời lượng playlist (seconds)
val totalDurationFormatted: String           // Tổng thời lượng formatted (ví dụ: "11 phút 6 giây")
```

#### **C. Thông tin tính toán Validation**

```kotlin
val isValid: Boolean                        // Schedule có hợp lệ không
val validationErrors: List<String>          // Danh sách lỗi validation
val validMediaCount: Int                    // Số media hợp lệ
val invalidMediaCount: Int                  // Số media không hợp lệ
```

#### **D. Thông tin tính toán với Server**

```kotlin
val serverTotalDurationMs: Long?           // TongThoiLuongPhat từ server (milliseconds)
val serverTotalDurationString: String?       // TongThoiLuongPhat từ server (HH:mm:ss)
val durationMatch: Boolean                   // Duration có khớp với server không
val durationDifferenceMs: Long              // Sự khác biệt duration (calculated - server)
```

#### **E. Thông tin tính toán Timing**

```kotlin
val startTime: Long                         // Thời điểm bắt đầu schedule (timestamp)
val endTime: Long                           // Thời điểm kết thúc schedule (timestamp)
val estimatedEndTime: Long                  // Thời điểm kết thúc ước tính (startTime + totalDurationMs)
```

#### **F. Thông tin tính toán Preload**

```kotlin
val preloadBeforeEndMs: Long                // Preload trước khi hết X giây (default: 10000ms)
val preloadTimings: Map<Int, Long>         // Map<index, preloadStartTimeMs>
```

#### **F.1. Thông tin tính toán Transition Timing**

```kotlin
val crossfadeDurationMs: Long                // Thời lượng crossfade (default: 400ms)
val fadeOutTimings: Map<Int, Long>          // Map<index, fadeOutStartTimeMs>
val fadeInTimings: Map<Int, Long>           // Map<index, fadeInStartTimeMs>
val transitionReadyTimeMs: Map<Int, Long>    // Map<index, thời điểm media sẵn sàng để transition>
```

#### **G. Thông tin tính toán Progress**

```kotlin
val currentIndex: Int                       // Index media đang play (0-based)
val currentMedia: MediaPlaybackItem?        // Media đang play
val playedMediaCount: Int                    // Số media đã play
val remainingMediaCount: Int                 // Số media còn lại
val progressPercent: Float                   // Progress của schedule (0-100)
```

---

### **Phương thức (Methods)**:

#### **A. Constructor/Factory**

```kotlin
companion object {
    fun create(
        mediaList: List<Media>,
        schedule: Schedule? = null,
        preloadBeforeEndMs: Long = 10000L
    ): PlaybackSchedule
}
```

#### **B. Tính toán Duration**

```kotlin
private fun calculateTotalDuration(): Long
private fun validateDurationWithServer(): Boolean
```

#### **C. Tính toán Playback Items**

```kotlin
private fun calculatePlaybackItems(
    mediaList: List<Media>,
    preloadBeforeEndMs: Long
): List<MediaPlaybackItem>
```

#### **D. Tính toán Timing**

```kotlin
private fun calculateTimings()
private fun calculatePreloadTimings(): Map<Int, Long>
```

#### **E. Validation**

```kotlin
fun validate(): ValidationResult
private fun validateSchedule(): Boolean
private fun validateMediaList(): Boolean
```

#### **F. Query/Get Media**

```kotlin
fun getMediaByIndex(index: Int): MediaPlaybackItem?
fun getNextMedia(currentIndex: Int): MediaPlaybackItem?
fun getPreviousMedia(currentIndex: Int): MediaPlaybackItem?
fun getMediaById(mediaId: Int): MediaPlaybackItem?
```

#### **G. Progress Tracking**

```kotlin
fun updateProgress(currentIndex: Int)
fun getProgressPercent(currentIndex: Int): Float
fun getRemainingDurationMs(currentIndex: Int): Long
```

#### **H. Utility**

```kotlin
fun getMediaTypeCount(mediaType: MediaType): Int
fun getTotalFileSizeBytes(): Long
fun getTotalFileSizeFormatted(): String
fun hasPDF(): Boolean
fun hasVideo(): Boolean
fun hasImage(): Boolean
fun hasPPTX(): Boolean
```

---

## 📦 CLASS 3: PlaybackScheduleCalculator

### **Mục đích**: Factory/Calculator để tạo PlaybackSchedule từ dữ liệu CMS

### **Thuộc tính (Properties)**:

#### **A. Configuration**

```kotlin
companion object {
    const val DEFAULT_PRELOAD_BEFORE_END_MS = 10000L  // 10 giây
    const val DEFAULT_DURATION_MS = 60000L            // 1 phút (nếu parse lỗi)
    const val DURATION_VALIDATION_TOLERANCE_MS = 1000L // Cho phép sai lệch 1 giây
    const val CROSSFADE_DURATION_MS = 400L            // 400ms cho fade in/out
    const val TRANSITION_BUFFER_MS = 500L              // 500ms buffer trước khi transition
}
```

---

### **Phương thức (Methods)**:

#### **A. Factory Methods**

```kotlin
fun createFromSchedule(
    schedule: Schedule,
    preloadBeforeEndMs: Long = DEFAULT_PRELOAD_BEFORE_END_MS
): PlaybackSchedule

fun createFromMediaList(
    mediaList: List<Media>,
    schedule: Schedule? = null,
    preloadBeforeEndMs: Long = DEFAULT_PRELOAD_BEFORE_END_MS
): PlaybackSchedule

fun createFromScheduleList(
    scheduleList: List<Schedule>,
    preloadBeforeEndMs: Long = DEFAULT_PRELOAD_BEFORE_END_MS
): PlaybackSchedule
```

#### **B. Tính toán Duration**

```kotlin
fun parseDuration(durationStr: String): Long
fun formatDuration(durationMs: Long): String
fun calculateTotalDuration(mediaList: List<Media>): Long
```

#### **C. Tính toán Validation**

```kotlin
fun validateDuration(
    calculatedMs: Long,
    serverMs: Long?,
    toleranceMs: Long = DURATION_VALIDATION_TOLERANCE_MS
): Boolean

fun validateMedia(media: Media): ValidationResult
```

#### **D. Tính toán Media Type**

```kotlin
fun determineMediaType(media: Media): MediaType
```

#### **E. Utility**

```kotlin
fun normalizeUrl(url: String?): String?
fun extractFileName(url: String?): String?
fun formatFileSize(bytes: Long): String
```

---

## 🔄 LUỒNG XỬ LÝ

### **Phase 1: Nhận dữ liệu từ CMS**

```
CMS API → ScheduleV2Response
    ↓
Parse JSON → List<Schedule>
    ↓
Extract → List<Media>
```

---

### **Phase 2: Tính toán và tạo PlaybackSchedule**

```
List<Media> + Schedule
    ↓
PlaybackScheduleCalculator.createFromMediaList()
    ↓
For each Media:
    - Parse duration (HH:mm:ss → ms)
    - Determine media type
    - Calculate timing (start, end, preload)
    - Calculate index (current, next, previous)
    - Validate media
    ↓
Create MediaPlaybackItem
    ↓
Calculate total duration
    ↓
Validate with server (TongThoiLuongPhat)
    ↓
Create PlaybackSchedule
```

---

### **Phase 3: Sử dụng PlaybackSchedule**

```
PlaybackSchedule
    ↓
InfiniteLoopController.startPlaylist(playbackSchedule)
    ↓
For each iteration:
    - Get current MediaPlaybackItem
    - Get duration (đã tính sẵn)
    - Get preload timing (đã tính sẵn)
    - Get next index (đã tính sẵn)
    ↓
Play media theo tính toán đã có
```

---

## 📊 CHI TIẾT TÍNH TOÁN

### **1. Tính toán Duration**

#### **A. Parse Duration String**

```kotlin
Input: "00:01:00" (HH:mm:ss)
Process:
    1. Split by ":"
    2. Parse hours, minutes, seconds
    3. Calculate: (hours * 3600 + minutes * 60 + seconds) * 1000
Output: 60000ms
```

#### **B. Calculate Total Duration**

```kotlin
Input: List<MediaPlaybackItem>
Process:
    1. Sum all durationMs
    2. Format total duration
Output: totalDurationMs, totalDurationFormatted
```

#### **C. Validate with Server**

```kotlin
Input: calculatedMs, serverString (HH:mm:ss)
Process:
    1. Parse serverString → serverMs
    2. Calculate difference: |calculatedMs - serverMs|
    3. Check if difference <= tolerance
Output: durationMatch (Boolean)
```

---

### **2. Tính toán Timing**

#### **A. Calculate Start/End Time**

```kotlin
For MediaPlaybackItem[i]:
    startTimeMs = cumulativeDurationMs (tổng duration từ 0 đến i-1)
    endTimeMs = startTimeMs + durationMs
```

#### **B. Calculate Preload Timing**

```kotlin
For MediaPlaybackItem[i]:
    preloadDelayMs = durationMs - PRELOAD_BEFORE_END_MS
    preloadStartTimeMs = startTimeMs + preloadDelayMs
```

#### **C. Calculate Cumulative Duration**

```kotlin
cumulativeDurationMs[0] = 0
cumulativeDurationMs[i] = cumulativeDurationMs[i-1] + durationMs[i-1]
```

#### **D. Calculate Transition Timing (Chuyển cảnh mượt)**

```kotlin
For MediaPlaybackItem[i]:
    // Fade out media hiện tại (trước khi kết thúc)
    fadeOutStartTimeMs = endTimeMs - CROSSFADE_DURATION_MS
    fadeOutEndTimeMs = endTimeMs

    // Fade in media tiếp theo (sau khi fade out xong)
    fadeInStartTimeMs = endTimeMs  // Bắt đầu fade in ngay sau khi fade out xong
    fadeInEndTimeMs = fadeInStartTimeMs + CROSSFADE_DURATION_MS

    // Transition duration = thời gian fade out + fade in
    transitionDurationMs = CROSSFADE_DURATION_MS * 2  // 400ms * 2 = 800ms

    // Media tiếp theo phải sẵn sàng TRƯỚC khi fade out bắt đầu
    // → Preload phải hoàn thành TRƯỚC fadeOutStartTimeMs
    transitionReadyTimeMs = fadeOutStartTimeMs - BUFFER_TIME_MS  // Buffer để đảm bảo
```

**Lưu ý**:

- Fade out và fade in có thể overlap (crossfade) để mượt mà hơn
- Preload phải hoàn thành TRƯỚC khi fade out bắt đầu để không bị giật
- Buffer time để đảm bảo media đã sẵn sàng trước khi transition

---

### **3. Tính toán Index**

#### **A. Calculate Next/Previous Index**

```kotlin
For MediaPlaybackItem[i]:
    nextIndex = (i + 1) % playlistSize  // Loop vô hạn
    previousIndex = (i - 1 + playlistSize) % playlistSize
```

---

### **4. Tính toán Progress**

#### **A. Calculate Progress Percent**

```kotlin
For MediaPlaybackItem[i]:
    progressPercent = (cumulativeDurationMs / totalDurationMs) * 100
```

---

### **5. Tính toán PDF (nếu là PDF)**

#### **A. Calculate Page Duration**

```kotlin
If mediaType == PDF:
    totalPages = getTotalPagesFromFile()  // Cần mở file để đếm
    pageDurationMs = durationMs / totalPages
    pageChangeIntervalMs = pageDurationMs
```

**Lưu ý**: Cần mở file PDF để đếm số trang, có thể làm async sau khi download.

---

## 🎯 LỢI ÍCH CỦA BỘ KHUNG

### **1. Tính toán từ đầu**

- ✅ Biết tổng thời lượng playlist từ đầu
- ✅ Biết timing của tất cả media từ đầu
- ✅ Biết khi nào cần preload từ đầu

### **2. Validation**

- ✅ Validate duration với server
- ✅ Validate media trước khi play
- ✅ Phát hiện lỗi sớm

### **3. Performance**

- ✅ Không cần tính toán lại mỗi lần play
- ✅ Cache tất cả thông tin tính toán
- ✅ Query nhanh (getNextMedia, getPreviousMedia)

### **4. Maintainability**

- ✅ Tách biệt logic tính toán và logic play
- ✅ Dễ test (có thể test tính toán riêng)
- ✅ Dễ mở rộng (thêm tính toán mới)

### **5. Debugging**

- ✅ Có thể log tất cả tính toán từ đầu
- ✅ Dễ debug timing issues
- ✅ Có thể export PlaybackSchedule để kiểm tra

---

## 📋 CHECKLIST IMPLEMENTATION

### **Phase 1: Tạo Class Structure**

- [ ] Tạo `MediaPlaybackItem` class với tất cả properties
- [ ] Tạo `PlaybackSchedule` class với tất cả properties
- [ ] Tạo `PlaybackScheduleCalculator` class với tất cả methods

### **Phase 2: Implement Tính toán Duration**

- [ ] Implement `parseDuration()` (HH:mm:ss → ms)
- [ ] Implement `calculateTotalDuration()`
- [ ] Implement `validateDurationWithServer()`

### **Phase 3: Implement Tính toán Timing**

- [ ] Implement `calculateTiming()` cho MediaPlaybackItem
- [ ] Implement `calculatePreloadTimings()`
- [ ] Implement `calculateCumulativeDuration()`

### **Phase 4: Implement Tính toán Index**

- [ ] Implement `calculateIndexes()` (next, previous)
- [ ] Implement loop logic (vô hạn)

### **Phase 5: Implement Validation**

- [ ] Implement `validateMedia()`
- [ ] Implement `validateSchedule()`
- [ ] Implement `validateFile()`

### **Phase 6: Implement Factory Methods**

- [ ] Implement `createFromMediaList()`
- [ ] Implement `createFromSchedule()`
- [ ] Implement `createFromScheduleList()`

### **Phase 7: Integration**

- [ ] Integrate với `MainViewModel.getPlaySchedule()`
- [ ] Integrate với `InfiniteLoopController.startPlaylist()`
- [ ] Update `playLoop()` để dùng PlaybackSchedule

### **Phase 8: Testing**

- [ ] Test parse duration
- [ ] Test calculate total duration
- [ ] Test validate with server
- [ ] Test timing calculations
- [ ] Test index calculations
- [ ] Test progress tracking

---

## 🔍 VÍ DỤ SỬ DỤNG

### **1. Tạo PlaybackSchedule từ CMS Data**

```kotlin
// Nhận dữ liệu từ CMS
val scheduleList: List<Schedule> = cmsRepo.getScheduleInfoList(hardwareKey)

// Aggregate media từ tất cả schedules
val mediaList = scheduleList.flatMap { it.listMedia ?: emptyList() }

// Tính toán và tạo PlaybackSchedule
val playbackSchedule = PlaybackScheduleCalculator.createFromMediaList(
    mediaList = mediaList,
    schedule = scheduleList.firstOrNull(),
    preloadBeforeEndMs = 10000L
)

// Validate
if (!playbackSchedule.isValid) {
    Log.e(TAG, "PlaybackSchedule invalid: ${playbackSchedule.validationErrors}")
    return
}

// Log thông tin
Log.d(TAG, "Total duration: ${playbackSchedule.totalDurationFormatted}")
Log.d(TAG, "Duration match with server: ${playbackSchedule.durationMatch}")
```

---

### **2. Sử dụng PlaybackSchedule trong InfiniteLoopController**

```kotlin
fun startPlaylist(playbackSchedule: PlaybackSchedule) {
    this.playbackSchedule = playbackSchedule
    this.playlist = playbackSchedule.playbackItems.map { it.originalMedia }

    // Bắt đầu play
    loopJob = scope.launch {
        playLoop()
    }
}

private suspend fun playLoop() {
    while (coroutineContext.isActive) {
        val currentItem = playbackSchedule.getMediaByIndex(currentIndex)

        // Dùng duration đã tính sẵn
        val duration = currentItem.durationMs

        // Dùng preload timing đã tính sẵn
        val preloadTime = currentItem.preloadDelayMs

        // Dùng next index đã tính sẵn
        val nextIndex = currentItem.nextIndex

        // Play media...
    }
}
```

---

## ✅ KẾT LUẬN

**Bộ khung này sẽ**:

1. ✅ Tính toán tất cả thông tin từ đầu khi nhận dữ liệu
2. ✅ Tạo object mới (`PlaybackSchedule`) chứa tất cả tính toán
3. ✅ Trình chiếu theo tính toán đã có sẵn
4. ✅ Validate với server
5. ✅ Dễ maintain và mở rộng

**Lợi ích**:

- ✅ Performance tốt hơn (không tính toán lại)
- ✅ Code rõ ràng hơn (tách biệt tính toán và play)
- ✅ Dễ debug (có thể log tất cả tính toán)
- ✅ Dễ test (test tính toán riêng)
