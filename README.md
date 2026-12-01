## Bản v0.7.6 — Icon số 8 cố định và giao diện tối ưu

- **Biểu tượng ứng dụng:** số **8** vàng lớn căn giữa; ngựa trang trí phía trước góc dưới bên phải; chữ **LỊCH ÂM / LỊCH VIỆT**, nền kem và viền vàng bo tròn. Không hiện hoặc cố thay ngày âm trên icon gốc, không ghim shortcut ngày âm, không xuất/chạy theme MAML. Giữ 24 tên `activity-alias` cũ nhưng tất cả dùng chung artwork tĩnh để hỗ trợ nâng cấp từ v0.7.4/v0.7.5.
- **5 tab:** rút gọn khoảng trắng thừa, thống nhất tiêu đề/nhóm/thẻ, giữ cỡ chữ đủ đọc và nút thao tác ít nhất khoảng 44 px trên điện thoại. Sửa nút chọn màu widget không nhận click do thuộc tính HTML bị lỗi.
- **10 widget:** giữ đủ các mẫu, dữ liệu Rust, lin.h vật theo ngày và hai chất liệu; đảm bảo vẽ cùng tỷ lệ ngang-dọc và bố cục rút gọn theo kích thước. Mảng trang trí trong xem trước được cắt vừa khung, không còn làm tăng chiều ngang nội dung.
- Widget lịch âm 1×1 vẫn là widget độc lập dành cho người cần ngày/tháng cập nhật ngoài màn hình chính; không phải icon ứng dụng.
- Xem `docs/CHANGES_0_7_6.md` để biết kiểm thử và giới hạn.

**Lưu ý:** Bản v0.7.5 chứa bản thử nghiệm MAML, nhưng tính năng này đã bị loại khỏi luồng ứng dụng kể từ v0.7.6 theo yêu cầu. Các tài liệu cũ phía dưới chỉ mang tính lịch sử.

## Bổ sung v0.7.5 — Icon âm lịch trên HyperOS

Gói thử nghiệm Xiaomi MAML + bộ widget 1×1 dùng lịch Rust, đọc hướng dẫn tại `docs/CHANGES_0_7_5.md`. Ứng dụng có nút xuất MTZ; không thể tự cài theme hoặc bảo đảm HyperOS 4 cập nhật biểu tượng gốc.

**Bản cập nhật v0.7.4:** Linh vật 12 con giáp lớn hơn, bảo vệ vùng chữ khi resize và đổi mẫu icon gốc bằng `activity-alias`. Xem [CHANGELOG-v0.7.4.md](CHANGELOG-v0.7.4.md).

## v0.7.3 — Biểu tượng lịch âm động cho màn hình chính

Thêm **lối tắt icon lịch âm tự cập nhật** theo `lunar.day`, `lunar.month`, `lunar.year`, `lunar.yearName`, `lunar.leap` từ Rust: số ngày lớn, năm Can Chi + năm âm và linh vật **theo năm âm lịch** (Mão = mèo). Hai kiểu **Ngọc lục bảo** và **Sáng đỏ–vàng**. Bật tại **Tiện ích → Widget & giao diện → Ứng dụng & dữ liệu → Biểu tượng lịch âm động** rồi xác nhận ghim từ launcher. Dùng `ShortcutManager` cập nhật icon đã ghim, receiver explicit + alarm nhẹ hằng ngày, kiểm tra lại khi mở app. **Lưu ý:** Đây là lối tắt icon, Android không cho đổi trực tiếp bitmap icon gốc của APK hằng ngày và HyperOS có thể cache ảnh. Chưa kiểm thử APK trên thiết bị thật. Xem [chi tiết](CHANGELOG-v0.7.3.md).

## v0.7.2 — Liquid Glass 3D (tùy chọn, không thay bố cục)

Bỏ viền xanh cyan cố định xung quanh 10 widget; bổ sung vật liệu **Liquid Glass 3D** với nền kính bán trong suốt, phản sáng trắng và chữ tự động tương phản theo theme. Giao diện trong ứng dụng có hiệu ứng `backdrop-filter` với phương án dự phòng; widget launcher chỉ dùng Canvas mô phỏng kính mờ vì RemoteViews không thể lấy hình nền để làm mờ thật. Chọn ở **Tiện ích → Widget & giao diện → Màu & thời tiết / Ứng dụng & dữ liệu**, sau đó **Áp dụng**. Xem [thay đổi và giới hạn](CHANGELOG-v0.7.2.md). Bản nguồn chưa kiểm chứng APK trực tiếp trên HyperOS 4.

## v0.7.0 — Linh vật 12 con giáp Việt Nam (Mão = Mèo)

