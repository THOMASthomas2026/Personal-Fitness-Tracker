const API = "/api";
const DAYS = ["Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"];
const VIEWS = {
  dashboard: "dashboardView",
  profile: "profileView",
  library: "libraryView",
  daily: "dailyView",
  weekly: "weeklyView"
};
const VIEW_TITLES = {
  dashboard: ["TODAY", "Overview"],
  profile: ["PERSONAL", "Profile"],
  library: ["TRAINING", "Exercise library"],
  daily: ["TODAY", "Daily workout"],
  weekly: ["PLAN", "Weekly planner"]
};

let activeView = "dashboard";
let state = null;
let exercises = [];
let currentAccount = null;

async function api(path, options = {}) {
  const method = (options.method || "GET").toUpperCase();
  const headers = {
    ...(options.body ? { "Content-Type": "application/json" } : {}),
    ...options.headers
  };
  if (!["GET", "HEAD", "OPTIONS"].includes(method)) {
    const csrf = document.cookie.split("; ").find(cookie => cookie.startsWith("XSRF-TOKEN="));
    if (csrf) headers["X-XSRF-TOKEN"] = decodeURIComponent(csrf.slice("XSRF-TOKEN=".length));
  }
  const response = await fetch(`${API}${path}`, {
    ...options,
    method,
    credentials: "same-origin",
    headers
  });
  const text = await response.text();
  if (!response.ok) {
    let message = `Request failed (${response.status}).`;
    if (text) {
      try {
        message = JSON.parse(text).error || message;
      } catch {
        message = text;
      }
    }
    const error = new Error(message);
    error.status = response.status;
    throw error;
  }
  return text ? JSON.parse(text) : null;
}

function escapeHtml(value) {
  return String(value ?? "")
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#39;");
}

function formatNumber(value, digits = 0) {
  return Number(value || 0).toLocaleString("en-US", {
    minimumFractionDigits: digits,
    maximumFractionDigits: digits
  });
}

function progress(total, target) {
  if (!target) return 0;
  return Math.min(100, Math.round((total / target) * 100));
}

function initials(name) {
  if (!name) return "U";
  return name.trim().split(/\s+/).slice(0, 2).map(part => part[0]).join("").toUpperCase();
}

function exerciseById(id) {
  return exercises.find(exercise => exercise.id === id);
}

function totalCalories(entries) {
  return entries.reduce((total, entry) => total + entry.calories, 0);
}

function showToast(message, type = "success") {
  const toast = document.createElement("div");
  toast.className = `toast ${type}`;
  toast.textContent = message;
  document.getElementById("toastRegion").appendChild(toast);
  setTimeout(() => toast.remove(), 3000);
}

function reportError(error) {
  showToast(error.message || "Something went wrong. Please try again.", "error");
}

async function refreshState() {
  const dashboard = await api("/dashboard");
  state = {
    ...dashboard,
    weekly: Object.fromEntries(dashboard.week.map(day => [day.day, day.exercises]))
  };
}

function navigate(view) {
  if (!VIEWS[view]) return;
  activeView = view;
  document.querySelectorAll(".view").forEach(section => section.classList.remove("active"));
  document.querySelectorAll(".nav-item").forEach(item => {
    item.classList.toggle("active", item.dataset.view === view);
  });
  document.getElementById(VIEWS[view]).classList.add("active");
  document.getElementById("sectionTitle").textContent = VIEW_TITLES[view][1];
  document.getElementById("sectionEyebrow").textContent = VIEW_TITLES[view][0];
  closeMobileNav();
  window.scrollTo({ top: 0, behavior: "smooth" });
  renderAll();
}

function openMobileNav() {
  document.getElementById("sidebar").classList.add("open");
  document.getElementById("mobileBackdrop").classList.add("open");
  document.getElementById("menuButton").setAttribute("aria-expanded", "true");
}

function closeMobileNav() {
  document.getElementById("sidebar").classList.remove("open");
  document.getElementById("mobileBackdrop").classList.remove("open");
  document.getElementById("menuButton").setAttribute("aria-expanded", "false");
}

