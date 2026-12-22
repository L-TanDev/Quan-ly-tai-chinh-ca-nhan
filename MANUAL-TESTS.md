# Kịch bản chạy thử khi có Android Studio

Chỉ dùng dữ liệu giả lập cho các bước dưới đây.

1. Nhập `1000000`, chọn Theo người / Chia đều, thêm người thứ ba. Kết quả phải là 333.334, 333.333, 333.333 ₫; tổng 1.000.000 ₫, chưa phân bổ 0.
2. Chuyển sang Theo khoản, chọn %, nhập tổng `10000000` với tỷ lệ 50/30/20. Kết quả 5.000.000 / 3.000.000 / 2.000.000 ₫.
3. Đổi thành 40/30/20. Phần chưa phân bổ phải là 1.000.000 ₫. Tổng 60/30/20 phải bị từ chối.
4. Tổng 1 ₫, tỷ lệ 10/90 → 0/1 ₫. Tổng 101 ₫, một tỷ lệ 50% → 51 ₫, chưa phân bổ 50 ₫.
5. Chọn Cố định: tổng 10.000.000 ₫, nhập 3.000.000 và 2.000.000 → còn 5.000.000 ₫. Khoản cố định lớn hơn tổng phải báo lỗi.
6. Thử tên trống/trùng, số âm, tiền có dấu phẩy, tỷ lệ 33,333%, tổng 0 hoặc quá giới hạn. App không được tạo kết quả sai.
7. Chép kết quả bằng nút, dán vào vùng ghi chú thử do bạn kiểm soát, kiểm tra đúng tên và số tiền. App không tự gửi nội dung.
8. Không bấm lưu, sang Lịch sử: bản vừa tính không xuất hiện. Bấm lưu: mở lại thấy đúng từng mục. Dừng rồi mở app: bản đã lưu vẫn còn, bản nháp mất là hành vi đã mô tả.
9. Dùng lại cách chia từ lịch sử, đổi tổng rồi tính: tạo bản mới, không thay đổi bản cũ. Xóa một bản và kiểm tra hộp thoại xác nhận; thử xóa tất cả.
10. Xoay màn hình khi nhập; kiểm tra bàn phím không che nút, chữ lớn trợ năng, TalkBack, màn hình nhỏ, màu sáng/tối và nội dung dài.
11. Kiểm tra trên Android 8/API 26 và một phiên bản Android mới hơn. Kiểm tra lịch sử không được chuyển qua chức năng backup/restore và device transfer trong môi trường thử phù hợp.

Đây là danh sách cần thực hiện, không phải báo cáo các bước đã đạt.
