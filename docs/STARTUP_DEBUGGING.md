# Hyper Lịch Âm: kiểm tra ứng dụng tự thoát khi mở

## Lỗi đã tìm được trong bản 0.3.5

Tại `MainActivity.onCreate()`, `BackgroundJobs.schedule(this)` trực tiếp gọi
`JobScheduler.schedule` để đăng ký tác vụ thời tiết với điều kiện
`setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)`. Tuy nhiên AndroidManifest
không khai báo `android.permission.ACCESS_NETWORK_STATE`. Trên ứng dụng nhắm
Android 14+ (target API 34+), Android có thể ném `SecurityException` ngay khi
đăng ký job, làm Activity thoát trước khi giao diện mở. Bản 0.3.6 bổ sung quyền
và tách/bọc logic đăng ký công việc.

Tham khảo: https://developer.android.com/about/versions/14/behavior-changes-14

## Cách thử

1. Tải APK **mới build từ source v0.3.6**, không phải APK v0.3.5.
2. Cài đè lên bản trước cùng package `com.hyperlicham.app` (giữ nguyên dữ liệu).
3. Mở ứng dụng; lịch tháng phải xuất hiện và các tab có thể chuyển.
4. Kiểm tra thời tiết, thông báo, widget và thử mở lại ứng dụng sau khi đóng.

Nếu lỗi khi cài đè do khác chữ ký (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`),
**không gỡ cài đặt vội**: gỡ cài đặt sẽ xóa sự kiện cục bộ khi `allowBackup=false`.
Hãy xuất sao lưu khi ứng dụng có thể mở được hoặc xây dựng lại APK bằng cùng khóa ký.

## Lấy crash log trên máy tính có ADB (PowerShell, CMD hoặc terminal)

Kết nối điện thoại, bật Developer options > USB debugging, sau đó chạy:

```sh
adb devices
adb shell am force-stop com.hyperlicham.app
adb shell am start -W -n com.hyperlicham.app/.MainActivity
adb logcat -d -b crash -v time > hyperlicham-crash.txt
```

Nếu crash buffer rỗng nhưng app vẫn không mở, chạy:

```sh
adb logcat -d -v time -s AndroidRuntime:E HyperLichAm:V linker:E chromium:E > hyperlicham-startup.txt
```

Kiểm tra file trước khi gửi (log có thể chứa thông tin về thiết bị).
Giữ lại các dòng `FATAL EXCEPTION`, `SecurityException`, `UnsatisfiedLinkError`,
`dlopen failed`, `SIGSEGV`, hoặc `HyperLichAm`.

**Video không đủ để xác nhận exception trên máy.** Android emulator (nếu có)
cũng không thay thế kiểm thử trực tiếp HyperOS 4/Xiaomi hoặc Android 17.
