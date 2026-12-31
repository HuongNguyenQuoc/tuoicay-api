# tuoicay-api

## Lưu ảnh phân tích

`AnalysisService` dùng một `ImageStorage` duy nhất. Chọn nơi lưu ảnh độc lập với
profile của Spring và nơi chạy PostgreSQL.

- `S3_ENABLED=true` → backend đọc, ghi và xóa ảnh trực tiếp trên S3. Spring không
  khởi tạo `LocalStorageService`. Nếu S3 thiếu ảnh hoặc gặp lỗi, API trả lỗi ngay.
- `S3_ENABLED=false` hoặc chưa đặt → backend chỉ dùng thư mục `STORAGE_DIR`
  và không khởi tạo S3 client.

Đổi chế độ vẫn giữ lịch sử phân tích trong PostgreSQL. Backend không tự sao chép
hay xóa file khi đổi chế độ. Ảnh chỉ có trên máy sẽ không hiển thị khi bật S3.

| Biến trong `.env` | Mặc định | Ý nghĩa |
| --- | --- | --- |
| `STORAGE_DIR` | `storage/uploads` | Thư mục gốc của ảnh local, tính từ thư mục chạy backend. |
| `S3_ENABLED` | `false` | Bật S3 cho mọi thao tác với ảnh. |
| `S3_BUCKET` | Trống | Dùng giá trị output `imagesBucketName` của `TuoicayInfraStack`. |
| `S3_REGION` | `ap-southeast-2` | Region của bucket. |
| `S3_EXPECTED_OWNER` | Trống | ID tài khoản AWS sở hữu bucket, gồm 12 chữ số. |

Chạy từ thư mục chứa `pom.xml` và `.env`. Khởi động lại backend sau khi thay đổi cấu hình.

### Đường dẫn và quyền truy cập

Ví dụ với cùng một ảnh JPEG, trong đó `<uuid>` là UUID do backend sinh.

| Nơi lưu | Giá trị |
| --- | --- |
| PostgreSQL, cột `analyses.image_path` | `2026/12/30/<uuid>.jpg` |
| Ổ đĩa | `storage/uploads/2026/12/30/<uuid>.jpg` |
| S3 object key | `uploads/2026/12/30/<uuid>.jpg` |

Frontend tiếp tục gọi `GET /api/analyses/{id}/image` với JWT. Backend kiểm tra
quyền sở hữu trước khi đọc ảnh. Giữ bucket riêng tư. Backend tải từng ảnh từ S3
vào bộ nhớ, vì vậy hãy giữ giới hạn upload 10 MB và theo dõi RAM khi tải nhiều ảnh.

AWS SDK dùng chuỗi xác thực mặc định. Máy phát triển có thể dùng phiên
[aws login](https://docs.aws.amazon.com/sdk-for-java/latest/developer-guide/credentials-temporary.html)
nhờ module `signin`. Khi triển khai, dùng IAM role của ứng dụng. Không ghi khóa AWS
vào repository. Kiểm tra đúng danh tính đang chạy backend và gắn policy có ARN từ
output `ApiPolicyArn` cho role phù hợp. Policy cho phép `s3:GetObject`,
`s3:PutObject`, `s3:DeleteObject` trong `uploads/*`. Tạo policy riêng lẻ chưa cấp quyền.
`S3_EXPECTED_OWNER` kiểm tra chủ sở hữu bucket trên từng yêu cầu.

### Kiểm thử trên máy

Chạy `./mvnw clean test` để kiểm tra đường dẫn, quyền sở hữu ảnh, thao tác với file tạm,
cấu hình Spring và S3 giả lập. Không cần truy cập bucket. Một số test cố tình truyền
cấu hình sai và kiểm tra việc Spring từ chối khởi động. `/api/health` kiểm tra kết nối
database, không xác nhận quyền S3.

### Kiểm tra với bucket thật

1. Kiểm tra quyền ghi, đọc và xóa một ảnh thử riêng dưới `uploads/` bằng đúng
   danh tính AWS mà backend sử dụng.
2. Điền bucket, region và ID chủ sở hữu trong `.env`. Đặt `S3_ENABLED=true`
   rồi khởi động lại backend.
3. Phân tích một ảnh mới. Kiểm tra object `uploads/<image_path>` trong bucket
   và xác nhận thư mục `STORAGE_DIR` không có thêm ảnh.
4. Mở lại ảnh từ lịch sử bằng tài khoản đã tải lên. Kiểm tra tài khoản khác
   không xem được ảnh đó.

Nếu S3 trả 404 khi đọc ảnh, API trả 404. Nếu S3 trả 403 hoặc SDK gặp lỗi kết nối,
API trả 502. Khi thiếu quyền `s3:ListBucket`, một key không tồn tại cũng có thể trả
403. Kiểm tra key, tài khoản và quyền trước khi thay đổi IAM. Nếu lưu ảnh mới thất
bại, backend báo lỗi ngay. Nếu phân tích hoặc ghi database thất bại sau lúc lưu,
backend thử xóa ảnh mới và ghi cảnh báo nếu không dọn được.
