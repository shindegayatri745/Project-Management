# Role and Permission Matrix

Permissions are enforced at **two levels**:
1. **Endpoint/Role Level:** Spring Security `@PreAuthorize` checks the authenticated user's role (`ADMIN`, `PROJECT_MANAGER`, `EMPLOYEE`).
2. **Service Ownership Level:** Service methods verify that a `PROJECT_MANAGER` owns/manages the project and an `EMPLOYEE` is assigned to the project/task.

| Module / Feature | Action | ADMIN | PROJECT_MANAGER | EMPLOYEE |
|---|---|---|---|---|
| **User Management** | Create / Edit / Activate / Deactivate users | ✅ Yes | ❌ No | ❌ No |
| | View / Search users | ✅ Yes | ✅ Yes *(for team assignment)* | ❌ No *(teammates only)* |
| **Project Management** | Create project | ✅ Yes | ✅ Yes | ❌ No |
| | View all projects | ✅ Yes | ❌ No *(managed/assigned)* | ❌ No *(assigned only)* |
| | Edit / Delete / Archive project | ✅ Yes | ✅ Yes *(own managed)* | ❌ No |
| | Add / Remove project members | ✅ Yes | ✅ Yes *(own managed)* | ❌ No |
| **Task Management** | Create / Edit / Delete / Assign tasks | ✅ Yes | ✅ Yes *(own managed)* | ❌ No |
| | Manage task dependencies | ✅ Yes | ✅ Yes *(own managed)* | ❌ No |
| | Update task status (`TO_DO → IN_PROGRESS → IN_REVIEW`) | ✅ Yes | ✅ Yes *(own managed)* | ✅ Yes *(assigned tasks)* |
| | Approve task (`IN_REVIEW → COMPLETED`) | ✅ Yes | ✅ Yes *(own managed)* | ❌ No |
| **Collaboration** | Add / View comments on accessible tasks | ✅ Yes | ✅ Yes | ✅ Yes |
| | Upload / Download attachments on accessible tasks | ✅ Yes | ✅ Yes | ✅ Yes |
| | View project activity history | ✅ Yes | ✅ Yes *(own managed)* | ✅ Yes *(assigned)* |
| **Notifications** | View & mark own notifications as read | ✅ Yes | ✅ Yes | ✅ Yes |
| **Time Tracking** | Log work hours on assigned tasks | ✅ Yes | ✅ Yes *(own projects)* | ✅ Yes *(assigned tasks)* |
| | View other employees' time reports | ✅ Yes | ✅ Yes *(own projects)* | ❌ No *(own only)* |
| **Analytics** | Organization-wide analytics | ✅ Yes | ❌ No | ❌ No |
| | Project-level analytics & workload | ✅ Yes | ✅ Yes *(own managed)* | ❌ No |
| | Personal workload & hours summary | ✅ Yes | ✅ Yes | ✅ Yes |
