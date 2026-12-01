# HyperLichAm v0.7.9 — Forecast resize, week restore, retired widget catalog

## 1. Dự báo 7 ngày (widget native)
- Chỉ hiển thị giá trị độ ẩm (`90%`) và lượng mưa (`1.8mm`), bỏ chữ “Ẩm”, “Mưa”.
- Chia chiều cao thực tế thành một vùng âm lịch–thời tiết và bảy ô dự báo, tọa độ của từng dòng phụ thuộc chiều cao ô (không còn khoảng trống lớn ở đáy).
- Khi widget hẹp và cao, tự chuyển sang bố cục 4+3 hoặc 2+2+2+1; không bóp méo icon hay chữ.
- Khi widget quá thấp, chỉ giữ các thông tin vừa hiển thị được. Độ ẩm, mưa, sau đó icon thời tiết sẽ lần lượt được lược đi trước khi có thể chồng dòng.
- Dữ liệu Open-Meteo, định dạng mm, điều kiện làm mới và ngày địa phương được bảo toàn. Thiếu mạng hiển thị dấu `—`.
- Cập nhật ảnh đại diện forecast của launcher. Lưu ý ảnh đại diện chỉ là minh họa tĩnh, các số thực do nguồn thời tiết trả về.

## 2. Lịch tuần
- Khôi phục nguyên các hàm `weekCard`, `compactWeekCard` và `stackedWeekCard` từ bản v0.7.6.2.
- Khôi phục ảnh đại diện `widget_preview_week.png` tương ứng.
- Giữ dữ liệu lịch Rust, dấu ngày hôm nay, ngày âm, thời tiết, event và điều khiển responsive.

## 3. Tiện ích & giao diện
- Xóa hoàn toàn tab con **Mẫu widget**, HTML preview và nút **Thêm widget đã chọn vào màn hình**.
- Bỏ hàm JavaScript bridge `widgetPreview`/`pinWidget`, `WidgetPinReceiver`, cấu hình trong Manifest và phần giao diện bỏ đi.
- Hai mục tiếp tục sử dụng: **Màu & thời tiết**, **Ứng dụng & dữ liệu**.
- 11 AppWidget native vẫn được đăng ký để thêm bằng bộ chọn widget của HyperOS. Các widget đã cài tiếp tục hoạt động.
- Bộ 12 linh vật, icon số 8, Liquid Glass, hệ tính lịch Rust/JNI và 5 tab ứng dụng được giữ lại.

## Kiểm tra thực hiện
- Node UI smoke test; cú pháp JavaScript.
- Java parser kiểm tra cú pháp 21 tệp Java (không thay thế build Gradle).
- 19 Android XML parsed.
- 108 phép kiểm tra hình học cho 9 độ rộng × 12 độ cao và các contract/hồi quy mã nguồn.
- Chưa build APK/cài đặt thực tế trên launcher HyperOS 4 / Android 17. Cần thử trên thiết bị để xác nhận giao diện cuối cùng và API hệ thống.

## Cập nhật GitHub
Cập nhật cả `android/app/src/main`, `scripts`, và `android/app/build.gradle.kts` từ ZIP mới. Xóa tệp `WidgetPinReceiver.java` cũ trong repository nếu việc tải lên không tự xóa. Tránh trộn file Java đã bỏ với bản cũ.
