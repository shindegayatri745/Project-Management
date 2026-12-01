# Requirements Analysis — Project Management & Team Collaboration System

## 1. Project Overview

The **Project Management & Team Collaboration System** is an enterprise-level full-stack web application built with **Java 21, Spring Boot 3.x, MySQL 8, and React.js (Vite + Bootstrap 5)**. It enables organizations to manage employees, projects, team memberships, tasks, dependencies, Kanban workflows, collaboration (comments, attachments, activity history), notifications (in-app, WebSocket, email), time tracking, and analytics.

---

## 2. Business & Functional Requirements

| Module | Key Capabilities |
|---|---|
| **Authentication & Security** | User registration, login, logout, BCrypt password hashing, stateless JWT access tokens, role-based authorization (`ADMIN`, `PROJECT_MANAGER`, `EMPLOYEE`), protected routes. |
| **User Management** | `ADMIN` creates/edits employees, assigns roles, sets department & designation, activates/deactivates accounts, searches & filters by role/department. |
| **Project Management** | Create/edit/archive projects with priorities (`LOW`, `MEDIUM`, `HIGH`, `CRITICAL`) and statuses (`PLANNING`, `ACTIVE`, `ON_HOLD`, `COMPLETED`, `CANCELLED`), assign Project Managers, add/remove team members, track deadlines & progress. |
| **Task Management & Kanban** | Create/edit/assign tasks (`TO_DO`, `IN_PROGRESS`, `IN_REVIEW`, `COMPLETED`), set start/due dates, priority, estimated hours, filter/search (including overdue), and interactive drag-and-drop Kanban board. |
| **Task Dependencies** | Define prerequisite tasks, enforce DAG (no circular dependencies), and block completion (`COMPLETED`) when prerequisites are incomplete. |
| **Collaboration** | Task comments, secure file attachments (UUID server filenames, type/size validation, path-traversal protection), and chronological `activity_logs`. |
| **Notifications** | Persisted in-app notifications, unread count, mark read / mark all read, WebSocket real-time delivery, and optional `@Async` Spring Boot Mail alerts via env vars. |
| **Time Tracking** | Log work hours (`work_date`, `start_time`, `end_time`, `total_hours`, `description`), validate positive durations, view personal/project/employee reports. |
| **Dashboards & Analytics** | Role-specific dashboards for `ADMIN`, `PROJECT_MANAGER`, and `EMPLOYEE` backed by real database calculations (progress %, overdue tasks, distribution, workload, time reports). |

---

## 3. Module Dependencies

1. **Database Core & Flyway** → required by all JPA entities.
2. **Auth & Security (`User`, `Role`, JWT)** → required by all protected endpoints.
3. **User Management** → required for assigning Project Managers and team members.
4. **Project & Membership** → required before creating tasks.
5. **Task, Kanban & Dependencies** → required before comments, attachments, time entries, and task notifications.
6. **Collaboration, Notifications & Time Tracking** → feeds **Analytics & Dashboards**.
