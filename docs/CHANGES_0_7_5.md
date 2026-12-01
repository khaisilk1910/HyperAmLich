# HyperLichAm 0.7.5 — Thử nghiệm icon âm lịch MAML và icon 1×1 từ Rust

## Kết quả triển khai

- Đóng gói `hyperlicham_lunar_dynamic.mtz` trong assets APK, có thể xuất từ **Tiện ích → Widget & giao diện → Ứng dụng & dữ liệu**.
- Nội dung theme: `description.xml` + tệp ZIP `icons` chứa `fancy_icons/com.hyperlicham.app/manifest.xml`, 12 ảnh linh vật PNG nền trong suốt và icon tĩnh dự phòng.
- MAML sử dụng `ContentProviderBinder` đọc `content://com.hyperlicham.app.lunaricon/today` (dữ liệu công khai, chỉ đọc) từ lõi Rust: ngày, tháng, năm âm, năm Can Chi, tháng nhuận và con giáp năm. Mão là **mèo**.
- Nếu Xiaomi chặn truy vấn, MAML có cơ chế dự phòng dựa trên các biến âm lịch của Xiaomi. **Trường hợp này có thể khác âm lịch Việt Nam**, đặc biệt tại ngày giao tháng. Không được coi ngày của Xiaomi là dữ liệu đã xác minh.
- Thêm `LunarIconTileProvider` 1×1, sử dụng chính bộ vẽ ngày âm Rust, không phụ thuộc theme, được cập nhật theo lịch thay đổi ngày và có thể thêm từ nút trong ứng dụng. Launcher có thể không cho kích thước 1×1.
- Hỗ trợ làm mới khi mở ứng dụng, khi khởi động, đổi giờ, đổi múi giờ và ở lịch cập nhật không chính xác vào đầu ngày. Launcher có thể trì hoãn bản vẽ.

## Phân biệt rất quan trọng

**MAML** là tài nguyên của hệ thống Xiaomi Themes: ứng dụng chỉ xuất `.mtz`, không tự cài hay kích hoạt theme. Không sử dụng root, Shizuku, ADB, không tắt Play Protect.

**Icon 1×1** là widget trên màn hình chính, không thay icon trong danh sách ứng dụng. Đây là lựa chọn chính xác hơn về lịch Việt vì đọc Rust trực tiếp.

**Icon gốc** với `activity-alias` trong bản cũ vẫn tồn tại và đổi được mẫu đóng gói sẵn, nhưng không có API Android phổ thông để truyền ngày âm bitmap mới mỗi ngày vào icon gốc.

## Cách dùng thử gói Xiaomi

1. Trong HyperLichAm mở **Tiện ích → Widget & giao diện → Ứng dụng & dữ liệu**.
2. Nhấn **Xuất gói icon động Xiaomi (.mtz)** và lưu tệp.
3. Mở **Chủ đề / Themes** của Xiaomi. Nếu có chức năng nhập tệp `.mtz`, hãy nhập tệp và **chỉ áp dụng phần Biểu tượng / Icons**.
4. Nếu không hỗ trợ nhập hoặc không cập nhật, hãy thêm **Icon lịch âm 1×1 từ Rust** trong bộ chọn widget.
5. So sánh ngày/tháng/năm trên icon với màn hình chính của ứng dụng ở Tết và ngày chuyển tháng nhuận. Trường hợp khác nhau thì tắt theme, tiếp tục dùng widget.

## Trạng thái kiểm thử

Đã kiểm tra cú pháp XML/MAML, gói ZIP lồng nhau, cấu trúc Java, kiểm tra nguồn Rust và hồi quy UI. **Chưa kiểm thử cài đặt MAML trên HyperOS 4 và chưa build APK bằng SDK Android 17 trong môi trường hiện tại.** Việc áp dụng icon MAML và khả năng cập nhật tự động là thử nghiệm, không thể bảo đảm trên mọi thiết bị.
