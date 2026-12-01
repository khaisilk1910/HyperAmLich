# HyperLichAm 0.7.4 — Linh vật lớn hơn (bản lưu lịch sử)

## Linh vật trong widget và ứng dụng

- Giữ một vị trí: góc dưới bên phải khối ngày âm. Độ rộng tăng vào phía trái của vùng trống, không đổi bố cục ngày/tháng âm.
- `WidgetArtwork` nâng trần kích thước ảnh trong đơn vị toạ độ đồng nhất (không kéo méo), tính giới hạn an toàn theo vùng chữ ngày âm, tháng âm; widget thấp/hẹp thu nhỏ hoặc bỏ linh vật nếu không đủ chỗ.
- Trong WebView, `fitHomeMascot()` chọn kích thước và vị trí dựa trên `getBoundingClientRect()` của các chuỗi thông tin ngày/tháng/Can Chi. Khi phần viền ảnh WebP trong suốt trùng vùng chữ, phép thử alpha-pixel không tính đó là che chữ; phần ảnh có màu phải cách chữ tối thiểu 3 px. Nếu WebView không cho đọc pixel ảnh thì dùng kiểm tra hình chữ nhật nghiêm ngặt.
- Giữ đủ 12 ảnh nền trong suốt, không tên, Mão là mèo, chọn theo Địa Chi của ngày từ Rust. Hiệu ứng CSS tiếp tục tôn trọng `prefers-reduced-motion`; widget RemoteViews là ảnh tĩnh.

## Kiểm tra

- Smoke JavaScript 5 tab; kiểm thử cấu trúc widget/resize, 12 con giáp, API 37/Rust-JNI, và 12 linh vật Việt Nam.
- Chromium kiểm tra phần linh vật trong WebView ở 320/360/393/430/600 px, không có lỗi JavaScript; vùng opaque không đè lên chữ trong ca thử.
- Javac 17 biên dịch được `LauncherAppIcon.java` với các lớp API Android mô phỏng.
- Chưa build được APK với SDK 37.0 và NDK đầy đủ, chưa kiểm tra trực tiếp trên launcher HyperOS 4. 
