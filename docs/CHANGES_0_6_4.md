# 0.6.4 — Giao diện bên trong ứng dụng đồng bộ với widget xanh ngọc–vàng

## Phạm vi

Thiết kế lại **giao diện WebView bên trong APK** trên nền mã nguồn 0.6.3, theo ảnh tham khảo người dùng (7 widget kính xanh lục bảo và viền dạ quang). Không thay mã tính lịch Rust, cơ chế sự kiện, dữ liệu lưu hoặc 10 provider widget.

- Mặc định dùng chế độ **Tối** cho người cài mới; vẫn giữ ba lựa chọn Tự động/Sáng/Tối và lựa chọn người dùng đã lưu.
- **Trang Lịch**: khối âm lịch chia đôi với số ngày âm rất lớn, chữ đậm căn giữa; ngày dương, thứ, năm, Can Chi, Trực và Sao xếp theo cấp thông tin. Dữ liệu lấy từ `AndroidApp.day` như trước, không đặt cố định ngày mẫu.
- Thời tiết ở **thẻ riêng** bên dưới, căn icon/nhiệt độ/thành phố và dữ liệu cao-thấp, độ ẩm, gió. Chỉ hiện nhiệt độ thực từ `AndroidApp.weather()` khi còn mới và đúng thành phố đã chọn, thiếu dữ liệu hiển thị `--`.
- Lịch tháng, thẻ chi tiết ngày, danh sách sự kiện, chuyển đổi âm–dương, tìm ngày tốt, cấu hình và mẫu widget dùng chung **khung kính gradient xanh ngọc**, viền phát sáng, nhấn vàng; tiếp tục giữ bố cục chức năng riêng.
- Header và thanh điều hướng dưới tạo khối kính bo tròn. Sửa màu nền status bar, navigation bar và WebView trên Android 8–14 theo nền tối; Android 15+ tiếp tục dùng màu thanh hệ thống trong suốt với biểu tượng sáng.
- Toàn bộ hiệu ứng bên trong thẻ được cắt bởi `overflow:hidden` và bán kính bo; không dùng tài nguyên qua mạng cho UI.

## Tệp thay đổi

- `android/app/src/main/assets/jade-app-v064.css` — lớp giao diện bổ sung, ưu tiên sau `luxe-ui.css`.
- `android/app/src/main/assets/index.html` — nạp stylesheet, thay ảnh thương hiệu nhỏ trong header bằng biểu tượng lịch SVG có sẵn.
- `android/app/src/main/assets/app.js` — bố cục lịch âm chính, thẻ thời tiết, đồng bộ cập nhật dữ liệu và màu tối mặc định; giữ nguyên các thao tác năm/tháng/sự kiện/lọc, JNI, CSP.
- `android/app/src/main/java/com/hyperlicham/app/MainActivity.java` — màu thanh hệ thống cũ/khung WebView.
- `android/app/build.gradle.kts` — 0.6.4, versionCode 20.

## Kiểm tra

Chạy trong thư mục gốc:

```sh
node scripts/ui-smoke.cjs
python3 scripts/check-v050-features.py
python3 scripts/check-v052-calendar-widget.py
python3 scripts/check-v060-luxe-ui.py
python3 scripts/check-v063-all-widgets.py
python3 scripts/check-v064-inapp-jade.py
```

**Giới hạn:** Các bài kiểm tra là static/DOM-free. Không có Android SDK, Cargo hoặc máy Xiaomi ở môi trường tác giả bản ZIP này, nên **chưa build APK và chưa xác nhận giao diện chạy trên thiết bị**. Mẫu hình minh họa không phải screenshot từ APK; cần build bằng GitHub Actions và xem trực tiếp trên điện thoại.

> Hình `docs/UI_CONCEPT_0_6_4.png` là **phác thảo giao diện** do công cụ tạo ảnh, không phải ảnh chụp từ APK và có thể chứa chữ/chi tiết không trùng hoàn toàn phần code.
