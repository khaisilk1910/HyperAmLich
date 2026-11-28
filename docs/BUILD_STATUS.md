# Hyper Lịch Âm v0.5.0 — kiểm tra trong phiên nguồn hiện tại

- PASS (kiểm tra tĩnh): JavaScript `node --check`, smoke UI, 10 widget, HSV picker, nhiều mốc nhắc, 2 giờ tùy chỉnh, xử lý Unicode/HTML, XML, Rust/Java/JNI contracts.
- CHƯA CHẠY: `cargo test`, Java/Gradle build, APK, thực nghiệm launcher Xiaomi/HyperOS 4 và Android 17. Môi trường này không cài Cargo/Android SDK.
- Kết quả từ log **v0.4.0**: 17/17 bài kiểm thử Rust đạt, không phải 17/17 của phiên bản v0.5.0.
- Nút ghim widget phụ thuộc hoàn toàn vào sự hỗ trợ của launcher. Nếu API trả false, ứng dụng hiển thị hướng dẫn thủ công; không thể ép launcher thêm widget.

---

# Build / QA status — 2026-11-27

| Test | Kết quả | Mức chứng cứ |
| --- | --- | --- |
| JavaScript `node --check` | PASS | Cú pháp JS |
| `node scripts/ui-smoke.cjs` | PASS | Mô phỏng 5 tab + HTML escaping + CSP |
| `python3 scripts/verify-native-bridge.py` | PASS | Kiểm tra tĩnh ký hiệu JNI, tài nguyên XML và cấu hình API 37.0 |
| `gcc -std=c11 -Wall -Wextra -Werror -fsyntax-only` JNI glue | PASS | Cú pháp C với OpenJDK JNI headers (không phải Android NDK) |
| `cargo test` Rust | **NOT RUN** | Thiếu Rust toolchain trong môi trường tạo |
| Build Gradle debug/release | **NOT RUN** | Thiếu Android SDK/NDK/Gradle |
| Kiểm thử Android 17 / HyperOS 4 | **NOT RUN** | Không có emulator, thiết bị Xiaomi |
| File APK cuối | **KHÔNG CÓ** | Chỉ phát hành source ZIP |

Trạng thái là kết quả kiểm tra tĩnh; **không phải xác nhận ứng dụng đã chạy đúng mọi tính năng trên máy**. CI GitHub sẽ cho biết `cargo test` và Gradle build có thành công hay không sau khi đẩy repository.

## CI build log 46032997927 (2026-11-27)

- `Android SDK` (`setup-android@v4`): passed.
- `Install Android 17 SDK + NDK`: failed with `Warning: Failed to find package 'platforms;android-37'` and exit code 1.
- **v0.3.2 fix:** `platforms;android-37.0` via channel 3; explicit AGP DSL `release(37) { minorApiLevel = 0 }`; SDK/NDK integrity checks.
- Rust tests/Gradle build still not reached in that run. The corrected workflow has not been executed on GitHub here.


## CI build log 46033980171 và sửa v0.3.3 (2026-11-27)

- `setup-android@v4`, cài SDK `platforms;android-37.0`, NDK: **PASSED**.
- `UI smoke test`, `Rust/Android bridge contracts`: **PASSED**.
- `cargo test`: 13 pass, 1 failed (`lunar_leap_policy_only_matches_leap_month`);
  assert `notifyDate.day == 22`, thực tế `Null`; exit code 101.
- Nguyên nhân: trong `rust-core/src/lib.rs` trước đó hạng tử
  `0.0161 * sin(2*Mpr)` bị trừ thay vì cộng trong phép tính thời điểm Sóc.
- Sửa ở v0.3.3 và bổ sung test hồi quy âm nhuận 2023. Đối chiếu công thức
  tham chiếu Hồ Ngọc Đức và kiểm tra chéo Python (không thay thế `cargo test`).
- `Assemble debug APK` chưa chạy trong log lần này và chưa được xác minh thành công.

## CI run 46035151608 — sửa quyền script v0.3.4 (2026-11-27)

- Android SDK/NDK và cấu hình Rust đã qua.
- `cargo test`: **15 passed, 0 failed** (xác nhận bằng log CI người dùng).
- `Assemble debug APK`: **FAILED** exit 126 tại `scripts/build-android.sh: Permission denied`.
- v0.3.4 chuyển workflow sang `bash scripts/build-android.sh debug` và lệnh
  bootstrap Gradle sang `sh ./gradlew` để không cần executable bit.
- Chưa có log build xác nhận Gradle biên dịch thành công, chưa có APK đã thử.

## v0.3.5 (CI run 46036172375)
15/15 Rust tests đạt. `cargo ndk` chạy tại root dẫn đến `could not find Cargo.toml`; đã sửa thực thi từ `rust-core/`, thêm kiểm tra 3 thư viện `.so` và unit smoke test script. Chưa có APK hoàn chỉnh xác nhận.
