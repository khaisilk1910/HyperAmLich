# v0.7.3 — Biểu tượng lịch âm động theo năm Việt Nam

## Phạm vi

Thêm **lối tắt ghim trên màn hình chính** có ảnh icon được vẽ bằng Canvas Android (không thay tài nguyên icon gốc của APK, vốn không thể thay bằng bitmap tùy ý mỗi ngày).

- Số ngày âm thật lớn, tháng âm, thông tin tháng nhuận, **năm âm (số)** và **năm Can Chi** ở phần đầu. Dữ liệu lấy trực tiếp qua `NativeCalendar.dayJson()` từ Rust, ở múi giờ Việt Nam `Asia/Ho_Chi_Minh`.
- Linh vật ứng với **năm âm lịch** (khác với linh vật theo Địa Chi ngày đang có trong widget); năm Bính Ngọ = ngựa, Đinh Mùi = dê, Quý Mão = mèo. Sử dụng ảnh WebP alpha đã có, không nền vuông, không tên linh vật dưới ảnh.
- Hai chất liệu icon: **Ngọc lục bảo/vàng** và **Sáng/đỏ/vàng**, cả hai đều giữ ngày chính nổi bật; tự co chữ năm/tháng để tránh cắt khi có tháng nhuận.
- **Tiện ích → Widget & giao diện → Ứng dụng & dữ liệu → Biểu tượng lịch âm động**: mẫu xem trước, chọn kiểu và yêu cầu hệ thống ghim lối tắt. Yêu cầu xác nhận trong launcher. Nếu đã ghim, nút cho phép yêu cầu cập nhật.
- Cập nhật icon ghim qua `ShortcutManager.updateShortcuts()` khi ngày đổi, năm âm đổi, thay kiểu, mở ứng dụng, máy khởi động, đổi giờ hoặc múi giờ.
- Một báo thức inexact Android `AlarmManager.setAndAllowWhileIdle()` được hẹn lại sau 00:05 (giờ VN) mỗi ngày tới **receiver explicit**, vì `ACTION_DATE_CHANGED` trong manifest không đáng tin cậy theo giới hạn broadcast Android 8+. Đây là cập nhật best-effort; HyperOS có thể trì hoãn tác vụ hoặc cache icon.
- Giữ nguyên 10 widget Android và toàn bộ giao diện Liquid Glass/Rust/JNI v0.7.2.

## Giới hạn nền tảng

**Không tự thay được ảnh icon APK gốc của ứng dụng trên tất cả launcher.** Android cho phép pin/update shortcut với sự đồng ý người dùng, nhưng việc thể hiện icon mới có thể bị launcher giữ cache hoặc từ chối (ví dụ cơ chế quản lý pin/battery HyperOS). Người dùng có thể bỏ icon gốc khỏi màn hình chính và chỉ giữ lối tắt ghim; icon cài đặt trong danh sách ứng dụng vẫn là icon mặc định.

Android giới hạn lịch nền, nên không cam kết hiển thị đúng tới từng giây khi sang 00:00. Cập nhật khi 00:05 VN là best-effort; mở app sẽ thử đồng bộ lại ngay.

## Kiểm tra

- Kiểm tra cú pháp và hồi quy UI, 10 widget, Rust/JNI: đạt.
- Các lớp icon và receiver đã **biên dịch bằng `javac --release 17` với API giả lập** để phát hiện lỗi cú pháp/checked exceptions, không thay thế Android SDK.
- HTML xem trước offline và 3 ảnh PNG mẫu được tạo từ nguồn hình linh vật hiện có.
- **Chưa build APK Gradle thật và chưa kiểm chứng lối tắt trên launcher Xiaomi HyperOS 4/Android 17.**
