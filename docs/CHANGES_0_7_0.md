# v0.7.0 — Linh vật 12 con giáp Việt Nam

- 12 sprites WebP với ánh kim xanh ngọc–vàng, có **mèo (Mão)** và **trâu (Sửu)**.
- Thêm thẻ ngày âm trong ứng dụng với linh vật chuyển động CSS; không che con số âm lịch và thông tin giờ/Can Chi.
- Thêm linh vật nhỏ ở phần thông tin ngày được chọn và xem trước 10 widget.
- Native Canvas sử dụng cùng ảnh theo `today.dayCanChi` mà Rust trả về. Có bộ nhớ đệm bitmap và chỉ thêm một icon nhỏ ở mỗi bố cục, gồm các trạng thái kích thước hẹp/cao.
- `RemoteViews` không hỗ trợ hiệu ứng CSS liên tục; launcher dùng ảnh tĩnh. Trong WebView và HTML demo hỗ trợ `prefers-reduced-motion`.
- Bản HTML độc lập có chọn 12 con giáp, bật/tắt hiệu ứng và xem 4×2, 2×2, 2×4. Dữ liệu mẫu được đánh dấu không phải dự báo thực.
- Giữ nguyên 5 tab, các tính năng lịch/nhắc và cơ chế resize v0.6.9.
- Kiểm tra JS, mã nguồn widget, cấu trúc 12 ảnh, mapping Mão; chưa có Android SDK để compile Java/Gradle hoặc thử trên máy HyperOS.

- Tiện ích **Con giáp & tuổi** có hai linh vật phân biệt **năm sinh âm** và **Địa Chi ngày sinh**.
