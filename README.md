# App Limiter

App Android (Kotlin) giới hạn thời gian dùng các app bạn chọn. Hết giờ thì tự đưa về màn hình chính và hiện thông báo. Còn khoảng 1 phút sẽ có thông báo nhắc trước.

## Cách build

1. Cài Android Studio (bản mới nhất), chọn **Open** và mở thư mục `AppLimiter`.
2. Chờ Gradle sync xong. Nếu Android Studio gợi ý nâng phiên bản Gradle hoặc plugin thì cứ đồng ý.
3. Cắm điện thoại bằng USB (bật Tùy chọn nhà phát triển → Gỡ lỗi USB), bấm **Run**.
   Hoặc tạo file APK: **Build → Build APK(s)**, rồi chép file APK sang điện thoại để cài.

## Cách dùng

1. Mở app, bấm **Mở cài đặt Trợ năng**, tìm **App Limiter** và bật.
2. Cho phép thông báo khi được hỏi.
3. Chạm vào từng app trong danh sách để đặt số phút mỗi ngày.

### Lưu ý

- **Android 13 trở lên, nếu nút bật bị mờ** ("Cài đặt bị hạn chế"): vào Cài đặt → Ứng dụng → App Limiter → menu ⋮ → **Cho phép cài đặt bị hạn chế**, rồi bật lại trợ năng.
- Máy Xiaomi, Oppo, Vivo, Samsung... nên đặt pin của app ở chế độ **Không hạn chế** và bật tự khởi động để hệ thống không tắt dịch vụ.
- Thời gian được đếm từ lúc bật dịch vụ, tính riêng từng app, và đặt lại về 0 lúc 0 giờ mỗi ngày.
- Khi một app đã hết giờ trong ngày, bạn không đổi hay gỡ được giới hạn của nó cho tới ngày mai.
- Dịch vụ trợ năng chỉ đọc tên app đang mở, không đọc nội dung màn hình.
- App không ngăn được bạn tự tắt dịch vụ trợ năng trong Cài đặt. Nếu muốn khó lách hơn, nhờ người thân đặt mật khẩu khóa cài đặt hoặc chế độ Gia đình (Family Link).
