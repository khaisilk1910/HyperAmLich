# Hyper Lịch Âm v0.6.0 — Sắc Ngọc (giao diện mới)

## Phạm vi

Đây là **bản nâng cấp giao diện** xây dựng trên v0.5.3. Không viết lại và không thay thế bộ tính âm–dương lịch Rust, bridge JNI, mô hình dữ liệu sự kiện, 10 provider widget Android, cơ chế nhắc lịch hoặc nội dung widget đã thiết kế trước đó.

### Điều chỉnh theo ảnh phản hồi

- Bỏ dòng tên thương hiệu **“Hyper Lịch Âm”** trong header ứng dụng và nhãn trên thẻ ngày âm. Phần giao diện sử dụng **“Âm lịch Việt”** và **“Tinh hoa ngày âm”**. Tên gói/ứng dụng Android trong launcher vẫn giữ nguyên để người dùng nhận biết ứng dụng và hỗ trợ cập nhật.
- Header được tạo thành bảng kính ngọc lục bảo nhỏ, biểu tượng lịch hiện có, tên chức năng và nút đổi giao diện; tránh chiếm diện tích của tab.
- **Lịch:** chuyển thẻ ngày âm sang ngọc lục bảo–vàng champagne, tạo biển ngày âm men ngà, cấp bậc tên Can Chi và thông tin ngày; lịch tháng có viền, màu cuối tuần, hôm nay, rằm/mùng một và các dấu sự kiện vẫn được giữ.
- **Sự kiện:** banner gradient tím mận–xanh đêm với biểu tượng quà, nút thêm sự kiện màu đồng, các khối sự kiện sắp tới và nhắc lịch với sắc độ khác biệt.
- **Đổi ngày:** banner xanh ngọc–lam và 2 thẻ nhập dương/âm lịch khác nhau; chi tiết ngày có 4 ô thông tin được tô nền phân biệt.
- **Tốt/xấu:** banner rêu-vàng–tím, nhóm lựa chọn mục đích, bộ lọc và danh sách ngày có phân cấp rõ; **nội dung tốt/xấu là quan niệm dân gian mang tính tham khảo**.
- **Tiện ích:** banner sen vàng–ngọc, thẻ xem trước và các bảng điều chỉnh được tinh chỉnh, các mẫu widget nguyên bản tiếp tục dùng.
- Dùng lại bộ **12 biểu tượng WebP vàng/ngọc** v0.5.3 cho các banner và duy trì SVG cho nút tương tác, không thêm dịch vụ tải icon qua mạng.
- Chỉnh lỗi CSS `hero` làm preview mẫu widget Ngày âm tinh hoa sai cột, ảnh hưởng chỉ đến bản xem trước trong ứng dụng, **không sửa mã vẽ widget Android**.
- Giao diện hỗ trợ chế độ sáng/tối, màn hình 320/393 px và `prefers-reduced-motion`.

## Mã nguồn thay đổi

- `android/app/src/main/assets/index.html`: header + nạp `luxe-ui.css`.
- `android/app/src/main/assets/app.js`: bố cục header của các tab, lớp thành phần (không thay đổi event model, JS bridge và action ids).
- `android/app/src/main/assets/luxe-ui.css`: lớp giao diện Sắc Ngọc. Không xóa `app.css` để giữ tất cả thành phần cũ.
- `android/app/build.gradle.kts`: `versionCode=16`, `versionName=0.6.0`.
- `android/app/src/main/java/com/hyperlicham/app/MainActivity.java`: cập nhật chuỗi phiên bản trong báo cáo lỗi khởi động.
- `scripts/check-v060-luxe-ui.py`: kiểm tra cấu trúc CSS/JS/XML và tính tương thích chức năng.

## Kiểm tra đã làm

- Node `--check` cho `app.js` và `node scripts/ui-smoke.cjs`: **đạt**.
- Bộ script tĩnh v0.5.0, v0.5.2, v0.5.3, 10 widget picker, widget contracts, native bridge và startup: **đạt**.
- Chromium mô phỏng trình duyệt với kích thước **393×852** và **320×720** ở chế độ sáng/tối: 5 tab render được, không có JS exception, không tràn chiều ngang. Xem hình `docs/UI_PREVIEW_0_6_0.png`.
- **Chưa chạy** Gradle/Cargo trong môi trường tạo bản phát hành; chưa thử thực tế trên Xiaomi HyperOS 4 hoặc Android 17. Bản mô phỏng dùng tính lịch trình duyệt minh họa, **không chứng minh tính chính xác của lõi Rust**.

## Cập nhật

Đưa nội dung thư mục `HyperLichAm` lên repository cùng tên, gồm cả `.github` và file CSS mới, chạy GitHub Actions, cài APK rồi kiểm tra 5 tab trên Xiaomi. Nếu cài bằng khóa Debug khác, sao lưu sự kiện trước; gỡ ứng dụng sẽ xóa lưu trữ cục bộ.
