# Stride Fitness Web

Stride is the Spring Boot full-stack version of the Personal Fitness OOP assignment. It keeps the original Java fitness domain as the calculation source and serves the responsive HTML/CSS/vanilla JavaScript UI and REST API from one application.

The repository-root `css/` directory is the shared source for the base, responsive, and authentication styles. Maven includes those files in the Spring Boot static resources at build time; `static/css/spring.css` and `static/css/admin.css` contain only Spring-specific styles.

## Run

Requirements: JDK 17+ and Maven 3.8+.

From this directory:

```powershell
mvn spring-boot:run
```

Open [http://localhost:8080](http://localhost:8080). To run the tests:

```powershell
mvn test
```

Create an account from the sign-in screen. Accounts are authenticated with BCrypt-hashed passwords; profile and workout records are scoped to the signed-in account. Local data is stored in the ignored H2 file `stride-db-auth.mv.db`. The previous unscoped H2 database is left untouched.

## Admin access

The `/admin` page and all `/api/admin/**` routes require a database-backed `ADMIN` role. Public registration always creates a `USER`. Account status and role are checked by Spring Security against the database for protected requests, and account status changes are written to `admin_audit`.

To create the first administrator on a new database, set both environment variables for one application startup:

```text
STRIDE_ADMIN_BOOTSTRAP_EMAIL=<administrator-email>
STRIDE_ADMIN_BOOTSTRAP_PASSWORD=<strong-password>
```

The bootstrap password must be at least 12 characters and no more than 72 UTF-8 bytes. The bootstrap process creates an administrator only if one does not already exist. It will fail rather than promote an existing regular account that uses the configured email. Remove the bootstrap password from the deployment environment after the initial administrator has been created; never commit credentials.

The dashboard reports aggregate database statistics, searchable and paginated account records, account status, registration and last-login dates, workout counts, and administrative audit entries. It does not expose passwords, profile health data, or fitness details in the general user list.

## Production deployment

The repository-root `Dockerfile` builds a Java container for this Spring application. The current Vercel site publishes the repository-root static frontend; it does not run this Spring Boot backend. Deploy the Java container to a compatible Java/container host separately, and do not point the live Vercel site at it without configuring the frontend/API architecture and approving the deployment. Production requires an external PostgreSQL database; the container filesystem is not used for persistent user data. Set these environment variables on the backend host:

```text
SPRING_DATASOURCE_URL=jdbc:postgresql://<host>:5432/<database>?sslmode=require
SPRING_DATASOURCE_USERNAME=<database-user>
SPRING_DATASOURCE_PASSWORD=<database-password>
```

The `prod` profile enables Flyway migrations from `src/main/resources/db/migration`, validates the resulting schema with Hibernate, stores HTTP sessions in PostgreSQL for multi-instance deployments, and marks session and CSRF cookies as secure. Use the provider's pooled PostgreSQL connection URL when available. Never commit database credentials. Do not deploy the production container before the database and administrator bootstrap are configured.

## How the existing Java model is reused

The original assignment is preserved at `..\..\011_estifanos821_P3`; none of its source files are changed. Its Java files are copied into `src/main/java/com/stride/fitness/domain` with only a package declaration added so Spring's named packages can use them.

- `Fitness` is the exercise contract. `Aerobic`, `Anaerobic`, `Flexibility`, and `Endurance` remain the category hierarchy.
- The exercise classes supply their original `Muscle[]` targets and `calorieLoss(...)` MET calculations. Swimming's `SwimmingType` options are exposed separately in the library.
- `Gender`, `Intensity`, and `Muscle` are used directly by the backend.
- `Profile.calcBMI()` and `Profile.dailyCalorieIntake()` calculate the displayed BMI and BMR.
- `DailyExercise` provides the original muscle-match filtering used by `GET /api/exercises`.
- `WeeklyExercise.getWeeklyExercises(...)` creates generated plans, and `targetedCalorieLoss(...)` supplies the weight-loss estimate endpoint.

`FitnessService` adapts these types to persisted profile/workout records and API response objects. The browser does not implement fitness formulas: it reads the computed profile metrics and calories from the Java API.

## REST API

| Method | Endpoint | Purpose |
| --- | --- | --- |
| `GET` | `/api/dashboard` | Profile estimates, today's activity, weekly plan and totals |
| `GET`, `PUT`, `DELETE` | `/api/profile` | Read, save or reset the sample profile |
| `GET` | `/api/exercises` | Exercise library; optional `category`, `muscle`, `match=all`, and `q` filters |
| `GET`, `POST` | `/api/daily` | Read or add today's exercise entries |
| `DELETE` | `/api/daily/{id}` | Remove an entry from today's workout |
| `GET` | `/api/weekly` | Read seven-day plan and calorie totals |
| `PUT` | `/api/weekly/{day}` | Add an exercise to a weekday |
| `DELETE` | `/api/weekly/{day}/{id}` | Remove a planned exercise |
| `POST` | `/api/weekly/generate` | Generate a plan using `WeeklyExercise` |
| `POST` | `/api/weekly/weight-loss` | Calculate the assignment's target-weight calorie estimate |
| `GET` | `/api/auth/csrf` | Issue a CSRF token for browser requests |
| `POST` | `/api/auth/register` | Register a private account (passwords must be at least 12 characters) |
| `POST` | `/api/auth/login` | Start a secure server-side session |
| `GET` | `/api/auth/me` | Return the current account |
| `POST` | `/api/auth/logout` | End the current session |
| `GET` | `/api/admin/overview` | Database-backed aggregate statistics and charts |
| `GET` | `/api/admin/users` | Searchable, filterable, paginated account list |
| `GET` | `/api/admin/users/{id}` | Permitted account details without health data |
| `PATCH` | `/api/admin/users/{id}/status` | Suspend or reactivate an account; records an audit event |
| `GET` | `/api/admin/audit` | Paginated administrative audit records |

All profile, daily workout, and weekly planning endpoints require an authenticated session and CSRF tokens for mutations. Exercise catalog and health endpoints remain public. The calorie formula is provided by each assignment exercise class. BMI and BMR use the formulas in `Profile`; no duplicate formula implementation is maintained in JavaScript.
