# BlueMoon – Quản lý thu phí chung cư (v1.0)

Ứng dụng web quản lý thu phí chung cư được xây dựng
bằng **Java 21 (LTS)**, **Spring Boot 4.2.0**,
**Spring Data JPA**, **Spring Security**,
**Thymeleaf**, **Apache POI** và **MySQL 8**.


## Chức năng
- Đăng nhập, đổi mật khẩu (BCrypt), khóa 15 phút sau 5 lần sai, 2 vai trò: Trưởng BQT và Kế toán BQT.
- Căn hộ, chủ hộ (giữ lịch sử), nhân khẩu, tạm trú và tạm vắng; đồng bộ 2 chiều chủ hộ ↔ nhân khẩu, ảnh đại diện, phân trang 10 bản ghi/trang, kiểm tra hợp lệ dữ liệu (CCCD, SĐT, họ tên) và xuất CSV / Excel (`.xlsx`).
- Loại phí, đơn giá theo ngày hiệu lực, tính phí = diện tích × đơn giá (làm tròn 3 chữ số thập phân).
- Thu phí: trừ nợ cũ nhất trước, mỗi kỳ và mỗi loại phí một phiếu thu, in biên lai (in lại có BẢN SAO), hủy phiếu có lý do.
- Quỹ đóng góp tự nguyện, thống kê thu phí, công nợ, đóng góp; xuất CSV / Excel (`.xlsx`); nhật ký thao tác.

## Cách chạy

### 1. Yêu cầu môi trường
- JDK 21 (hoặc mới hơn, build target Java 21)
- MySQL 8
- IntelliJ IDEA
- Maven (nếu chạy bằng Terminal)

### 2. Cấu hình database
- Khởi động MySQL Server.
- Tạo database có tên `bluemoon` nếu database chưa tồn tại.
- Sao chép `local.example.properties` thành `local.properties`.
- Điền thông tin kết nối MySQL.

### 3. Khởi chạy ứng dụng
- Mở dự án bằng IntelliJ IDEA.
- Reload Maven dependencies.
- Chạy lớp `BlueMoonApplication`.

Hoặc sử dụng Terminal nếu đã cài Maven:
`mvn spring-boot:run`

### 4. Truy cập ứng dụng
Mở trình duyệt tại:
http://localhost:8080

### 5. Tài khoản đăng nhập mặc định
- Trưởng BQT: `truongbqt / admin123`
- Kế toán BQT: `ketoan / ketoan123`

### 6. Kiểm thử
Chạy lệnh:
`mvn test`

## Cấu trúc (chia theo module, mỗi module có đủ các lớp)
```
src/main/java/com/bluemoon/
  BlueMoonApplication
  config/      SecurityConfig                          (Người 1)
  common/      BusinessException, GlobalExceptionHandler, Money, MoneyFormat, CsvWriter, ExcelWriter
  audit/       AuditLog, AuditLogRepository, AuditService       (Người 1)
  account/     Account, Role, Repository, Service, Controller, dto, Seeder   (Người 1)
  apartment/   Apartment, Resident, AvatarStorage, InputValidator, PageResult, Repository, Service, Controller, dto  (Người 2)
  fee/         FeeType, FeeRate, FeeAssessment, Repository, Service, Controller (Người 3)
  payment/     Payment, Allocation, Receipt, Allocator, Service, Controller   (Người 4)
  fund/        FundCampaign, Service, Controller                  (Người 5)
  report/      ReportService, ReportController                    (Người 5)
src/main/resources/
  templates/   giao diện Thymeleaf theo từng module
  static/css/  app.css
  application.properties
```
Luồng một yêu cầu: **Controller** (nhận request, trả view) → **Service** (nghiệp vụ, kiểm tra quyền `@PreAuthorize`, `@Transactional`)
→ **Repository** (Spring Data JPA) → **Entity** (bảng MySQL). Form nhập liệu dùng lớp **dto** có kiểm tra `@Valid`.
Lỗi nghiệp vụ ném `BusinessException`, `GlobalExceptionHandler` hiển thị thành thông báo đỏ.

