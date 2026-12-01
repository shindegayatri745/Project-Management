# System Architecture & Project Structure

## 1. Layered Architecture

```text
+-----------------------------------------------------------------------+
|                        React.js Frontend (Vite)                       |
|      React Router | Bootstrap 5 | Axios (JWT Interceptor) | STOMP     |
+-----------------------------------+-----------------------------------+
                                    |
                    REST API (HTTPS / JSON)  &  WebSocket (STOMP)
                                    |
+-----------------------------------v-----------------------------------+
|                     Spring Boot 3.x Backend (Java 21)                 |
|  Spring Security (JWT Filter + @PreAuthorize)                         |
|    -> Controllers (REST + Swagger/OpenAPI)                            |
|    -> Services (@Transactional, Business Rules, @Async Mail, STOMP)   |
|    -> Repositories (Spring Data JPA / Hibernate)                      |
+-----------------------------------+-----------------------------------+
                                    |
                             MySQL 8 Database
```

```mermaid
flowchart TB
    UI["React + Vite + Bootstrap 5"] -->|"Axios + Bearer JWT"| SEC["Spring Security + JWT Filter"]
    UI <-->|"STOMP WebSocket"| WS["WebSocket Broker"]
    SEC --> CTRL["REST Controllers"]
    CTRL --> SVC["Service Layer (@Transactional)"]
    SVC --> REPO["Spring Data JPA Repositories"]
    REPO --> DB[("MySQL 8")]
    SVC --> NOTIF["Notification & Activity Service"]
    NOTIF --> WS
    NOTIF --> MAIL["Spring Boot Mail (@Async)"]
```

---

## 2. Project Structure

```text
project-management/
├── pom.xml
├── Dockerfile
├── docker-compose.yml
├── .env.example
├── .gitignore
├── README.md
├── docs/
├── src/
│   ├── main/
│   │   ├── java/com/projectmanagement/
│   │   │   ├── config/
│   │   │   ├── controller/
│   │   │   ├── service/
│   │   │   ├── repository/
│   │   │   ├── entity/
│   │   │   ├── dto/
│   │   │   ├── security/
│   │   │   ├── exception/
│   │   │   ├── notification/
│   │   │   ├── websocket/
│   │   │   └── util/
│   │   └── resources/
│   │       ├── application.properties
│   │       ├── db/migration/
│   │       └── static/
│   └── test/java/com/projectmanagement/
└── frontend/
    ├── package.json
    └── src/
        ├── components/
        ├── pages/
        ├── layouts/
        ├── services/
        ├── hooks/
        ├── context/
        ├── utils/
        ├── assets/
        └── styles/
```
