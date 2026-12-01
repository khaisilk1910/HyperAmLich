# HyperLichAm v0.7.8

- Màn hình Lịch hiện đầy đủ 6 giờ hoàng đạo với khoảng giờ theo Can Chi do Rust trả về.
- Bỏ tiêu đề trang trí và ghi chú mảnh không cần thiết trong các tab, căn lại tên công cụ và mũi tên.
- Native widget mới `forecast` (4x3): hàng trên âm lịch và thời tiết thực; hàng dưới dự báo 7 ngày với mã thời tiết, nhiệt độ cao/thấp, độ ẩm, lượng mưa mm từ Open-Meteo. Không tạo dữ liệu giả khi mất mạng.
- Preview trong WebView trên thiết bị dùng `AndroidApp.widgetPreview(...)` gọi trực tiếp `WidgetArtwork.draw(...)` nên trùng bố cục Canvas với widget launcher ở cùng kích thước; HTML fallback là minh họa.
- Bỏ tên widget trang trí ở hàng trên của các kiểu Canvas, dành không gian cho ngày âm/dương.
- Giữ nguyên 12 linh vật, Mão là mèo, Liquid Glass/Jade, tự co giãn và kiểm tra tương phản.
- `versionName` 0.7.8; `versionCode` 33.

Chưa thực hiện build APK trên Android SDK hoặc thử trực tiếp launcher HyperOS trong môi trường này.