Bổ sung 12 ảnh WebP riêng để hiển thị linh vật theo **Địa Chi của ngày** từ lõi lịch Rust, không suy từ số ngày âm. **Mão hiển thị Mèo Việt Nam**; Sửu hiển thị Trâu. Trong ứng dụng có thẻ linh vật bên dưới khối ngày âm, hình nhỏ trong phần thông tin ngày được chọn và bản xem trước của cả 10 widget. Widget launcher Android vẽ hình linh vật tĩnh bằng Canvas sau lớp nền, tránh che chữ và không lặp cập nhật gây hao pin. Trong WebView và bản HTML mẫu, linh vật có chuyển động nổi nhẹ và đốm sáng; tự vô hiệu khi người dùng bật `prefers-reduced-motion`.

- **HTML xem trước độc lập:** [`docs/mascot-html-preview.html`](docs/mascot-html-preview.html) (đóng gói đủ 12 ảnh dưới dạng data URI, mở được ngoại tuyến).
- **Tài nguyên cho ứng dụng:** `android/app/src/main/assets/zodiac/*.webp` (12 file).
- **Lưu ý:** HTML mẫu dùng ngày 29/11/2026 Đinh Mùi làm mốc và khí tượng minh họa, không thay thế tính toán thực tế. Trong APK, ngày Can Chi/âm lịch lấy từ Rust; thời tiết lấy từ nguồn sẵn có. Widget ngoài màn hình là ảnh tĩnh do giới hạn RemoteViews. **Chưa build APK hoặc kiểm thử thực tế trên HyperOS 4/Android 17.**

## v0.6.9 — Widget tự thích ứng khi thay đổi kích thước

Cả **10 widget** được vẽ lại khi bạn kéo resize trên màn hình chính. Nội dung không còn bị kéo giãn méo theo hai chiều; các bố cục hẹp/thấp/cao tự thu gọn hoặc chuyển sang danh sách dễ đọc. Số ngày âm được căn theo phần chữ thực giữa **ÂM LỊCH** và **THÁNG**, và khung hôm nay trong lịch tháng giữ cả hai dòng ngày. Android 12+ sử dụng `OPTION_APPWIDGET_SIZES`/`RemoteViews(SizeF)` khi launcher hỗ trợ; có cách vẽ lại qua `onAppWidgetOptionsChanged` khi không có danh sách kích thước. **Chưa kiểm thử APK trên thiết bị Xiaomi thực tế.** [Chi tiết và giới hạn](docs/CHANGES_0_6_9.md).

## Bản 0.6.8 — Nhóm tính năng gọn và tiện thao tác

Mục **Tiện ích** đã được chia thành **Tra cứu lịch / Sự kiện & cá nhân / Widget & giao diện**, và mục widget chia tiếp thành **Mẫu widget / Màu & thời tiết / Ứng dụng & dữ liệu**. Tab Đổi ngày chuyển đổi một chiều mỗi lần, tab Sự kiện ẩn cài đặt chuyên sâu trong thẻ mở rộng, tab Lịch có thao tác nhanh. Tăng khoảng đệm khung chọn ngày âm trong widget lịch tháng để tránh đè dòng âm lịch. Xem [`docs/CHANGES_0_6_8.md`](docs/CHANGES_0_6_8.md).

> **v0.6.6 · Sửa hiển thị widget và nền gradient sáng/tối.**
> Tăng viền cyan/khung vàng, căn số âm lịch và màu chữ; thêm preset nền ngọc 100% như ảnh mẫu cho các widget đã cài, sửa xem trước WebView. Cả theme tối và sáng đều có nhiều lớp gradient xanh ngọc, không còn nền chỉ đen/trắng. Android system bars đồng bộ theme. **Chưa build/cài thử APK trên HyperOS 4**. [Xem chi tiết](docs/CHANGES_0_6_6.md).

> **v0.6.5 · Lịch Việt reference feature migration (partial).**
> Seven original in-app utility modules (24 tiết khí, giờ hoàng đạo, lịch tuần,
> lễ Tết, đếm ngược, con giáp/tuổi, nhật ký tâm an) while preserving the
> emerald/gold UI and all ten widgets. Source APK feature audit and limitations:
> [`docs/REFERENCE_LICHVIET_10_4_9_AUDIT.md`](docs/REFERENCE_LICHVIET_10_4_9_AUDIT.md).
> This is a source build, not a certified HyperOS 4/Android 17 APK.

## 0.6.4 — Đồng bộ giao diện BÊN TRONG ứng dụng với widget xanh ngọc

