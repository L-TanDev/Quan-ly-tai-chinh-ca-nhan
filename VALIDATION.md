# Trạng thái kiểm tra source 0.1.0

## Đã chạy đạt

- **17 kiểm thử JVM** cho module `core`, không có lỗi, chạy bằng Gradle 8.13 và JDK 17 tạm trong thư mục làm việc.
- Trong đó có **10.000 bộ dữ liệu ngẫu nhiên** kiểm tra chia đều và tỷ lệ: luôn bảo toàn tổng tiền, không có số tiền âm, sai lệch làm tròn tối đa 1 ₫ so với phần nguyên tương ứng.
- Các ví dụ: chia 1.000.000 ₫ cho ba người; phân bổ 50/30/20; tỷ lệ dưới 100%; số tiền quá ít so với số người; giới hạn số tiền; số tiền cố định vượt tổng; tỷ lệ vượt 100%; nhập số theo định dạng Việt Nam.
- Kiểm tra lưu/đọc, không tự tạo dữ liệu khi chỉ đọc, không nhân đôi cùng ID, xóa, không ghi đè lịch sử hỏng, từ chối kết quả không khớp phép tính, giới hạn 100 bản và không tự bỏ bản cũ.
- Manifest và các tài nguyên XML phân tích cú pháp hợp lệ. Manifest không khai báo quyền Internet hoặc quyền truy cập dữ liệu thiết bị.
- Gradle wrapper được tạo bằng distribution Gradle chính thức; có checksum SHA-256 của distribution để xác minh khi tải.

Lệnh kiểm thử phần lõi sau khi có JDK 17:

```sh
./gradlew -PcoreOnly :core:test
```

## Chưa thực hiện

Theo lựa chọn **làm source trước, cài Android Studio sau**, máy chưa có Android SDK:

- **Chưa build module Android `app`, chưa có APK.** Việc kiểm thử JVM không xác minh được khả năng biên dịch hoặc hoạt động của giao diện Compose.
- Chưa chạy trên giả lập hoặc điện thoại Android thật.
- Chưa kiểm tra TalkBack, cỡ chữ trợ năng, bàn phím, xoay màn hình, màu sáng/tối và các kích thước màn hình.
- Chưa kiểm tra cấu hình loại lịch sử khỏi backup/device transfer trên thiết bị.
- Chưa kiểm tra clipboard và toàn bộ luồng lịch sử thông qua giao diện.
- Chưa tạo khóa ký release hoặc phát hành ứng dụng.

Sau khi hoàn tất Android Studio/SDK, thực hiện `:app:assembleDebug`, chạy app và làm các bước trong [MANUAL-TESTS.md](MANUAL-TESTS.md). Chỉ sau bước này mới có thể đánh giá bản Android là chạy được.
