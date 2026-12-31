# tuoicay-api

## Lưu ảnh phân tích

`AnalysisService` dùng `ImageStorage`. Cấu hình mặc định ghi vào ổ đĩa kể cả khi
`SPRING_PROFILES_ACTIVE=prod`. Chọn nơi lưu ảnh độc lập với nơi chạy PostgreSQL.

| Biến trong `.env` | Mặc định | Ý nghĩa |
| --- | --- | --- |
| `STORAGE_DIR` | `storage/uploads` | Thư mục gốc của ảnh local, tính từ thư mục chạy backend. |
| `S3_ENABLED` | `false` | Khi bật, ảnh mới chỉ được ghi lên S3. |
| `S3_BUCKET` | Trống | Dùng giá trị output `imagesBucketName` của `TuoicayInfraStack`. |
| `S3_REGION` | `ap-southeast-2` | Region của bucket. |
| `S3_EXPECTED_OWNER` | Trống | ID tài khoản AWS sở hữu bucket, gồm 12 chữ số. |
| `S3_READ_LOCAL_FIRST` | `true` | Khi bật S3, ưu tiên đọc bản local nếu tồn tại để tiếp tục xem ảnh cũ trong lúc chuyển dữ liệu. |

Chạy từ thư mục chứa `pom.xml` và `.env`. Khởi động lại backend sau khi thay đổi cấu hình.
Khi tắt S3, ứng dụng không khởi tạo S3 client. Khi bật S3, Spring chọn bean
`s3ImageStorage` nhờ `@Primary`, đồng thời giữ `LocalStorageService` để đọc ảnh cũ.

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

### Chuyển ảnh sang S3 khi sẵn sàng

1. Sao lưu database và thư mục ảnh. Đối chiếu các đường dẫn trong `analyses` với
   file thực tế, ghi nhận ảnh thiếu và giữ lại bản sao local.
2. Dùng đúng danh tính của backend để thử ghi, đọc lại và xóa một ảnh thử riêng
   dưới `uploads/`. Kiểm tra nội dung byte và quyền trước khi bật ghi ảnh thật.
3. Chạy một backend với `S3_ENABLED=true` và `S3_READ_LOCAL_FIRST=true`.
   Kiểm tra một ảnh cũ, một ảnh mới và quyền truy cập từ tài khoản khác. Đảm bảo
   máy chạy backend vẫn đọc được thư mục ảnh cũ. Nếu nhiều máy cùng phục vụ,
   chuyển hết ảnh trước khi điều hướng người dùng sang máy không có bản local.
4. Sao chép từng file còn tồn tại theo key `uploads/<image_path>`, tránh ghi đè
   object đã có. Đối chiếu số lượng và checksum từng ảnh. Giữ nguyên đường dẫn
   trong PostgreSQL. Sau khi đối chiếu xong, đặt `S3_READ_LOCAL_FIRST=false`,
   khởi động lại rồi kiểm tra lịch sử và ảnh mới.
5. Nếu cần quay lại local, tạm ngừng upload, chép các ảnh chỉ có trên S3 về đúng
   đường dẫn dưới `STORAGE_DIR`, kiểm tra rồi mới đặt `S3_ENABLED=false`.
   Việc đổi cấu hình không tự sao chép hay xóa ảnh.

Nếu S3 trả 404 khi đọc ảnh, API trả 404. Nếu S3 trả 403 hoặc SDK gặp lỗi kết nối,
API trả 502. Khi thiếu quyền `s3:ListBucket`, một key không tồn tại cũng có thể trả
403. Kiểm tra key, tài khoản và quyền trước khi thay đổi IAM. Nếu lưu ảnh mới thất
bại, backend báo lỗi ngay. Nếu phân tích hoặc ghi database thất bại sau lúc lưu,
backend thử xóa ảnh mới và ghi cảnh báo nếu không dọn được.