function updateProfileChip() {
  const profile = state.profile;
  const name = profile.name || currentAccount.email;
  document.getElementById("sidebarName").textContent = name;
  document.getElementById("sidebarMeta").textContent = profile.isSample ? "Sample data" : "Personal profile";
  document.getElementById("sidebarAvatar").textContent = initials(profile.name || currentAccount.email);
  document.getElementById("adminNavLink").hidden = currentAccount.role !== "ADMIN";
}

function renderDashboard() {
  const { profile, daily, week, weeklyCalories, dailyCalories, calorieTarget, weeklyTarget, today } = state;
  const weeklyValues = week.map(day => day.calories);
  const maxWeekly = Math.max(500, ...weeklyValues);
  const todayName = new Intl.DateTimeFormat("en-US", { weekday: "long" })
    .format(new Date(`${today}T12:00:00`));
  const recentEntries = daily.slice(-4).reverse();
  const dateText = new Intl.DateTimeFormat("en-US", {
    weekday: "long", month: "long", day: "numeric"
  }).format(new Date(`${today}T12:00:00`));
  const firstName = escapeHtml(profile.name.trim().split(/\s+/)[0] || "");

  document.getElementById("dashboardView").innerHTML = `
    <div class="page-heading">
      <div>
        <h1>${profile.isSample ? "Good morning" : `Good morning, ${firstName}`}</h1>
        <p>${profile.isSample ? "Here is your starting snapshot. Add your profile to personalize estimates." : "A steady plan starts with showing up."}</p>
      </div>
      <div class="date-label">${escapeHtml(dateText)}</div>
    </div>
    <div class="dashboard-grid">
      <article class="card calorie-card">
        <div class="card-header">
          <div><div class="card-kicker">Daily target</div><h2>Calories</h2></div>
          <span class="category-tag">${profile.isSample ? "Sample data" : "Personal"}</span>
        </div>
        <div class="calorie-ring-wrap">
          <div class="progress-ring" style="--progress:${Math.min(360, progress(dailyCalories, calorieTarget) * 3.6)}deg">
            <div class="ring-content"><strong>${formatNumber(dailyCalories)}</strong><span>of ${formatNumber(calorieTarget)} kcal</span></div>
          </div>
          <div class="calorie-details">
            <div class="calorie-stat"><strong>${formatNumber(Math.max(0, calorieTarget - dailyCalories))}</strong><span>Remaining kcal</span></div>
            <div class="calorie-stat"><strong>${progress(dailyCalories, calorieTarget)}%</strong><span>Target progress</span></div>
            <div class="calorie-stat"><strong>${daily.length}</strong><span>Exercises today</span></div>
          </div>
        </div>
      </article>
      <article class="card metrics-card">
        <div class="metric">
          <div class="metric-icon"><svg viewBox="0 0 24 24"><path d="M4 20V10M10 20V4M16 20v-7M22 20H2"/></svg></div>
          <div class="metric-value"><strong>${profile.bmi.toFixed(1)}</strong><span>BMI estimate</span></div>
          <div class="metric-status">${escapeHtml(profile.bmiLabel)}</div>
        </div>
        <div class="metric">
          <div class="metric-icon"><svg viewBox="0 0 24 24"><path d="M13.5 2S8 9 8 13a4 4 0 0 0 8 0c0-2-1.5-4.5-2.5-6.5M5 21h14"/></svg></div>
          <div class="metric-value"><strong>${formatNumber(profile.bmr)}</strong><span>BMR kcal/day</span></div>
          <div class="metric-status">Estimated</div>
        </div>
        <div class="metric">
          <div class="metric-icon"><svg viewBox="0 0 24 24"><path d="M12 3v18M3 12h18"/><circle cx="12" cy="12" r="8"/></svg></div>
          <div class="metric-value"><strong>${formatNumber(weeklyCalories)}</strong><span>Weekly kcal</span></div>
          <div class="metric-status">${progress(weeklyCalories, weeklyTarget)}% of target</div>
        </div>
      </article>
      <article class="card workout-card">
        <div class="card-header">
          <div><div class="card-kicker">This week</div><h3>Workout progress</h3></div>
          <button class="secondary-button" data-view-link="weekly">View plan</button>
        </div>
        <div class="week-summary">
          ${week.map((day, index) => `
            <div class="day-column ${day.day === todayName ? "today" : ""}">
              <span>${["Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"][index]}</span>
              <div class="day-bar"><div class="day-bar-fill" style="height:${progress(day.calories, maxWeekly)}%"></div></div>
            </div>`).join("")}
        </div>
      </article>
      <article class="card activity-card">
        <div class="card-header"><div><div class="card-kicker">Today</div><h3>Recent activity</h3></div></div>
        <div class="activity-list">
          ${recentEntries.length ? recentEntries.map(entry => `
            <div class="activity-item">
              <div class="activity-dot"></div>
              <div><strong>${escapeHtml(entry.exerciseName)}</strong><span>Today · ${entry.duration} min</span></div>
              <div class="activity-calories">${formatNumber(entry.calories)} kcal</div>
            </div>`).join("") : `<div class="empty-state">No activity yet. Add a workout to start your day.</div>`}
        </div>
      </article>
    </div>`;
}

