# Hyper Lịch Âm — Danh sách kiểm thử trước release

## Môi trường bắt buộc

- [ ] Build debug thành công trên CI, tải APK debug từ GitHub Actions.
- [ ] `cargo test` chạy thành công; kiểm tra inverse cả năm 2020–2030.
- [ ] Cài APK trên Android 17 (API 37) thiết bị/emulator; kiểm tra `logcat` lỗi JNI, StrictMode, java crashes.
- [ ] Cài APK trên Xiaomi HyperOS 4 (kiểm tra từng tình huống pin: tối ưu mặc định, không hạn chế).
- [ ] Cài trên Android 8, 11, 13, 14, 15, 16; cả dark/light, cử chỉ điều hướng.
- [ ] Kiểm thử thay đổi kích thước cửa sổ / split-screen / font hệ thống 125%–200%.

## Chức năng lịch

- [ ] 01/01/2023 âm: 22/01/2023 dương.
- [ ] 01/01/2024 âm: 10/02/2024 dương.
- [ ] 01/01/2025 âm: 29/01/2025 dương.
- [ ] 01/01/2026 âm: 17/02/2026 dương.
- [ ] 29/12/2026 âm: 05/02/2027 dương. **Lỗi cũ 400 ngày.**
- [ ] 01/01/2027 âm: 06/02/2027 dương.
- [ ] Ngày 30 ở tháng âm chỉ 29 ngày: báo không tồn tại.
- [ ] Tháng nhuận hiện đúng, chọn "cả hai" trả hai kết quả khi có.
- [ ] Năm nhuận dương (29/02), năm dương lặp lại, năm 1900 và 2100.
- [ ] Đối chiếu lịch tham chiếu Việt Nam nhiều ngày ranh giới 23:00–00:00.
- [ ] Kiểm tra chữ Can Chi, sao, Trực, ngày Hoàng đạo đúng theo thuật toán đang dùng.

## Sự kiện và thông báo

- [ ] Thêm/xóa sự kiện dương lịch một lần, hằng năm.
- [ ] Thêm lịch âm tháng thường / tháng nhuận / cả hai; kiểm tra năm có tháng nhuận.
- [ ] Nhắc **nhiều mốc** 0/1/2/3/7/14/30 cho cùng một sự kiện; mỗi mốc hiện đúng ngày và không trùng.
- [ ] Nhắc mùng 1 và rằm, kể cả tháng nhuận; bật/tắt và chỉnh lead.
- [ ] Cài 2 giờ báo (vd 07:15 và 20:40), tắt giờ 2, đặt trùng hai giờ; thử trên HyperOS và sau khởi động lại.
- [ ] Test emoji/icon trong thông báo và quyền kênh thông báo mới v2.
- [ ] Tắt quyền thông báo -> không crash; xin lại quyền -> nhắc bình thường.
- [ ] Tắt quyền exact alarm -> fallback `setAndAllowWhileIdle`; bật lại và reboot -> lập lịch lại.
- [ ] Khởi động lại máy, đổi giờ / timezone, nâng phiên bản app -> nhắc còn nguyên.
- [ ] Đóng ứng dụng nhiều tuần -> JobScheduler tiếp tục gia hạn alarm 100 ngày.
- [ ] Lệnh force-stop và chế độ tiết kiệm pin HyperOS cực đoan: thông báo có thể không chạy. Hiển thị cảnh báo người dùng.

## Widget và thời tiết

- [ ] Thêm từ app / từ màn hình chính; launcher không hỗ trợ pin phải báo hướng dẫn chính xác, widget không crash khi resize.
- [ ] Dropdown đủ 10 mẫu và hai nút tiến/lùi, giữ mẫu đã chọn sau khởi động lại.
- [ ] Đồng hồ tự nhảy phút, ngày âm thay đổi sau nửa đêm theo VN.
- [ ] Thử đủ 10 bố cục với widget nhỏ 4×2, vừa 4×3, và lịch tháng 4×4; không mất chữ, không tràn bitmap.
- [ ] Bảng màu HSV/HEX: nhập HEX đúng/sai, chọn màu nhạt/đậm, alpha 0/20/50/100%, nền trong suốt, độ tương phản chữ trên wallpaper tối/sáng.
- [ ] Tạo ba widget khác kiểu/màu cùng lúc, kiểm tra vẫn độc lập sau đổi style trong ứng dụng; nút Áp dụng đổi được tất cả.
- [ ] Mẫu Lịch tháng, Lịch & sự kiện, Lịch vạn niên: bấm « ‹ ⌂ › » liên tục đến hết năm, chuyển năm 2026→2027, reset đúng tháng hiện tại.
- [ ] Ngày 01/02/2023 và 01/02 nhuận 2023, tháng 2 nhuận 2023 có rằm; dấu mùng 1/rằm trên tháng chính xác.
- [ ] Thêm/xóa sự kiện từ ứng dụng, dấu đỏ trên lịch tháng cập nhật đúng; kiểm tra sự kiện âm nhuận.
- [ ] Ngày hiện tại tô nền; thứ bảy và chủ nhật dùng màu chữ khác nhau.
- [ ] Thử đồng hồ TextClock nhảy phút mà không cần mở ứng dụng.
- [ ] Kiểm thử Launcher Xiaomi/HyperOS 4 và Android gốc, khởi động lại và thay đổi kích thước widget.
- [ ] Thời tiết 7 thành phố, có mạng/không mạng; dữ liệu cache đúng thành phố.
- [ ] Thời tiết: mã WMO 0 / 1 / 3 / 61 / 71 / 95; icon ban đêm, độ ẩm/gió/cao-thấp và dữ liệu quá hạn.
- [ ] Lấy ngày của thiết bị theo múi giờ Asia/Ho_Chi_Minh, lịch âm không nhảy sai sau nửa đêm.
- [ ] Android 17 RemoteViews bitmap/icon không vượt giới hạn bộ nhớ.

## Bảo mật và phát hành

- [ ] Không dùng `android:debuggable=true` ở bản release; kiểm tra bằng `aapt`.
- [ ] APK release ký bằng khóa production của bạn; `apksigner verify` pass.
- [ ] Không cho navigation từ WebView tới domain ngoài / `javascript:`.
- [ ] Thêm tên sự kiện `<img src=x onerror=...>` -> hiển thị text, không thực thi.
- [ ] Import dữ liệu JSON hỏng, file quá lớn, 1000+ sự kiện -> không crash.
- [ ] Chụp giao diện ở 320dp, 393dp, 600dp, tablet, landscape.
- [ ] Header không bị status bar che ở tất cả tab với cử chỉ/3 nút, notch và IME mở.
- [ ] Tab lịch: khối âm lịch mới, thứ bảy xanh / chủ nhật đỏ; tháng đủ 6 hàng.
- [ ] Android Studio lint, Dependency Check, VirusTotal hoặc công cụ chuyên dụng.

**Chưa có mục nào trong danh sách này được xác nhận chạy trên điện thoại thật tại thời điểm đóng gói mã nguồn.**
