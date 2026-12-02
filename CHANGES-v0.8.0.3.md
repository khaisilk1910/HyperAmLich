# HyperLichAm 0.8.0.3 — lịch âm/Can Chi & forecast

## Widget ngày âm tinh hoa (hero)
- Thay nhãn `ÂM LỊCH` phía trên số ngày bằng năm Can Chi **động** từ Rust (`lunar.yearName`, ví dụ `Bính Ngọ`), không hard-code tên năm.
- Loại bỏ `Năm Bính Ngọ` khỏi cột phải để dành chỗ cho các dòng lớn hơn: `Ngày: ...`, `Tháng: ...`, `Bình thường | Trực ...`.
- Thông tin thời tiết: icon, nhiệt độ, điều kiện, thành phố; thành phố nằm **sau và dưới** điều kiện thời tiết, không nằm bên cạnh nhiệt độ.
- Dùng các ngưỡng nội dung theo chiều cao trong widget nén và bố cục dọc; vẫn ưu tiên không chồng chữ khi resize.

## Widget âm lịch & dự báo 7 ngày (forecast)
- Nhãn đầu khung âm lịch hiển thị **năm Can Chi** từ Rust; nội dung dưới tháng âm là **`Ngày: <Can Chi>`** thay cho `Năm <Can Chi>`.
- Dòng Can Chi ngày có mặt trong vùng đầu đủ rộng/cao, được ẩn khi widget quá thấp để bảo đảm dễ đọc.
- Linh vật theo **Can Chi ngày** được tăng kích thước thích ứng, neo tại mép dưới phải vùng âm lịch. Giữ nguyên 12 PNG/WebP, với Mão là mèo.
- Không thay đổi nguồn dự báo 7 ngày, độ ẩm, mưa (mm), xử lý mất mạng hay tỉ lệ Canvas đồng nhất.

## Hình xem trước & kiểm tra
- Làm mới `widget_preview_hero.png` và `widget_preview_forecast.png` trong bộ chọn widget.
- Thêm `scripts/check-v0803-lunar-hero-forecast.py` và cập nhật hai bài test giao diện cũ theo các nhãn mới.
- Các ảnh xem trước được dựng có dữ liệu minh họa ngày 02/12/2026. **Không phải ảnh chụp widget native từ HyperOS.**
- Giữ nguyên widget tuần, tháng, 9 widget khác, app 5 tab, toàn bộ linh vật, Liquid Glass và lõi Rust.

## Giới hạn xác nhận
- Mã WidgetArtwork.java biên dịch được bằng JDK 17 với bộ API Android **mô phỏng** và qua kiểm tra nguồn/logic. Chưa build APK thật với SDK 37, chưa thử tương tác resize trên launcher HyperOS 4.