- Thiết kế lại nội dung **5 tab** dùng cùng gradient ngọc lục bảo, viền xanh neon và điểm nhấn vàng; mỗi tab vẫn giữ chức năng riêng.
- Thẻ ngày âm trang chủ chia đôi, **số âm lịch thật lớn, đậm và căn giữa**; bên phải là ngày dương/Can Chi/Trực/Sao từ lõi Rust.
- Thêm thẻ **thời tiết thực tế** riêng ở trang Lịch, không đặt dữ liệu mẫu 26°C; khi thiếu dữ liệu hiển thị `--`.
- Giao diện mặc định tối với bộ chọn Tự động/Sáng/Tối; thanh hệ thống dùng nền tối trên Android cũ.
- **Chỉ là mã nguồn**: đã đạt smoke/static checks, chưa build APK hoặc thử trực tiếp trên HyperOS. Xem [CHANGES_0_6_4.md](docs/CHANGES_0_6_4.md).

## 0.6.2 — Widget theo ảnh mẫu (28/11/2026)

- Bo tròn toàn bộ canvas bằng clipPath, kể cả gradient và vòng tròn trang trí.
- Widget **Tuần này** 4x2: thời tiết gọn góc phải; hàng ngày/âm lịch căn tâm; trạng thái dưới cùng.
- Widget **Lịch tháng** 4x3: 7 cột, 6 hàng tối đa, nút chuyển tháng/năm; bỏ thời tiết chồng lên CN.
- Widget **Ngày âm tinh hoa** 4x2: số ngày âm đậm, căn giữa thực theo FontMetrics; thời tiết và dương lịch ở cột phải; không có hoa sen.
- Màu chữ có viền tương phản cho nền trong suốt; hình xem trước 3 widget cập nhật theo ảnh tham khảo.
- Ba widget trên sẽ có kích thước mới khi **thêm lại** từ launcher; widget đang ghim có thể cần thay kích thước thủ công.
- Build Android 17 (API 37.0) cần Android SDK/NDK trong CI; mã nguồn ZIP không phải APK đã biên dịch.

> **v0.6.1 — Build Fix:** Sửa GitHub Actions báo thiếu `widget_preview_hero.png` bằng khôi phục tự động chính xác 10 ảnh widget từ dữ liệu ASCII trong `scripts/restore-widget-previews.py` (không cần Pillow hoặc tải mạng). Chạy khôi phục trước Gradle, thêm kiểm tra giao diện v0.6.0 vào CI; không đổi widget, lõi Rust, sự kiện hoặc giao diện Sắc Ngọc. Xem [CHANGES_0_6_1.md](docs/CHANGES_0_6_1.md). **Chưa xác minh build APK toàn bộ / chạy Xiaomi**.

> **v0.6.0 — Giao diện Sắc Ngọc:** Thiết kế lại đồng bộ 5 tab, bỏ tên thương hiệu khỏi header và thẻ ngày, bổ sung banner gradient khác nhau theo chức năng, ô ngày âm men ngà–vàng champagne, icon WebP, các thẻ dữ liệu có phân cấp và tối ưu sáng/tối. Không thay đổi Rust core, dữ liệu sự kiện hay 10 widget Android. Đã kiểm tra tĩnh và dựng ảnh thử bằng Chromium (320/393 px); **chưa xác nhận APK build hoặc thử HyperOS 4**. Xem [chi tiết v0.6.0](docs/CHANGES_0_6_0.md) và [ảnh xem trước](docs/UI_PREVIEW_0_6_0.png).

> **New in v0.5.3:** Eight of the ten launcher widgets have been redesigned around the lunar **day / month / year**. They **no longer show a clock** (the Android `TextClock` overlay has been disabled). The **Month Calendar** and **Week Calendar** drawing routines and their launcher preview images have been retained unchanged. Daily layouts now include a large lunar date, Gregorian date, year and daily Can Chi, plus optional auspicious-day details, events or city weather. Every widget keeps its own installed provider ID and color/opacity preferences. A 12-icon emerald/gold artwork pack is bundled in `android/app/src/main/assets/luxe-icons`. There are updated Xiaomi launcher thumbnails, one per widget. This is an updated SOURCE project; **Android 17/HyperOS 4 runtime behavior and APK build are not verified**. See [v0.5.3 release notes](docs/CHANGES_0_5_3.md).

> **New in v0.5.2:** The calendar hero no longer repeats the lunar date already shown on its right; it displays the **month Can Chi** and the Rust-derived day star instead. The main calendar and launcher widgets share a **soft-gold outlined Today state**, Saturday blue / Sunday coral, and **crescent moon (mùng 1) / full moon (rằm)** indicators. Native Java Canvas now centres weekday headings, solar dates, lunar dates, moon and event marks on the **same 7 column centres** for month, event, perpetual and week widgets. No app data format or widget-provider identity changed. Run `python3 scripts/check-v052-calendar-widget.py`. This is a source update; test the APK on HyperOS 4 after GitHub Actions completes. See [QA notes](docs/CHANGES_0_5_2.md).

