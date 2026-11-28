# Khảo sát Lịch Việt 10.4.9 và đối chiếu HyperLichAm

**Nguồn khảo sát:** `Lịch Việt [10.4.9].zip` do người dùng cung cấp. ZIP có đúng 3 tệp: `base.apk`, `split_config.arm64_v8a.apk`, `split_config.xxhdpi.apk`. Bên trong `base.apk` có `assets/flutter_assets`, dữ liệu SQLite, tài nguyên Flutter và mã Android DEX. Đây **không phải mã nguồn Flutter**; không thể kết luận tất cả chức năng đang hiển thị, có giấy phép hay hoạt động chỉ từ tên tệp.

## Phương pháp và giới hạn

- Chỉ kiểm kê đường dẫn/tên nhóm tài nguyên và cấu trúc APK; **không giải mã, không nhúng, không phân phối lại** mã, ảnh, âm thanh, SQLite, DLL/native `.so` hoặc nội dung biên tập của ứng dụng tham khảo.
- Các mục dưới đây là **nhóm tính năng gợi ý bởi tài nguyên**, không phải bản đặc tả thực thi hay xác nhận chính xác thuật toán trong ứng dụng đối chiếu.
- Tính năng phát triển mới là mã viết độc lập trên nền HyperLichAm v0.6.4, giữ kiến trúc Rust + JNI + Java + WebView và **10 widget Android**.

## Các nhóm nhận diện và tình trạng chuyển sang bản v0.6.5

| Nhóm tính năng qua tài nguyên APK | Dấu vết trong APK gốc | HyperLichAm v0.6.5 |
|---|---|---|
| Lịch ngày, lịch tháng, âm/dương, Can Chi | `images/ngay`, `images/lich_thang`, `images/chi_tiet_ngay` | **Đã có** Rust lõi, giữ nguyên UI/widget |
| Lịch tuần | `images/home_thongtin_ngay` và nhóm lịch | **Mới bổ sung** trong Tiện ích, dùng `dayData()` Rust |
| Ngày tốt/xấu, 12 trực, sao ngày | `images/xem_ngay_tot`, `icons/icon_level_gio_tot` | **Đã có** trong Tốt xấu; tính chất tham khảo dân gian |
| Giờ hoàng đạo | `icons/icon_level_gio_tot` | **Mới bổ sung**: bảng 6 giờ theo chi ngày tính ở Rust |
| 24 tiết khí | `icons/tiet_khi` (32 tệp) | **Mới bổ sung**: 24 tiết theo kinh độ Mặt Trời gần đúng ở Rust; cần kiểm chứng biên với lịch thiên văn |
| Lễ Tết và ngày kỷ niệm | `assets/DataEvent.sqlite`, `icons/lich_ngay` | **Mới bổ sung trang tra cứu** các ngày lễ **đã có trong Rust**, không nhập DB bên thứ ba |
| Sự kiện và nhắc việc | `icons/su_kien` (63 tệp) | **Đã có** tạo/xóa sự kiện, nhắc trước âm–dương |
| Đếm ngược | `images/dem_xuoi_nguoc` (10 tệp) | **Mới bổ sung** đếm ngược sự kiện riêng trong 180 ngày tới |
| Con giáp, Can Chi, cung hoàng đạo | `icons/12_con_giap`, `icons/cung_hoang_dao` | **Mới bổ sung** tra tuổi Can Chi theo ngày sinh; cung Tây theo mốc phổ thông |
| Tâm an, cảm xúc | `icons/tam_an` (51 tệp) | **Mới bổ sung** nhật ký ghi chú/mood ẩn trong ứng dụng, chỉ lưu cục bộ WebView |
| Thần số học | `icons/than_so_hoc` (8 tệp) | **Chưa chuyển** phương pháp chuyên biệt, thiếu căn cứ thuật toán/kiểm chứng |
| Tử vi, vận hạn, lá số | `feature/tu_vi_van_han`, `images/tu_vi`, các DB tử vi | **Chưa chuyển**; dữ liệu/thuật toán thuộc gói bên thứ ba |
| Lục Hào, gieo quẻ | `icons/luc_hao`, `images/luc_hao` | **Chưa chuyển**; cần bộ quy tắc độc lập và kiểm chứng |
| La bàn, la kinh, Bát Trạch, thước Lỗ Ban | `images/la_ban`, `images/la_kinh`, `icons/bat_trach`, `images/thuoc_lo_ban` | **Chưa chuyển**; đòi hỏi sensor/độ chính xác và quy tắc tra chuyên ngành |
| Gia phả | `giapha_assets/icons`, `giapha_assets/images` | **Chưa chuyển**; cần mô hình dữ liệu quan hệ, quyền riêng tư, backup |
| Văn khấn, giải mộng, đặt tên con | `feature/ban_tin_thang/img_van_khan.jpg`, `icons/giai_mong`, `icons/dat_ten_cho_con` | **Chưa chuyển**; không dùng nội dung biên tập của APK đối chiếu |
| Bản tin, video, dịch vụ, quảng cáo, tài khoản, nội dung trả phí | `feature/ban_tin_thang`, `feature/lv_video`, `icons/dangky_dich_vu` | **Không sao chép** dịch vụ server, tài khoản, SDK quảng cáo hoặc chức năng thanh toán của bên thứ ba |