function renderProfile() {
  const profile = state.profile;
  document.getElementById("profileView").innerHTML = `
    <div class="page-heading">
      <div><h1>Personal profile</h1><p>Keep your estimates aligned with your current measurements.</p></div>
    </div>
    <div class="profile-layout">
      <article class="card form-card">
        <div class="card-header"><h2>Profile details</h2></div>
        <form id="profileForm" novalidate>
          <div class="form-grid profile-form-grid">
            <div class="field full"><label for="profileName">Full name</label><input id="profileName" name="name" value="${escapeHtml(profile.name)}" maxlength="60" placeholder="Enter your name" required></div>
            <div class="field"><label for="profileAge">Age</label><input id="profileAge" name="age" type="number" min="13" max="120" value="${profile.age}" required></div>
            <div class="field"><label for="profileGender">Gender</label><select id="profileGender" name="gender"><option value="MALE" ${profile.gender === "MALE" ? "selected" : ""}>Male</option><option value="FEMALE" ${profile.gender === "FEMALE" ? "selected" : ""}>Female</option></select></div>
            <div class="field"><label for="profileHeight">Height (metres)</label><input id="profileHeight" name="height" type="number" min="0.5" max="2.5" step="0.01" value="${profile.height}" required></div>
            <div class="field"><label for="profileWeight">Weight (kg)</label><input id="profileWeight" name="weight" type="number" min="20" max="300" step="0.1" value="${profile.weight}" required></div>
          </div>
          <div class="form-message" id="profileMessage"></div>
          <div class="form-actions"><button type="button" class="secondary-button" id="clearProfile">Reset sample profile</button><button type="submit" class="primary-button">Save profile</button></div>
        </form>
      </article>
      <aside class="card estimate-card">
        <div class="estimate-row"><span>BMI estimate</span><strong>${profile.bmi.toFixed(1)}</strong></div>
        <div class="estimate-row"><span>BMR estimate</span><strong>${formatNumber(profile.bmr)}</strong></div>
        <div class="estimate-row"><span>Category</span><strong>${escapeHtml(profile.bmiLabel)}</strong></div>
        <div class="estimate-note">BMI and BMR are estimates based on the original assignment formulas. They are not medical diagnoses or personalized medical advice.</div>
      </aside>
    </div>`;

  document.getElementById("profileForm").addEventListener("submit", async event => {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const request = {
      name: String(form.get("name")).trim(),
      age: Number(form.get("age")),
      gender: form.get("gender"),
      height: Number(form.get("height")),
      weight: Number(form.get("weight"))
    };
    try {
      await api("/profile", { method: "PUT", body: JSON.stringify(request) });
      await refreshState();
      renderAll();
      showToast("Profile saved");
    } catch (error) {
      document.getElementById("profileMessage").textContent = error.message;
    }
  });

  document.getElementById("clearProfile").addEventListener("click", async () => {
    try {
      await api("/profile", { method: "DELETE" });
      await refreshState();
      renderAll();
      showToast("Sample profile restored");
    } catch (error) {
      reportError(error);
    }
  });
}

