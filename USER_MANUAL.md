# ProManage User Manual

## Overview

ProManage is a Spring Boot-based issue and project management backend service with tenant-aware authentication, role-based access control, project membership, issue tracking, file attachments, notifications, and administrative tenant management.

This manual covers how to run the service, configure it, and use the available REST APIs.

---

## Quick Start

### Prerequisites
- Java 21
- Maven 3.9+ or the wrapper scripts in the project
- PostgreSQL database
- Kafka broker (if using async notification/event features)
- Redis (optional, for caching)

### Run locally

From the project root:

```bash
./mvnw spring-boot:run
```

On Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

The service starts on `http://localhost:8080` by default.

### API documentation

OpenAPI / Swagger UI is available at:

- `http://localhost:8080/api-docs`
- `http://localhost:8080/swagger-ui.html`

---

## Configuration

The primary configuration file is `src/main/resources/application.yml`.

Key configuration sections:

- `spring.datasource` — PostgreSQL connection settings
- `spring.kafka` — Kafka bootstrap servers and serializers
- `app.jwt` — JWT signing secret and expiration settings
- `app.minio` — MinIO / S3-compatible storage settings for attachments
- `app.rate-limiting` — rate limiting behavior

> Note: The default `app.jwt.secret` in `application.yml` is for local development only. Replace it with a secure secret in production.

---

## Authentication

### Endpoints

| Endpoint | Method | Description |
|---|---|---|
| `/api/v1/auth/register` | POST | Register a new user in an existing tenant |
| `/api/v1/auth/login` | POST | Authenticate and receive JWT access token |
| `/api/v1/auth/refresh` | POST | Refresh access token using a refresh token |
| `/api/v1/auth/logout` | POST | Revoke a refresh token |
| `/api/v1/auth/logout-all` | POST | Revoke all sessions for the current user |

### Register request body

```json
{
  "tenantSlug": "tenant-example",
  "email": "user@example.com",
  "username": "username",
  "password": "SecurePass123!",
  "fullName": "User Name"
}
```

### Login request body

```json
{
  "tenantSlug": "tenant-example",
  "emailOrUsername": "user@example.com",
  "password": "SecurePass123!"
}
```

### Refresh token request body

```json
{
  "refreshToken": "<refresh-token>"
}
```

### Authenticated requests

Authenticated endpoints require the header:

```http
Authorization: Bearer <access-token>
```

---

## Users

### Endpoints

| Endpoint | Method | Description |
|---|---|---|
| `/api/v1/users/me` | GET | Get current user profile |
| `/api/v1/users/{id}` | GET | Get user profile by ID |
| `/api/v1/users` | GET | List users within current tenant |

These endpoints require authentication.

---

## Projects

### Endpoints

| Endpoint | Method | Description |
|---|---|---|
| `/api/v1/projects` | POST | Create a new project |
| `/api/v1/projects` | GET | List projects |
| `/api/v1/projects/{id}` | GET | Get project details |
| `/api/v1/projects/{id}` | PUT | Update project details |
| `/api/v1/projects/{id}` | DELETE | Archive a project |
| `/api/v1/projects/{id}/members` | POST | Add a project member |
| `/api/v1/projects/{id}/members/{userId}` | DELETE | Remove a project member |

### Create project request body

```json
{
  "key": "PROJ",
  "name": "Project Name",
  "description": "Description of the project",
  "visibility": "PUBLIC",
  "defaultAssigneeId": "<uuid>"
}
```

### Update project request body

Fields are optional and only supported fields need to be provided.

```json
{
  "name": "Updated Project Name",
  "description": "Updated description",
  "visibility": "PRIVATE",
  "defaultAssigneeId": "<uuid>"
}
```

### Add project member request body

```json
{
  "userId": "<uuid>",
  "role": "MEMBER"
}
```

---

## Issues

### Endpoints

| Endpoint | Method | Description |
|---|---|---|
| `/api/v1/issues` | POST | Create a new issue |
| `/api/v1/issues/key/{key}` | GET | Get issue by issue key |
| `/api/v1/issues/{id}` | GET | Get issue by ID |
| `/api/v1/issues` | GET | List issues for a project |
| `/api/v1/issues/{id}` | PUT | Update an issue |
| `/api/v1/issues/{id}/transitions` | POST | Change issue status |
| `/api/v1/issues/{id}` | DELETE | Archive (soft-delete) an issue |
| `/api/v1/issues/search` | GET | Full-text search issues |

