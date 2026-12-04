# Stride Fitness Web

Stride is the Spring Boot full-stack version of the Personal Fitness OOP assignment. It keeps the original Java fitness domain as the calculation source and serves the responsive HTML/CSS/vanilla JavaScript UI and REST API from one application.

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

Profile and workout data are stored in the local H2 database (`stride-db.mv.db`) and retained between application restarts.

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

The calorie formula is provided by each assignment exercise class. BMI and BMR use the formulas in `Profile`; no duplicate formula implementation is maintained in JavaScript.
