# HyperLichAm v0.6.5 — Nhóm tiện ích bổ sung giữ nguyên giao diện xanh ngọc

- Khảo sát danh mục tài nguyên của bản tham khảo `Lịch Việt 10.4.9` (APK Flutter), lập bảng đối chiếu trong `REFERENCE_LICHVIET_10_4_9_AUDIT.md`.
- Giữ giao diện v0.6.4 và mười widget v0.6.3; không chuyển giao diện/tệp nguồn độc quyền của ứng dụng đối chiếu.
- Bảy bảng tiện ích mới: 24 tiết khí (xấp xỉ), giờ hoàng đạo, lịch tuần, lễ Tết, đếm ngược sự kiện, tra cứu con giáp/tuổi, nhật ký tâm an cục bộ.
- Thêm `goodHours`, `solarTerm`, `xungChi` vào JSON ngày của Rust; giữ ABI JNI để widget và chức năng cũ tiếp tục sử dụng.
- Bổ sung tóm tắt tiết khí, giờ hoàng đạo ngay trong trang Lịch.
- `targetSdk 37`, `compileSdk 37.0`, Rust NDK hiện hữu; `versionCode 21`, `versionName 0.6.5`.

## Đã chạy

```sh
node --check android/app/src/main/assets/app.js
node --check android/app/src/main/assets/reference-features.js
node scripts/ui-smoke.cjs
python3 scripts/check-v065-reference-migration.py
# Các bài kiểm tra cũ 0.5.0, 0.5.2, 0.5.3, 0.6.0, 0.6.2, 0.6.3, 0.6.4.
```

Đã kiểm tra rendering/tương tác trên Chromium thông qua `set_content` (bản **demo** không có API Rust thiết bị); không xuất hiện JavaScript error, nhật ký lưu/đọc được.

## Chưa kiểm chứng

- `cargo test` và APK/CI hoàn chỉnh do không có Rust toolchain, Android SDK/NDK trên máy thử nghiệm.
- Giá trị tiết khí thực tế ngày biên, APK và widget trên thiết bị Android 17/HyperOS 4.
- Không khẳng định đã chuyển trọn bộ tính năng từ ứng dụng Flutter tham khảo. Xem bảng đối chiếu.