> **New in v0.5.1:** The Android launcher now receives **10 independent widget providers** (not one widget with 10 app-only styles). Each has a localized label, its own metadata and preview image. See [Widget picker fix and device QA](docs/WIDGET_PICKER_0_5_1.md). The Java/Android integration is retained for compatibility; calendar computations remain in Rust. This version has passed source regression checks but has not yet been built and tested on a HyperOS 4 device in this environment.

# Hyper Lịch Âm v0.5.0 — cập nhật giao diện, màu widget và thông báo (Rust-first)

**Repo:** `HyperLichAm` · Android minSdk 26 · hướng tới Android 17/API 37 và Xiaomi HyperOS 4.

**Đổi mới v0.5.0:**
- Sửa vùng an toàn dưới status bar ở cả 5 tab bằng Android WindowInsets/margin.
- Khối ngày âm đầu tab Lịch mới, Thứ bảy xanh lam / Chủ nhật đỏ.
- 10 kiểu widget chọn bằng **dropdown + hai nút tiến/lùi** thay vì 10 ô chiếm chỗ.
- Chỉ dùng **bộ chọn màu HSV/HEX dạng bảng kéo** (không swatch cố định), có alpha/trong suốt, ưu tiên tương phản chữ.
- Nút thêm widget có kiểm tra launcher và hướng dẫn nếu HyperOS không hỗ trợ ghim tự động.
- Rust cho phép **nhiều mốc nhắc trên từng sự kiện** và **hai khung giờ tùy chỉnh**; Java/Android đặt lịch bằng AlarmManager và gửi thông báo có emoji, icon, tóm tắt.
- Bộ kiểm tra `python3 scripts/check-v050-features.py` đã được thêm vào workflow.

**Giới hạn xác minh:** chưa build được APK và chưa trực tiếp kiểm thử trên HyperOS 4 trong môi trường này. Đây là mã nguồn có kiểm tra tĩnh, không phải chứng nhận chạy ổn định. Chi tiết và QA ở [`docs/CHANGES_0_5_0.md`](docs/CHANGES_0_5_0.md).

---

# Hyper Lịch Âm v0.4.1 — sửa lỗi biên dịch widget (Rust-first)

**Repo:** `HyperLichAm` · **Phiên bản nguồn:** 0.4.1 · **Yêu cầu:** Android 8+ (minSdk 26), hướng tới Android 17 API 37 và HyperOS 4 (chưa thử trên thiết bị thực).

> **v0.4.1 — Java compile fix, GitHub Actions run 46082796906:**
> - Sửa `WidgetArtwork.java` tại `loadEvents`: `new JSONObject(String)` phát sinh
>   `org.json.JSONException` (checked exception), trong khi `catch(RuntimeException | LinkageError)`
>   không bắt được. Nay `catch(Exception | LinkageError)` và ghi log thay vì chặn biên dịch.
> - Đưa `:app:compileDebugJavaWithJavac` lên trước bước biên dịch Rust Android trong CI,
>   giúp lỗi Java được phát hiện nhanh và rõ hơn.
> - Nâng `versionCode` lên **11**, `versionName` lên **0.4.1**.
> - Log này xác nhận `cargo test` **17/17 đạt**, Rust `.so` biên dịch cho ba ABI;
>   Gradle dừng ở `WidgetArtwork.java:84`. Bản 0.4.1 **chưa được GitHub build lại**.
>
Bản này nâng cấp *widget thực sự trên màn hình chính*, không chỉ giao diện mô phỏng:

| Mẫu | Bố cục |
|---|---|
| 01 Đồng hồ nổi bật | Giờ hệ thống tự cập nhật, ngày âm–dương, Can Chi, thời tiết |
| 02 Lịch tháng | Đủ thứ Hai–Chủ nhật và toàn bộ ngày của tháng, lịch âm từng ngày |
| 03 Lịch & sự kiện | Lịch tháng, ngày có sự kiện và dòng sự kiện quan trọng |
| 04 Âm lịch lớn | Ngày/tháng âm, năm Can Chi, ngày tốt/xấu tham khảo |
| 05 Tối giản | Đồng hồ, ngày và thời tiết với nền nhẹ hoặc trong suốt |
| 06 Thời tiết | Icon thời tiết vẽ vector; nhiệt độ, ẩm, gió, nhiệt độ cao, âm/dương |
| 07 Cổ điển | Lịch giấy truyền thống, ngày dương và âm nổi bật |
| 08 Dạ quang | Đồng hồ điện tử, Can Chi và trạng thái ngày |
| 09 Lịch tuần | 7 ngày, các ngày âm tương ứng, dấu rằm/mùng một |
| 10 Lịch vạn niên | Lịch tháng đầy đủ, Can Chi, thời tiết, ngày lễ và sự kiện |