## Các chức năng mới đã được lập trình trong bản v0.6.5

1. `rust-core/src/almanac.rs`: trả về **6 khung giờ hoàng đạo** truyền thống, **tiết khí hiện hành** và **ngày chuyển tiết tiếp theo** theo UTC+7 (gần đúng). `rust-core/src/lib.rs` bổ sung `goodHours`, `solarTerm`, `xungChi` vào JSON sẵn có của Rust; không đổi ABI JNI và không lặp công thức tính âm lịch trên JavaScript.
2. `android/app/src/main/assets/reference-features.js`: bảy bảng tiện ích: tiết khí, giờ tốt, lịch tuần, lễ Tết, đếm ngược, con giáp và nhật ký. Mỗi bảng có xử lý tương tác và kiểm tra giá trị nhập; dữ liệu lịch lấy từ `dayData`/`rangeData` hiện có.
3. `jade-reference-v065.css`: nền kính ngọc, bo tròn, cyan và viền vàng, bố cục responsive cho màn hình hẹp và tablet. Thanh điều hướng **vẫn 5 mục**, widget **vẫn 10 mẫu**, không thay phong cách người dùng đã chọn.
4. `app.js`/`index.html`: tích hợp công cụ và tóm tắt vào trang lịch; CSP vẫn chặn script/kết nối bên ngoài trong WebView.

## Các giới hạn dữ liệu cần biết

- Bảng giờ tốt mang tính **văn hóa dân gian**; không phải khoa học dự báo. Giờ Tý 23:00–01:00 băng qua nửa đêm.
- Tiết khí chỉ tính theo công thức thiên văn xấp xỉ; ngày chuyển có thể sai lệch khoảng 1 ngày sát nửa đêm. Cần kiểm tra đối chiếu với lịch thiên văn để phát hành dữ liệu được coi là chuẩn.
- Các mốc lễ là tập hợp hữu hạn đã có trong Rust, **không phải lịch nghỉ làm chính thức**.
- Đếm ngược xem **180 ngày**, chỉ cho sự kiện cá nhân đã lưu bằng hệ thống hiện có; không chuyển dữ liệu sự kiện từ APK tham khảo.
- Nhật ký tâm an lưu `localStorage` **trên thiết bị**, tối đa 500 ký tự/ngày, 366 mục gần nhất. Chưa nằm trong tính năng sao lưu/khôi phục JSON sự kiện; dữ liệu mất nếu xóa dữ liệu ứng dụng.
- Mọi chức năng lõi lịch chỉ hỗ trợ **1900–2100** như dự án gốc.

## Tương thích Android 17, Xiaomi HyperOS 4, Rust

- Android: `compileSdk` **37.0**, `targetSdk 37`, `minSdk 26`; các quyền hiện hữu giữ nguyên. Đối với Android 17, cần kiểm thử ứng dụng được resize, bảo vệ inset status/navigation bar, quản lý thông báo và lịch trình nền. Xem `https://developer.android.com/about/versions/17/setup-sdk`.
- Rust: lõi hiện có `libhypercalendar.so` cho **arm64-v8a, armeabi-v7a, x86_64** qua `cargo-ndk`, ABI C/JNI không đổi. Hai trường mới là dữ liệu JSON tuỳ chọn, mã UI kiểm tra thiếu dữ liệu.
- HyperOS 4: kiến trúc widget sử dụng `RemoteViews`, provider tiêu chuẩn và phát thông báo theo Android. Việc **hiển thị, pin widget, tự khởi động, lịch cập nhật và hạn chế pin** cần kiểm thử máy Xiaomi thực tế, không thể khẳng định hoàn toàn chỉ bằng phân tích mã.
- Có kiểm tra Node DOM/browser, Python contracts và các tác vụ Rust test + Gradle trong GitHub Actions. **Chưa có xác nhận một bản APK đã biên dịch và thử trên máy HyperOS 4** trong môi trường hiện tại.

## Quyền sở hữu và độ trung thực

Các phần được bổ sung là triển khai độc lập dựa trên ý tưởng loại tính năng. **Không sao chép mã nguồn, thư viện native, cơ sở dữ liệu, hình ảnh, icon hay văn bản độc quyền của Lịch Việt 10.4.9**. Không cam kết "chuyển đầy đủ mọi chức năng" khi không có mã nguồn, đặc tả, giấy phép hoặc môi trường kiểm thử của ứng dụng kia.