function exerciseInitials(name) {
  return name.replaceAll("·", " ").trim().split(/\s+/).map(word => word[0]).join("").slice(0, 2).toUpperCase();
}

async function renderLibrary() {
  document.getElementById("libraryView").innerHTML = `
    <div class="page-heading">
      <div><h1>Exercise library</h1><p>Browse the original exercise types by category and target muscle.</p></div>
    </div>
    <div class="toolbar">
      <div class="search-wrap"><svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="11" cy="11" r="7"/><path d="M20 20l-4-4"/></svg><input id="exerciseSearch" type="search" placeholder="Search exercises or muscles"></div>
      <select id="exerciseFilter" aria-label="Filter by category">
        <option value="All">All categories</option><option>Aerobic</option><option>Anaerobic</option><option>Flexibility</option><option>Endurance</option>
      </select>
      <select id="muscleFilter" aria-label="Filter by target muscle">
        <option value="">All muscles</option>
        ${["Abs", "Back", "Biceps", "Chest", "Arms", "Glutes", "Shoulders", "Triceps", "Legs", "Cardio"].map(muscle => `<option value="${muscle}">${muscle}</option>`).join("")}
      </select>
    </div>
    <div class="exercise-grid" id="exerciseGrid"></div>`;

  const search = document.getElementById("exerciseSearch");
  const category = document.getElementById("exerciseFilter");
  const muscle = document.getElementById("muscleFilter");
  let requestNumber = 0;
  const loadCards = async () => {
    const currentRequest = ++requestNumber;
    const params = new URLSearchParams();
    if (category.value !== "All") params.set("category", category.value);
    if (muscle.value) params.set("muscle", muscle.value);
    if (search.value.trim()) params.set("q", search.value.trim());
    try {
      const results = await api(`/exercises?${params}`);
      if (currentRequest !== requestNumber) return;
      document.getElementById("exerciseGrid").innerHTML = results.length
        ? results.map(exercise => `
          <article class="card exercise-card">
            <div class="exercise-card-top"><div class="exercise-symbol">${exerciseInitials(exercise.name)}</div><span class="category-tag">${escapeHtml(exercise.category)}</span></div>
            <h3>${escapeHtml(exercise.name)}</h3><p>${escapeHtml(exercise.description)}</p>
            <div class="muscle-list">${exercise.muscles.map(target => `<span class="muscle-chip">${escapeHtml(target)}</span>`).join("")}</div>
            <button class="secondary-button" data-add-exercise="${escapeHtml(exercise.id)}">Add to workout</button>
          </article>`).join("")
        : `<div class="empty-state">No exercises match these filters.</div>`;
    } catch (error) {
      reportError(error);
    }
  };
  search.addEventListener("input", loadCards);
  category.addEventListener("change", loadCards);
  muscle.addEventListener("change", loadCards);
  await loadCards();
}

function renderDailyItems() {
  if (!state.daily.length) {
    return `<div class="empty-state">No exercises yet. Choose an exercise to begin today's workout.</div>`;
  }
  return state.daily.map(entry => `
    <div class="workout-item">
      <div class="workout-item-symbol">${exerciseInitials(entry.exerciseName)}</div>
      <div><strong>${escapeHtml(entry.exerciseName)}</strong><span>${entry.duration} min · ${escapeHtml(entry.intensity[0] + entry.intensity.slice(1).toLowerCase())}</span></div>
      <div class="workout-calories">${formatNumber(entry.calories)} kcal</div>
      <button class="remove-button" data-remove-daily="${entry.id}" aria-label="Remove ${escapeHtml(entry.exerciseName)}"><svg viewBox="0 0 24 24"><path d="M6 6l12 12M18 6L6 18"/></svg></button>
    </div>`).join("");
}

