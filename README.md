# Student Management System (SMS)

Spring Boot REST API for a university backend: students, teachers, courses, enrollments, transcripts, GPA-style aggregates, Swagger documentation, PostgreSQL persistence, layered architecture (**Controller → Service → Repository**) and structured error handling (`@ControllerAdvice`).

Functional scope matches the course **final-project** checklist (multi-week assignment).

## Prerequisites

- **Java 21+**
- **Maven 3.9+**
- Running **PostgreSQL** instance (**in-memory repositories are intentionally not supported**).

## Configure database

Either set environment variables (recommended):

| Variable        | Meaning                    | Example     |
|----------------|----------------------------|-------------|
| `DB_HOST`       | Postgres host               | `localhost` |
| `DB_PORT`       | Port                        | `5432`       |
| `DB_NAME`       | Database name               | `sms`        |
| `DB_USER`       | User                        | `sms`        |
| `DB_PASSWORD`   | Password                    | `sms`        |

Or overrideSpring defaults straight in [`src/main/resources/application.yml`](src/main/resources/application.yml).

On first startup Hibernate runs `ddl-auto: update`, which creates/refreshes schema for entities.

### Quick Docker Postgres

```bash
docker run -d --name sms-pg -e POSTGRES_DB=sms -e POSTGRES_USER=sms -e POSTGRES_PASSWORD=sms -p 5432:5432 postgres:16-alpine
```

Then export the matching `DB_*` variables (localhost / 5432 / sms).

## Run

```bash
mvn spring-boot:run
```

Swagger UI:

- Interactive docs: **`http://localhost:8080/swagger-ui.html`**

## Main endpoints (prefix `/api`)

| Area        | Highlights |
|------------|-------------|
| Students   | CRUD `/api/students`, filters `?status=&year=`, search `/api/students/search?q=`, unpaid `/api/students/with-unpaid-courses`, transcript `/api/students/{id}/transcript`, optional query `academicYear`/`semester` |
| Teachers   | CRUD `/api/teachers` |
| Courses    | CRUD `/api/courses`, filters `teacherId`, `credits` |
| Enrollments | create `/api/enrollments`, PATCH grade & `paid` flag `/api/enrollments/{id}` |
| Reports    | Course mean grade `/api/reports/courses/{courseId}/average-grade`, pooled term metric `/api/reports/terms/weighted-average-grade`, top learners `/api/reports/students/top-by-gpa` |

## Tests

The integration suite uses **H2** scoped to **`test`** only (`pom.xml` `h2` test dependency + `src/test/resources/application.yml`).

```bash
mvn test
```

The project intentionally contains **≥ 8 automated tests**.

## Packaging layout

Recommended tree (as requested in the syllabus):

```
ua.university.sms
├── controller
├── service
├── repository
├── model.entity / model.dto
└── exception
```

## Notes & conventions

- **DTOs**: HTTP layer never exposes JPA entities directly.
- **Numerical GPA-style metrics**: grade is modeled as **`0 … 100`**. Aggregation helpers implement a **credit-weighted mean** wherever individual credit weights differ across rows.
- **Errors**: centralized JSON body via `@ControllerAdvice` → `404` for missing resources, `400` validation / logical conflicts, `409` database constraint clashes (e.g. deleting a referenced teacher).

## License / academic use

Produced as a coursework backend showcase; extend or adapt responsibly for your submissions.
