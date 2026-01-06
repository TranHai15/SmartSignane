# Ghi chú về Hiệu ứng Hiển thị và Chuyển cảnh (Transition Notes)

Tài liệu này tóm tắt các cải tiến về mặt thị giác và kỹ thuật để tối ưu hóa trải nghiệm trình chiếu.

## 1. Cơ chế Chuyển cảnh Crossfade (Gối đầu)
Thay vì sử dụng cách chuyển cảnh đơn giản (mờ dần về đen rồi hiện cái mới), ứng dụng hiện đã sử dụng cơ chế **Double View Pattern**:
- **Khung hình A (Current):** Đang hiển thị cho người xem.
- **Khung hình B (Next):** Được render ngầm (invisible) trước khi Media A kết thúc 1-2 giây.
- **Animation:** Thực hiện thay đổi Alpha đồng thời: A (1.0 -> 0.0) và B (0.0 -> 1.0).
- **Kết quả:** Chuyển cảnh mượt mà, không có màn hình đen giữa các media.

## 2. Tối ưu hóa InfiniteLoopController
- Chuyển `currentContainer` và `nextContainer` sang dạng `var` để có thể hoán đổi (Swap) reference sau mỗi lần chuyển cảnh.
- Đảm bảo logic: Container nào vừa hiển thị xong sẽ được dọn dẹp (removeAllViews) và giải phóng bộ nhớ ngay lập tức.
- Thêm cơ chế **Retry** khi render Media tiếp theo để đảm bảo vòng lặp không bị dừng nếu một file bị lỗi nhẹ.

## 3. Cải thiện Hiệu ứng Ảnh (Image Effects)
- Tích hợp `crossfade(true)` vào Image Loader (Coil).
- Khi một bức ảnh được thay thế, nó sẽ có hiệu ứng hòa trộn nhẹ thay vì thay đổi đột ngột, giúp mắt người xem dễ chịu hơn.

## 4. Tối ưu hóa Video và PDF
- **Video:** Tăng `LoadControl` để buffer sẵn nhiều hơn, giúp video bắt đầu mượt mà ngay khi hiệu ứng crossfade diễn ra.
- **PDF:** Tách biệt luồng Render và luồng UI. Việc render trang PDF tiếp theo sẽ không làm "khựng" (jank) hiệu ứng chuyển cảnh đang diễn ra.

## 5. Cấu trúc File mới
- **`InfiniteLoopController.kt`**: Trái tim của hệ thống trình chiếu, quản lý việc điều phối các khung hình và hiệu ứng.
- **`CrossfadeTransitionManager.kt`**: Chứa các hàm hỗ trợ animation và swap container.

## 6. Hoàn thiện Tích hợp (Final Integration)
- **PlayAdsActivity Rewrite:** Đã viết lại hoàn toàn Activity chính để sử dụng `InfiniteLoopController` và Layout mới. Loại bỏ logic cũ (VideoView legacy).
- **Audio Crossfade:** Đã bổ sung logic điều chỉnh âm lượng (Volume Automation) vào quá trình chuyển cảnh. Âm thanh sẽ nhỏ dần (Fade Out) và lớn dần (Fade In) đồng bộ với hình ảnh, tránh hiện tượng âm thanh bị cắt đột ngột hoặc chồng chéo.
- **Data Flow:** ViewModel giờ đây cung cấp toàn bộ Playlist (List<Media>) một lần cho Controller tự quản lý vòng lặp, thay vì Activity phải hỏi từng bài.

---
*Lưu ý: Đối với file PPTX, hiện tại hệ thống sẽ mở thông qua ứng dụng bên thứ 3 (WPS Office/PowerPoint) để đảm bảo giữ được 100% hiệu ứng gốc của slide.*
