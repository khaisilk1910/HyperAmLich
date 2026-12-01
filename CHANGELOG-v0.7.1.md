# HyperLichAm v0.7.1 — Linh vật một vị trí và tự thích ứng

- Giữ vị trí cố định của linh vật ở mép dưới bên phải khung ngày âm, tăng kích thước riêng của linh vật so với v0.7.0.
- Bỏ lớp đĩa tròn/nền màu sau linh vật ở bộ vẽ Android; thay tất cả 12 WebP bằng hình mới có alpha trong suốt. Mão là mèo.
- Bỏ hàng giới thiệu linh vật tách riêng bên dưới thẻ ngày âm trong ứng dụng. Thay bằng hình nổi nhỏ tại mép khung âm lịch, không làm thay đổi kết cấu hai cột.
- Hình trong app có kiểm tra va chạm văn bản và co nhỏ/ẩn khi thiếu khoảng trống. Widget native vẫn giữ cách vẽ thích ứng kích thước và hạn chế kích thước linh vật theo chiều cao.
- HTML xem trước `docs/mascot-html-preview.html` giữ một vị trí duy nhất, hỗ trợ kiểm tra 5 tỷ lệ 4×2, 4×3, 3×2, 2×2, 2×4, tôn trọng `prefers-reduced-motion`.

## Đã kiểm tra trong môi trường này

- `node --check` và `node scripts/ui-smoke.cjs`: đạt.
- 13 nhóm kiểm tra hợp đồng mã nguồn (gồm widget responsive và zodiac): đạt.
- 20 tổ hợp kích thước/độ rộng của HTML: 18 hiển thị linh vật, 2 ẩn khi không đủ chỗ, không có lỗi JavaScript.
- 12 ảnh WebP có kênh alpha trong suốt, không tên hoặc ô nền kèm theo.

## Giới hạn xác nhận

Chưa biên dịch APK bằng Android SDK 37 và chưa kiểm tra trực tiếp trên HyperOS 4/Android 17. Việc launcher có gửi đầy đủ kích thước resize không phụ thuộc vào HTML, mà phụ thuộc AppWidgetManager của từng thiết bị.
