# Hyper Lịch Âm 0.5.0 — giao diện và widget / nhắc sự kiện

Đây là **mã nguồn**, không phải APK đã kiểm thử trên Xiaomi. Xuất phát từ bản 0.4.1 đã chạy trên thiết bị theo ảnh người dùng; không thay đổi thuật toán âm–dương lịch Rust.

## Các phần đã thay đổi

1. **An toàn vùng hiển thị:** `MainActivity` chuyển sang bố cục `FrameLayout` và áp `WindowInsets` vào **margin** của WebView, chứ không dựa vào padding trên WebView. Áp cho toàn bộ 5 tab, thanh điều hướng, modal, bàn phím. Trên Android 8–10 giữ cơ chế bố cục cũ không edge-to-edge.
2. **Tab Lịch:** đầu trang hiển thị ngày dương, ngày/tháng/năm âm, Can Chi ngày, phân loại hoàng/hắc đạo và trực. Không còn câu khẩu hiệu hoặc phần múi giờ dư thừa. Thứ bảy dùng màu xanh lam; Chủ nhật dùng đỏ/cam trong lịch tháng và widget.
3. **Bảng màu:** bỏ 16 swatch cố định, dùng hộp chọn màu duy nhất gồm vùng độ sáng/bão hòa, thanh Hue, nhập HEX, ô trước/sau và nút Hủy/Áp dụng. Điều chỉnh alpha 0–100%, hỗ trợ trong suốt. Widget Android chọn sáng/tối theo tỷ lệ tương phản WCAG trên nền tổ hợp giả định sáng/tối và vẽ viền chữ khi alpha thấp. Không thể đo màu wallpaper thật của launcher; cần kiểm tra độ dễ đọc trên giấy dán tường thực tế.
4. **10 widget:** bỏ lưới 10 thẻ trong app; thay bằng dropdown có hai nút tiến/lùi. Tiếp tục dùng 10 bộ vẽ `WidgetArtwork` thực trên launcher. Thêm callback `WidgetPinReceiver` sau khi launcher xác nhận, và thông báo/hướng dẫn khi HyperOS không hỗ trợ `requestPinAppWidget`. Android không cho phép ứng dụng ép launcher thêm widget nếu launcher từ chối. Trong trường hợp đó cần thao tác: nhấn giữ màn hình chính → Widget → Hyper Lịch Âm.
5. **Sự kiện:** một sự kiện có thể chọn **nhiều** ngày nhắc trước (0/1/2/3/7/14/30). Có hai giờ nhắc tùy chỉnh toàn ứng dụng; giờ thứ hai có thể tắt, cùng giờ tự gộp tránh gửi trùng. Rust chuẩn hóa danh sách `leads` và tạo kế hoạch báo thức theo từng ngày / từng khung giờ. Dữ liệu từ bản cũ chỉ có `lead` được chuyển thành `leads:[lead]` tự động khi lưu.
6. **Thông báo:** `AlarmManager` dùng `hour`/`minute` trong kế hoạch Rust thay cho 08:00 cố định. Notification có emoji trong tiêu đề/nội dung, hình biểu tượng lớn, màu thương hiệu, dòng phụ và BigTextStyle. Channel mới `hyper_lich_reminder_v2` để tên/channel được cập nhật.

## Kiểm thử tự động

```bash
node --check android/app/src/main/assets/app.js
node scripts/ui-smoke.cjs
python3 scripts/check-v050-features.py
python3 scripts/check-widget-contracts.py
python3 scripts/check-startup-contracts.py
python3 scripts/verify-native-bridge.py
cargo test --manifest-path rust-core/Cargo.toml
bash scripts/build-android.sh debug
```

Các bài test JS/kiểm tra tĩnh được chạy trong môi trường tạo bản này. **Cargo, Android SDK và điện thoại Xiaomi chưa có ở môi trường này**; cần chạy Cargo + Gradle trên CI và thử widget, nhắc giờ thật trên thiết bị.

## Những thử nghiệm không thể bỏ qua trên Xiaomi HyperOS 4

- Header không trùng status bar trong cả 5 tab, chế độ 3 nút và gesture navigation, với bàn phím và font scale lớn.
- Chọn màu bất kỳ, alpha 0/25/50/100%, kiểm tra cả wallpaper sáng/trắng và tối.
- Thêm widget qua nút trong ứng dụng: nếu Launcher hỗ trợ, xác nhận thành công; nếu không, thử thủ công từ màn hình chính.
- Đặt sự kiện ngày mai với mốc 0/1 ngày, khung giờ 1 và khung giờ 2 cách nhau 5 phút; cấp quyền thông báo/báo thức chính xác; đối chiếu hai thông báo thực tế.
- Nâng cấp bản 0.4.1 lên 0.5.0: nếu APK có **cùng khóa ký**, cài đè giữ được dữ liệu. Nếu GitHub Actions tạo debug keystore khác, Android sẽ từ chối cài đè: hãy **xuất bản sao lưu JSON trước**, rồi nhập lại sau khi cài bản mới. Không gỡ ứng dụng trước khi sao lưu.
- Thử Android bị giới hạn pin, khởi động lại, mất mạng, thay đổi giờ và ngôn ngữ; thông báo có thể hoãn do chính sách hệ điều hành.
