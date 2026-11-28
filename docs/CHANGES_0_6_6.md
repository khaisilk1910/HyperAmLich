# HyperLichAm v0.6.6 — Sửa widget và gradient sáng/tối

## Theo ảnh chụp thực tế ngày 28/11/2026

- **Widget Android**: tăng độ rõ của viền cyan bằng ba đường viền phía trong bo góc; giữ clipPath cho mọi hiệu ứng. Tăng nét và viền vàng của khung ngày âm, thêm nét tròn trang trí nhẹ phía sau ngày chủ đạo, dùng chữ trắng ngà/vàng với nền đậm, nhấn ngày hiện tại của lịch tháng và tuần. Không thêm hoa sen, không thêm đồng hồ vào widget ngày. Giữ dữ liệu Rust/JNI và thời tiết thực tế.
- **Giữ tùy chỉnh nền/trong suốt**: độ trong suốt 0% tắt phần nền/khuôn dạng nội bộ mới; người dùng vẫn có thể chọn màu/opacity riêng. Các widget đang cài lưu cấu hình riêng theo ID.
- **Preset ảnh mẫu**: trong *Tiện ích → Widget & cá nhân hóa*, nút **Áp dụng giao diện nổi bật như ảnh mẫu** đặt `#087564`, độ đậm `100%`, trong suốt `false`, chữ `light`. Nút gọi Android bridge để đồng bộ màu trên toàn bộ widget đã cài, không đổi `widgetStyle` từng ID.
- **WebView xem trước**: sửa lỗi các giá trị `--wp-top`/`--wp-bottom` được nhét trong `style=""` (CSP có thể chặn). Dùng data attribute nội bộ và `style.setProperty` qua CSSOM, bảo đảm ảnh xem trước có màu thực. Số âm lớn chuyển sang trắng ngà rõ nét, không còn chuyển xám/đen do background-clip.
- **Theme ứng dụng**: bổ sung `jade-wallpaper-v066.css` với nhiều lớp radial và linear gradient cho cả dark (xanh sâu) và light (bạc hà/xanh ngọc), không dùng nền chỉ trắng hoặc đen. Giữ viền ngọc/vàng ở 5 trang. Trong theme sáng, header vẫn xanh đậm để chữ thương hiệu dễ nhìn.
- **Thanh hệ thống**: thêm JS bridge `setAppTheme(boolean)` đổi background safe area/status/nav bar và màu biểu tượng của Android 8–17, không yêu cầu quyền mới.
- Nâng `versionCode=22`, `versionName=0.6.6`; không đổi applicationId, dữ liệu sự kiện, dữ liệu Rust, 10 receiver widget và các chức năng đã có ở v0.6.5.

## Áp dụng trên thiết bị

1. Build/cài bản APK v0.6.6 từ GitHub Actions của dự án.
2. Trong ứng dụng, mở **Tiện ích → Widget & cá nhân hóa** và chọn **Áp dụng giao diện nổi bật như ảnh mẫu** để sửa độ trong suốt của các widget đã được cài từ bản cũ.
3. Mở phần **Giao diện ứng dụng** để chọn **Tự động, Sáng hoặc Tối** (có nút đổi theme ở góc trên bên phải).
4. Trên HyperOS, widget bị cắt nội dung do ô launcher quá nhỏ cần được **kéo tăng kích thước**, hoặc xóa/thêm lại. Nếu việc cập nhật bị trình khởi chạy giữ cache, mở lại ứng dụng hoặc xóa/thêm widget.

## Kiểm tra và giới hạn

- Các bài kiểm tra nguồn `scripts/check-*` (trừ bài kiểm tra nội dung APK), `scripts/ui-smoke.cjs`, cú pháp JS, đối chiếu JNI/manifest đều đạt.
- Bộ vẽ WidgetArtwork được biên dịch bằng `javac` trên JDK 17 với mô phỏng API Android; chưa có Android SDK 37 để biên dịch APK hoàn chỉnh trên máy này.
- Đã dùng Chromium 393×852 để kiểm tra giao diện dark/light và 10 khung xem trước; đây là WebView thử nghiệm **không phải ảnh chụp widget native trên HyperOS 4**. Dữ liệu ngày âm giả lập của bản thử trên Chromium không thay thế Rust/JNI trong APK.
- Chưa thể chứng nhận giống từng pixel với hình tham khảo hoặc hoạt động trên thiết bị HyperOS 4/Android 17 nếu chưa cài và chạy APK thực tế.
