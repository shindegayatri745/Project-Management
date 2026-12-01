# Task Workflow & REST API Design

## 1. Task Lifecycle & Dependency Rules

```mermaid
stateDiagram-v2
    [*] --> TO_DO
    TO_DO --> IN_PROGRESS : Start work
    IN_PROGRESS --> IN_REVIEW : Submit for review
    IN_PROGRESS --> TO_DO : Move back (PM/Admin)
    IN_REVIEW --> COMPLETED : Approve (PM/Admin, prerequisites COMPLETED)
    IN_REVIEW --> IN_PROGRESS : Request rework (PM/Admin)
```

- **Dependency Validation:** Same-project tasks only, no self-dependency, DFS cycle detection prevents circular dependencies, and `COMPLETED` is blocked if any prerequisite task is not `COMPLETED`.

---

## 2. REST API Endpoints (`/api/...`)

- **Auth:** `POST /api/auth/register`, `POST /api/auth/login`, `GET /api/auth/me`
- **Users (`ADMIN` / PM read):** `GET /api/users`, `GET /api/users/{id}`, `POST /api/users`, `PUT /api/users/{id}`, `PATCH /api/users/{id}/status`
- **Projects & Members:** `GET /api/projects`, `GET /api/projects/{id}`, `POST /api/projects`, `PUT /api/projects/{id}`, `DELETE /api/projects/{id}`, `GET/POST/DELETE /api/projects/{id}/members`
- **Tasks & Dependencies:** `GET /api/tasks`, `GET /api/tasks/{id}`, `POST /api/tasks`, `PUT /api/tasks/{id}`, `PATCH /api/tasks/{id}/status`, `DELETE /api/tasks/{id}`, `GET/POST/DELETE /api/tasks/{id}/dependencies`
- **Collaboration:** `GET/POST /api/tasks/{id}/comments`, `GET/POST /api/tasks/{id}/attachments`, `GET /api/attachments/{id}/download`, `GET /api/projects/{id}/activity`
- **Notifications:** `GET /api/notifications`, `GET /api/notifications/unread-count`, `PATCH /api/notifications/{id}/read`, `PATCH /api/notifications/read-all`
- **Time Tracking:** `POST /api/time-entries`, `GET /api/time-entries`, `DELETE /api/time-entries/{id}`
- **Analytics:** `GET /api/analytics/admin`, `GET /api/analytics/projects/{id}`, `GET /api/analytics/employee`
