# HyperLichAm v0.8.0.6 – Widget resize / spacing

## Native widget Lịch tuần
- Bỏ phép translate đưa lịch cố định 170 đơn vị vào giữa widget khi chiều cao lớn hơn.
- Tính lại hàng tiêu đề, bảng 7 ngày, dòng ngày/tháng âm và chân Can Chi theo chiều cao hiện có; nội dung giữ đúng 7 cột, co giãn theo cả chiều rộng lẫn chiều cao, không kéo méo chữ.
- Widget rất cao (H > 375 đơn vị chuẩn) dùng danh sách 7 ngày dọc để tận dụng không gian; widget hẹp tiếp tục dùng chế độ rút gọn có sẵn.

## Native widget ngày âm – thời tiết
- Thu khoảng cách icon thời tiết với nhiệt độ từ 60–80 đơn vị xuống 60 đơn vị giữa hai tâm, so với bản trước 78 đơn vị.
- Căn hai nhãn mô tả và thành phố vào hai băng ngang không chồng nhau; thu băng chữ còn 58 đơn vị mỗi bên; các cột được căn quanh tâm vùng dương lịch phía dưới.
- Chế độ kích thước thấp cũng rút ngắn khoảng cách tương ứng.

## Kiểm tra
- scripts/check-v0806-responsive-week-weather.py: kiểm tra 231 chiều cao tuần và 113 chiều cao vùng thời tiết.
- Java WidgetArtwork biên dịch bằng JDK với Android stubs; 29 bài kiểm thử nguồn, UI smoke và JS syntax đạt.
- Chưa build APK hoặc thử trực tiếp bằng launcher HyperOS; cần chạy GitHub Actions và đối chiếu trên điện thoại.

Không đổi bố cục các widget khác, dữ liệu Rust, 12 linh vật, theme hoặc giao diện 5 tab.
