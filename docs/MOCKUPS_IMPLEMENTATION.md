# Từ mockups đến ứng dụng JobConnect

Các màn hình dùng Next.js/React, API Spring Boot và dữ liệu MySQL thật. `Mockups` vẫn là bộ tham chiếu HTML độc lập; số liệu và tài khoản mẫu của mockups không được chép vào database ứng dụng.

## Đối chiếu màn hình

| Mockup | Giao diện đang sử dụng | Dữ liệu và thao tác |
| --- | --- | --- |
| Trang chủ, tìm việc, chi tiết việc | `/`, `/tim-viec-lam`, `/viec-lam/[id]` | Tin đang tuyển, bộ lọc, lưu việc, ứng tuyển và báo cáo vi phạm |
| Đăng ký, đăng nhập, quên mật khẩu | `/dang-ky`, `/dang-nhap`, `/quen-mat-khau` | Phiên đăng nhập, CSRF, email xác thực/khôi phục; không có tài khoản demo |
| Hồ sơ ứng viên | `/tai-khoan` | Thông tin cá nhân, ảnh đại diện, tùy chọn riêng tư và thông báo |
| CV, tạo CV | `/tai-khoan?tab=resumes`, `/tao-cv` | CV riêng tư, PDF 2 MB, ba mẫu CV, bản xem trước/in PDF và CV mặc định |
| Đơn ứng tuyển, lịch phỏng vấn | `/tai-khoan?tab=applications`, `tab=interviews` | Theo dõi/rút đơn, xem bản CV đã gửi, phản hồi lịch, cấp/thu hồi quyền phân tích AI |
| Gợi ý việc làm, trợ lý | `/goi-y-viec-lam` | DeepSeek nhận hồ sơ/CV được chọn và tối đa 20 tin đang tuyển theo bộ lọc; chỉ trả liên kết từ nguồn hợp lệ |
| Tổng quan tuyển dụng | `/nha-tuyen-dung` | Số liệu của chính công ty, sáu tháng ứng tuyển, vị trí nhận hồ sơ, hồ sơ mới và lịch sắp tới |
| Đăng tin, quản lý tin | `/nha-tuyen-dung?tab=post`, `tab=jobs` | Lưu nháp, sửa, gửi duyệt và đóng tin; biểu mẫu có hướng dẫn |
| Hồ sơ công ty | `/nha-tuyen-dung?tab=company` | Lưu/gửi xác minh; chỉnh thông tin đã xác minh sẽ đưa tin liên quan về kiểm duyệt |
| So khớp CV, trợ lý sàng lọc | `/nha-tuyen-dung?tab=screening` | Chọn vị trí và tối đa 5 CV đã được cho phép; tiêu chí kỹ năng/kinh nghiệm, điểm tham khảo, trích dẫn CV và câu hỏi phỏng vấn |
| Hồ sơ ứng tuyển, lịch hẹn | `/nha-tuyen-dung?tab=applications`, `tab=interviews` | Xem snapshot, thay trạng thái thủ công, mời/hủy phỏng vấn; không tự loại theo điểm AI |
| Người dùng | `/quan-tri?tab=users` | Tìm/lọc/phân trang, khóa/mở khóa; chỉ đổi vai trò ứng viên/nhà tuyển dụng khi chưa có dữ liệu có thể bị mất quyền truy cập |
| Kiểm duyệt | `/quan-tri?tab=moderate` | Xác minh công ty, duyệt/ẩn tin và xử lý báo cáo |
| Danh mục | `/quan-tri?tab=catalog` | Thêm ngành nghề/kỹ năng, chống trùng, ẩn/khôi phục; không xóa lịch sử |
| Báo cáo | `/quan-tri?tab=reports` | Số liệu thật, biểu đồ sáu tháng, thống kê trạng thái và xuất CSV tổng hợp |
| Cấu hình AI | `/quan-tri?tab=ai` | Mức sẵn sàng kết nối, bật/tạm dừng, tiêu chí mặc định, lượt/token và ngân sách dự phòng |
| Nhật ký | `/quan-tri?tab=activity` | Lịch sử có người thực hiện, thời gian, hoạt động và đối tượng, có tìm kiếm/phân trang |
| Bảo mật | `/tai-khoan?tab=settings`, `/nha-tuyen-dung?tab=security` | Đổi mật khẩu hiện tại, kết thúc các phiên cũ; khôi phục qua email khi quên |

`bo-giao-dien.html` là mục lục thiết kế, không phải trang nghiệp vụ. Nút robot JobBot ở góc dưới bên phải mở trò chuyện DeepSeek cho ứng viên với CV mặc định hoặc hồ sơ cá nhân. Trên trang gợi ý, ứng viên có thể chọn CV khác. Nhà tuyển dụng chọn vị trí và hồ sơ đã cho phép phân tích trong mục So khớp CV trước khi hỏi trợ lý.

## Cấu hình DeepSeek

Mặc định gọi AI **tắt**, ngân sách **0**, không có khóa API. Các trang vẫn hiển thị trạng thái chờ cấu hình. Không đặt khóa trong frontend, tài khoản quản trị hoặc mã nguồn.

