# Stride — Personal Fitness Tracker

Stride is the Personal Fitness Tracker project. The original root HTML/CSS/JavaScript demo is preserved, and the current full-stack application is in `spring-app/`: Spring Boot serves its frontend and REST API while reusing the Java assignment's exercise and health calculations. See `spring-app/README.md` for local startup, account security, API details, and production database configuration.

The root-level HTML frontend remains an independent legacy demo and uses browser `localStorage`; it is not the latest connected user-facing application. The Spring Boot static frontend is the intended version for the live deployment.

## Features

- Responsive dashboard with sample and personal activity states
- Profile form with age, gender, height, and weight
- BMI and BMR estimates using the Project 3 formulas
- Searchable and filterable exercise library
- Daily workout builder with intensity and duration
- Seven-day weekly workout planner
- Estimated calorie calculations using MET values
- The original frontend remains available as a standalone `localStorage` demo
- Desktop sidebar and compact mobile navigation
- Friendly validation and empty states

## Technology

- HTML5
- Modern CSS3 with custom properties, Grid, and Flexbox
- Vanilla JavaScript
- Browser `localStorage`
- No build tools or runtime dependencies

## Run the original frontend locally

From the project directory, start any static HTTP server.

### Python

```bash
cd fitness-website
python -m http.server 8000
```

Open `http://localhost:8000`.

### VS Code

Open `fitness-website/index.html` with the Live Server extension, or use another static server.

## Project structure

```text
fitness-website/
├── index.html
├── css/
│   ├── style.css
│   └── responsive.css
├── js/
│   ├── app.js
│   ├── calculations.js
│   ├── data.js
│   └── storage.js
└── README.md
```

## Calculation notes

Calories burned use:

`MET × body weight (kg) × duration (minutes) / 60`

BMI and BMR are estimates for planning and learning purposes. They are not medical diagnoses or personalized medical advice.

For the connected Java application, run Spring Boot from `spring-app/` as described in its README. The repository-root `Dockerfile` packages that application for container deployment.

## Original Java assignment sources

`original-java/` contains the unmodified Java source files from the original CS2010 assignment. The Spring Boot app uses package-adapted copies under `spring-app/src/main/java/com/stride/fitness/domain/`; both versions are retained. The separate student ID file and local database are not included.
