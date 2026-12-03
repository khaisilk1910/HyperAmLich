# HyperLichAm 0.8.0.7 — chỉnh widget tuần và widget ngày âm

- Căn chữ **TUẦN NÀY** theo tâm nét chữ giữa mép trong phía trên và đường phân cách. Không dùng tọa độ baseline cố định.
- Bổ sung **nhiệt độ cao/thấp, độ ẩm hiện tại và lượng mưa hôm nay** vào vùng thời tiết của widget ngày âm, dạng `28°/21° · 68% · 1.3mm`. Chỉ đọc dữ liệu Open-Meteo đúng ngày tại Việt Nam, mất dữ liệu hiển thị dấu gạch.
- Linh vật tự giãn dựa trên cả vùng mực của số ngày và tháng (hai chiều X/Y), lớn hơn khi widget cao hơn mà không phủ chữ. Giữ đủ 12 ảnh, Mão là mèo.
- Giữ nguyên 11 mẫu widget, giao diện ứng dụng, lõi Rust/JNI, màu Ngọc lục bảo và Liquid Glass.
- Kiểm tra nguồn và hình học không thay thế kiểm thử APK trên HyperOS/Android 17.
