# Kiến trúc Rust-first: ưu tiên tính tương thích

## Luồng dữ liệu

```text
HTML/CSS/JS (chỉ UI, WebView asset nội bộ)
  ├── Calendar/Convert/GoodDay  ─► Java NativeCalendar ─► C JNI ─► Rust astronomy
  ├── Import/Save/Validate     ─► Java NativeCalendar ─► C JNI ─► Rust events::normalize
  └── Upcoming preview         ─► Java NativeCalendar ─► C JNI ─► Rust events::schedule

Android Boot/Job/Settings change
  └── Java ReminderScheduler ─► NativeCalendar.scheduleJson ─► Rust events::schedule
                               └── AlarmManager ─► PendingIntent ─► NotificationReceiver

Android TodayWidgetProvider ─► NativeCalendar.dayJson ─► Rust calendar
Android WeatherJobService ─► HTTPS Open-Meteo ─► cache ─► widget/UI
```

## Quyết định ranh giới Rust vs Android

- **Rust:** số học ngày, GMT+7, âm-dương, Can Chi, JSON chuẩn hóa, giới hạn dữ liệu, đối chiếu năm nhuận, tính ngày nhắc và nhóm thông báo. Không yêu cầu quyền của Android hay handle Activity/context.
- **Java (giữ):** `WebView`, `JavascriptInterface` giới hạn, `AlarmManager`, `JobScheduler`, runtime permissions, `BroadcastReceiver`, `AppWidgetProvider`/`RemoteViews`, SAF, SharedPreferences và HTTPS. Đây là các API có hợp đồng hệ điều hành ổn định, thường đòi hỏi thành phần Java/Android với vòng đời riêng.
- **C (JNI):** bốn hàm ngày cũ giữ nguyên và hai hàm byte UTF-8 mới (`normalizeStateNative`, `scheduleNative`). Byte array tránh lỗi Modified UTF-8 với emoji.
- **JavaScript (giữ):** chỉ dựng UI, xử lý tương tác, sắp xếp hiển thị. Preview nhắc lịch dùng Rust; một số đánh dấu ngày của lịch tháng vẫn có JS để tránh JNI theo mỗi ô nhưng dữ liệu ngày là Rust. Không có lịch nền độc lập bằng JS.

## Android 17 / HyperOS 4

- `targetSdk/compileSdk=37` tương ứng Android 17; Android Gradle Plugin 9.1.1 / Gradle 9.3.1 hỗ trợ SDK 37.0.
- Android 17 thắt chặt `System.load` native libs (read-only); dùng `.so` đóng gói bởi AGP, không tải thư viện runtime; không phản chiếu sửa trường `static final`.
- NDK r28 hỗ trợ ELF page alignment 16 KB; AGP 9.1+ đóng gói alignment phù hợp. Cần xác nhận APK đã build.
- Widget dùng `RemoteViews` / `TextClock`, không thay toàn bộ bằng Rust eframe do chưa có chứng cứ ổn định với Launcher và tác vụ nền HyperOS 4.
- Không dùng background activity launches để gửi nhắc; receiver chỉ phát thông báo và mở Activity khi người dùng bấm.
- Exact alarm có fallback inexact; lịch hẹn có thể trễ khi OS hạn chế hoặc người dùng từ chối special permission.
- JobScheduler bảo trì chân trời 100 ngày; không đảm bảo chạy trong giờ chính xác hoặc sau force-stop.

## Bản sao lưu

- Phiên bản state lưu trữ **2** được giữ để không phá dữ liệu người dùng từ bản Java/WebView trước.
- Hỗ trợ đọc `events` + `cfg` và bản cũ `ev` với trường `t,k,d,m,y,r,lead`.
- Rust từ chối bản JSON không hợp lệ, sự kiện sai ngày hoặc title chứa ký tự điều khiển. Không cắt lặng lẽ dữ liệu.
- Mọi nhập liệu được Rust kiểm tra trước khi ghi SharedPreferences, tách khỏi phần tương tác người dùng trên UI.

## Mốc kiểm thử để tuyên bố hỗ trợ

1. `cargo test` 100% và kiểm tra chéo dữ liệu âm/dương với dữ liệu lịch đáng tin cậy, năm 1900, 2100, năm nhuận.
2. `:app:assembleDebug` và `:app:assembleRelease` thành công, xác minh thư viện native, ELF page 16 KB, manifest release.
3. Máy Xiaomi thật chạy HyperOS 4: add/remove widget, khởi động lại, đổi múi giờ, tắt/bật mạng, đổi theme, xoay màn hình, gestures.
4. Android 17: quyền notification, exact alarm được/từ chối, test nhắc đúng ngày, thông báo khi Doze, tác vụ nền và chế độ pin mạnh.
5. Import JSON tên chứa dấu/emoji, HTML và mốc âm nhuận; thử khi lưu hơn 1000 sự kiện, JSON trên 256 KB.
6. Ký Release và phát hành qua kênh thử nội bộ trước public.

**Chưa chạy các bước 1–4 trong môi trường hiện tại**, vì thiếu Rust, Android SDK và thiết bị thử.
