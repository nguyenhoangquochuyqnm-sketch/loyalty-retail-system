# Quy trình đóng góp (Contributing Guide)

## 1. Branching model — GitHub Flow

- `main` luôn ở trạng thái build & chạy được. Không commit trực tiếp vào `main`.
- Mỗi tính năng/sửa lỗi tạo một nhánh mới từ `main`:
  ```bash
  git checkout main
  git pull origin main
  git checkout -b feature/doi-diem-lay-voucher
  ```
- Đặt tên nhánh theo mẫu: `feature/<ten>`, `fix/<ten>`, `chore/<ten>`, `docs/<ten>`.
- Sau khi xong, mở Pull Request (PR) vào `main`, không tự merge khi chưa được review (nếu làm việc nhóm) hoặc chưa pass CI (nếu làm một mình).
- Sau khi merge, xoá nhánh feature để repo gọn gàng.

## 2. Quy ước commit — Conventional Commits

```
<type>(<scope>): <mô tả ngắn>

[nội dung chi tiết nếu cần]
```

| Type | Khi dùng |
|---|---|
| `feat` | Thêm tính năng mới |
| `fix` | Sửa lỗi |
| `docs` | Thay đổi tài liệu (README, ERD...) |
| `refactor` | Tái cấu trúc code, không đổi hành vi |
| `test` | Thêm/sửa test |
| `chore` | Việc vặt: cấu hình, dependency, CI |

Ví dụ:
```
feat(point-ledger): them transaction lock khi doi diem lay voucher
fix(auth): sua loi JWT het han khong redirect ve login
docs(erd): cap nhat bang PointWallet vao so do ERD
```

## 3. Pull Request

- Dùng template có sẵn trong `.github/PULL_REQUEST_TEMPLATE.md`.
- PR nên nhỏ, tập trung vào một mục tiêu duy nhất — dễ review, dễ rollback nếu có lỗi.
- Liên kết issue liên quan bằng `Closes #<số-issue>`.
- Mọi PR phải pass CI (build + test) trước khi merge.
- Dùng **Squash and merge** để lịch sử `main` gọn gàng, mỗi PR = 1 commit.

## 4. Issue

- Báo lỗi: dùng template `bug_report.md`.
- Đề xuất tính năng: dùng template `feature_request.md`.
- Gắn nhãn (label) theo luồng nghiệp vụ: `luong-a`, `luong-b`, `luong-c`, `luong-d`, hoặc `infra`, `docs`.

## 5. Code style

- Backend: tuân theo chuẩn JHipster/Spring Boot mặc định (Checkstyle đi kèm JHipster).
- Frontend: ESLint + Prettier (đi kèm JHipster React).
- Chạy kiểm tra trước khi commit:
  ```bash
  ./mvnw checkstyle:check
  npm run lint
  ```

## 6. Trước khi mở PR, tự kiểm tra

- [ ] Code build thành công (`./mvnw` / `npm run build`)
- [ ] Test liên quan đã chạy pass (`./mvnw test`, `npm test`)
- [ ] Không còn `console.log`/code debug thừa
- [ ] Đã cập nhật tài liệu liên quan (README/ERD) nếu có thay đổi cấu trúc dữ liệu
