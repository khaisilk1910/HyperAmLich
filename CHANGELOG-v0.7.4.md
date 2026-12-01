# HyperLichAm 0.7.4 — Linh vật lớn hơn và icon ứng dụng thật

## Linh vật trong widget và ứng dụng

- Giữ một vị trí: góc dưới bên phải khối ngày âm. Độ rộng tăng vào phía trái của vùng trống, không đổi bố cục ngày/tháng âm.
- `WidgetArtwork` nâng trần kích thước ảnh trong đơn vị toạ độ đồng nhất (không kéo méo), tính giới hạn an toàn theo vùng chữ ngày âm, tháng âm; widget thấp/hẹp thu nhỏ hoặc bỏ linh vật nếu không đủ chỗ.
- Trong WebView, `fitHomeMascot()` chọn kích thước và vị trí dựa trên `getBoundingClientRect()` của các chuỗi thông tin ngày/tháng/Can Chi. Khi phần viền ảnh WebP trong suốt trùng vùng chữ, phép thử alpha-pixel không tính đó là che chữ; phần ảnh có màu phải cách chữ tối thiểu 3 px. Nếu WebView không cho đọc pixel ảnh thì dùng kiểm tra hình chữ nhật nghiêm ngặt.
- Giữ đủ 12 ảnh nền trong suốt, không tên, Mão là mèo, chọn theo Địa Chi của ngày từ Rust. Hiệu ứng CSS tiếp tục tôn trọng `prefers-reduced-motion`; widget RemoteViews là ảnh tĩnh.

## Biểu tượng ứng dụng (yêu cầu trước đó)

- Thay nút tạo shortcut bằng nút "Áp dụng icon ứng dụng" thực sự: hai bộ icon đóng gói trong APK, mỗi bộ có 12 linh vật theo năm âm lịch, khai báo 24 activity-alias Android.
- Mỗi lần chọn mẫu, đổi alias launcher đang bật; không tạo shortcut mới. Thông tin con giáp năm được lấy qua JNI Rust, cập nhật khi đổi năm âm lịch nếu launcher chấp nhận.
- **Giới hạn Android:** icon launcher gốc không hỗ trợ bitmap thay mới theo ngày âm/tháng âm. Do vậy mẫu icon gốc chỉ có phong cách cố định và linh vật năm; ngày và tháng âm tự động vẫn nằm trên widget/shortcut nếu cần.
- Launcher HyperOS có thể giữ icon cũ trong cache hoặc thay lại vị trí biểu tượng trên màn hình chính khi alias được bật/tắt. Không có cam kết pixel hay làm mới tức thời trước khi thử thiết bị.

## Kiểm tra

- Smoke JavaScript 5 tab; kiểm thử cấu trúc widget/resize, 12 con giáp, API 37/Rust-JNI, và 24 alias launcher.
- Chromium kiểm tra phần linh vật trong WebView ở 320/360/393/430/600 px, không có lỗi JavaScript; vùng opaque không đè lên chữ trong ca thử.
- Javac 17 biên dịch được `LauncherAppIcon.java` với các lớp API Android mô phỏng.
- Chưa build được APK với SDK 37.0 và NDK đầy đủ, chưa kiểm tra trực tiếp trên launcher HyperOS 4. 
