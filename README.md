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
| Frontend | React, TypeScript |
| CSDL | PostgreSQL |
| Cache / Lock | Redis + Redisson |
| Boilerplate | [JHipster](https://www.jhipster.tech/) |
| Build | Maven |
| CI/CD | GitHub Actions |
| Container | Docker, Docker Compose |

## Kiến trúc dữ liệu

Thiết kế theo nguyên tắc tách biệt **Point Ledger** (sổ cái điểm, append-only) khỏi **Point Wallet** (bảng cache số dư dùng để khóa giao dịch) — xem chi tiết ERD tại [`docs/erd.md`](docs/erd.md).

## Cài đặt & chạy local

```bash
# 1. Clone repo
git clone https://github.com/<your-username>/loyalty-retail-system.git
cd loyalty-retail-system

# 2. Cài dependency
npm install

# 3. Khởi động hạ tầng (MySQL, Redis) bằng Docker
docker compose -f src/main/docker/services.yml up -d

# 4. Chạy backend
./mvnw

# 5. Chạy frontend (nếu tách riêng dev server)
npm start
```

## Cấu trúc nhánh (branching model)

Dự án dùng **GitHub Flow**:
- `main`: luôn ở trạng thái chạy được, deploy-ready.
- `feature/<ten-tinh-nang>`: nhánh phát triển từng tính năng, tạo từ `main`, merge lại qua Pull Request.
- Không bao giờ push thẳng vào `main`.

Xem chi tiết quy trình đóng góp tại [`CONTRIBUTING.md`](CONTRIBUTING.md).

## Luồng nghiệp vụ chính

| Luồng | Mô tả |
|---|---|
| A | Đăng ký / Đăng nhập (3 vai trò) |
| B | Lập hóa đơn → tự động cộng điểm (Rule Engine) |
| C | Quét mã QR định danh thành viên |
| D | Quy đổi điểm lấy voucher/quà tặng (Transaction Lock) |

## Giấy phép

MIT License — xem [`LICENSE`](LICENSE).