**Tùy chỉnh (0.5.0):** bảng chọn màu HSV/HEX liên tục, độ đậm 0–100%, nền trong suốt hoàn toàn và 3 chế độ màu chữ. Mỗi widget mới **chốt riêng kiểu/màu** khi được thêm để nhiều kiểu có thể cùng tồn tại. Nút **Áp dụng kiểu & màu cho widget đã cài** cập nhật tất cả widget hiện có. **Tháng đang xem được lưu riêng từng widget.** Các mẫu có lịch tháng hỗ trợ `«` lùi 1 năm, `‹` lùi 1 tháng, `⌂` về hiện tại, `›` tiến tháng, `»` tiến năm; có highlight hôm nay, chữ cuối tuần khác màu, dấu rằm/mùng 1 và dấu ngày có sự kiện lấy từ Rust.

**Thời tiết:** Open-Meteo theo thành phố được chọn, không xin quyền GPS. Biểu tượng vector phân biệt trời quang, mây, mưa, dông, tuyết, sương mù và ngày/đêm; hiển thị giá trị thực khi bản tin còn mới, không tự tạo số liệu. Trạng thái ngoại tuyến vẫn giữ dữ liệu cũ (ứng dụng hiển thị chưa cập nhật khi dữ liệu quá hạn).

**Android 17:** Widget vẽ một bitmap giới hạn tối đa 520.000 pixel (tối đa ~2,08 MB) và còn tự ràng buộc theo kích thước màn hình. Tất cả lần thay đổi ảnh sử dụng **toàn bộ** `updateAppWidget` thay vì `partiallyUpdateAppWidget`; kèm bố cục dự phòng nếu hệ thống từ chối ảnh. Đây là đáp ứng yêu cầu giới hạn bitmap `RemoteViews` của API 37, *không phải bằng chứng đã chạy qua máy thật*. Kích thước widget có thể thay đổi trong launcher, với lịch tháng nên chọn 4×4 hoặc tăng chiều cao để đọc đủ sáu hàng.

**Kiểm thử:** `python3 scripts/check-widget-contracts.py`, `node scripts/ui-smoke.cjs`, `cargo test --manifest-path rust-core/Cargo.toml`, `bash scripts/build-android.sh debug`. GitHub Actions đã được bổ sung bước kiểm tra widget. Môi trường tạo bản nguồn này không có Cargo và Android SDK để chạy Gradle; cần dùng Actions và kiểm thử APK trên máy trước khi phát hành.

---

> **v0.3.7 — Native startup fix:** thử cơ chế giải nén `.so` để tăng tương thích, kiểm tra symbol JNI/ELF trong GitHub Actions và hiển thị/copy lỗi loader đầy đủ. Chi tiết tại `docs/NATIVE_STARTUP_FIX.md`. Chưa xác minh trên thiết bị thật.

## Bản sửa 0.3.6 — Mở ứng dụng bị thoát ngay (28/11/2026)

- Bổ sung `android.permission.ACCESS_NETWORK_STATE` do Android 14+ yêu cầu khi `JobScheduler` dùng ràng buộc mạng; bản 0.3.5 thiếu quyền này và đăng ký công việc ngay trong `Activity.onCreate`, có thể gây `SecurityException` và thoát ứng dụng.
- Chuyển đăng ký tác vụ nền ra khỏi luồng giao diện và bắt/log lỗi riêng từng tác vụ để lỗi đồng bộ thời tiết không làm hỏng lịch.
- Kiểm tra thư viện Rust/JNI trước khi hiển thị giao diện. Nếu nạp thất bại, hiển thị thông báo chẩn đoán trên màn hình.
- Bổ sung kiểm tra hồi quy `scripts/check-startup-contracts.py` vào GitHub Actions.

**Mức độ xác minh:** đã kiểm tra mã nguồn và đối chiếu với tài liệu Android; chưa chạy APK trên thiết bị Xiaomi thực tế. Để biết lỗi trên điện thoại, ghi lại `adb logcat -b crash -d` và gửi log.

# Hyper Lịch Âm — Rust-first Android

**Repo dự kiến:** `HyperLichAm` · **Phiên bản nền cũ:** `0.3.5` (các lỗi build đã được giải quyết về sau) · **Trạng thái:** cần build và thử trên thiết bị trước phát hành.

