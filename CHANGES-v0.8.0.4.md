# HyperLichAm v0.8.0.4 – Căn chỉnh thời tiết widget ngày âm

- Chuyển mô tả thời tiết xuống **ngay dưới biểu tượng**; bên phải chỉ còn nhiệt độ và thành phố.
- Căn giữa năm dòng Dương lịch, ngày dương, Ngày Can Chi, Tháng Can Chi và Trực ngày trong vùng bên phải, dưới đường phân cách.
- Dùng chính chiều cao được launcher cấp (vùng 164–276 đơn vị chuẩn) thay vì căn giữa bố cục 170 đơn vị, giảm khoảng trống phía trên/dưới khi resize.
- Thay đổi bố cục rút gọn theo cùng logic, giữ scale X=Y để hình, chữ, linh vật không méo.
- Giữ nguyên các widget khác, tất cả 12 linh vật, Rust/JNI và dữ liệu thời tiết thực tế.
- Bổ sung kiểm tra hồi quy hình học, cập nhật kiểm tra cũ theo bố cục mới.

**Giới hạn:** Chưa chạy APK trên launcher HyperOS 4; bài kiểm tra nguồn/hình học không thay thế QA trên thiết bị.
