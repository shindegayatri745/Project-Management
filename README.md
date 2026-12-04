# SyncWork — Enterprise Project Management & Team Collaboration System

## 1. Project Introduction

**SyncWork** is an enterprise-grade, full-stack Project Management and Team Collaboration System built with **Java 21, Spring Boot 3.x, MySQL 8, and React.js (Vite + Bootstrap 5)**. It provides organizations with a centralized platform to manage employees, projects, team memberships, task workflows, task dependencies, real-time notifications, file attachments, time tracking, and role-based analytics.

---

## 2. Problem Statement

Organizations often struggle with fragmented tools—spreadsheets for task tracking, emails for status updates, and separate chat threads for file sharing—leading to missed deadlines, unclear accountability, and zero visibility into team workload.

---

## 3. Project Objectives

- Centralize project planning, task assignments, deadlines, and progress tracking.
- Enforce strict role-based access control (**ADMIN**, **PROJECT_MANAGER**, **EMPLOYEE**) at both the API and service layers.
- Prevent out-of-order task completion using dependency validation and circular-dependency detection.
- Enable real-time collaboration via comments, secure file attachments, chronological activity logs, WebSocket notifications, and time tracking.
- Deliver real database-driven analytics and role-specific dashboards.

---

## 4. Technology Stack

| Layer | Technologies |
|---|---|
| **Backend** | Java 21, Spring Boot 3.3.5, Spring Web, Spring Security, Spring Data JPA, Hibernate, JWT (`jjwt`), Bean Validation, Spring Boot Mail, WebSocket (STOMP + SockJS), Maven |
| **Database** | MySQL 8, Flyway Migrations |
| **Frontend** | React.js 18, Vite, JavaScript, HTML5, CSS3, Bootstrap 5, Bootstrap Icons, Axios, React Router v6 |
| **Testing** | JUnit 5, Mockito, Spring Boot Test, MockMvc, H2 (test profile) |
| **API Docs** | Swagger / OpenAPI (`springdoc-openapi-starter-webmvc-ui`) |
| **DevOps** | Docker, Docker Compose, Nginx, Git & GitHub |

---

## 5. System Architecture

```text
React.js (Vite + Bootstrap 5 + Axios + React Router + STOMP)
   │  REST API (JSON + Bearer JWT) & WebSocket (STOMP)
   ▼
Spring Boot 3.x (Java 21)
   ├─ Spring Security (JwtAuthenticationFilter + @PreAuthorize + ChannelInterceptor)
   ├─ REST Controllers (/api/** + Swagger/OpenAPI)
   ├─ Service Layer (@Transactional, Workflow/Dependency DAG, @Async Mail, WebSocket Push)
   └─ Spring Data JPA Repositories (Hibernate)
   │
   ▼
MySQL 8 Database (11 normalized tables managed by Flyway)
```

Detailed architecture and design documents are available in [`docs/`](./docs):
- [Requirements Analysis](./docs/requirements.md)
- [System Architecture](./docs/architecture.md)
- [Database Design & ER Diagram](./docs/database-design.md)
- [Role & Permission Matrix](./docs/role-permissions.md)
- [Task Workflow & API Design](./docs/api-design.md)

---

## 6. Key Features

- **JWT Authentication & RBAC:** BCrypt password hashing, stateless JWT access tokens, protected routes, and method/service-level authorization.
- **User Management (`ADMIN`):** Create/edit employees, assign roles, filter by role/department, and activate/deactivate accounts.
- **Project & Team Management:** Create/edit/delete projects, assign managers, manage `project_members`, and track live completion progress `(Completed / Total) × 100`.
- **Task Management & Drag-and-Drop Kanban Board:** Four-column Kanban (`TO_DO`, `IN_PROGRESS`, `IN_REVIEW`, `COMPLETED`) backed by real MySQL updates, plus search, priority, assignee, and overdue filters.
- **Task Dependency Enforcement:** DFS circular-dependency prevention and completion blocking when prerequisite tasks are incomplete.
- **Collaboration & Audit Trail:** Task comments, secure multipart file upload/download (extension allowlist, 10MB limit, UUID filenames, path-traversal protection), and chronological `activity_logs`.
- **Notifications & Time Tracking:** In-app persisted notifications, WebSocket STOMP live delivery, optional `@Async` Spring Boot Mail alerts, and validated work-hour logging.
- **Role-Specific Dashboards & Analytics:** Separate dashboards for `ADMIN`, `PROJECT_MANAGER`, and `EMPLOYEE` with task distribution, overdue counts, employee workload, and time reports.

---

## 7. Role-Based Permissions