Khi đã quyết định ngân sách, người vận hành cấu hình trong `Backend/.env`:

```dotenv
AI_ENABLED=true
DEEPSEEK_API_KEY=<khóa-riêng-của-bạn>
DEEPSEEK_MODEL=deepseek-flash
AI_MONTHLY_BUDGET_USD=<hạn-mức-USD-đã-quyết-định>
AI_DAILY_REQUESTS_PER_USER=10
```

Sau đó khởi động lại backend theo hướng dẫn trong [Backend README](../Backend/README.md). `deepseek-v4-pro` cũng được hỗ trợ qua cấu hình máy chủ; không tự thay model từ trình duyệt. API dùng JSON output, tắt thinking/tools, timeout 35 giây và không tự retry yêu cầu tính phí. Tham khảo [DeepSeek Chat Completions](https://api-docs.deepseek.com/api/create-chat-completion/), [JSON Output](https://api-docs.deepseek.com/guides/json_mode/) và [model/giá](https://api-docs.deepseek.com/quick_start/pricing/).

Giới hạn chi phí là ước tính bảo thủ theo giá peak/cache-miss được cấu hình cho model, không phải số tiền trên hóa đơn. Hệ thống giữ chỗ trước mỗi yêu cầu bằng giao dịch database, tính lại theo usage sau khi thành công. Timeout/lỗi chưa biết usage vẫn giữ dự phòng vì nhà cung cấp có thể đã tính phí. Hạn mức ngày và tháng tính theo UTC; giá nhà cung cấp thay đổi cần cập nhật/đối chiếu trước khi bật. Không dùng giá off-peak hoặc cache hit để giả định chi phí thấp hơn.

## Dữ liệu và quyền riêng tư

- Chỉ ứng viên sở hữu hồ sơ dùng AI cho chính mình. Nhà tuyển dụng chỉ dùng bản CV đã gửi cho công ty mình và có `aiConsent=true`; mặc định các đơn cũ là false. Chỉ ứng viên sở hữu đơn mới cấp/thu hồi quyền này.
- Backend không chuyển các trường tên/email/số điện thoại vào ngữ cảnh có cấu trúc. PDF được đọc văn bản cục bộ bằng [PDFBox 3.0.8](https://pdfbox.apache.org/3.0/getting-started.html); các thông tin liên hệ nhận diện được được che. Ứng viên vẫn cần kiểm tra dữ liệu nhạy cảm trong nội dung tự do trước khi đồng ý.
- PDF giới hạn 2 MB, tối đa 20 trang và 60.000 ký tự văn bản trích xuất. Không OCR ảnh quét, không chạy JavaScript/đính kèm của PDF. PDF không đọc được cần bổ sung các ô CV trên website hoặc thay tệp.
- Kết quả AI bị kiểm tra schema, ID, giới hạn điểm, kỹ năng và đoạn trích từ đúng CV; không cho model thực hiện thao tác database. Tin ngừng tuyển không được trả thành liên kết gợi ý.
- Nhật ký AI chỉ lưu người gọi, loại yêu cầu, thời điểm, trạng thái, token và chi phí dự phòng; không lưu prompt, CV hay nội dung hội thoại trong bảng usage. Snapshot đã gửi của đơn ứng tuyển vẫn theo cơ chế lưu hiện có.
- Vai trò quản trị vẫn do `MODERATOR_EMAILS` cấp ở máy chủ. API đổi vai trò không cấp quyền quản trị, không đổi tài khoản quản trị hoặc chuyển vai trò tài khoản đã có dữ liệu tuyển dụng.

## Migration và kiểm chứng

V5 thêm trạng thái hoạt động của ngành nghề và danh mục kỹ năng; V6 thêm quyền AI của đơn, cấu hình và usage. Hai migration là bổ sung, không xóa tài khoản/tin/CV hiện có.

Kiểm thử tự động dùng Testcontainers và HTTP stub cục bộ. Kiểm thử trình duyệt dùng stack QA riêng; các thao tác tuyển dụng/quản trị gọi API thật, các phản hồi AI để kiểm tra UI được giả lập có chủ đích. Chưa đánh giá chất lượng câu trả lời bằng tài khoản DeepSeek thật vì khóa và ngân sách chưa được cấu hình. Không có yêu cầu API trả phí trong đợt triển khai này.


Kết quả kiểm chứng: 76 kiểm thử backend (75 toàn bộ + 1 timeout bổ sung), 82 kiểm thử JavaScript và build production đạt. Chrome rà 35 màn hình tại 5 chiều rộng (175 lượt), không tràn ngang hoặc lỗi runtime/API 5xx. Đổi mật khẩu, ứng tuyển, consent, phỏng vấn, danh mục, CSV và nhật ký đã kiểm tra với API thật trên QA riêng. Backend cục bộ đã cập nhật V5/V6; dữ liệu mẫu chỉ ở QA và đã được dọn. Chưa kiểm tra trình duyệt khác/thiết bị vật lý, tải lớn hoặc chất lượng DeepSeek với khóa thật.
