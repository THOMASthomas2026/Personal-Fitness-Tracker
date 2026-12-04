# Stride — Personal Fitness Tracker

Stride is a responsive personal fitness dashboard built for a CS2010 Object-Oriented Programming Project 3 concept. It provides a clean interface for estimating BMI and BMR, tracking daily workouts, planning a seven-day schedule, and exploring the original assignment exercise categories.

## Features

- Responsive dashboard with sample and personal activity states
- Profile form with age, gender, height, and weight
- BMI and BMR estimates using the Project 3 formulas
- Searchable and filterable exercise library
- Daily workout builder with intensity and duration
- Seven-day weekly workout planner
- Estimated calorie calculations using MET values
- Persistent profile and workout data using `localStorage`
- Desktop sidebar and compact mobile navigation
- Friendly validation and empty states

## Technology

- HTML5
- Modern CSS3 with custom properties, Grid, and Flexbox
- Vanilla JavaScript
- Browser `localStorage`
- No build tools or runtime dependencies

## Run locally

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

## Future improvements

- Historical workout charts
- Activity streaks and achievements
- Exercise notes and personal records
- Exportable workout summaries
- Optional account synchronization

## Original Java assignment sources

`original-java/` contains the unmodified Java source files from the original CS2010 assignment. The Spring Boot app uses package-adapted copies under `spring-app/src/main/java/com/stride/fitness/domain/`; both versions are retained. The separate student ID file and local database are not included.
