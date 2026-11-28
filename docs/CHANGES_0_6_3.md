# v0.6.3 — Đồng bộ 10 widget theo giao diện ngọc lục bảo

## Giao diện native Android

- Giữ nguyên bố cục lịch tuần (`week`), lịch tháng (`month`) và ngày âm tinh hoa (`hero`) của v0.6.2.
- Thiết kế lại 7 bố cục native còn lại: `agenda`, `lunar`, `minimal`, `weather`, `classic`, `neon`, `month_pro`.
- Cả 10 chia sẻ cùng nền gemstone xanh ngọc, viền bo chuẩn, gradient và đường viền xanh ánh kim; kiểu cổ điển không còn nền nâu, dạ quang không còn nền tím/xanh đen khác bộ.
- Số âm lịch dùng `premiumLunarNumber()` với FontMetrics để căn giữa chính xác; phần ngày và tháng âm là trọng tâm, thông tin Can Chi, dương lịch, trực, sao và sự kiện đặt thành vùng thứ cấp.
- Cụm thời tiết có giới hạn kích thước, ngày âm vẫn nổi bật; thông tin thành phố, trạng thái, nhiệt độ, cao/thấp, độ ẩm và gió hiển thị khi có dữ liệu.
- Không dùng biểu tượng hoa sen; widget ngày không có đồng hồ.
- Toàn bộ nền trang trí được cắt theo bo góc widget trước khi vẽ khung.

## Chọn widget & xem trước

- Tạo lại ảnh PNG xem trước cho **7 widget bổ sung** trong `android/app/src/main/res/drawable-nodpi/`; lưu sheet QA `docs/widget_gallery_v063.png`.
- Đồng bộ sắc độ của giao diện xem trước WebView, hỗ trợ độ trong suốt, bảng màu tùy chọn, màu chữ tự động dựa trên WCAG và nền mờ; cả hai điểm dừng gradient sử dụng đúng độ đậm nền đã chọn.
- Mỗi loại vẫn có receiver riêng; 10 mẫu có thể được thêm riêng lẻ trên launcher.

## Kiểm tra

- Xác nhận các bài kiểm tra nguồn về 10 widget, âm lịch, lịch 6 tuần, metadata, ảnh xem trước, bridge Rust/JNI và giao diện đều đạt.
- Kiểm tra **cú pháp và kiểu Java** của `WidgetArtwork.java` bằng `javac` JDK 17 với các bản mô phỏng API Android.
- Chưa thể xác nhận build APK Android 17 hoặc hình hiển thị trên thiết bị: môi trường hiện tại không có Android SDK/NDK 37.0. Sử dụng GitHub Actions kèm dự án để tạo APK và kiểm tra thực tế.
