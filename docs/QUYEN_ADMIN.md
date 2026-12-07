# Cấp quyền quản trị cho tài khoản JobConnect

Người vận hành cấp quyền admin bằng cách thêm email đăng nhập của tài khoản vào danh sách `MODERATOR_EMAILS` trong `Backend/.env`. Cách này áp dụng cho cả ứng viên và nhà tuyển dụng trên JobConnect chạy bằng Docker Compose.

## 1. Thêm email cần cấp quyền

1. Xác nhận tài khoản đã xác thực email và đăng nhập được vào JobConnect. Dùng đúng địa chỉ email đăng nhập của tài khoản đó.
2. Trên máy đang chạy backend, mở tệp `Backend/.env`. Tìm dòng bắt đầu bằng `MODERATOR_EMAILS=`. Nếu thiếu, thêm dòng này vào cuối tệp.
3. Thêm email cần cấp quyền rồi lưu tệp. Nếu đã có admin, giữ các email hiện có và thêm email mới sau dấu phẩy. Ví dụ dưới đây minh họa việc thêm người thứ hai.

   ```dotenv
   MODERATOR_EMAILS=admin1@example.com,admin2@example.com
   ```

   Thay các địa chỉ ví dụ bằng email thực tế. Nếu chỉ có một admin, dòng này chỉ cần chứa email của người đó.

## 2. Áp dụng cấu hình

Mở Terminal tại thư mục gốc của dự án và chạy hai lệnh sau khi hệ thống Docker Compose đang hoạt động.

```sh
cd Backend
docker compose up -d --no-deps --force-recreate backend
```

Lệnh thứ hai tạo lại container backend để nạp danh sách email mới. API có thể gián đoạn trong lúc backend khởi động.

## 3. Kiểm tra trên giao diện

Đăng nhập bằng tài khoản vừa được cấp quyền, chọn đúng loại tài khoản **Ứng viên** hoặc **Nhà tuyển dụng** như thường lệ. Nếu đang đăng nhập, tải lại trang. Bấm **avatar → Trang quản trị**. Khi trang `/quan-tri` mở và hiển thị hàng đợi kiểm duyệt hoặc thông báo hàng đợi trống, tài khoản đã có quyền.

Nếu chưa thấy mục **Trang quản trị** trong menu avatar, kiểm tra lại email đang đăng nhập, tệp vừa sửa có đúng là `Backend/.env` trên máy chạy ứng dụng, và lệnh ở bước 2 đã chạy thành công. Tệp `Backend/.env.example` chỉ dùng để tham khảo tên biến.

## Duyệt đăng ký nhà tuyển dụng

1. Vào **avatar → Trang quản trị → Kiểm duyệt**. Trong **Doanh nghiệp chờ xác minh**, chọn hồ sơ có nhãn **Đăng ký nhà tuyển dụng**.
2. Đối chiếu tên pháp lý, mã số doanh nghiệp hoặc mã số thuế và địa chỉ với hồ sơ đăng ký doanh nghiệp. Kiểm tra người đăng ký được phép đại diện công ty qua kênh liên hệ chính thức của công ty.
3. Khi đủ căn cứ, chọn **Duyệt và gửi email kích hoạt**. Nhà tuyển dụng mở liên kết trong email, bấm **Xác thực email** rồi đăng nhập bằng mật khẩu đã đăng ký. Ở môi trường Docker cục bộ, thư được chuyển đến [Mailpit](http://127.0.0.1:8026).
4. Nếu thông tin sai hoặc không thể xác minh, chọn **Từ chối đăng ký** và nhập lý do. Tài khoản bị từ chối sẽ bị chặn đăng nhập. Nếu hệ thống báo lỗi gửi email khi duyệt, hồ sơ vẫn ở hàng chờ để admin thử lại.

## Thu hồi quyền

Xóa email cần thu hồi khỏi `MODERATOR_EMAILS`, giữ lại các email khác, rồi thực hiện lại bước 2. Nếu thu hồi quyền của admin cuối cùng, để dòng cấu hình là `MODERATOR_EMAILS=`.

Tải lại trang bằng tài khoản vừa bị thu hồi. Mục **Trang quản trị** sẽ biến mất khỏi menu avatar. Nếu mở trực tiếp `/quan-tri`, người dùng sẽ thấy thông báo **Bạn không có quyền quản trị**.
