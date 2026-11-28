# HyperLichAm 0.6.8 — Nhóm chức năng & bố cục điện thoại

## Mục tiêu

Giữ nguyên giao diện kính ngọc lục bảo, điểm vàng, 5 tab chính, 10 widget Android và đường dữ liệu Rust/JNI; giảm số thao tác cuộn, không hiển thị mọi tính năng trên một trang rất dài.

## Điều hướng

- **Lịch**: ngày âm lớn, dương lịch, Can Chi, thời tiết, tiết khí, giờ tốt; có hàng thao tác nhanh **Đổi ngày / Ngày tốt / Nhắc lịch**, phía dưới là lịch tháng và chi tiết ngày.
- **Sự kiện**: tạo sự kiện, đếm ngược, danh sách đã lưu, lịch sắp đến. Nhóm **Nhắc lịch, giờ báo & quyền thiết bị** nằm trong thẻ mở rộng và giữ trạng thái mở khi đổi cài đặt.
- **Đổi ngày**: hai nút Dương → âm và Âm → dương; một biểu mẫu mỗi lần, không phải cuộn qua hai biểu mẫu. Nút mở ngày từ kết quả đưa tới đúng chiều dương → âm.
- **Tốt xấu**: chọn mục đích, ngày bắt đầu và bộ lọc trên cùng; kết quả nằm ngay sau, sử dụng nguồn Rust.
- **Tiện ích**: chia ba nhóm: **Tra cứu lịch** (24 tiết khí, giờ hoàng đạo, lịch tuần, lễ Tết, con giáp/tuổi), **Sự kiện & cá nhân** (đếm ngược, nhật ký, liên kết tạo/quản lý sự kiện), **Widget & giao diện** (10 mẫu, màu nền/thời tiết, theme & dữ liệu). Khi mở một công cụ thì danh mục được thay bằng chi tiết công cụ để giảm cuộn.
- **Widget & giao diện**: ba thẻ con **Mẫu widget**, **Màu & thời tiết**, **Ứng dụng & dữ liệu**; chức năng chọn màu HEX, trong suốt, đồng bộ widget, cập nhật thời tiết, theme sáng/tối, sao lưu/khôi phục vẫn được giữ.

## Widget lịch tháng — khung ngày hôm nay

Khung ngày được vẽ bao trọn ngày dương và ngày âm với khoảng đệm dưới lớn hơn, vẫn dùng cùng tâm cột với thứ và số ngày. Kích thước khi tháng có 6 hàng: đáy khung dòng cuối là `y=264.1` trên canvas tham chiếu, nằm trước đường kẻ chú giải `y=267`.

## Kiểm tra

- JavaScript `app.js` và `reference-features.js`: `node --check`.
- 60 ca kiểm tra giao diện/điều hướng Chromium trên 320, 360, 393 và 430 px, không có lỗi JS hoặc tràn ngang.
- Kiểm tra nguồn cho 10 mẫu widget, đường Rust/JNI, lịch 6 hàng, theme, nhắc lịch và bản xem trước.
- Đây **không** phải kiểm thử APK trên HyperOS 4/Android 17 thật; cần build GitHub Actions và thử trên thiết bị. Chưa thay thuật toán lõi Rust.
