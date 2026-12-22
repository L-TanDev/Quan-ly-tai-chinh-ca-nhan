# Chia Khoản — bản đầu cho Android

Ứng dụng tiếng Việt để chia tiền theo người, phân bổ ngân sách và lưu các kết quả đã chọn. **Kotlin + Jetpack Compose**, Android 8.0+ (API 26), phiên bản **0.1.0 (1)**.

Bản này được làm theo phạm vi đã chốt: chia đều, tỷ lệ %, số tiền cố định và lịch sử trên thiết bị. Chưa có sổ thu–chi, số dư tài khoản, đồng bộ hay dịch vụ AI. Kết quả là kế hoạch phân bổ, không phải giao dịch chuyển tiền.

## Tính năng trong source

- Hai danh sách riêng: **Theo người** và **Theo khoản**. Chuyển chế độ vẫn giữ bản nháp tương ứng trong bộ nhớ.
- Nhập tổng tiền VND, đặt tên kế hoạch, thêm/xóa/đổi tên tối đa 50 người hoặc khoản.
- Ba cách chia: đều; tỷ lệ có tối đa hai số lẻ; số tiền cố định.
- Dự tính tổng đã phân bổ khi thông tin hợp lệ, trang kết quả chi tiết từng mục và phần chưa phân bổ.
- Chủ động chép kết quả, lưu, mở lại, dùng lại quy tắc cũ và xóa lịch sử có xác nhận.
- Tối đa 100 bản lịch sử. Khi đầy, app yêu cầu xóa trước khi lưu thêm, không tự xóa các bản cũ.
- Có màu sáng/tối theo hệ thống và icon adaptive riêng.

## Quy tắc tính tiền

Mỗi số tiền là **số nguyên VND**, từ 0 đến 999.999.999.999 ₫; tổng tiền của một lần chia phải lớn hơn 0. Phép tính tiền không dùng `Float` hoặc `Double`.

- **Chia đều:** lấy phần nguyên, rồi cộng mỗi lần 1 ₫ cho các mục đầu danh sách đến khi hết phần dư. Ví dụ 1.000.000 ₫ / 3 → 333.334 ₫, 333.333 ₫, 333.333 ₫. UI đánh dấu các mục nhận thêm 1 ₫.
- **Tỷ lệ %:** lưu tỷ lệ theo đơn vị 1/100 phần trăm. Tính phần nguyên rồi phân bổ phần lẻ theo phương pháp phần dư lớn nhất; khi bằng nhau, ưu tiên thứ tự danh sách. Nếu tổng tỷ lệ dưới 100%, phần còn lại là một mục riêng **Chưa phân bổ** trong phép tính. Không tự đổi 99,99% thành 100%.
- **Cố định:** giữ nguyên từng số tiền, hiện phần còn lại. Nếu vượt tổng thì báo lỗi.
- Luôn giữ: **tổng các mục + chưa phân bổ = tổng tiền nhập**. Không chấp nhận số âm, tỷ lệ vượt 100%, tên trống hoặc trùng tên sau khi bỏ khoảng trắng và so chữ hoa/thường.
- Chấp nhận tiền như `1000000` hoặc `1.000.000`; tỷ lệ như `33,33` hoặc `33.33`. Dấu thập phân không được dùng cho tiền VND.

Các tỷ lệ mặc định trong bản nháp chỉ là ví dụ có thể sửa, không phải tư vấn tài chính.

## Mở trong Android Studio

