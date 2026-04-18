# ProManage Backend Developer Manual

This guide is for developers working on the ProManage Spring Boot backend.

## Project Overview

The backend is a Spring Boot 3.3.2 application for multi-tenant project and issue management. It exposes REST APIs under `/api/v1`, secures most endpoints with JWT bearer tokens, stores data in PostgreSQL, and integrates with Redis, Kafka, and MinIO.

Core stack:

- Java 21
- Spring Boot 3.3.2
- Spring Web MVC
- Spring Security
- Spring Data JPA
- PostgreSQL
- Redis cache/rate limiting
- Kafka events
- MinIO attachments
- SpringDoc OpenAPI
- Maven Wrapper

Default local URL:

- API: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/api-docs`
- Health: `http://localhost:8080/actuator/health`

## Directory Layout

```text
ProManage/
  src/main/java/com/promanage/
    config/       Security, tenancy, cache, Kafka, MinIO, OpenAPI, seed data
    controller/   REST controllers
    dto/          Request and response DTOs
    entity/       JPA entities
    event/        Domain event payloads
    exception/    Business exceptions and global exception handler
    filter/       JWT auth and rate-limit servlet filters
    listener/     Event listeners
    repository/   Spring Data repositories and specifications
    service/      Service interfaces and implementations
    util/         JWT and mapper helpers
  src/main/resources/
    application.yml
    db/migration/
    templates/
  src/test/java/com/promanage/
    unit and integration tests
```

Important files:

- `PromanageApplication.java`: Spring Boot entry point.
- `config/security/SecurityConfig.java`: HTTP security, CORS, public endpoints, filter chain.
- `filter/JwtAuthFilter.java`: bearer token parsing and authorities.
- `config/tenant/TenantFilter.java`: tenant context setup after JWT auth.
- `exception/GlobalExceptionHandler.java`: error response mapping.
- `config/DataLoader.java`: dev seed data for tenant, users, roles, workflow, and sample project.
- `src/main/resources/application.yml`: local defaults and service configuration.
- `src/main/resources/db/migration`: Flyway migration scripts.

## Prerequisites

Install these before starting:

- JDK 21
- PostgreSQL
- Redis
- Kafka
- MinIO
- Docker, if you want Testcontainers integration tests to run instead of being skipped

The Maven Wrapper is included, so a separate Maven install is not required.

## Local Configuration

Default config lives in `src/main/resources/application.yml`.

Important defaults:

```text
spring.datasource.url=jdbc:postgresql://localhost:5432/promanage
DB_USER default=postgres
DB_PASS default=admin123
REDIS_HOST default=localhost
REDIS_PORT default=6379
KAFKA_SERVERS default=localhost:9092
MINIO_ENDPOINT default=http://localhost:9000
MINIO_ACCESS default=minioadmin
MINIO_SECRET default=minioadmin
MINIO_BUCKET default=attachments
JWT_SECRET default=ThisIsAVeryLongSecretKeyForJWTTokenGeneration123456
```

Recommended local environment variables:

```powershell
$env:DB_USER = "postgres"
$env:DB_PASS = "admin123"
$env:JWT_SECRET = "replace-with-a-long-local-secret"
$env:REDIS_HOST = "localhost"
$env:REDIS_PORT = "6379"
$env:KAFKA_SERVERS = "localhost:9092"
$env:MINIO_ENDPOINT = "http://localhost:9000"
$env:MINIO_ACCESS = "minioadmin"
$env:MINIO_SECRET = "minioadmin"
$env:MINIO_BUCKET = "attachments"
```

Do not commit production secrets. The checked-in defaults are for local development only.

## Database Setup

Create the local database:

```sql
CREATE DATABASE promanage;
```

The current config uses:

```yaml
spring:
  jpa:
    hibernate:
      ddl-auto: validate
  flyway:
    enabled: false
```

