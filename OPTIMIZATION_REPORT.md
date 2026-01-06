# Báo Cáo Tối Ưu Hóa Hiển Thị Media

Tài liệu này tổng hợp các thay đổi kỹ thuật đã thực hiện để nâng cao hiệu năng và trải nghiệm hiển thị nội dung trên thiết bị SmartSignage.

## 1. Video (VideoRenderer & ExoPlayerManager)
**Mục tiêu:** Giảm giật lag, tăng độ ổn định khi mạng chập chờn, tối ưu tài nguyên.

*   **Tăng Buffer Size:** Cấu hình `DefaultLoadControl` với bộ đệm lớn hơn:
    *   Min Buffer: **15 giây** (tăng khả năng chịu đựng khi mất mạng ngắn hạn).
    *   Max Buffer: **50 giây**.
    *   Start Buffer: 2.5 giây.
*   **Ưu tiên Hardware Decoding:** Sử dụng `DefaultRenderersFactory` với chế độ `EXTENSION_RENDERER_MODE_OFF`. Điều này buộc ExoPlayer sử dụng các codec phần cứng (MediaCodec) của thiết bị thay vì decode bằng phần mềm, giúp giảm tải CPU và nhiệt độ.
*   **Fix Memory Leak:** Sửa lỗi trong hàm `preloadVideo`. Player được tạo ra để cache dữ liệu giờ đây sẽ được `release()` ngay sau khi buffer xong một phần nhỏ, tránh việc tạo ra hàng loạt instance chạy ngầm không được giải phóng.

## 2. Hình Ảnh (ImageRenderer & CoilImageLoader)
**Mục tiêu:** Chuyển cảnh mượt mà, tránh hiện tượng nháy hình (flickering).

*   **Enable Crossfade:** Đã bật tính năng `crossfade(true)` cho toàn bộ các request load ảnh qua Coil.
    *   Hiệu ứng: Khi ảnh mới load xong, nó sẽ mờ dần đè lên ảnh cũ (hoặc placeholder) thay vì thay thế đột ngột.
    *   Lợi ích: Tạo cảm giác ứng dụng mượt mà, chuyên nghiệp hơn ("cinematic feel").

## 3. PDF (PdfRendererWrapper)
**Mục tiêu:** Tránh block UI thread gây đơ ứng dụng ("Application Not Responding").

*   **Background Rendering:** Chuyển toàn bộ logic nặng (mở page, tính toán scale, render bitmap) vào `Dispatchers.IO`.
*   **UI Thread Safety:** Chỉ update `ImageView` trên Main thread sau khi bitmap đã sẵn sàng.
*   **Race Condition Fixes:** Thêm các check `isReleased` để đảm bảo không render hoặc crash nếu người dùng chuyển qua nội dung khác trước khi trang PDF load xong.

## 4. PPTX (PptxRenderer)
**Trạng thái:** Fallback sang ứng dụng ngoài.

*   Do Android không hỗ trợ native PPTX animation, giải pháp hiện tại là hiển thị màn hình chờ và nút bấm để mở file bằng ứng dụng chuyên dụng (WPS Office, PowerPoint) thông qua `Intent`.
*   Điều này đảm bảo hiển thị đúng định dạng gốc nhất có thể mà không cần convert server-side phức tạp ngay lập tức.

## Kết luận
Hệ thống hiển thị media hiện tại đã được tối ưu cho môi trường Digital Signage:
*   **Video:** Chạy ổn định hơn với buffer lớn.
*   **Image:** Chuyển cảnh đẹp hơn.
*   **PDF:** Không còn gây giật UI.
*   **PPTX:** Có giải pháp xử lý tạm thời an toàn.
