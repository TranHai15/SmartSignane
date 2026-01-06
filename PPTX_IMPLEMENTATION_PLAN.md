# Kế hoạch Triển khai Hiển thị PPTX có Hiệu ứng Animation

Tài liệu này đề xuất các phương án kỹ thuật để hiển thị tập tin PowerPoint (PPTX) trên ứng dụng SmartSignage với yêu cầu quan trọng là **giữ nguyên các hiệu ứng animation (chuyển động)**.

## 1. Phân tích Hiện trạng

Hiện tại, ứng dụng Android hỗ trợ các định dạng:
*   **Video:** MP4, AVI, ... (ExoPlayer) - Tốt
*   **Image:** JPG, PNG (Coil) - Tốt
*   **PDF:** Native PdfRenderer - Đã tối ưu hóa (chạy background thread)
*   **PPTX:** Chưa hỗ trợ native. `PptxRenderer` hiện tại đang dùng `WebView` như một khung hiển thị, nhưng cần dữ liệu đầu vào phù hợp.

**Thách thức:** Android **không** hỗ trợ hiển thị PPTX native. Các thư viện như Apache POI chỉ có thể đọc dữ liệu (text, hình ảnh) nhưng **không thể** render được hiệu ứng animation phức tạp của PowerPoint.

## 2. Các Phương án Kỹ thuật

Để hiển thị animation, chúng ta có 3 phương án chính:

### Phương án A: Chuyển đổi sang Video (Khuyên dùng cho chất lượng cao nhất)
Chuyển đổi file PPTX thành Video (MP4) trước khi đẩy xuống thiết bị.
*   **Cơ chế:** Server (CMS) hoặc tool convert sẽ chạy PowerPoint (hoặc LibreOffice) để export slide thành video.
*   **Ưu điểm:**
    *   Giữ nguyên 100% hiệu ứng, transition, âm thanh.
    *   Player hiện tại (`VideoRenderer`) đã xử lý cực tốt (preload, cache).
    *   Không tốn tài nguyên xử lý (CPU/RAM) trên thiết bị Android yếu.
*   **Nhược điểm:** Dung lượng file lớn hơn PPTX gốc. Không tương tác được (nếu cần click).

### Phương án B: Chuyển đổi sang HTML5 (Cân bằng & Linh hoạt)
Chuyển đổi file PPTX thành gói HTML5 (HTML + CSS + JS).
*   **Cơ chế:** Sử dụng tool convert (như iSpring, hay các thư viện open source) để biến mỗi slide thành HTML và animation thành CSS3/JS.
*   **Ưu điểm:**
    *   Dung lượng nhẹ.
    *   Giữ được hầu hết animation cơ bản.
    *   Có thể tương tác (click, scroll).
*   **Triển khai trên App:** `PptxRenderer` vừa được tạo đã sử dụng `WebView`. Chỉ cần trỏ đường dẫn vào file `index.html` của gói đã convert.

### Phương án C: Sử dụng SDK bên thứ 3 (Apryse / PDFTron)
Sử dụng thư viện thương mại chuyên dụng.
*   **Ưu điểm:** Render trực tiếp file PPTX. Không cần convert server-side.
*   **Nhược điểm:**
    *   **Chi phí cao (License fee).**
    *   Làm tăng dung lượng App size.
    *   Vẫn có thể bị lỗi font hoặc animation phức tạp không tương thích 100%.

## 3. Lộ trình Triển khai (Đề xuất: Phương án B - HTML5)

Vì SmartSignage thường là thiết bị trình chiếu thụ động, việc giữ animation là quan trọng.

### Giai đoạn 1: Chuẩn bị "Render Engine" trên Android (Đã hoàn thành)
*   Đã tạo `PptxRenderer.kt` sử dụng `WebView`.
*   Logic: Nếu file input là `.html`, load trực tiếp. Nếu là `.pptx`, kiểm tra xem có file `.html` tương ứng không.

### Giai đoạn 2: Quy trình Convert (Backend/CMS)
Cần xây dựng tool convert PPTX -> HTML5.
*   **Tool:** Có thể dùng `libreoffice --headless --convert-to html` (cơ bản) hoặc các tool chuyên dụng (tốt hơn).
*   **Output:** Một folder chứa file `index.html` và tài nguyên.

### Giai đoạn 3: Tích hợp
1.  Người dùng upload PPTX lên CMS.
2.  CMS convert PPTX -> Zip (HTML5).
3.  App tải Zip về, giải nén.
4.  App gọi `MediaRenderer` với đường dẫn tới file `index.html`.
5.  `PptxRenderer` (WebView) sẽ hiển thị và chạy animation mượt mà.

## 4. Kiểm tra & Tối ưu code hiện tại

Tôi đã thực hiện các tối ưu sau cho code hiện tại:
1.  **PDF Rendering:** Chuyển việc render bitmap từ UI Thread sang Background Thread (`Dispatchers.IO`) trong `PdfRendererWrapper.kt`. Điều này giúp UI không bị đơ khi load trang PDF nặng.
2.  **Cấu trúc Renderer:** Đã thêm `PptxRenderer` vào `MediaRendererFactory`.
3.  **Video/Image:** Code hiện tại (`VideoRenderer`, `ImageRenderer`) đã khá ổn định về mặt quản lý tài nguyên (release player, clear view).

## Kết luận
Để có animation, bạn **bắt buộc** phải convert PPTX. Không có cách nào hiển thị file `.pptx` gốc (raw) có animation trên Android mà không dùng SDK trả phí hoặc convert.
Khuyến nghị bắt đầu với **Phương án B (HTML5)** để tận dụng `WebView` có sẵn.