function renderDaily() {
  document.getElementById("dailyView").innerHTML = `
    <div class="page-heading"><div><h1>Daily workout</h1><p>Build today's session and track calories from the Java exercise model.</p></div></div>
    <div class="workout-layout">
      <article class="card workout-form">
        <div class="card-header"><h2>Add exercise</h2></div>
        <form id="dailyForm" novalidate>
          <div class="form-grid workout-form-grid">
            <div class="field"><label for="dailyExercise">Exercise</label><select id="dailyExercise" name="exercise">${exercises.map(exercise => `<option value="${escapeHtml(exercise.id)}">${escapeHtml(exercise.name)}</option>`).join("")}</select></div>
            <div class="field"><label for="dailyDuration">Duration (minutes)</label><input id="dailyDuration" name="duration" type="number" min="1" max="300" step="1" value="30"></div>
            <div class="field"><label for="dailyIntensity">Intensity</label><select id="dailyIntensity" name="intensity"><option value="HIGH">High</option><option value="MEDIUM" selected>Medium</option><option value="LOW">Low</option></select></div>
          </div>
          <div class="form-message" id="dailyMessage"></div>
          <div class="form-actions"><button type="submit" class="primary-button">Add to today</button></div>
        </form>
      </article>
      <article class="card workout-list-card">
        <div class="card-header"><h2>Today's session</h2><span class="category-tag">${state.daily.length} ${state.daily.length === 1 ? "exercise" : "exercises"}</span></div>
        <div class="workout-summary">
          <div class="summary-value"><strong>${formatNumber(state.dailyCalories)}</strong><span>Estimated kcal</span></div>
          <div class="progress-line" style="width:180px"><div class="progress-line-fill" style="width:${progress(state.dailyCalories, state.calorieTarget)}%"></div></div>
        </div>
        <div class="workout-items">${renderDailyItems()}</div>
      </article>
    </div>`;

  document.getElementById("dailyForm").addEventListener("submit", async event => {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    try {
      await api("/daily", {
        method: "POST",
        body: JSON.stringify({
          exerciseId: form.get("exercise"),
          duration: Number(form.get("duration")),
          intensity: form.get("intensity")
        })
      });
      await refreshState();
      renderAll();
      showToast("Exercise added to today");
    } catch (error) {
      document.getElementById("dailyMessage").textContent = error.message;
    }
  });
}

function renderWeekly() {
  const weeklyCalories = state.weeklyCalories;
  document.getElementById("weeklyView").innerHTML = `
    <div class="page-heading">
      <div><h1>Weekly planner</h1><p>Plan movement across your seven-day schedule.</p></div>
      <div class="planner-target"><div><span class="card-kicker">Weekly total</span><strong>${formatNumber(weeklyCalories)} kcal</strong><div class="progress-line"><div class="progress-line-fill" style="width:${progress(weeklyCalories, state.weeklyTarget)}%"></div></div></div><button class="secondary-button" id="generateWeekButton">Generate plan</button></div>
    </div>
    <div class="planner-grid">
      ${state.week.map(day => `
        <article class="planner-day">
          <div class="planner-day-header"><div><strong>${escapeHtml(day.day)}</strong><span>${formatNumber(day.calories)} kcal</span></div></div>
          <button class="planner-add" data-add-week="${escapeHtml(day.day)}" aria-label="Add exercise to ${escapeHtml(day.day)}"><svg viewBox="0 0 24 24"><path d="M12 5v14M5 12h14"/></svg></button>
          <div class="planner-items">
            ${day.exercises.length ? day.exercises.map(entry => `
              <div class="planner-item" data-remove-week="${entry.id}" data-week-day="${escapeHtml(day.day)}" title="Click to remove">
                <strong>${escapeHtml(entry.exerciseName)}</strong><span>${entry.duration} min · ${escapeHtml(entry.intensity)}</span>
              </div>`).join("") : `<div class="planner-day-empty">Rest or add a session</div>`}
          </div>
        </article>`).join("")}
    </div>`;
  document.getElementById("generateWeekButton").addEventListener("click", openWeeklyPlanDialog);
}

