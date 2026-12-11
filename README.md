# DevConnect API (Spring Boot Lab 01)

**Group:** Group A (`github.com/ayushsharmasst/DevConnect-2` starter)

Completed Spring Boot REST API for the **Developer** and **Project** modules backed by PostgreSQL and Spring Data JPA, using dedicated Request/Response DTOs at every controller boundary.

---

## 1. Setup & Database Instructions

### Prerequisites
- Java 17+ (tested on OpenJDK 25)
- PostgreSQL running locally on port `5432`

### Create Database & User
```sql
CREATE ROLE devconnect_a WITH LOGIN PASSWORD '<your-local-password>';
CREATE DATABASE devconnecta OWNER devconnect_a;
GRANT ALL PRIVILEGES ON DATABASE devconnecta TO devconnect_a;
```

### Configure Credentials Safely (No Secrets Committed)
`src/main/resources/application.properties` reads connection settings from environment variables or an untracked `src/main/resources/application-local.properties` file (ignored via `.gitignore`).

Option A — Environment variables:
```bash
export DB_URL=jdbc:postgresql://localhost:5432/devconnecta
export DB_USERNAME=devconnect_a
export DB_PASSWORD=<your-local-password>
./mvnw spring-boot:run
```

Option B — Untracked `src/main/resources/application-local.properties`:
```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/devconnecta
spring.datasource.username=devconnect_a
spring.datasource.password=<your-local-password>
```

### Seeded Skills
On startup, `SkillDataSeeder` populates 10 default skills if the `skills` table is empty (`1: Java`, `2: Spring Boot`, `3: PostgreSQL`, `4: React`, `5: TypeScript`, `6: Python`, `7: Docker`, `8: Kubernetes`, `9: Node.js`, `10: GraphQL`), allowing `skillIds` / `techStackIds` to be referenced immediately.

---

## 2. Endpoint Reference

### Developer Module (`/api/v1/developers`)
| Method | Path | Description | Success Status | Error Statuses |
|---|---|---|---|---|
| `GET` | `/api/v1/developers` | List all developers | `200 OK` | — |
| `GET` | `/api/v1/developers/{id}` | Retrieve developer by ID | `200 OK` | `404 Not Found` |
| `GET` | `/api/v1/developers/search?skill=...&name=...&count=10` | Case-insensitive skill search (optional `name` filter & `count` limit) | `200 OK` | `400 Bad Request` (blank `skill`) |
| `POST` | `/api/v1/developers` | Create a new developer | `201 Created` | `400 Bad Request`, `404 Not Found` (unknown skill ID), `409 Conflict` (duplicate email/phone) |
| `PUT` | `/api/v1/developers/{id}` | Full replacement of developer | `200 OK` | `400 Bad Request`, `404 Not Found`, `409 Conflict` |
| `PATCH` | `/api/v1/developers/{id}` | Partial update of developer | `200 OK` | `400 Bad Request`, `404 Not Found`, `409 Conflict` |

### Project Module (`/api/v1/projects`)
| Method | Path | Description | Success Status | Error Statuses |
|---|---|---|---|---|
| `GET` | `/api/v1/projects` | List all projects | `200 OK` | — |
| `GET` | `/api/v1/projects/{id}` | Retrieve project by ID | `200 OK` | `404 Not Found` |
| `GET` | `/api/v1/projects/search?skill=...` | Case-insensitive tech-stack skill search | `200 OK` | `400 Bad Request` (blank `skill`) |
| `GET` | `/api/v1/projects/developers/{id}` | Retrieve projects owned by or enrolling developer `{id}` | `200 OK` | `404 Not Found` (unknown developer ID) |
| `POST` | `/api/v1/projects` | Create a new project | `201 Created` | `400 Bad Request`, `404 Not Found` (unknown owner/member/skill), `409 Conflict` (duplicate title for owner or duplicate member) |
| `PUT` | `/api/v1/projects/{id}` | Full replacement of project | `200 OK` | `400 Bad Request`, `404 Not Found`, `409 Conflict` |
| `PATCH` | `/api/v1/projects/{id}` | Partial update of project | `200 OK` | `400 Bad Request`, `404 Not Found`, `409 Conflict` |

---

## 3. DTO Contracts & Null-Handling Policy

### Developer DTOs
- **`CreateDeveloperRequestDTO` / `UpdateDeveloperRequestDTO`**:
  - Fields: `name` (required), `email` (required, unique), `phoneNumber` (required E.164, unique), `bio` (required), `githubUrl` (optional URL), `linkedInUrl` (optional URL), `yearsOfExperience` (required, 0–60), `skillIds` (optional `List<Long>`).
  - For `PUT`, omitted optional fields (`githubUrl`, `linkedInUrl`, `skillIds`) reset to `null` / empty. Server-managed `developerId`, `createdAt`, and `updatedAt` are preserved/managed automatically.
- **`PatchDeveloperRequestDTO`**:
  - All fields optional.
  - **Null-handling policy:** Both omitted fields and explicit `null` JSON values leave the existing stored field value unchanged. Non-null fields overwrite the stored value (passing `skillIds: []` clears assigned skills; non-null `name`/`email`/`phoneNumber`/`bio` cannot be blank).
- **`DeveloperResponseDTO`**:
  - Fields: `id`, `name`, `email`, `bio`, `yearsOfExperience`, `githubUrl`, `linkedinUrl`, `skills` (`List<String>`), `activeProjectCount` (`int`), `createdAt`, `updatedAt`. `phoneNumber` is intentionally omitted from responses.

### Project DTOs
- **`CreateProjectRequestDTO` / `UpdateProjectRequestDTO`**:
  - Fields: `projectTitle` (required), `description` (required), `ownerId` (required `Long`), `githubUrl` (optional URL), `techStackIds` (optional `List<Long>`), `members` (optional `List<{developerId, role}>`, where `role` is `OWNER | ADMIN | MENTOR | CONTRIBUTOR`).
  - For `PUT`, omitted optional fields (`githubUrl`, `techStackIds`, `members`) reset to `null` / empty. Server-managed `projectId` and `createdAt` remain preserved.
- **`PatchProjectRequestDTO`**:
  - All fields optional.
  - **Null-handling policy:** Both omitted fields and explicit `null` JSON values leave the existing stored value unchanged. Non-null fields overwrite the stored value (passing `[]` for `techStackIds` or `members` clears that collection).
- **`ProjectResponseDTO`**:
  - Fields: `id`, `projectTitle`, `description`, `githubUrl`, `owner` (`DeveloperSummaryDTO`: `{id, name, email}`), `techStack` (`List<String>`), `members` (`List<{developerId, developerName, role, joinedAt}>`), `createdAt`.

---

## 4. Verification & Checks Performed
- **Postman Collection:** Included at [`postman/DevConnect_API.postman_collection.json`](postman/DevConnect_API.postman_collection.json).
- **Automated Integration Tests (`./mvnw test`):** Verified Developer and Project create, retrieve, list, `PUT` replacement, `PATCH` partial update (omitted & explicit `null` preservation), case-insensitive matching/nonmatching skill search, projects-by-developer lookup (ownership + membership without duplicates), `404 Not Found` on missing IDs, and `409 Conflict` on duplicate email/project title.
- **Live Server & Restart Persistence:** Verified all endpoints against local PostgreSQL (`devconnecta`), restarted the Spring Boot application, and confirmed persisted Developer and Project records survived the restart with clean DTO JSON (no recursive entity graphs).
- **Incomplete Work:** None — all required Developer and Project operations are implemented end to end.
