# Thiết kế - phần lõi

## Tác nhân và use case
| Tác nhân | Use case |
|---|---|
| Khách | Đăng ký, đăng nhập, tìm và xem việc làm |
| Ứng viên | Quản lý hồ sơ, tải CV, ứng tuyển, theo dõi và rút đơn |
| Nhà tuyển dụng | Quản lý công ty, đăng/sửa/đóng tin, xem CV, đổi trạng thái đơn |
| Quản trị viên | Duyệt hoặc từ chối tin, khóa tài khoản |

## Sơ đồ thực thể
```mermaid
erDiagram
    users ||--o| companies : "sở hữu"
    users ||--o{ resumes : "tải lên"
    users ||--o{ applications : "nộp"
    companies ||--o{ jobs : "đăng"
    jobs ||--o{ applications : "nhận"
    resumes ||--o{ applications : "đính kèm"
    applications ||--o{ application_history : "ghi lại"
```

## Trạng thái đơn ứng tuyển
```mermaid
stateDiagram-v2
    [*] --> SUBMITTED
    SUBMITTED --> REVIEWING
    SUBMITTED --> REJECTED
    SUBMITTED --> WITHDRAWN
    REVIEWING --> ACCEPTED
    REVIEWING --> REJECTED
    REVIEWING --> WITHDRAWN
```

Trạng thái tin tuyển dụng: PENDING (chờ duyệt), OPEN, REJECTED, CLOSED.