function openWeeklyPlanDialog() {
  const existing = document.getElementById("weeklyPlanDialog");
  if (existing) existing.remove();
  const dialog = document.createElement("dialog");
  dialog.id = "weeklyPlanDialog";
  dialog.innerHTML = `
    <article class="card weekly-dialog-card">
      <div class="card-header"><h2>Generate a weekly plan</h2></div>
      <p class="estimate-note">Uses the original Java WeeklyExercise planner. Generating replaces the current weekly schedule.</p>
      <form id="weeklyPlanForm">
        <div class="form-grid">
          <div class="field"><label for="planDays">Workout days</label><select id="planDays">${Array.from({ length: 7 }, (_, index) => `<option value="${index + 1}" ${index === 4 ? "selected" : ""}>${index + 1} days</option>`).join("")}</select></div>
          <div class="field"><label for="planTarget">Weekly calorie target</label><input id="planTarget" type="number" min="1" step="50" value="${state.weeklyTarget}"></div>
          <div class="field"><label for="planIntensity">Intensity</label><select id="planIntensity"><option value="HIGH">High</option><option value="MEDIUM" selected>Medium</option><option value="LOW">Low</option></select></div>
        </div>
        <div class="form-grid" id="planExerciseFields"></div>
        <div class="form-message" id="weeklyPlanMessage"></div>
        <div class="form-actions"><button type="button" class="secondary-button" id="cancelWeeklyPlan">Cancel</button><button type="submit" class="primary-button">Generate schedule</button></div>
      </form>
    </article>`;
  document.body.appendChild(dialog);

  const renderPlanExercises = () => {
    const count = Number(document.getElementById("planDays").value);
    document.getElementById("planExerciseFields").innerHTML = DAYS.slice(0, count).map((day, index) => `
      <div class="field"><label for="planExercise${index}">${day}</label><select id="planExercise${index}">${exercises.map((exercise, exerciseIndex) => `<option value="${escapeHtml(exercise.id)}" ${exerciseIndex === index % exercises.length ? "selected" : ""}>${escapeHtml(exercise.name)}</option>`).join("")}</select></div>`).join("");
  };
  renderPlanExercises();
  document.getElementById("planDays").addEventListener("change", renderPlanExercises);
  document.getElementById("cancelWeeklyPlan").addEventListener("click", () => dialog.close());
  dialog.addEventListener("click", event => {
    if (event.target === dialog) dialog.close();
  });
  dialog.addEventListener("close", () => dialog.remove(), { once: true });
  document.getElementById("weeklyPlanForm").addEventListener("submit", async event => {
    event.preventDefault();
    const days = Number(document.getElementById("planDays").value);
    const exerciseIds = Array.from({ length: days }, (_, index) =>
      document.getElementById(`planExercise${index}`).value);
    try {
      await api("/weekly/generate", {
        method: "POST",
        body: JSON.stringify({
          days,
          weeklyCalorieTarget: Number(document.getElementById("planTarget").value),
          intensity: document.getElementById("planIntensity").value,
          exerciseIds
        })
      });
      dialog.close();
      await refreshState();
      renderAll();
      showToast("Weekly plan generated");
    } catch (error) {
      document.getElementById("weeklyPlanMessage").textContent = error.message;
    }
  });
  dialog.showModal();
}

function openWeeklyExerciseDialog(day) {
  const existing = document.getElementById("weeklyDialog");
  if (existing) existing.remove();
  const dialog = document.createElement("dialog");
  dialog.id = "weeklyDialog";
  dialog.innerHTML = `
    <article class="card weekly-dialog-card">
      <div class="card-header"><h2>Add to ${escapeHtml(day)}</h2></div>
      <form id="weeklyForm" style="margin-top:16px">
        <div class="form-grid">
          <div class="field"><label for="weeklyExercise">Exercise</label><select id="weeklyExercise">${exercises.map(exercise => `<option value="${escapeHtml(exercise.id)}">${escapeHtml(exercise.name)}</option>`).join("")}</select></div>
          <div class="field"><label for="weeklyDuration">Duration (minutes)</label><input id="weeklyDuration" type="number" min="1" max="300" value="30"></div>
          <div class="field"><label for="weeklyIntensity">Intensity</label><select id="weeklyIntensity"><option value="HIGH">High</option><option value="MEDIUM" selected>Medium</option><option value="LOW">Low</option></select></div>
        </div>
        <div class="form-message" id="weeklyMessage"></div>
        <div class="form-actions"><button type="button" class="secondary-button" id="closeWeeklyDialog">Cancel</button><button type="submit" class="primary-button">Add exercise</button></div>
      </form>
    </article>`;
  document.body.appendChild(dialog);
  dialog.showModal();
  document.getElementById("closeWeeklyDialog").addEventListener("click", () => dialog.close());
  dialog.addEventListener("click", event => {
    if (event.target === dialog) dialog.close();
  });
  document.getElementById("weeklyForm").addEventListener("submit", async event => {
    event.preventDefault();
    try {
      await api(`/weekly/${encodeURIComponent(day)}`, {
        method: "PUT",
        body: JSON.stringify({
          exerciseId: document.getElementById("weeklyExercise").value,
          duration: Number(document.getElementById("weeklyDuration").value),
          intensity: document.getElementById("weeklyIntensity").value
        })
      });
      dialog.close();
      dialog.remove();
      await refreshState();
      renderAll();
      showToast(`Exercise added to ${day}`);
    } catch (error) {
      document.getElementById("weeklyMessage").textContent = error.message;
    }
  });
}

