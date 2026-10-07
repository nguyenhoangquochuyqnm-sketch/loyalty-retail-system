# Loyalty Retail System

Hệ thống quản lý điểm thưởng và khách hàng thân thiết cho chuỗi bán lẻ — đồ án tốt nghiệp, Trường Đại học Công nghệ Thông tin - ĐHQG TP.HCM.

| | |
|---|---|
| **Sinh viên thực hiện** | Nguyễn Hoàng Quốc Huy - 24520678 |
| **Cán bộ hướng dẫn** | ThS. Võ Tuấn Kiệt |
| **Trạng thái** | 🚧 Đang phát triển |

## Giới thiệu

Website hỗ trợ các cửa hàng bán lẻ quản lý chương trình khách hàng thân thiết: tích điểm, phân hạng thẻ (Bạc/Vàng/Kim Cương), đổi điểm lấy voucher/quà tặng, và theo dõi lịch sử giao dịch điểm (Point Ledger) minh bạch, có thể tra soát.

## Công nghệ sử dụng

| Lớp | Công nghệ |
|---|---|
| Backend | Spring Boot, Spring Data JPA, Spring Security, JWT |
| Mã hóa mật khẩu | BCrypt (`PasswordEncoder` mặc định của Spring Security) — NFR-03 |
| API docs | Swagger / OpenAPI (springdoc) — NFR-13 |
| Xác thực đăng ký | Email/OTP service — FR-01 |
| Frontend | React, TypeScript |
| CSDL | PostgreSQL |
| Lock (bắt buộc) | DB-level lock trên bảng Wallet — pessimistic (`SELECT ... FOR UPDATE`) hoặc optimistic (version) — NFR-07, xem luồng D |
| Cache (tuỳ chọn) | Redis + Redisson |
| Boilerplate | [JHipster](https://www.jhipster.tech/) |
| Build | Maven |
| CI/CD | GitHub Actions |
| Container | Docker, Docker Compose |

> **Về Redis/Redisson**: đây chỉ là một lớp tối ưu *bổ sung* (giảm tải truy vấn, tránh race ở tầng ứng dụng trước khi chạm DB), **không thay thế** cơ chế khóa ở database. Lock của Redisson không nằm trong transaction của DB, nên tính đúng đắn của việc trừ điểm (NFR-07) vẫn do pessimistic/optimistic lock trên bảng `Wallet` đảm bảo. Nếu bản MVP chưa cần tối ưu hiệu năng, có thể bỏ Redis khỏi stack ban đầu và chỉ dùng DB lock.

## Kiến trúc dữ liệu

Thiết kế theo nguyên tắc tách biệt **Point Ledger** (sổ cái điểm, append-only) khỏi **Point Wallet** (bảng cache số dư dùng để khóa giao dịch) — xem chi tiết ERD tại [`docs/erd.md`](docs/erd.md).

Quy tắc nghiệp vụ cốt lõi cần giữ nhất quán xuyên suốt code:
- **BR-01**: điểm được trừ theo nguyên tắc **FIFO point lots** — tiêu điểm theo lô cũ nhất trước, mỗi lần trừ ghi lại vào `ledger_allocation` để biết chính xác điểm được lấy từ (các) lô nào.
- **BR-02**: điểm tích được **tính trên tổng tiền gộp (gross total)** của hóa đơn, chưa trừ khuyến mãi/thuế (trừ khi Rule Engine có cấu hình khác).

## Cài đặt & chạy local

**Yêu cầu trước khi bắt đầu:**
- JDK 17
- Node.js 20.x
- Docker & Docker Compose

```bash
# 1. Clone repo — thay <your-username> bằng username GitHub thật của bạn
git clone https://github.com/<your-username>/loyalty-retail-system.git
cd loyalty-retail-system

# 2. Cài dependency cho frontend (cần cho bước 5 bên dưới)
npm install

# 3. Khởi động hạ tầng (MySQL, và Redis nếu có dùng) bằng Docker — cần cho bước 4
docker compose -f src/main/docker/services.yml up -d

# 4. Chạy backend (Spring Boot)
./mvnw

# 5. Chạy frontend dev server (nếu tách riêng khỏi backend)
npm start
```

Mặc định: backend chạy tại `http://localhost:8080`, frontend dev server tại `http://localhost:9000` (proxy API sang 8080). Swagger UI tại `http://localhost:8080/swagger-ui`.

## Cấu trúc nhánh (branching model)

Dự án dùng **Git Flow rút gọn** theo NFR-14:
- `main`: chỉ chứa code đã ổn định, sẵn sàng release/demo với CBHD.
- `dev`: nhánh tích hợp — nơi các tính năng được gộp lại và kiểm thử chung trước khi lên `main`.
- `feature/<ten-tinh-nang>`: nhánh phát triển từng tính năng, tạo từ `dev`, merge lại vào `dev` qua Pull Request.

Luồng hợp nhất: `feature/* → dev → main`. Không bao giờ push thẳng vào `main` hoặc `dev`.

Xem chi tiết quy trình đóng góp tại [`CONTRIBUTING.md`](CONTRIBUTING.md).

## Vai trò hệ thống (FR-03)

4 vai trò: **Customer** (Khách hàng), **Cashier** (Thu ngân), **Store Manager** (Quản lý cửa hàng), **Admin**.

## Luồng nghiệp vụ chính

| Luồng | Mô tả |
|---|---|
| A | Đăng ký (khách hàng) / Đăng nhập (4 vai trò) & định danh thành viên |
| B | Lập hóa đơn & tích điểm — bước 1 là quét mã QR định danh khách hàng |
| C | Thăng hạng thành viên (tier upgrade) |
| D | Quy đổi điểm lấy voucher/quà tặng — có DB lock trên Wallet (NFR-07) |
| E | Sử dụng voucher tại quầy |
| F | Cấu hình (Rule Engine, hạng thẻ, kho quà) & báo cáo |

## Giấy phép

MIT License — xem [`LICENSE`](LICENSE).