Ứng dụng lịch âm Việt Nam ưu tiên xử lý bằng Rust. Theo yêu cầu **tận dụng Rust tối đa nhưng không hy sinh tính tương thích Android 17 / Xiaomi HyperOS 4**, dự án giữ các Android API và WebView UI đã có, chuyển việc tính ngày, dữ liệu sự kiện và quy tắc lặp/nhắc vào **một lõi Rust thống nhất**.

> **Không phải 100% Rust.** Việc có cấu hình Android 17 (API 37) **không chứng minh** ứng dụng đã hoạt động trên mọi máy HyperOS 4. Chưa thể kiểm chứng trên điện thoại trong môi trường tạo mã nguồn này.

## Kiến trúc và tính năng

| Chức năng | Ngôn ngữ / lớp chính | Tình trạng |
| --- | --- | --- |
| Đổi ngày dương ↔ âm, năm 1900–2100, tháng âm nhuận | **Rust** | Có unit tests tham chiếu, cần chạy Cargo |
| Can Chi, ngày lễ, Hoàng/Hắc đạo, 12 trực, ngày tốt/xấu dân gian | **Rust** | Có mã nguồn, cần đối chiếu thêm lịch tham chiếu |
| Kiểm tra/ngăn sự kiện sai, chuẩn hóa bản sao lưu JSON, nhập dữ liệu cũ | **Rust** (`serde_json`) | Đã nối JNI, có unit tests |
| Tính các sự kiện lặp, tháng nhuận thường/nhuận/cả hai, ngày nhắc, nhóm thông báo theo ngày | **Rust** | Android và màn xem trước gọi chung một engine |
| Sự kiện, giao diện 5 tab, icon, 10 bố cục widget và bảng màu tùy chỉnh, chế độ sáng/tối | **JavaScript / HTML / CSS nội bộ** | Giữ vì ổn định và dễ thích ứng WebView Android |
| `AlarmManager`, `JobScheduler`, thông báo, quyền đặc biệt, khởi động lại | **Java/Android API** | Phần có phụ thuộc vòng đời hệ điều hành phải giữ native |
| Widget home screen / `RemoteViews` + đồng hồ | **Java/Android API** | Tương thích Launcher theo API Android, cần thử từng máy |
| Thời tiết thành phố qua Open-Meteo, HTTPS/caching | **Java/Android API** | Không yêu cầu GPS, cần thử kết nối mạng |
| SAF import/export, SharedPreferences riêng tư | **Java/Android API** | Dữ liệu được Rust kiểm tra trước khi ghi |
| JNI glue | **C nhỏ** | Chỉ chuyển byte UTF-8, giữ emoji chính xác |

**Được sửa ở bản này:** trước đây lịch nhắc tính lặp trong Java và xem trước tính riêng ở JavaScript; giờ cả hai lấy kết quả của **Rust**. Dữ liệu lỗi khi nhập/lưu được từ chối thay vì bỏ sự kiện không hợp lệ mà không cảnh báo. Các ngày 29/2 lặp hằng năm và sự kiện tháng nhuận được tính theo quy tắc chung.

**Điểm còn giới hạn:** việc chính xác từng phút của thông báo phụ thuộc quyền `SCHEDULE_EXACT_ALARM`, `POST_NOTIFICATIONS` và tối ưu pin của hệ thống. Khi máy bị force-stop hoặc HyperOS giới hạn chạy nền, hệ điều hành có thể không cho tác vụ đến đúng giờ. Không nên quảng cáo bảo đảm tuyệt đối.

## Công cụ yêu cầu

- Android Studio Panda 3+ hoặc bản mới hỗ trợ API 37.0; **JDK 17**, **Gradle 9.3.1**, **Android Gradle Plugin 9.1.1**.
- Android SDK platform **37.0**, Build Tools **36.0.0**, NDK **r28c** (`28.2.13676358`), CMake **3.22.1**.
- Rust stable, `rustup` và `cargo-ndk`.
- Node.js 20+ để chạy smoke test giao diện.

```bash
rustup target add aarch64-linux-android armv7-linux-androideabi x86_64-linux-android
cargo install cargo-ndk --locked
export ANDROID_HOME="$HOME/Android/Sdk"  # thay đúng đường dẫn SDK của máy
export ANDROID_NDK_HOME="$ANDROID_HOME/ndk/28.2.13676358"

cargo test --manifest-path rust-core/Cargo.toml
python3 scripts/verify-native-bridge.py
node scripts/ui-smoke.cjs
bash scripts/build-android.sh debug
# APK debug: android/app/build/outputs/apk/debug/app-debug.apk
```

