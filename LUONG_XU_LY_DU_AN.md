# LUỒNG XỬ LÝ DỰ ÁN SMART SIGNAGE

## 📋 MỤC LỤC
1. [Tổng quan kiến trúc](#tổng-quan-kiến-trúc)
2. [Luồng nhận dữ liệu từ CMS](#luồng-nhận-dữ-liệu-từ-cms)
3. [Luồng xử lý và render media](#luồng-xử-lý-và-render-media)
4. [Chi tiết các hàm xử lý](#chi-tiết-các-hàm-xử-lý)
5. [Xử lý từng loại media](#xử-lý-từng-loại-media)

---

## 🏗️ TỔNG QUAN KIẾN TRÚC

### **Cấu trúc lớp (Layered Architecture)**

```
┌─────────────────────────────────────────┐
│         UI Layer (MainActivity)         │
│  - MainActivity.kt                      │
│  - PlayerView.kt                         │
└─────────────────┬───────────────────────┘
                  │
┌─────────────────▼───────────────────────┐
│      Controller Layer                    │
│  - InfiniteLoopController.kt             │
│  - MainViewModel.kt                      │
└─────────────────┬───────────────────────┘
                  │
┌─────────────────▼───────────────────────┐
│      Repository Layer                    │
│  - CmsRepo.kt                            │
│  - ICmsRepo.kt                           │
└─────────────────┬───────────────────────┘
                  │
┌─────────────────▼───────────────────────┐
│      Renderer Layer                      │
│  - MediaRendererFactory.kt               │
│  - ImageRenderer.kt                      │
│  - VideoRenderer.kt                      │
│  - PdfRendererWrapper.kt                 │
└─────────────────┬───────────────────────┘
                  │
┌─────────────────▼───────────────────────┐
│      Network Layer                       │
│  - ApiService.kt                         │
│  - NetworkFactory.kt                     │
└─────────────────────────────────────────┘
```

---

## 📥 LUỒNG NHẬN DỮ LIỆU TỪ CMS

### **1. Khởi tạo ứng dụng**

```
MainApplication.onCreate()
    ↓
AppPreferences.init()
    ↓
AppData.getInstance().loadData()
```

**File**: `MainApplication.kt`
- Khởi tạo preferences và data
- Set exception handler

---

### **2. MainActivity khởi động**

```
MainActivity.onCreate()
    ↓
checkPerm() → Request permissions
    ↓
viewModel.checkDisplayReady()
    ↓
initSyncDataWork() → ScheduleTimerTask
```

**File**: `MainActivity.kt`
- Kiểm tra permissions
- Kiểm tra display ready
- Khởi động sync data timer

---

### **3. Sync Schedule từ CMS**

```
ScheduleTimerTask.run()
    ↓
syncDataSchedule()
    ↓
EventBus.post(StartSyncDataEvent)
    ↓
MainActivity.onStartSyncDataEvent()
    ↓
viewModel.startSyncData()
    ↓
CmsRepo.getScheduleInfoList(hardwareKey)
    ↓
ApiService.getScheduleV2(hardwareKey)
    ↓
Convert Schedule → ScheduleInfo
    ↓
AppPreferences.readyScheduleList = scheduleList
    ↓
EventBus.post(EndSyncDataEvent)
    ↓
MainActivity.onEndSyncDataEvent()
    ↓
viewModel.endSyncData(isNewSchedule)
    ↓
viewModel.getPlaySchedule(isNewSchedule)
```

**Files liên quan**:
- `ScheduleTimerTask.kt`: Timer task sync schedule
- `CmsRepo.kt`: Repository xử lý API calls
- `MainViewModel.kt`: ViewModel quản lý logic
- `MainActivity.kt`: UI layer nhận events

---

### **4. Lấy danh sách Media**

```
MainViewModel.getPlaySchedule()
    ↓
getReadyMediaList()
    ↓
PlayScheduleInfo.getAllMedia()
    ↓
Aggregate all media from all schedules
    ↓
mediaListLiveData.postValue(mediaList)
    ↓
MainActivity.observe(mediaListLiveData)
    ↓
playerView.setPlayList(mediaList)
```

**Files liên quan**:
- `MainViewModel.kt`: `getPlaySchedule()`, `getReadyMediaList()`
- `PlayScheduleInfo.kt`: `getAllMedia()`
- `MainActivity.kt`: Observer `mediaListLiveData`
- `PlayerView.kt`: `setPlayList()`

---

## 🎬 LUỒNG XỬ LÝ VÀ RENDER MEDIA

### **1. Download Media**

```
PlayerView.setPlayList(mediaList)
    ↓
downloadAllMedia(mediaList)
    ↓
For each media:
    downloadUrlFile(context, urlDownload)
    ↓
FileUtils.getUrlFromFile() → Get local URI
    ↓
Create Media with local URI
    ↓
onComplete(downloadedMediaList)
    ↓
infiniteLoopController.startPlaylist(downloadedMediaList)
```

**File**: `PlayerView.kt`
- `setPlayList()`: Entry point
- `downloadAllMedia()`: Download tất cả media
- `downloadUrlFile()`: Download từng file

---

### **2. Infinite Loop Controller**

```
InfiniteLoopController.startPlaylist(playlist)
    ↓
setCurrentIndexSafe(0)
    ↓
playLoop() [Coroutine]
    ↓
while (isActive && playlist.isNotEmpty()):
    ├─ Step 1: playCurrentMedia()
    ├─ Step 2: Wait duration + preloadNextMedia()
    ├─ Step 3: fadeOutCurrentMedia()
    ├─ Step 4: Save oldRenderer
    ├─ Step 5: Release oldRenderer
    ├─ Step 6: renderNextMediaToCurrent()
    └─ Step 7: Update index
```

**File**: `InfiniteLoopController.kt`
- `startPlaylist()`: Bắt đầu playlist
- `playLoop()`: Loop vô hạn
- `playCurrentMedia()`: Play media hiện tại
- `preloadNextMedia()`: Preload media tiếp theo
- `renderNextMediaToCurrent()`: Render media mới

---

### **3. Render Media**

```
InfiniteLoopController.playCurrentMedia()
    ↓
MediaRendererFactory.createRenderer(context, media)
    ↓
[ImageRenderer | VideoRenderer | PdfRendererWrapper]
    ↓
renderer.render(container, media)
    ↓
[Render vào currentContainer]
```

**Files liên quan**:
- `MediaRendererFactory.kt`: Factory tạo renderer
- `ImageRenderer.kt`: Render image
- `VideoRenderer.kt`: Render video
- `PdfRendererWrapper.kt`: Render PDF

---

## 🔧 CHI TIẾT CÁC HÀM XỬ LÝ

### **A. Repository Layer (CmsRepo.kt)**

#### **1. getScheduleInfoList(hardwareKey: String): List<Schedule>**

**Chức năng**: Lấy danh sách schedule từ CMS API

**Luồng xử lý**:
```kotlin
1. Tạo SOAP service
2. Gọi API: soapService.getScheduleV2(hardwareKey)
3. Validate response.data
4. Return scheduleData.lichPhat
```

**Input**: `hardwareKey` (String)
**Output**: `List<Schedule>`

---

#### **2. getListMedia(): List<MediaInfo>**

**Chức năng**: Lấy danh sách media từ CMS API (pagination)

**Luồng xử lý**:
```kotlin
1. Tạo REST service
2. Loop pagination (start = 0, length = 50):
   - Gọi API: resfulService.getMediaList(start, length)
   - Map response → MediaInfo
   - Add to result
   - start += length
   - Break nếu mediaList.size < length
3. Return result
```

**Input**: None
**Output**: `List<MediaInfo>`

---

#### **3. downLoadMedia(mediaInfo: MediaInfo): String?**

**Chức năng**: Download media file từ CMS

**Luồng xử lý**:
```kotlin
1. Tạo REST service
2. Gọi API: resfulService.downloadMedia(mediaInfo.mediaId)
3. Get bytes from ResponseBody
4. Check systemPath type (DocumentTree or File)
5. Create file:
   - DocumentTree: DocumentFile.createFile()
   - File: File(systemPath, mediaName)
6. Write bytes to file
7. Return file URI
```

**Input**: `mediaInfo` (MediaInfo)
**Output**: `String?` (File URI)

---

### **B. ViewModel Layer (MainViewModel.kt)**

#### **1. getPlaySchedule(isNewSchedule: Boolean)**

**Chức năng**: Lấy danh sách media từ schedules

**Luồng xử lý**:
```kotlin
1. Load playScheduleInfoList from AppPreferences.readyScheduleList
2. Convert to PlayScheduleInfo list
3. getReadyMediaList():
   - Loop through all PlayScheduleInfo
   - Call getAllMedia() for each
   - Aggregate all media
4. Post to mediaListLiveData
```

**Input**: `isNewSchedule` (Boolean)
**Output**: None (post to LiveData)

---

#### **2. getReadyMediaList(): List<Media>**

**Chức năng**: Aggregate media từ tất cả schedules

**Luồng xử lý**:
```kotlin
1. Create allMediaList = mutableListOf<Media>()
2. Loop through playScheduleInfoList:
   - Call scheduleInfo.getAllMedia()
   - Add all media to allMediaList
3. Return allMediaList
```

**Input**: None
**Output**: `List<Media>`

---

### **C. Controller Layer (InfiniteLoopController.kt)**

#### **1. startPlaylist(playlist: List<Media>)**

**Chức năng**: Bắt đầu playlist

**Luồng xử lý**:
```kotlin
1. Validate playlist (not empty)
2. Set this.playlist = playlist
3. setCurrentIndexSafe(0) [runBlocking]
4. Cancel old loopJob
5. Launch playLoop() in coroutine
```

**Input**: `playlist` (List<Media>)
**Output**: None

---

#### **2. playLoop() [suspend]**

**Chức năng**: Loop vô hạn play media

**Luồng xử lý**:
```kotlin
while (isActive && playlist.isNotEmpty()):
    1. Get startIndex = getCurrentIndexSafe()
    2. Step 1: playCurrentMedia()
       - If skipped → delay 2s → continue
       - If failed → skip to next → delay 2s → continue
    3. Step 2: Wait duration + preload
       - Calculate preloadTime = duration - PRELOAD_BEFORE_END_MS
       - If preloadTime > 0:
         * delay(preloadTime)
         * preloadNextMedia() [download/cache only]
         * delay(PRELOAD_BEFORE_END_MS)
       - Else: delay(duration)
    4. Step 3: fadeOutCurrentMedia() [400ms]
    5. Step 4: Save oldRenderer = currentRenderer
    6. Step 5: Release oldRenderer
    7. Step 6: Render next media
       - Calculate nextIndex = getNextIndex()
       - renderNextMediaToCurrent(nextMedia)
       - fadeInCurrentMedia() [400ms]
    8. Step 7: Update index
       - setCurrentIndexSafe(nextIndex)
```

**Input**: None
**Output**: None (infinite loop)

---

#### **3. playCurrentMedia() [suspend]: Boolean**

**Chức năng**: Play media hiện tại với retry logic

**Luồng xử lý**:
```kotlin
1. Get currentIndex = getCurrentIndexSafe()
2. Get media = playlist[currentIndex]
3. Validate media (MediaValidator.validate())
4. Retry with MediaRetryManager:
   - Create renderer: MediaRendererFactory.createRenderer()
   - renderer.render(currentContainer, media)
   - Set currentRenderer = renderer
5. If success:
   - listener?.onMediaStarted(media)
   - Return true
6. If failed:
   - Skip to next index
   - Return false
```

**Input**: None
**Output**: `Boolean` (success/failed)

---

#### **4. preloadNextMedia() [suspend]**

**Chức năng**: Preload media tiếp theo (download/cache only, không render)

**Luồng xử lý**:
```kotlin
1. Get nextIndex = getNextIndex()
2. Get media = playlist[nextIndex]
3. Validate media
4. Check memory (MediaMemoryManager)
5. Retry with MediaRetryManager:
   - MediaPreloadManager.preloadMedia(context, media)
   - [CHỈ download/cache, KHÔNG render]
6. If success:
   - listener?.onMediaPreloaded(media)
```

**Input**: None
**Output**: None

---

#### **5. renderNextMediaToCurrent(media: Media) [suspend]**

**Chức năng**: Render media mới vào currentContainer

**Luồng xử lý**:
```kotlin
1. Clear currentContainer (removeAllViews)
2. Set currentContainer.alpha = 0f (invisible)
3. Create renderer: MediaRendererFactory.createRenderer()
4. Set currentRenderer = renderer
5. renderer.render(currentContainer, media)
```

**Input**: `media` (Media)
**Output**: None

---

### **D. Factory Layer (MediaRendererFactory.kt)**

#### **1. createRenderer(context: Context, media: Media): MediaRenderer**

**Chức năng**: Tạo renderer phù hợp theo media type

**Luồng xử lý**:
```kotlin
1. getMediaType(media):
   - Check media.mediaType
   - Check file extension
   - Return: IMAGE | VIDEO | PDF | PPTX
2. when (mediaType):
   - IMAGE → ImageRenderer()
   - VIDEO → VideoRenderer(context)
   - PDF → PdfRendererWrapper()
   - PPTX → ImageRenderer() [fallback]
```

**Input**: `context` (Context), `media` (Media)
**Output**: `MediaRenderer`

---

#### **2. getMediaType(media: Media): MediaType**

**Chức năng**: Xác định loại media

**Luồng xử lý**:
```kotlin
1. Get fileName = media.urlFile?.lowercase()
2. Get mediaType = media.mediaType?.lowercase()
3. Check:
   - Video: mediaType == "video" || .mp4/.avi/.mov/.mkv
   - PDF: mediaType == "pdf" || .pdf
   - PPTX: mediaType == "pptx"/"ppt" || .pptx/.ppt
   - Image: default
```

**Input**: `media` (Media)
**Output**: `MediaType` enum

---

## 🎨 XỬ LÝ TỪNG LOẠI MEDIA

### **1. IMAGE RENDERER (ImageRenderer.kt)**

#### **render(container: ViewGroup, media: Media)**

**Chức năng**: Render image vào container

**Luồng xử lý**:
```kotlin
1. Set currentContainer = container
2. Remove old views (removeAllViews)
3. Create AppCompatImageView:
   - LayoutParams: MATCH_PARENT x MATCH_PARENT
   - ScaleType: CENTER_INSIDE
   - Background: WHITE
4. Add ImageView to container
5. Get file path: FileUtils.getUrlFromFile()
6. Load image: ImageLoaderFactory.coil().loadImage()
```

**Công nghệ**: Coil Image Loader

---

#### **preload(media: Media) [suspend]: Boolean**

**Chức năng**: Preload image (cache)

**Luồng xử lý**:
```kotlin
1. Get file path: FileUtils.getUrlFromFile()
2. CoilImageLoader.preloadImage(filePath)
3. Return true/false
```

---

#### **release()**

**Chức năng**: Release resources

**Luồng xử lý**:
```kotlin
1. Set ImageView.drawable = null
2. Remove all views from container
3. Clear references
```

---

### **2. VIDEO RENDERER (VideoRenderer.kt)**

#### **render(container: ViewGroup, media: Media)**

**Chức năng**: Render video vào container

**Luồng xử lý**:
```kotlin
1. Set currentContainer = container
2. Release old player (if any)
3. Create ExoPlayerManager(context)
4. Create PlayerView:
   - LayoutParams: MATCH_PARENT x MATCH_PARENT
   - useController = false
5. Remove old views, add PlayerView
6. Attach ExoPlayer to PlayerView
7. Get file path: FileUtils.getUrlFromFile()
8. Load video: exoPlayerManager.loadVideo(filePath)
9. Play: exoPlayerManager.play()
```

**Công nghệ**: ExoPlayer (Media3)

---

#### **preload(media: Media) [suspend]: Boolean**

**Chức năng**: Preload video (tải vài MB đầu)

**Luồng xử lý**:
```kotlin
1. Get file path: FileUtils.getUrlFromFile()
2. Create temp ExoPlayerManager
3. exoPlayerManager.preloadVideo(filePath)
4. Return true/false
```

---

#### **release()**

**Chức năng**: Release resources

**Luồng xử lý**:
```kotlin
1. exoPlayerManager.releasePlayer()
2. Remove all views from container
3. Clear references
```

---

### **3. PDF RENDERER (PdfRendererWrapper.kt)**

#### **render(container: ViewGroup, media: Media)**

**Chức năng**: Render PDF vào container

**Luồng xử lý**:
```kotlin
1. Release old resources (if any)
2. Reset isReleased = false
3. Set currentContainer = container
4. Determine container type (CURRENT/NEXT) from tag
5. Remove old views
6. Create AppCompatImageView:
   - LayoutParams: MATCH_PARENT x MATCH_PARENT
   - ScaleType: CENTER_INSIDE
   - Background: WHITE
7. Add ImageView to container
8. Get file path: FileUtils.getUrlFromFile()
9. Open PDF:
   - ParcelFileDescriptor.open(file, MODE_READ_ONLY)
   - PdfRenderer(pdfFileDescriptor)
   - totalPages = pdfRenderer.pageCount
10. Start auto page change: startAutoPageChange(media)
```

**Công nghệ**: Android PdfRenderer (native)

---

#### **startAutoPageChange(media: Media)**

**Chức năng**: Tự động chuyển trang PDF

**Luồng xử lý**:
```kotlin
1. Calculate pageDuration from media.thoiLuongTrinhChieu
2. Create CoroutineScope
3. Launch coroutine:
   while (isActive && !isReleased):
     - renderPage(currentPage)
     - delay(pageDuration)
     - currentPage++
     - If currentPage >= totalPages:
       * currentPage = 0 (loop)
```

---

#### **renderPage(pageIndex: Int)**

**Chức năng**: Render một trang PDF

**Luồng xử lý**:
```kotlin
1. Check isReleased → return if true
2. Check container/ImageView valid → return if null
3. Open page: pdfRenderer.openPage(pageIndex)
4. Get page dimensions
5. Create Bitmap:
   - width = page.width
   - height = page.height
   - config = ARGB_8888
6. Render to Bitmap: page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
7. Close page
8. Set Bitmap to ImageView (Main thread)
```

---

#### **release()**

**Chức năng**: Release resources

**Luồng xử lý**:
```kotlin
1. Set isReleased = true
2. Cancel autoPageChangeJob
3. Close pdfRenderer
4. Close pdfFileDescriptor
5. Remove all views from container
6. Clear references
```

---

## 📊 SƠ ĐỒ LUỒNG TỔNG QUAN

```
┌─────────────────────────────────────────────────────────────┐
│                    CMS API                                   │
└────────────────────┬────────────────────────────────────────┘
                     │
                     ▼
┌─────────────────────────────────────────────────────────────┐
│  ScheduleTimerTask → CmsRepo.getScheduleInfoList()          │
│  → AppPreferences.readyScheduleList                          │
└────────────────────┬────────────────────────────────────────┘
                     │
                     ▼
┌─────────────────────────────────────────────────────────────┐
│  MainViewModel.getPlaySchedule()                             │
│  → getReadyMediaList()                                       │
│  → mediaListLiveData.postValue()                             │
└────────────────────┬────────────────────────────────────────┘
                     │
                     ▼
┌─────────────────────────────────────────────────────────────┐
│  MainActivity.observe(mediaListLiveData)                    │
│  → playerView.setPlayList(mediaList)                         │
└────────────────────┬────────────────────────────────────────┘
                     │
                     ▼
┌─────────────────────────────────────────────────────────────┐
│  PlayerView.downloadAllMedia()                               │
│  → downloadUrlFile() (for each media)                        │
│  → onComplete(downloadedMediaList)                           │
└────────────────────┬────────────────────────────────────────┘
                     │
                     ▼
┌─────────────────────────────────────────────────────────────┐
│  InfiniteLoopController.startPlaylist()                      │
│  → playLoop() [Coroutine]                                    │
└────────────────────┬────────────────────────────────────────┘
                     │
                     ▼
┌─────────────────────────────────────────────────────────────┐
│  playLoop() - Infinite Loop:                                 │
│  1. playCurrentMedia()                                       │
│  2. Wait duration + preloadNextMedia()                      │
│  3. fadeOutCurrentMedia()                                    │
│  4. Release oldRenderer                                      │
│  5. renderNextMediaToCurrent()                               │
│  6. fadeInCurrentMedia()                                      │
│  7. Update index                                              │
└────────────────────┬────────────────────────────────────────┘
                     │
                     ▼
┌─────────────────────────────────────────────────────────────┐
│  MediaRendererFactory.createRenderer()                        │
│  → [ImageRenderer | VideoRenderer | PdfRendererWrapper]     │
│  → renderer.render(container, media)                        │
└─────────────────────────────────────────────────────────────┘
```

---

## 🔑 CÁC ĐIỂM QUAN TRỌNG

### **1. Double View Pattern**
- `currentContainer`: Hiển thị media hiện tại
- `nextContainer`: Preload media tiếp theo (không dùng nữa, đã chuyển sang in-place transition)

### **2. Thread Safety**
- `indexMutex`: Bảo vệ `currentIndex` (Mutex)
- `AtomicInteger`: Counter cho download progress

### **3. Memory Management**
- `MediaMemoryManager`: Quản lý memory
- `forceGCIfNeeded()`: Force GC khi cần

### **4. Error Handling**
- `MediaRetryManager`: Retry logic với exponential backoff
- `MediaErrorHandler`: Xử lý lỗi chung
- `MediaValidator`: Validate media trước khi render

### **5. Preload Strategy**
- Preload khi còn 10 giây trước khi hết media
- CHỈ download/cache, KHÔNG render
- Render khi transition (fade out → render → fade in)

---

## 📝 TÓM TẮT

1. **Nhận dữ liệu**: `ScheduleTimerTask` → `CmsRepo` → API → `AppPreferences`
2. **Xử lý**: `MainViewModel` → Aggregate media → `mediaListLiveData`
3. **Download**: `PlayerView` → Download all media → Local files
4. **Play**: `InfiniteLoopController` → Loop vô hạn → Render media
5. **Render**: `MediaRendererFactory` → Tạo renderer → Render vào container

**Các loại media**:
- **Image**: Coil Image Loader
- **Video**: ExoPlayer (Media3)
- **PDF**: Android PdfRenderer (native)

**Pattern**: Double View Pattern → In-place transition với fade

