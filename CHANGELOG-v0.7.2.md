# HyperLichAm v0.7.2 — Liquid Glass 3D (bản mã nguồn)

## Thiết kế

- **Bỏ viền cyan phát sáng cố định** bao ngoài cả 10 widget. Vẫn giữ góc bo và đường phản chiếu trắng rất mảnh của kính.
- **Chất liệu tùy chọn:** Ngọc lục bảo truyền thống hoặc Liquid Glass 3D. Không nhân đôi widget, không đổi bố cục hoặc dữ liệu; 10 widget có thể chuyển chất liệu khi áp dụng.
- Widget Android dựng vật liệu kính bằng alpha gradient, vùng sáng cong, phản chiếu và viền trung tính trên Canvas. **Không thể làm mờ chính xác hình nền launcher bằng RemoteViews Canvas** vì không thể lấy pixel hình nền phía sau widget.
- Trong ứng dụng dùng `backdrop-filter: blur(17px) saturate(1.32)` nếu WebView hỗ trợ, có bề mặt màu đủ đậm nếu thiết bị không hỗ trợ hoặc chọn giảm độ trong suốt.
- Giao diện sáng: nền bạc hà/pha lê, chữ xanh đậm; giao diện tối: nền kính xanh khói, chữ sáng. Một số vùng lưu trữ cũ có màu cứng đã được chuyển sang biến chất liệu cho nhất quán.

## Màu chữ tự động

- Giữ `widgetText=auto` khi đổi chất liệu; vẫn cho phép người dùng chọn thủ công trong cài đặt nếu muốn.
- Với Liquid Glass, màu chữ được chọn theo nền kính sáng/tối, không áp dụng màu Jade cũ. Thêm viền chữ tương phản trên widget có alpha hoặc hình nền phức tạp.
- Bài kiểm tra xác nhận tương phản tối thiểu **4.5:1** cho hai nền ảnh cực trị đen và trắng, ở **độ đậm mặc định 94%**, tính bằng mô hình kết hợp màu của vật liệu. Đây là kiểm tra mẫu, **không phải chứng nhận tương phản trong mọi hình nền hoặc mức độ trong suốt**.

## Cách áp dụng

1. Mở **Tiện ích → Widget & giao diện → Màu & thời tiết**.
2. Chọn **Liquid Glass 3D**, rồi nhấn **Áp dụng chất liệu đang chọn cho ứng dụng & widget**; hoặc nhấn **Áp dụng màu & chất liệu cho các widget đã cài** để chỉ đổi widget.
3. Hoặc mở **Tiện ích → Widget & giao diện → Ứng dụng & dữ liệu** để đổi chất liệu **chỉ cho ứng dụng** rồi tùy chọn đồng bộ sang widget.
4. Đổi theme **Tự động / Sáng / Tối** như trước.

## Giữ nguyên

- Dữ liệu âm–dương / Can Chi từ Rust-JNI, 12 linh vật Mão = mèo, thời tiết, sự kiện, 10 widget, resize tự thích ứng, điều hướng.
- Cấu hình `appMaterial` + `widgetTheme` được giữ trong normalize JSON Rust, lưu vào trạng thái và SharedPreferences widget riêng cho từng widget.

## Kiểm thử

- `node scripts/ui-smoke.cjs` và các bài kiểm tra hồi quy mã nguồn: đạt.
- `python3 scripts/check-v072-liquid-glass.py`: đạt.
- Chromium HTML: 5 tab × 2 theme; thử chuyển chất liệu Jade/Liquid; không ghi nhận lỗi JavaScript.
- **Chưa** biên dịch APK bằng Android SDK/NDK hoặc chạy widget native thực tế trên HyperOS 4/Android 17 trong môi trường này; các ảnh chụp đính kèm là HTML mô phỏng chứ không phải launcher.