Bản release **bắt buộc** ký bằng keystore riêng không đưa lên GitHub. `bash scripts/build-android.sh release` chỉ xuất APK chưa ký. Thư viện Rust `.so` được đóng gói sẵn trong APK, không tải thêm thư viện thực thi từ mạng. Với NDK r28+, các thư viện native được xây dựng hướng tới tương thích trang 16 KB; sau build cần xác minh bằng APK Analyzer / `zipalign` và thử máy thật.

### Sửa lỗi GitHub Actions ngày 27/11/2026 — lần 2

Bản 0.3.1 thay `android-actions/setup-android@v3` bằng `@v4`, đồng thời khai báo `packages: "platform-tools"`. Bản @v3 đã gọi `sdkmanager tools`, nhưng gói `tools` cũ không còn được phân phối, khiến bước Android SDK thất bại trước khi biên dịch. Xem `.github/workflows/android.yml`.

**Bản 0.3.2:** Log `run-46032997927-logs.zip` cho thấy SDK setup đã thành công nhưng bước tiếp theo gọi gói **`platforms;android-37`** và dừng với `Failed to find package`. Android 17.0 được công bố theo package ID **`platforms;android-37.0`**. Workflow mới cài đúng package ID qua `sdkmanager --channel=3` và xác minh tồn tại `android.jar`. `app/build.gradle.kts` dùng `compileSdk { version = release(37) { minorApiLevel = 0 } }` để khớp minor version; `targetSdk` vẫn là 37. AGP 9.1.1, Gradle 9.3.1, NDK r28c được giữ nguyên. Đây là sửa lỗi được ghi nhận từ log, chưa xác nhận toàn bộ APK build thành công.

**Lệnh cài SDK thủ công:**
```bash
sdkmanager --channel=3 --install 'platforms;android-37.0' 'build-tools;36.0.0' 'ndk;28.2.13676358' 'cmake;3.22.1'
```

Đưa **toàn bộ mã nguồn trong thư mục `HyperLichAm`** (hoặc ít nhất tệp workflow đã sửa) lên nhánh `main` của repository và chạy lại Actions. Đây là bản sửa bước chuẩn bị SDK; **chưa xác nhận toàn bộ pipeline hoặc APK** vì không có Rust/Android SDK trong môi trường phân tích. Nếu build dừng ở bước tiếp theo, lưu lại log mới để xác định lỗi thực tế.

### Sửa lỗi kiểm thử Rust ngày 27/11/2026 — v0.3.3

Log `run-46033980171-logs.zip` xác nhận bước SDK/NDK và smoke test đã qua, nhưng
`cargo test` dừng với **13/14 tests passed** tại
`events::tests::lunar_leap_policy_only_matches_leap_month`.
Nguyên nhân là một **lỗi dấu trong công thức trăng mới** tại `rust-core/src/lib.rs`: 
trước đó chương trình trừ cả `0.4068*sin(Mpr)` và `0.0161*sin(2*Mpr)`;
đúng theo thuật toán tham chiếu phải **trừ hạng tử thứ nhất, cộng hạng tử thứ hai**.
Lỗi khiến thuật toán chuyển 22/03/2023 (01/02 âm nhuận) thành tháng 2 thường.

Bản này sửa dấu và bổ sung unit test kiểm tra:
- 20/02/2023 = 01/02 âm thường.
- 21/03/2023 = 30/02 âm thường.
- 22/03/2023 = 01/02 âm **nhuận** và chuyển ngược lại.
- Sự kiện đặt trong tháng 2 âm nhuận được nhắc ngày 22/03/2023.

Đã đối chiếu công thức gốc của Hồ Ngọc Đức và kiểm tra chéo độc lập bằng Python.
**Chưa chạy Cargo/Gradle trong môi trường hiện tại**; GitHub Actions cần chạy lại để xác nhận toàn bộ.

### Sửa lỗi quyền thực thi script — v0.3.4 (GitHub run 46035151608)

Log ngày 27/11/2026 xác nhận 15/15 bài kiểm thử Rust đã qua. Bước
`Assemble debug APK` dừng ngay với `scripts/build-android.sh: Permission denied`
(exit code 126). Nguyên nhân: quyền executable (`+x`) của shell script không được
bảo đảm khi đưa mã nguồn lên GitHub qua giao diện tải lên. Dự án sửa:

- `.github/workflows/android.yml`: gọi `bash scripts/build-android.sh debug`
  thay vì thực thi trực tiếp, và kiểm tra cú pháp shell trước bước build.
- `scripts/build-android.sh`: gọi `sh ./gradlew` cho cả debug và release
  nhằm tránh lỗi tương tự ở Gradle bootstrap script.

