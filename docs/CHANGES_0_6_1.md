# Hyper Lịch Âm v0.6.1 — Sửa lỗi thiếu ảnh widget trên CI

## Lỗi từ log GitHub Actions `run-46116567162-logs.zip`

Quy trình dừng ở bước `Ten independent Xiaomi widget-picker entries`:

```
FileNotFoundError: .../android/app/src/main/res/drawable-nodpi/widget_preview_hero.png
```

Gói nguồn v0.6.0 chứa đầy đủ 10 ảnh `.png`; bản checkout trên runner không có ít nhất một ảnh. Cần xác nhận tất cả tệp nhị phân đã được commit khi đưa repo lên GitHub.

## Cách sửa

- Thêm `scripts/restore-widget-previews.py`, lưu **byte gốc** của cả 10 thumbnail dưới dạng dữ liệu ASCII nén. Hoạt động với Python chuẩn, không có mạng hay Pillow.
- Thực hiện tự khôi phục và xác nhận checksum của cả 10 file trước Gradle.
- Chạy lại tự khôi phục ngay trước kiểm tra widget-picker.
- Khi thiếu file, bài kiểm tra hiện thông báo cách khôi phục, thay vì Python traceback khó hiểu.
- Đưa bước kiểm tra Sắc Ngọc v0.6.0 vào CI.
- `versionCode=17`, `versionName=0.6.1`. Không sửa bố cục widget tháng/tuần, tính lịch Rust, sự kiện hay giao diện.

## Kiểm tra bản sửa

```
python3 scripts/restore-widget-previews.py
python3 scripts/check-widget-picker.py
python3 scripts/check-v053-lunar-widgets.py
python3 scripts/check-v060-luxe-ui.py
node scripts/ui-smoke.cjs
```

Có thể kiểm thử khả năng khôi phục bằng cách **tạm di chuyển** 10 ảnh ra thư mục dự phòng rồi chạy script. Không xóa các file nguồn khi chưa có bản sao.

## GitHub

Hãy commit **cả** `scripts/restore-widget-previews.py`, `.github/workflows/android.yml`, `android/app/build.gradle.kts`, và các thay đổi khác của v0.6.1. 10 file `.png` vẫn được đóng gói đầy đủ để launcher Xiaomi hiển thị ảnh xem trước. Script dự phòng giúp phục hồi nếu thao tác upload đã bỏ sót ảnh.

**Chưa xác minh:** GitHub Actions chạy hết, build APK hoàn chỉnh, và hoạt động trên HyperOS 4. Nếu lần sau lỗi ở bước khác, dùng log mới để phân tích lỗi đó.
