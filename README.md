# Stride — Personal Fitness Tracker

Stride is the Personal Fitness Tracker project. The root-level HTML/CSS/JavaScript frontend is the visual source of truth and is what the current Vercel site publishes. The Spring Boot application in `spring-app/` is the connected full-stack version; it keeps the same visual identity while serving the REST API and real authentication.

These are separate deployment targets: the root frontend uses browser `localStorage`; its Login and Register pages call the same-origin Spring authentication API when served by Spring Boot. Login also offers a clearly labeled link to browse the public site without an account. Sign out invalidates a same-origin Spring session when available; on static hosting with no session, it returns to Login. The Admin page is an informational preview. The Vercel static site does not run the Java backend, so real account creation and login there require deploying the Spring service and routing the API to it. See [spring-app/README.md](./spring-app/README.md) for backend startup, admin security, API details, and deployment requirements.

The repository has no `vercel.json`, `.vercelignore`, or `package.json` deployment override, so the current Vercel site serves the root static frontend on the `main` branch. The real `/admin` route exists only in Spring Boot; the root `admin.html` is a static preview and does not make the backend or its database available on Vercel.

## Features

- Responsive dashboard with sample and personal activity states
- Profile form with age, gender, height, and weight
- BMI and BMR estimates using the Project 3 formulas
- Searchable and filterable exercise library
- Daily workout builder with intensity and duration
- Seven-day weekly workout planner
- Estimated calorie calculations using MET values
- The root frontend remains the standalone `localStorage` design reference
- Desktop sidebar and compact mobile navigation
- Login and registration forms with placeholders, CSRF-protected same-origin Spring API requests, and clear backend-unavailable errors on static hosting
- Admin information preview without fabricated statistics or user records
- CMS launcher with a button to open the live Stride site; it does not edit content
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
├── login.html
├── register.html
├── admin.html
├── cms.html
├── css/
│   ├── style.css
│   ├── responsive.css
│   └── auth.css
├── js/
│   ├── app.js
│   ├── auth.js
│   ├── calculations.js
│   ├── data.js
│   └── storage.js
└── README.md
```

## Calculation notes

Calories burned use:

`MET × body weight (kg) × duration (minutes) / 60`

BMI and BMR are estimates for planning and learning purposes. They are not medical diagnoses or personalized medical advice.

For the connected Java application, run Spring Boot from `spring-app/` as described in its README. The repository-root `Dockerfile` packages that application for a compatible Java container host; it is not used by the current static Vercel deployment.

## Original Java assignment sources

`original-java/` contains the unmodified Java source files from the original CS2010 assignment. The Spring Boot app uses package-adapted copies under `spring-app/src/main/java/com/stride/fitness/domain/`; both versions are retained. The separate student ID file and local database are not included.