Bản này **chưa được xác nhận hoàn tất Gradle build và tạo APK**. Muốn giữ cách gọi
`./scripts/build-android.sh` trên Linux có thể chạy
`git update-index --chmod=+x scripts/build-android.sh android/gradlew`, nhưng
việc gọi qua trình thông dịch đã tránh phụ thuộc vào chế độ file.

### Dùng GitHub Actions

Tạo repository GitHub `HyperLichAm`, đưa **nội dung** thư mục `HyperLichAm/` lên nhánh `main`. Workflow `.github/workflows/android.yml` tự chạy kiểm thử, build Android và xuất **debug APK** trong mục Actions → Artifacts (nếu thành công). Đây không phải bản Release đã ký.

```bash
cd HyperLichAm
git init && git add . && git commit -m "Rust-first calendar and event engine"
git branch -M main
# Thay USER bằng username GitHub của bạn:
git remote add origin https://github.com/USER/HyperLichAm.git
git push -u origin main
```

Không cần chuyển mã sang Kotlin/Compose mới. Không phụ thuộc Capacitor. Dữ liệu trong gói cũ **không tự chuyển từ package khác**; cần sao lưu và nhập JSON nếu được hỗ trợ. Đọc thêm [kiến trúc và kế hoạch tương thích](docs/RUST_FIRST_ARCHITECTURE.md), [trạng thái build](docs/BUILD_STATUS.md) và [QA checklist](docs/QA_CHECKLIST.md).

### Điều kiện kiểm thử đặc biệt trên Xiaomi

Bật quyền thông báo. Nếu sự kiện cần đúng giờ, người dùng có thể cấp quyền **Alarms & reminders** theo mục cài đặt Android và cân nhắc bỏ giới hạn pin/background autostart riêng cho ứng dụng nếu HyperOS có lựa chọn đó. Không yêu cầu người dùng tắt toàn bộ bảo vệ hệ thống. Vị trí các mục cài đặt thay đổi theo thiết bị và bản ROM.

## Chính xác thông tin

Lịch âm sử dụng thuật toán thiên văn xấp xỉ theo phương pháp phổ biến của Hồ Ngọc Đức và múi giờ Việt Nam UTC+7, trong phạm vi 1900–2100. Các ngày Tết tham chiếu, âm nhuận, biên năm được bao phủ trong test; cần chạy test và đối chiếu các năm biên trước khi phát hành. Đánh giá ngày tốt/xấu là phong tục tham khảo, không phải đánh giá khoa học. Các ngày nghỉ lễ không đại diện đầy đủ cho nghỉ bù/nghỉ lễ từng năm.

## Bảo mật

- Build `release` tắt debug; `allowBackup=false`, `usesCleartextTraffic=false`, `extractNativeLibs=true` (có giải nén `.so` cho tương thích nạp thư viện native).
- Giao diện chạy từ asset HTTPS cục bộ giới hạn host, không mở URL ngoài trong WebView.
- Rust từ chối JSON vượt 256 KB, sự kiện vượt 1.000, tên quá 180 ký tự hoặc sai ngày; dữ liệu hiển thị vẫn được escape ở UI.
- Dữ liệu ở `SharedPreferences` private, sao lưu bằng SAF khi người dùng chọn. Không dùng quyền GPS, SMS hay danh bạ.

**Giấy phép:** MIT. Icon riêng cho Hyper Lịch Âm được giữ từ dự án thiết kế trước.

### Sửa lỗi `cargo-ndk` không tìm thấy Cargo.toml — v0.3.5 (run 46036172375)

Log GitHub Actions xác nhận 15/15 Rust tests đã đạt, SDK/NDK đã cài xong,
nhưng bước Assemble APK lỗi `cargo metadata` vì `cargo ndk` được gọi từ
root repository, nơi không có `Cargo.toml`. `--manifest-path` được truyền
cho `cargo build` không giải quyết bước `cargo metadata` chạy trước đó.

Bản 0.3.5 gọi `cargo ndk` từ thư mục `rust-core/` trong subshell, kiểm tra
output `libhypercalendar.so` cho 3 kiến trúc và thêm kiểm thử entrypoint
`bash scripts/test-build-android-entrypoint.sh` (dùng stubs, không phải build thực).
**APK hoàn chỉnh vẫn chưa được xác nhận** cho đến khi GitHub Actions chạy xong.

### GitHub Actions v0.6.8 build fix 1

The widget UI smoke test was updated for the feature-group navigation introduced in v0.6.8. This fixes `AssertionError: 0 !== 10` in CI without changing the ten native widgets, Rust calendar engine, or app appearance. See [`docs/BUILD_FIX_0_6_8_1.md`](docs/BUILD_FIX_0_6_8_1.md).