function renderAll() {
  if (!state) return;
  updateProfileChip();
  renderDashboard();
  if (activeView === "profile") renderProfile();
  if (activeView === "library") void renderLibrary();
  if (activeView === "daily") renderDaily();
  if (activeView === "weekly") renderWeekly();
}

document.querySelectorAll(".nav-item").forEach(item => {
  item.addEventListener("click", () => navigate(item.dataset.view));
});
document.querySelectorAll("[data-open-daily]").forEach(button => {
  button.addEventListener("click", () => navigate("daily"));
});
document.getElementById("menuButton").addEventListener("click", openMobileNav);
document.getElementById("mobileBackdrop").addEventListener("click", closeMobileNav);
document.getElementById("logoutButton").addEventListener("click", async () => {
  try {
    await api("/auth/logout", { method: "POST" });
    state = null;
    currentAccount = null;
    await api("/auth/csrf");
    renderAuthGate("login", "You have signed out.");
  } catch (error) {
    reportError(error);
  }
});

document.addEventListener("click", async event => {
  const viewLink = event.target.closest("[data-view-link]");
  if (viewLink) navigate(viewLink.dataset.viewLink);

  const libraryAdd = event.target.closest("[data-add-exercise]");
  if (libraryAdd) {
    const exerciseId = libraryAdd.dataset.addExercise;
    navigate("daily");
    requestAnimationFrame(() => {
      const select = document.getElementById("dailyExercise");
      if (select) select.value = exerciseId;
    });
  }

  const removeDaily = event.target.closest("[data-remove-daily]");
  if (removeDaily) {
    try {
      await api(`/daily/${removeDaily.dataset.removeDaily}`, { method: "DELETE" });
      await refreshState();
      renderAll();
      showToast("Exercise removed");
    } catch (error) {
      reportError(error);
    }
  }

  const addWeek = event.target.closest("[data-add-week]");
  if (addWeek) openWeeklyExerciseDialog(addWeek.dataset.addWeek);

  const removeWeek = event.target.closest("[data-remove-week]");
  if (removeWeek) {
    try {
      await api(`/weekly/${encodeURIComponent(removeWeek.dataset.weekDay)}/${removeWeek.dataset.removeWeek}`, { method: "DELETE" });
      await refreshState();
      renderAll();
      showToast("Exercise removed");
    } catch (error) {
      reportError(error);
    }
  }
});

