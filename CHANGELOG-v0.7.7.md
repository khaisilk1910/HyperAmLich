# v0.7.7 – Dọn hoàn toàn tính năng icon ứng dụng lịch âm động

- Dừng/xóa MAML, shortcut và bộ vẽ icon thay đổi theo ngày/năm âm lịch.
- Bỏ widget dạng icon 1×1 (không phải 10 widget lịch chính).
- Bỏ 24 ảnh launcher trùng lặp và 23 alias không còn dùng. Giữ **duy nhất** alias `.Launcher_jade_ngo` đã được bật từ v0.7.6 để hạn chế mất shortcut khi nâng cấp, trỏ trực tiếp icon cố định @mipmap/ic_launcher. Không còn chức năng thay đổi alias.
- Icon ứng dụng cố định: số 8 và ngựa. Không hiển thị ngày tháng âm trên icon launcher.
- Giữ đủ 10 widget lịch, 12 ảnh `/assets/zodiac/*.webp`, ánh xạ Mão=mèo, mascot trong ứng dụng/widget, Rust/JNI, Liquid Glass, resize, giao diện 5 tab.
- Thay các bài kiểm tra cũ bằng kiểm tra bảo vệ icon tĩnh và 12 linh vật.
- CI tự loại tệp cũ nếu repository GitHub được cập nhật bằng cách ghi đè tệp (không xóa tệp cũ).

**Chú ý nâng cấp:** Các icon launcher phụ từng được người dùng ghim theo một alias khác có thể cần đưa lại ra màn hình sau khi cập nhật. Icon mặc định từ v0.7.6 dùng alias `.Launcher_jade_ngo` được giữ. Không thay đổi dữ liệu hoặc xóa lưu trữ ứng dụng. Widget icon 1×1 trước đó sẽ biến mất; 10 widget lịch khác vẫn giữ nguyên.
