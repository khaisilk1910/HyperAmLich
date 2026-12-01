# HyperLichAm v0.7.6.1 – GitHub Actions build fix

## Lỗi gốc (run 46640848711)

Bước `v0.7.6 fixed number-8 launcher icon, five compact tabs and ten responsive widgets` dừng với:

```
ModuleNotFoundError: No module named 'PIL'
```

File `scripts/check-v076-static-icon-layout.py` trước đây dùng Pillow trong runner GitHub Actions mặc dù workflow không cài Pillow. Điều này xảy ra ở bước kiểm tra giao diện, sau bước kiểm tra Java nhưng trước khi chạy các test Rust và assemble APK.

## Sửa lỗi

- Thay `PIL.Image` trong **bài kiểm tra** bằng trình đọc PNG RGBA 8-bit, non-interlaced, dựa trên thư viện chuẩn Python (`struct` và `zlib`). Vẫn kiểm tra chính xác kích thước 432×432, góc trong suốt, điểm giữa có alpha và mã băm của 24 icon alias.
- Sửa tên biến `preview` chưa khai báo ở `scripts/create-static-app-icon-v076.py`; đây là công cụ *tạo lại ảnh thủ công*, không nằm trong workflow build.
- Chạy bước kiểm tra icon với `python3 -I -S` trong `.github/workflows/android.yml`, để bảo đảm không vô tình phụ thuộc vào thư viện Python bên ngoài.
- Không đổi hình icon số 8 + ngựa, giao diện 5 tab, 10 widget, lõi Rust, manifest hay dữ liệu người dùng.

## Kiểm tra lại

```
python3 -I -S scripts/check-v076-static-icon-layout.py
node scripts/ui-smoke.cjs
bash scripts/test-build-android-entrypoint.sh
```

Đã chạy đạt bài kiểm tra icon, UI smoke, 16 bài kiểm tra Python hồi quy khác, kiểm tra cú pháp JavaScript, cú pháp shell và bộ kiểm tra đường dẫn build cargo-ndk bằng công cụ giả lập.

Chưa có Cargo và Android SDK/NDK trong môi trường sửa nên chưa chạy `cargo test`, build Rust Android ABI, build APK thực tế hoặc thử trên HyperOS. Các bước phía sau vị trí lỗi trong GitHub Actions trước đó chưa chạy; kết quả build cuối cùng cần xác nhận qua lần chạy workflow mới.