1. Cài [Android Studio](https://developer.android.com/studio) và tự hoàn tất Setup Wizard/đọc và chấp nhận các điều khoản SDK.
2. Chọn **Open**, mở cả thư mục **ChiaKhoan** chứa `settings.gradle.kts`.
3. Chờ **Gradle Sync** tải phụ thuộc ở lần đầu. Chọn **Trust Project** chỉ với source bạn tin cậy nếu Android Studio hỏi.
4. Trong **Settings → Build, Execution, Deployment → Build Tools → Gradle**, chọn/tải Gradle JDK **17**. Project dùng Java toolchain 17; nếu IDE chạy bằng JDK khác thì vẫn cần có JDK 17 cho project.
5. Trong **SDK Manager**, cài **Android SDK Platform 36** và **Android SDK Build-Tools 35.0.0** nếu IDE yêu cầu. Xác nhận các giấy phép bằng tài khoản của bạn.
6. Tạo máy ảo trong **Device Manager** hoặc kết nối điện thoại Android đã cho phép gỡ lỗi USB. Chọn cấu hình **app**, nhấn nút **Run ▶**.

Lần build đầu cần mạng để tải công cụ/thư viện. Khi sử dụng, bản app này chạy ngoại tuyến và không khai báo quyền Internet.

## Kiểm thử

Chỉ kiểm tra phần tính tiền và lưu lịch sử, không cần Android SDK; cần JDK 17:

```sh
./gradlew -PcoreOnly :core:test
```

Build app sau khi SDK sẵn sàng:

```sh
./gradlew :app:assembleDebug
```

APK thử nằm ở `app/build/outputs/apk/debug/app-debug.apk`. Đây là bản debug cho phát triển.

Để chia sẻ bản release, dùng **Build → Generate Signed App Bundle or APK → APK** rồi tạo/chọn keystore do bạn giữ. Tên menu có thể khác nhẹ giữa các phiên bản Android Studio. Giữ riêng khóa ký và mật khẩu để có thể cập nhật cùng app về sau; `.jks`, `.keystore`, `keystore.properties` và `local.properties` đã được loại khỏi Git. Source không chứa khóa ký release.

## Lưu dữ liệu

- Bản nháp chỉ ở trong bộ nhớ; giữ qua xoay màn hình nhờ ViewModel, mất khi tiến trình bị dừng. Chỉ **Lưu kết quả trên thiết bị** mới ghi vào lịch sử.
- Lịch sử lưu tại `filesDir/history/v1.json` trong vùng dữ liệu riêng của app. App cấu hình tắt sao lưu và loại file khỏi cloud backup/device transfer.
- Ghi bằng file tạm, đồng bộ dữ liệu trước khi thay file; dùng atomic move nếu hệ thống file hỗ trợ. Dữ liệu cũ bị lỗi sẽ được báo, không bị ghi đè bằng lịch sử rỗng.
- Có thể chủ động xóa toàn bộ lịch sử lỗi để bắt đầu lại, sau hộp thoại xác nhận.
- Nút chép ghi vào clipboard hệ thống. Những bản đã chép/gửi bên ngoài không được thu hồi khi xóa lịch sử.
- Không có SDK quảng cáo/phân tích, API AI, tài khoản đăng nhập hoặc mã kết nối ngân hàng.

## Cấu trúc và phiên bản công cụ

```text
app/       Giao diện Compose, ViewModel, manifest và tài nguyên Android
core/      Tính tiền, định dạng, lưu lịch sử và kiểm thử JVM
gradle/    Gradle wrapper
```

Phiên bản được ghim để dễ dựng lại: AGP 8.13.2, Gradle 8.13, Kotlin 2.2.21, Compose BOM 2025.10.01, compile/target SDK 36. Đây là các phiên bản cố định của project, không phải tuyên bố là các phiên bản mới nhất.

Tham khảo: [AGP 8.13 và tương thích JDK/Gradle](https://developer.android.com/build/releases/agp-8-13-0-release-notes), [Compose compiler plugin](https://developer.android.com/jetpack/androidx/releases/compose-kotlin), [BOM](https://developer.android.com/develop/ui/compose/bom).

Xem [VALIDATION.md](VALIDATION.md) để biết chính xác phần đã kiểm tra và các bước còn cần chạy sau khi có Android SDK.
