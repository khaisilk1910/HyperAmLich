# HyperLichAm v0.7.6 — Icon tĩnh số 8 và bố cục tối ưu

## Biểu tượng ứng dụng

- Tạo một bitmap icon 432x432 với nền kem, viền vàng, chữ `LỊCH ÂM` trên, số `8` vàng ở tâm, linh vật ngựa phủ trước phần dưới bên phải và chữ `LỊCH VIỆT` bên dưới.
- Tại v0.7.7 còn đúng một alias launcher tĩnh `.Launcher_jade_ngo` (đang dùng trong v0.7.6) để giảm mất biểu tượng khi cài đè. 23 alias cũ đã được loại bỏ. Không gọi `ShortcutManager`, không tạo lịch làm mới icon và không xuất MAML. Android launcher vẫn có thể cache ảnh icon cũ.
- Xóa public ContentProvider thử nghiệm dùng riêng cho MAML, không có dữ liệu lịch riêng tư đi qua provider.

## 5 tab & 10 widget

- Tái bố trí khoảng cách cho Lịch, Sự kiện, Đổi ngày, Tốt xấu, Tiện ích: thu gọn banner và viền thừa, giữ độ phân cấp chữ, các nút chính >=44px, lịch tháng 7 cột.
- Điều chỉnh CSS của 10 widget preview, cắt lớp phản sáng trong biên thực; giữ logic vẽ native sử dụng canvas scale đồng nhất, không `fitXY`.
- Sửa thuộc tính HTML của nút `Chọn màu từ bảng màu` khiến nhấn không mở bảng màu.
- Không thay tính toán âm lịch Rust, vật liệu Liquid Glass/Jade, dữ liệu thời tiết hay vị trí linh vật.

## Kiểm tra đã chạy trong container

- `node scripts/ui-smoke.cjs` — đạt.
- `node --check android/app/src/main/assets/app.js` — đạt.
- `python3 scripts/check-v077-clean-icon-preserve-mascots.py` — đạt.
- Các kiểm tra Python hồi quy trừ bộ kiểm tra tính năng icon đã bỏ (16 tập) — đạt.
- HTML/CSS/JS offline trên Chromium với viewport 320, 360, 393, 430px: 5 tab không tràn ngang, 10 bố cục preview không tràn ngang. Dùng `page.set_content` vì truy cập file/URL thật bị chính sách môi trường chặn.
- Bấm thực tế trong trình duyệt: 5 tab, chuyển sang nhóm tiện ích, mở/đóng HSV, chọn 10 widget — đạt.
- `cargo test` chưa thể chạy (môi trường không có cargo); Gradle/Android SDK và APK trên HyperOS chưa kiểm thử.

## Đặc biệt lưu ý khi nâng cấp

- Các lối tắt icon động mà người dùng đã ghim từ bản cũ không được tự xóa bởi ứng dụng; có thể xóa thủ công nếu không cần. Launcher HyperOS có thể tiếp tục cache icon cũ; mở lại launcher/chờ làm mới. Không khuyên xóa dữ liệu ứng dụng.
- Mã nguồn hiện tại là một ZIP để build, **không phải APK đã chạy thử trên thiết bị**.
