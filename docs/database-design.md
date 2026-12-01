# Database Design & ER Diagram (MySQL 8)

Managed via Flyway migrations in `src/main/resources/db/migration/V1__init_schema.sql`.

## 1. Core Tables (11 Entities)

1. **`roles`** — `id`, `name` (`ADMIN`, `PROJECT_MANAGER`, `EMPLOYEE`), `description`
2. **`users`** — `id`, `full_name`, `email` (UK), `password_hash`, `role_id` (FK), `department`, `designation`, `is_active`, `created_at`, `updated_at`
3. **`projects`** — `id`, `name`, `description`, `start_date`, `end_date`, `priority` (`LOW|MEDIUM|HIGH|CRITICAL`), `status` (`PLANNING|ACTIVE|ON_HOLD|COMPLETED|CANCELLED`), `manager_id` (FK), `created_at`, `updated_at`
4. **`project_members`** — `id`, `project_id` (FK), `user_id` (FK), `project_role`, `joined_at`, `UNIQUE(project_id, user_id)`
5. **`tasks`** — `id`, `project_id` (FK), `title`, `description`, `assignee_id` (FK), `created_by` (FK), `priority`, `status` (`TO_DO|IN_PROGRESS|IN_REVIEW|COMPLETED`), `start_date`, `due_date`, `estimated_hours`, `created_at`, `updated_at`
6. **`task_dependencies`** — `id`, `task_id` (FK), `depends_on_task_id` (FK), `created_at`, `UNIQUE(task_id, depends_on_task_id)`
7. **`comments`** — `id`, `task_id` (FK), `author_id` (FK), `content`, `created_at`, `updated_at`
8. **`attachments`** — `id`, `task_id` (FK), `uploaded_by` (FK), `original_file_name`, `stored_file_name` (UK), `content_type`, `file_size`, `uploaded_at`
9. **`notifications`** — `id`, `recipient_id` (FK), `type`, `message`, `reference_id`, `is_read`, `created_at`
10. **`time_entries`** — `id`, `employee_id` (FK), `project_id` (FK), `task_id` (FK), `work_date`, `start_time`, `end_time`, `total_hours`, `description`, `created_at`
11. **`activity_logs`** — `id`, `project_id` (FK), `actor_id` (FK), `action`, `entity_type`, `entity_id`, `details`, `created_at`

---

## 2. ER Diagram (Mermaid)

```mermaid
erDiagram
    ROLES ||--o{ USERS : "assigned_to"
    USERS ||--o{ PROJECTS : "manages"
    PROJECTS ||--o{ PROJECT_MEMBERS : "has"
    USERS ||--o{ PROJECT_MEMBERS : "joins"
    PROJECTS ||--o{ TASKS : "contains"
    USERS ||--o{ TASKS : "assigned_to"
    USERS ||--o{ TASKS : "creates"
    TASKS ||--o{ TASK_DEPENDENCIES : "depends_on"
    TASKS ||--o{ TASK_DEPENDENCIES : "blocks"
    TASKS ||--o{ COMMENTS : "has"
    USERS ||--o{ COMMENTS : "writes"
    TASKS ||--o{ ATTACHMENTS : "has"
    USERS ||--o{ ATTACHMENTS : "uploads"
    TASKS ||--o{ TIME_ENTRIES : "tracks"
    PROJECTS ||--o{ TIME_ENTRIES : "aggregates"
    USERS ||--o{ TIME_ENTRIES : "logs"
    USERS ||--o{ NOTIFICATIONS : "receives"
    PROJECTS ||--o{ ACTIVITY_LOGS : "records"
    USERS ||--o{ ACTIVITY_LOGS : "performs"
```