| Capability | ADMIN | PROJECT_MANAGER | EMPLOYEE |
|---|---|---|---|
| Manage Users & Roles | ✅ | ❌ | ❌ |
| Create / Edit / Delete Projects | ✅ | ✅ *(own managed)* | ❌ |
| Manage Project Team Members | ✅ | ✅ *(own managed)* | ❌ |
| Create / Assign Tasks & Dependencies | ✅ | ✅ *(own managed)* | ❌ |
| Move Task (`TO_DO → IN_PROGRESS → IN_REVIEW`) | ✅ | ✅ *(own managed)* | ✅ *(assigned tasks)* |
| Approve Task (`IN_REVIEW → COMPLETED`) | ✅ | ✅ *(own managed)* | ❌ |
| Comments, Attachments & Time Logging | ✅ | ✅ | ✅ *(accessible tasks)* |
| Organization / Project / Personal Analytics | Org + All | Project + Personal | Personal |

---

## 8. Database Design

Managed via Flyway ([`V1__init_schema.sql`](./src/main/resources/db/migration/V1__init_schema.sql) & [`V2__seed_roles.sql`](./src/main/resources/db/migration/V2__seed_roles.sql)):
1. `roles`
2. `users`
3. `projects`
4. `project_members`
5. `tasks`
6. `task_dependencies`
7. `comments`
8. `attachments`
9. `notifications`
10. `time_entries`
11. `activity_logs`

---

## 9. Project Structure

```text
project-management/
├── pom.xml
├── Dockerfile
├── docker-compose.yml
├── .env.example
├── docs/
├── src/
│   ├── main/java/com/projectmanagement/
│   │   ├── config/
│   │   ├── controller/
│   │   ├── dto/
│   │   ├── entity/
│   │   ├── exception/
│   │   ├── notification/
│   │   ├── repository/
│   │   ├── security/
│   │   ├── service/
│   │   └── websocket/
│   ├── main/resources/
│   │   ├── application.properties
│   │   └── db/migration/
│   └── test/java/com/projectmanagement/
└── frontend/
    ├── Dockerfile
    ├── nginx.conf
    ├── package.json
    └── src/
        ├── components/
        ├── context/
        ├── layouts/
        ├── pages/
        ├── services/
        ├── styles/
        └── utils/
```

---

## 10. Installation & Local Setup

### Prerequisites
- Java 21 (JDK 21)
- MySQL 8.0
- Node.js 20+ & npm

### 11. Database Configuration
Create a `.env` file from `.env.example` (never commit `.env`), or pass environment variables directly. Spring Boot automatically creates `project_management_db` on startup (`createDatabaseIfNotExist=true`) and runs Flyway migrations.

### 12. Backend Execution
```powershell
cd "d:\project management"
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21.0.12.1"
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "your_mysql_password"
.\mvnw.cmd spring-boot:run
```

### 13. Frontend Execution
```powershell
cd "d:\project management\frontend"
npm install
npm run dev
```
Open `http://localhost:5173`.

### Seeded Demo Accounts
| Role | Email | Password |
|---|---|---|
| **ADMIN** | `admin@pm.local` | `Admin@123` |
| **PROJECT_MANAGER** | `pm@pm.local` | `Manager@123` |
| **EMPLOYEE** | `employee@pm.local` | `Employee@123` |

---

## 14. API Documentation (Swagger / OpenAPI)

Once the backend is running, access interactive API docs at:
- **Swagger UI:** `http://localhost:8080/swagger-ui.html`
- **OpenAPI JSON:** `http://localhost:8080/v3/api-docs`

---

## 15. Testing Instructions

Run all JUnit 5, Mockito, and Spring Boot MockMvc integration tests:
```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21.0.12.1"
.\mvnw.cmd test
```

Build the frontend production bundle:
```powershell
cd frontend
npm run build
```

---

## 16. Docker Instructions

Run the entire stack (MySQL 8 + Spring Boot Backend + React/Nginx Frontend) with Docker Compose:
```bash
cp .env.example .env
# Edit .env with your desired DB_PASSWORD and JWT_SECRET
docker compose up --build -d
```
- **Frontend:** `http://localhost:3000`
- **Backend API / Swagger:** `http://localhost:8080/swagger-ui.html`

---

## 17. Screenshots

*(Add screenshots of Login, Admin/PM/Employee Dashboards, Kanban Board, Project Details, and Time Tracking here after capturing from `http://localhost:5173`.)*

---

## 18. Limitations

- **SMTP Email Delivery:** Disabled by default (`APP_MAIL_ENABLED=false`) so the app runs locally without external email credentials. Set `APP_MAIL_ENABLED=true`, `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, and `MAIL_PASSWORD` to enable real SMTP delivery.
- **Attachment Storage:** Stored on local server disk (`APP_UPLOAD_DIR=./uploads`); in multi-instance cloud deployments, replace with object storage (e.g., S3).

---

## 19. Future Enhancements

- Scheduled deadline reminder cron job (`@Scheduled`) for upcoming/overdue task emails.
- Refresh-token rotation and password reset via email.
- Exportable PDF/CSV project & time reports.
- Gantt chart timeline visualization for task dependencies.