That means the schema must already exist and match the JPA mappings. The SQL migrations are in `src/main/resources/db/migration`. For a fresh database, run those migrations manually or enable Flyway for local setup.

Dev seed data runs in the `dev` profile through `DataLoader` if the tenant table is empty.

Seed credentials:

```text
Tenant: acme
Admin email: admin@acme.com
Admin password: Admin1234!
Developer email: dev@acme.com
Developer password: Dev1234!
```

## Running The Backend

Start normally:

```powershell
.\mvnw.cmd spring-boot:run
```

Run on a different port:

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--server.port=18080"
```

Build and test:

```powershell
.\mvnw.cmd test
```

Package:

```powershell
.\mvnw.cmd package
```

Run packaged jar:

```powershell
java -jar target\auth-0.0.1-SNAPSHOT.jar
```

## Profiles

Configured Maven profiles:

- `dev`: active by default
- `staging`
- `prod`

The `dev` profile enables seed data through `DataLoader`.

## API Modules

Controllers:

- `AuthController`: login, register, refresh, logout
- `UserController`: current user and tenant users
- `ProjectController`: projects and members
- `IssueController`: issues, search, workflow transitions
- `AttachmentController`: upload, list, download URL, delete
- `NotificationController`: notifications and unread count
- `AdminController`: tenant and system administration

Primary endpoint groups:

```text
/api/v1/auth
/api/v1/users
/api/v1/projects
/api/v1/issues
/api/v1/notifications
/api/v1/admin
/api/v1/issues/{issueId}/attachments
/api/v1/attachments
```

Use SpringDoc during development:

```text
http://localhost:8080/swagger-ui.html
```

## Authentication And Authorization

Public endpoints:

```text
/api/v1/auth/**
/actuator/health
/actuator/info
/api-docs/**
/swagger-ui/**
/swagger-ui.html
```

Everything else requires authentication unless explicitly configured otherwise.

JWT access tokens include:

- subject: user id
- `tenantId`
- `email`
- `role`
- `type=ACCESS`

`JwtAuthFilter` validates bearer tokens, creates an `AppUserPrincipal`, and attaches role/permission authorities. `TenantFilter` then copies the principal tenant id into `TenantContext` for tenant-scoped services.

When adding secured behavior:

- Use `@PreAuthorize` at controller or service boundary.
- Prefer explicit authorities like `project:create`, `issue:update`, or `admin:global`.
- Keep role checks such as `hasRole('SUPERADMIN')` only where true role-level access is needed.
- Make sure seed roles or default authority mapping include the permission needed by dev users.

## Multi-Tenancy

The app uses tenant isolation through `tenantId`.

Rules:

- Authenticated requests must have `TenantContext` set.
- Queries should include tenant filtering.
- Never fetch or mutate tenant-owned entities by id alone unless the method is intentionally global.
- Repository methods should prefer names like `findByIdAndTenantId`.

## Service Layer Pattern

Typical request flow:

```text
Controller -> Request DTO validation -> Service interface -> Service implementation -> Repository -> Entity -> Response DTO
```

Guidelines:

- Controllers handle HTTP concerns only.
- Services contain business rules and transaction boundaries.
- Repositories contain persistence queries.
- DTOs define API shape. Do not expose entities directly.
- Throw domain exceptions such as `ResourceNotFoundException`, `DuplicateResourceException`, or `BusinessException`.
- Let `GlobalExceptionHandler` format API errors.

## Persistence

Entities are under `entity`.

Important aggregates:

- `Tenant`
- `User`
- `Role`
- `Permission`
- `Project`
- `ProjectMember`
- `Issue`
- `Workflow`
- `WorkflowStatus`
- `WorkflowTransition`
- `Attachment`
- `Notification`
- `ActivityLog`

Repository conventions:

- Use tenant-aware query methods for user-facing data.
- Use `Pageable` for list endpoints.
- Keep native SQL limited to cases where JPA cannot express the query cleanly.
- Keep schema changes in `db/migration`.

## Pagination And Responses

List endpoints use `PagedResponse<T>` with:

- `content`
- `page`
- `size`
- `totalElements`
- `totalPages`
- `last`

Frontend expects `page` to be zero-based.

## Events And Async Work

Kafka is configured in `config/kafka/KafkaConfig.java`.

Event examples:

- Issue created/updated/transitioned events
- Notification events
- User registered email event

When adding events:

- Define a payload under `event`.
- Publish from the service after the state change.
- Add listener handling under `listener` if needed.
- Keep payloads stable and serializable.

## Attachments

Attachments are stored through MinIO and exposed through pre-signed download URLs.

Important routes:

```text
POST   /api/v1/issues/{issueId}/attachments
GET    /api/v1/issues/{issueId}/attachments
GET    /api/v1/attachments/{id}/download-url
DELETE /api/v1/attachments/{id}
```

The frontend sends multipart form data with field name `file`.

## Error Format

API errors are returned through the global handler. The frontend expects a JSON body that can include:

- `status`
- `error`
- `message`
- `path`
- `timestamp`
- `fieldErrors`

Keep validation messages user-readable. Avoid leaking internal exception details.

## Testing

Run backend tests:

```powershell
.\mvnw.cmd test
```

Current tests include:

- `AuthIntegrationTest`
- `IssueServiceTest`

Some integration tests use Testcontainers. Without Docker, those tests may be skipped.

Useful frontend live smoke test:

```powershell
cd D:\SpringBoot\ProManageFront\promanage
$env:API_BASE_URL = "http://localhost:8080"
node test-endpoints.js
```

## Frontend Contract Checklist

When adding or changing an endpoint, update the frontend API wrapper and verify:

- Method and path match exactly.
- Request JSON field names match backend DTO fields.
- Required fields match backend validation annotations.
- Enum values match backend enum names.
- Pagination response still uses `PagedResponse`.
- Auth and role requirements are known to the UI.

## Adding A New Feature

Recommended backend workflow:

1. Add or update entity and migration if persistence changes.
2. Add request/response DTOs.
3. Add repository query methods.
4. Add service interface method.
5. Implement business logic in service implementation.
6. Add controller endpoint.
7. Add validation annotations.
8. Add or update tests.
9. Confirm OpenAPI output.
10. Coordinate the frontend wrapper and Redux thunk.

## Common Troubleshooting

Backend fails to start with database validation error:

- Confirm PostgreSQL is running.
- Confirm database `promanage` exists.
- Confirm schema matches migrations.
- Check `ddl-auto: validate`.

Login works but secured actions return `403`:

- Check user role and authorities.
- Check `JwtAuthFilter` authority mapping.
- Check `@PreAuthorize` expressions.

Requests return tenant-related errors:

- Confirm the access token has a `tenantId`.
- Confirm `TenantFilter` runs after `JwtAuthFilter`.
- Confirm service methods use `TenantContext` or principal tenant id.

Redis or Kafka connection errors:

- Start local Redis/Kafka or adjust env vars.
- If the feature being tested does not need async behavior, isolate the failing integration.

File upload fails:

- Confirm MinIO is running.
- Confirm bucket exists or storage service creates it.
- Confirm multipart size limits in `application.yml`.

Tests are skipped:

- Docker is required for Testcontainers-based tests.
- Start Docker Desktop and rerun `.\mvnw.cmd test`.

## Coding Guidelines

- Keep controllers thin.
- Keep service methods transactional.
- Keep repository methods tenant-aware.
- Prefer DTOs over exposing entities.
- Use `UUID` for ids at API boundaries.
- Keep enum strings stable because the frontend sends enum names.
- Use `PagedResponse` for list endpoints.
- Keep public endpoint changes explicit in `SecurityConfig`.
- Do not commit secrets or local machine credentials.