function renderAuthGate(mode = "login", message = "", email = "") {
  document.getElementById("appShell").hidden = true;
  const gate = document.getElementById("authGate");
  gate.hidden = false;
  const registering = mode === "register";
  gate.innerHTML = `
    <section class="auth-card" aria-labelledby="authHeading">
      <a class="brand auth-brand" href="/" aria-label="Stride home">
        <span class="brand-mark" aria-hidden="true">
          <svg viewBox="0 0 24 24"><path d="M5 12h3l2.2-5.2a1 1 0 0 1 1.85.2L15 15l1.2-3h2.8"/></svg>
        </span><span>Stride</span>
      </a>
      <p class="auth-eyebrow">YOUR FITNESS, IN FOCUS</p>
      <h1 id="authHeading">${registering ? "Create your account" : "Welcome back"}</h1>
      <p class="auth-copy">${registering
        ? "Create a private space for your workouts, profile, and weekly plans."
        : "Sign in to pick up where your training left off."}</p>
      ${message ? `<p class="auth-message" role="status">${escapeHtml(message)}</p>` : ""}
      <form class="auth-form" id="authForm">
        <label for="authEmail">Email address</label>
        <input id="authEmail" name="email" type="email" autocomplete="email" maxlength="254"
          value="${escapeHtml(email)}" placeholder="you@example.com" required>
        <label for="authPassword">Password</label>
        <input id="authPassword" name="password" type="password"
          autocomplete="${registering ? "new-password" : "current-password"}"
          placeholder="${registering ? "Create a strong password" : "Enter your password"}"
          ${registering ? 'minlength="12" maxlength="72"' : ""} required>
        ${registering ? '<p class="auth-hint">Use at least 12 characters. Your data stays private to your account.</p>' : ""}
        <button class="primary-button auth-submit" type="submit">${registering ? "Create account" : "Sign in"}</button>
      </form>
      <p class="auth-switch">${registering ? "Already have an account?" : "New to Stride?"}
        <button type="button" id="authModeToggle">${registering ? "Sign in" : "Create an account"}</button>
      </p>
    </section>`;

  document.getElementById("authModeToggle").addEventListener("click", () => {
    renderAuthGate(registering ? "login" : "register", "", document.getElementById("authEmail").value);
  });
  document.getElementById("authForm").addEventListener("submit", async event => {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const credentials = {
      email: String(form.get("email")).trim(),
      password: String(form.get("password"))
    };
    const submit = event.currentTarget.querySelector("button[type=submit]");
    submit.disabled = true;
    try {
      currentAccount = await api(`/auth/${registering ? "register" : "login"}`, {
        method: "POST",
        body: JSON.stringify(credentials)
      });
      if (registering) {
        renderAuthGate("login", "Account created. Sign in to continue.", credentials.email);
        return;
      }
      await api("/auth/csrf");
      await loadApplication();
    } catch (error) {
      renderAuthGate(mode, error.message || "Unable to complete that request.", credentials.email);
    }
  });
}

async function loadApplication() {
  try {
    const [dashboard, library] = await Promise.all([api("/dashboard"), api("/exercises")]);
    state = {
      ...dashboard,
      weekly: Object.fromEntries(dashboard.week.map(day => [day.day, day.exercises]))
    };
    exercises = library;
    document.getElementById("authGate").hidden = true;
    document.getElementById("appShell").hidden = false;
    renderAll();
  } catch (error) {
    if (error.status === 401) {
      currentAccount = null;
      renderAuthGate("login", "Your session has expired. Please sign in again.");
      return;
    }
    if (error.status === 403) {
      currentAccount = null;
      renderAuthGate("login", "This account is suspended or no longer active. Contact an administrator for help.");
      return;
    }
    document.getElementById("dashboardView").innerHTML = `
      <div class="page-heading"><div><h1>Stride could not connect</h1><p>${escapeHtml(error.message)} Start the Spring Boot server and reload this page.</p></div></div>`;
    showToast("Unable to load fitness data from the server.", "error");
  }
}

async function start() {
  try {
    await api("/auth/csrf");
    try {
      currentAccount = await api("/auth/me");
    } catch (error) {
      if (error.status !== 401 && error.status !== 403) throw error;
      renderAuthGate("login", error.status === 403
        ? "This account is suspended or no longer active. Contact an administrator for help."
        : "");
      return;
    }
    await loadApplication();
  } catch (error) {
    document.getElementById("authGate").hidden = true;
    document.getElementById("appShell").hidden = false;
    document.getElementById("dashboardView").innerHTML = `
      <div class="page-heading"><div><h1>Stride could not connect</h1><p>${escapeHtml(error.message)} Start the Spring Boot server and reload this page.</p></div></div>`;
  }
}

void start();