### Create issue request body

```json
{
  "projectId": "<uuid>",
  "title": "Issue title",
  "description": "Detailed description",
  "type": "BUG",
  "priority": "MEDIUM",
  "assigneeId": "<uuid>",
  "parentId": "<uuid>",
  "epicId": "<uuid>",
  "statusId": "<uuid>",
  "storyPoints": 3,
  "dueDate": "2026-05-01",
  "startDate": "2026-04-16",
  "labelIds": ["<uuid>"]
}
```

### Update issue request body

Fields are optional; include only values to change.

```json
{
  "title": "New title",
  "description": "Updated description",
  "type": "TASK",
  "priority": "HIGH",
  "assigneeId": "<uuid>",
  "storyPoints": 5,
  "environment": "Production",
  "resolution": "Fixed",
  "labelIds": ["<uuid>"]
}
```

### Transition issue request body

```json
{
  "statusId": "<uuid>",
  "comment": "Optional transition comment"
}
```

---

## Notifications

### Endpoints

| Endpoint | Method | Description |
|---|---|---|
| `/api/v1/notifications` | GET | List notifications |
| `/api/v1/notifications/mark-read` | POST | Mark all notifications as read |
| `/api/v1/notifications/unread-count` | GET | Get count of unread notifications |

### Query parameters for listing

- `page` — page number (default `0`)
- `size` — page size (default `20`)
- `unreadOnly` — `true` or `false` to filter unread notifications only

---

## Attachments

### Endpoints

| Endpoint | Method | Description |
|---|---|---|
| `/api/v1/issues/{issueId}/attachments` | POST | Upload attachment to an issue |
| `/api/v1/issues/{issueId}/attachments` | GET | List issue attachments |
| `/api/v1/attachments/{id}/download-url` | GET | Receive a pre-signed download URL |
| `/api/v1/attachments/{id}` | DELETE | Delete an attachment |

### Upload

Use `multipart/form-data` with field name `file`.

---

## Administration

### Endpoints

| Endpoint | Method | Description |
|---|---|---|
| `/api/v1/admin/tenants` | GET | List tenants |
| `/api/v1/admin/tenants` | POST | Create tenant |
| `/api/v1/admin/tenants/{id}/deactivate` | PATCH | Deactivate tenant |
| `/api/v1/admin/users/{id}/roles` | PATCH | Update user roles |

### Notes
- Admin endpoints require the user to have `SUPERADMIN` role.
- Tenant creation requires a unique `slug` and a `name`.

---

## Roles and Permissions

The system supports tenant-based roles and permissions. Example permissions visible in the code include:
- `project:create`
- `project:manage`
- `project:admin`

Superadmin users may access `/api/v1/admin/**`.

---

## Multi-Tenancy

ProManage stores data per tenant and uses tenant context for authorization. The current tenant is derived from the authenticated user’s JWT.

---

## Troubleshooting

### Common issues

- `401 Unauthorized` on protected endpoints: verify the `Authorization` header contains a valid bearer token.
- `400 Bad Request` on create/update requests: confirm JSON payload fields meet validation rules.
- `500 Internal Server Error`: check application logs for missing required configuration such as database, Kafka, MinIO, or JWT secret.

### Local development

- Swagger is the best way to inspect API contracts and sample request formats.
- Use `spring.profiles.active` in `application.yml` to select profiles for dev/test/prod.

---

## Notes for Developers

- Kafka topics are defined in `src/main/java/com/promanage/config/kafka/KafkaConfig.java`.
- Authentication is handled by JWT in `src/main/java/com/promanage/filter/JwtAuthFilter.java`.
- Tenant context is managed in `src/main/java/com/promanage/config/tenant/TenantFilter.java`.
- REST controllers are located under `src/main/java/com/promanage/controller`.

---

## File Locations

- `src/main/java/com/promanage/controller` — REST API controllers
- `src/main/java/com/promanage/dto/request` — incoming request payload definitions
- `src/main/java/com/promanage/dto/response` — API response objects
- `src/main/resources/application.yml` — main application configuration

---

## Contact

For questions about deployment or configuration, review the source files and contact the project maintainer.
