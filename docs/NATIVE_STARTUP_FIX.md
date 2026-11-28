# Native link startup — v0.3.7

Màn hình v0.3.6 chỉ in `UnsatisfiedLinkError`, không in `getMessage()` nên không phân biệt được lỗi thiếu thư viện và lỗi JNI symbol. v0.3.7 thêm thông báo chi tiết có thể sao chép.

## Sửa trong v0.3.7

- Đặt `jniLibs.useLegacyPackaging=true` và `android:extractNativeLibs=true`: thử nghiệm giải nén `.so` khi cài để giảm phụ thuộc vào ZIP page alignment trên một số thiết bị OEM. **Vẫn yêu cầu ELF LOAD alignment 16 KiB**, đã thêm kiểm tra trên CI. Cách này dùng thêm dung lượng lưu trữ.
- Android ghi tên thư viện bị lỗi (`libhypercalendar.so` hoặc `libhyperbridge.so`) và toàn bộ thông điệp `UnsatisfiedLinkError`.
- Thêm nút **Sao chép chi tiết lỗi**, kèm Android API, ABI và chuỗi exception. Dán chuỗi này vào cuộc trò chuyện để xác định nguyên nhân cụ thể.
- GitHub Actions kiểm tra động các export `Java_com_hyperlicham_app_NativeCalendar_*` và `hyper_*`, ELF class/ABI, NEEDED và căn chỉnh 16 KiB sau khi build APK.

## Nếu vẫn hiện lỗi

1. Mở bản v0.3.7 và bấm **Sao chép chi tiết lỗi**.
2. Gửi toàn bộ nội dung được sao chép. Nếu không sao chép được, chụp màn hình phần chữ chi tiết.
3. Nếu có ADB trên máy tính:

```bash
adb logcat -c
adb shell am force-stop com.hyperlicham.app
adb shell am start -n com.hyperlicham.app/.MainActivity
adb logcat -d -v time | grep -E -i 'HyperLichAm|UnsatisfiedLinkError|dlopen failed|linker|No implementation found'
```

Không gửi thông tin cá nhân hoặc log toàn hệ thống nếu không cần. Chỉ phần lỗi của ứng dụng là đủ.

## Điều chưa xác minh

Chưa có APK debug được xuất từ GitHub lần này và chưa có logcat trên điện thoại Xiaomi, nên chưa thể kết luận bản sửa này hết `UnsatisfiedLinkError` hoặc hoạt động đầy đủ trên HyperOS 4/Android 17.
