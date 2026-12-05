let state = FitnessStorage.load();
let activeView = "dashboard";
let weeklyEditingDay = null;

const views = {
  dashboard: "dashboardView",
  profile: "profileView",
  library: "libraryView",
  daily: "dailyView",
  weekly: "weeklyView"
};

const viewTitles = {
  dashboard: ["TODAY", "Overview"],
  profile: ["PERSONAL", "Profile"],
  library: ["TRAINING", "Exercise library"],
  daily: ["TODAY", "Daily workout"],
  weekly: ["PLAN", "Weekly planner"]
};

function escapeHtml(value) {
  return String(value ?? "")
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;");
}

function getProfile() {
  return state.profile.isSample
    ? { name: "Your profile", age: 26, gender: "MALE", height: 1.7, weight: 78, isSample: true }
    : state.profile;
}

function getEffectiveWeight() {
  return getProfile().weight || 78;
}

function formatNumber(value, digits = 0) {
  return Number(value || 0).toLocaleString("en-US", {
    minimumFractionDigits: digits,
    maximumFractionDigits: digits
  });
}

function initials(name) {
  if (!name) return "U";
  return name.trim().split(/\s+/).slice(0, 2).map(part => part[0]).join("").toUpperCase();
}

function exerciseById(id) {
  return EXERCISES.find(exercise => exercise.id === id);
}

function caloriesForEntry(entry) {
  const exercise = exerciseById(entry.exerciseId);
  return FitnessCalculations.calories(exercise, entry.intensity, getEffectiveWeight(), Number(entry.duration));
}

function totalCalories(entries) {
  return entries.reduce((total, entry) => total + caloriesForEntry(entry), 0);
}

function showToast(message, type = "success") {
  const toast = document.createElement("div");
  toast.className = `toast ${type}`;
  toast.textContent = message;
  document.getElementById("toastRegion").appendChild(toast);
  setTimeout(() => toast.remove(), 2600);
}

function navigate(view) {
  if (!views[view]) return;
  activeView = view;
  document.querySelectorAll(".view").forEach(section => section.classList.remove("active"));
  document.querySelectorAll(".nav-item").forEach(item => item.classList.toggle("active", item.dataset.view === view));
  document.getElementById(views[view]).classList.add("active");
  document.getElementById("sectionTitle").textContent = viewTitles[view][1];
  document.getElementById("sectionEyebrow").textContent = viewTitles[view][0];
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
  document.getElementById("sidebarName").textContent = profile.name || "Your profile";
  document.getElementById("sidebarMeta").textContent = profile.isSample ? "Sample data" : "Personal profile";
  document.getElementById("sidebarAvatar").textContent = initials(profile.name);
}

function renderDashboard() {
  const profile = getProfile();
  const bmi = FitnessCalculations.bmi(profile.weight, profile.height);
  const bmr = FitnessCalculations.bmr(profile);
  const dailyCalories = totalCalories(state.daily);
  const dailyTarget = state.calorieTarget;
  const ringProgress = Math.min(360, FitnessCalculations.progress(dailyCalories, dailyTarget) * 3.6);

  const dayNames = ["Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"];
  const weeklyKeys = ["Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"];
  const todayName = weeklyKeys[(new Date().getDay() + 6) % 7];
  const weeklyValues = weeklyKeys.map(day => totalCalories(state.weekly[day] || []));
  const maxWeekly = Math.max(500, ...weeklyValues);
  const recentEntries = state.daily.slice(-4).reverse().map(entry => ({
    ...entry,
    source: "Today"
  }));

  const dateText = new Intl.DateTimeFormat("en-US", {
    weekday: "long", month: "long", day: "numeric"
  }).format(new Date());

  document.getElementById("dashboardView").innerHTML = `
    <div class="page-heading">
      <div>
        <h1>${profile.isSample ? "Good morning" : `Good morning, ${escapeHtml(profile.name.split(" ")[0])}`}</h1>
        <p>${profile.isSample ? "Here is your starting snapshot. Add your profile to personalize estimates." : "A steady plan starts with showing up."}</p>
      </div>
      <div class="date-label">${dateText}</div>
    </div>
    <div class="dashboard-grid">
      <article class="card calorie-card">
        <div class="card-header">
          <div>
            <div class="card-kicker">Daily target</div>
            <h2>Calories</h2>
          </div>
          <span class="category-tag">${profile.isSample ? "Sample data" : "Personal"}</span>
        </div>
        <div class="calorie-ring-wrap">
          <div class="progress-ring" style="--progress:${ringProgress}deg">
            <div class="ring-content">
              <strong>${formatNumber(dailyCalories)}</strong>
              <span>of ${formatNumber(dailyTarget)} kcal</span>
            </div>
          </div>
          <div class="calorie-details">
            <div class="calorie-stat"><strong>${formatNumber(Math.max(0, dailyTarget - dailyCalories))}</strong><span>Remaining kcal</span></div>
            <div class="calorie-stat"><strong>${FitnessCalculations.progress(dailyCalories, dailyTarget)}%</strong><span>Target progress</span></div>
            <div class="calorie-stat"><strong>${state.daily.length}</strong><span>Exercises today</span></div>
          </div>
        </div>
      </article>

      <article class="card metrics-card">
        <div class="metric">
          <div class="metric-icon"><svg viewBox="0 0 24 24"><path d="M4 20V10M10 20V4M16 20v-7M22 20H2"/></svg></div>
          <div class="metric-value"><strong>${bmi ? bmi.toFixed(1) : "--"}</strong><span>BMI estimate</span></div>
          <div class="metric-status">${bmi ? FitnessCalculations.bmiLabel(bmi) : "Add your height"}</div>
        </div>
        <div class="metric">
          <div class="metric-icon"><svg viewBox="0 0 24 24"><path d="M13.5 2S8 9 8 13a4 4 0 0 0 8 0c0-2-1.5-4.5-2.5-6.5M5 21h14"/></svg></div>
          <div class="metric-value"><strong>${bmr ? formatNumber(bmr) : "--"}</strong><span>BMR kcal/day</span></div>
          <div class="metric-status">Estimated</div>
        </div>
        <div class="metric">
          <div class="metric-icon"><svg viewBox="0 0 24 24"><path d="M12 3v18M3 12h18"/><circle cx="12" cy="12" r="8"/></svg></div>
          <div class="metric-value"><strong>${formatNumber(weeklyValues.reduce((a,b) => a+b, 0))}</strong><span>Weekly kcal</span></div>
          <div class="metric-status">${FitnessCalculations.progress(weeklyValues.reduce((a,b) => a+b, 0), state.weeklyTarget)}% of target</div>
        </div>
      </article>

      <article class="card workout-card">
        <div class="card-header">
          <div><div class="card-kicker">This week</div><h3>Workout progress</h3></div>
          <button class="secondary-button" data-view-link="weekly">View plan</button>
        </div>
        <div class="week-summary">
          ${dayNames.map((name, index) => `
            <div class="day-column ${weeklyKeys[index] === todayName ? "today" : ""}">
              <span>${name}</span>
              <div class="day-bar"><div class="day-bar-fill" style="height:${FitnessCalculations.progress(weeklyValues[index], maxWeekly)}%"></div></div>
            </div>`).join("")}
        </div>
      </article>

      <article class="card activity-card">
        <div class="card-header">
          <div><div class="card-kicker">Today</div><h3>Recent activity</h3></div>
        </div>
        <div class="activity-list">
          ${recentEntries.length ? recentEntries.map(entry => {
            const exercise = exerciseById(entry.exerciseId);
            return `
              <div class="activity-item">
                <div class="activity-dot"></div>
                <div><strong>${exercise.name}</strong><span>${entry.source} · ${entry.duration} min</span></div>
                <div class="activity-calories">${formatNumber(caloriesForEntry(entry))} kcal</div>
              </div>`;
          }).join("") : `<div class="empty-state">No activity yet. Add a workout to start your day.</div>`}
        </div>
      </article>
    </div>`;
}

function renderProfile() {
  const profile = state.profile;
  const bmi = FitnessCalculations.bmi(profile.weight, profile.height);
  const bmr = FitnessCalculations.bmr(profile);

  document.getElementById("profileView").innerHTML = `
    <div class="page-heading">
      <div><h1>Personal profile</h1><p>Keep your estimates aligned with your current measurements.</p></div>
    </div>
    <div class="profile-layout">
      <article class="card form-card">
        <div class="card-header"><h2>Profile details</h2></div>
        <form id="profileForm" novalidate>
          <div class="form-grid profile-form-grid">
            <div class="field full"><label for="profileName">Full name</label><input id="profileName" name="name" value="${escapeHtml(profile.name)}" maxlength="60" placeholder="Enter your name"></div>
            <div class="field"><label for="profileAge">Age</label><input id="profileAge" name="age" type="number" min="13" max="120" value="${profile.age || ""}" placeholder="26"></div>
            <div class="field"><label for="profileGender">Gender</label><select id="profileGender" name="gender"><option value="MALE" ${profile.gender === "MALE" ? "selected" : ""}>Male</option><option value="FEMALE" ${profile.gender === "FEMALE" ? "selected" : ""}>Female</option></select></div>
            <div class="field"><label for="profileHeight">Height (metres)</label><input id="profileHeight" name="height" type="number" min="0.5" max="2.5" step="0.01" value="${profile.height || ""}" placeholder="1.70"></div>
            <div class="field"><label for="profileWeight">Weight (kg)</label><input id="profileWeight" name="weight" type="number" min="20" max="300" step="0.1" value="${profile.weight || ""}" placeholder="78"></div>
          </div>
          <div class="form-message" id="profileMessage"></div>
          <div class="form-actions"><button type="button" class="secondary-button" id="clearProfile">Clear</button><button type="submit" class="primary-button">Save profile</button></div>
        </form>
      </article>
      <aside class="card estimate-card">
        <div class="estimate-row"><span>BMI estimate</span><strong>${bmi ? bmi.toFixed(1) : "--"}</strong></div>
        <div class="estimate-row"><span>BMR estimate</span><strong>${bmr ? formatNumber(bmr) : "--"}</strong></div>
        <div class="estimate-row"><span>Category</span><strong>${bmi ? FitnessCalculations.bmiLabel(bmi) : "Not set"}</strong></div>
        <div class="estimate-note">BMI and BMR are estimates based on standard formulas. They are not medical diagnoses or personalized medical advice.</div>
      </aside>
    </div>`;

  document.getElementById("profileForm").addEventListener("submit", event => {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const age = Number(form.get("age"));
    const height = Number(form.get("height"));
    const weight = Number(form.get("weight"));
    const message = document.getElementById("profileMessage");
    if (!form.get("name").trim() || age < 13 || age > 120 || height < 0.5 || height > 2.5 || weight < 20 || weight > 300) {
      message.textContent = "Please enter a name and valid age, height, and weight.";
      return;
    }
    state.profile = { name: form.get("name").trim(), age, gender: form.get("gender"), height, weight, isSample: false };
    FitnessStorage.save(state);
    updateProfileChip();
    message.textContent = "";
    showToast("Profile saved");
    renderAll();
  });

  document.getElementById("clearProfile").addEventListener("click", () => {
    state.profile = FitnessStorage.defaultState().profile;
    FitnessStorage.save(state);
    updateProfileChip();
    showToast("Profile cleared");
    renderAll();
  });
}

function exerciseInitials(name) {
  return name.split(/\s+/).map(word => word[0]).join("").slice(0, 2).toUpperCase();
}

function renderLibrary() {
  document.getElementById("libraryView").innerHTML = `
    <div class="page-heading">
      <div><h1>Exercise library</h1><p>Browse movements by category and target muscle.</p></div>
    </div>
    <div class="toolbar">
      <div class="search-wrap">
        <svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="11" cy="11" r="7"/><path d="M20 20l-4-4"/></svg>
        <input id="exerciseSearch" type="search" placeholder="Search exercises or muscles">
      </div>
      <select id="exerciseFilter" aria-label="Filter by category">
        <option value="All">All categories</option>
        <option value="Aerobic">Aerobic</option>
        <option value="Anaerobic">Anaerobic</option>
        <option value="Flexibility">Flexibility</option>
        <option value="Endurance">Endurance</option>
      </select>
    </div>
    <div class="exercise-grid" id="exerciseGrid"></div>`;

  const search = document.getElementById("exerciseSearch");
  const filter = document.getElementById("exerciseFilter");
  const renderCards = () => {
    const query = search.value.trim().toLowerCase();
    const category = filter.value;
    const matches = EXERCISES.filter(exercise => {
      const categoryMatch = category === "All" || exercise.category === category;
      const text = `${exercise.name} ${exercise.category} ${exercise.muscles.join(" ")}`.toLowerCase();
      return categoryMatch && (!query || text.includes(query));
    });
    document.getElementById("exerciseGrid").innerHTML = matches.length
      ? matches.map(exercise => `
        <article class="card exercise-card">
          <div class="exercise-card-top">
            <div class="exercise-symbol">${exerciseInitials(exercise.name)}</div>
            <span class="category-tag">${exercise.category}</span>
          </div>
          <h3>${exercise.name}</h3>
          <p>${exercise.description}</p>
          <div class="muscle-list">${exercise.muscles.map(muscle => `<span class="muscle-chip">${muscle}</span>`).join("")}</div>
          <button class="secondary-button" data-add-exercise="${exercise.id}">Add to workout</button>
        </article>`).join("")
      : `<div class="empty-state">No exercises match this search.</div>`;
  };
  search.addEventListener("input", renderCards);
  filter.addEventListener("change", renderCards);
  renderCards();
}

function renderDaily() {
  document.getElementById("dailyView").innerHTML = `
    <div class="page-heading">
      <div><h1>Daily workout</h1><p>Build today's session and track estimated calories.</p></div>
    </div>
    <div class="workout-layout">
      <article class="card workout-form">
        <div class="card-header"><h2>Add exercise</h2></div>
        <form id="dailyForm" novalidate>
          <div class="form-grid workout-form-grid">
            <div class="field"><label for="dailyExercise">Exercise</label><select id="dailyExercise" name="exercise">${EXERCISES.map(exercise => `<option value="${exercise.id}">${exercise.name}</option>`).join("")}</select></div>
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
          <div class="summary-value"><strong>${formatNumber(totalCalories(state.daily))}</strong><span>Estimated kcal</span></div>
          <div class="progress-line" style="width:180px"><div class="progress-line-fill" style="width:${FitnessCalculations.progress(totalCalories(state.daily), state.calorieTarget)}%"></div></div>
        </div>
        <div class="workout-items">${renderDailyItems()}</div>
      </article>
    </div>`;

  document.getElementById("dailyForm").addEventListener("submit", event => {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const duration = Number(form.get("duration"));
    if (!duration || duration < 1 || duration > 300) {
      document.getElementById("dailyMessage").textContent = "Enter a duration from 1 to 300 minutes.";
      return;
    }
    state.daily.push({
      id: `${Date.now()}-${Math.random().toString(16).slice(2)}`,
      exerciseId: form.get("exercise"),
      duration,
      intensity: form.get("intensity")
    });
    FitnessStorage.save(state);
    showToast("Exercise added to today");
    renderAll();
  });
}

function renderDailyItems() {
  if (!state.daily.length) {
    return `<div class="empty-state">No exercises yet. Choose an exercise to begin today's workout.</div>`;
  }
  return state.daily.map(entry => {
    const exercise = exerciseById(entry.exerciseId);
    return `
      <div class="workout-item">
        <div class="workout-item-symbol">${exerciseInitials(exercise.name)}</div>
        <div><strong>${exercise.name}</strong><span>${entry.duration} min · ${entry.intensity[0] + entry.intensity.slice(1).toLowerCase()}</span></div>
        <div class="workout-calories">${formatNumber(caloriesForEntry(entry))} kcal</div>
        <button class="remove-button" data-remove-daily="${entry.id}" aria-label="Remove ${exercise.name}">
          <svg viewBox="0 0 24 24"><path d="M6 6l12 12M18 6L6 18"/></svg>
        </button>
      </div>`;
  }).join("");
}

function renderWeekly() {
  const days = ["Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"];
  const weeklyCalories = days.reduce((total, day) => total + totalCalories(state.weekly[day] || []), 0);
  document.getElementById("weeklyView").innerHTML = `
    <div class="page-heading">
      <div><h1>Weekly planner</h1><p>Balance movement across your seven-day schedule.</p></div>
      <div class="planner-target">
        <span class="card-kicker">Weekly total</span>
        <strong>${formatNumber(weeklyCalories)} kcal</strong>
        <div class="progress-line"><div class="progress-line-fill" style="width:${FitnessCalculations.progress(weeklyCalories, state.weeklyTarget)}%"></div></div>
      </div>
    </div>
    <div class="planner-grid">
      ${days.map(day => {
        const entries = state.weekly[day] || [];
        return `
          <article class="planner-day">
            <div class="planner-day-header"><div><strong>${day}</strong><span>${formatNumber(totalCalories(entries))} kcal</span></div></div>
            <button class="planner-add" data-add-week="${day}" aria-label="Add exercise to ${day}">
              <svg viewBox="0 0 24 24"><path d="M12 5v14M5 12h14"/></svg>
            </button>
            <div class="planner-items">
              ${entries.length ? entries.map(entry => {
                const exercise = exerciseById(entry.exerciseId);
                return `<div class="planner-item" data-remove-week="${entry.id}" data-week-day="${day}" title="Click to remove">
                  <strong>${exercise.name}</strong>
                  <span>${entry.duration} min · ${entry.intensity}</span>
                </div>`;
              }).join("") : `<div class="planner-day-empty">Rest or add a session</div>`}
            </div>
          </article>`;
      }).join("")}
    </div>`;
}

function openWeeklyExerciseDialog(day) {
  weeklyEditingDay = day;
  const existing = document.getElementById("weeklyDialog");
  if (existing) existing.remove();
  const dialog = document.createElement("dialog");
  dialog.id = "weeklyDialog";
  dialog.innerHTML = `
    <article class="card weekly-dialog-card">
      <div class="card-header"><h2>Add to ${escapeHtml(day)}</h2></div>
      <form id="weeklyForm" style="margin-top:16px">
        <div class="form-grid">
          <div class="field"><label for="weeklyExercise">Exercise</label><select id="weeklyExercise">${EXERCISES.map(exercise => `<option value="${exercise.id}">${exercise.name}</option>`).join("")}</select></div>
          <div class="field"><label for="weeklyDuration">Duration (minutes)</label><input id="weeklyDuration" type="number" min="1" max="300" value="30"></div>
          <div class="field"><label for="weeklyIntensity">Intensity</label><select id="weeklyIntensity"><option value="HIGH">High</option><option value="MEDIUM" selected>Medium</option><option value="LOW">Low</option></select></div>
        </div>
        <div class="form-actions"><button type="button" class="secondary-button" id="closeWeeklyDialog">Cancel</button><button type="submit" class="primary-button">Add exercise</button></div>
      </form>
    </article>`;
  document.body.appendChild(dialog);
  dialog.showModal();
  document.getElementById("closeWeeklyDialog").addEventListener("click", () => dialog.close());
  dialog.addEventListener("click", event => {
    if (event.target === dialog) dialog.close();
  });
  document.getElementById("weeklyForm").addEventListener("submit", event => {
    event.preventDefault();
    const duration = Number(document.getElementById("weeklyDuration").value);
    if (!duration || duration < 1 || duration > 300) {
      showToast("Enter a duration from 1 to 300 minutes.", "error");
      return;
    }
    state.weekly[weeklyEditingDay].push({
      id: `${Date.now()}-${Math.random().toString(16).slice(2)}`,
      exerciseId: document.getElementById("weeklyExercise").value,
      duration,
      intensity: document.getElementById("weeklyIntensity").value
    });
    FitnessStorage.save(state);
    dialog.close();
    showToast(`Exercise added to ${weeklyEditingDay}`);
    renderAll();
  });
}

function renderAll() {
  updateProfileChip();
  renderDashboard();
  if (activeView === "profile") renderProfile();
  if (activeView === "library") renderLibrary();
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
document.getElementById("staticSignOut").addEventListener("click", async () => {
  if (window.location.protocol === "file:") {
    window.location.assign("login.html");
    return;
  }

  try {
    const csrfResponse = await fetch("/api/auth/csrf", {
      credentials: "same-origin",
      headers: { Accept: "application/json" }
    });
    if (csrfResponse.status === 404) {
      window.location.assign("login.html");
      return;
    }
    if (!csrfResponse.ok) {
      throw new Error(`Could not start sign out (${csrfResponse.status}).`);
    }

    const csrf = await csrfResponse.json();
    if (!csrf || typeof csrf.token !== "string" || !csrf.token) {
      throw new Error("The security service returned an invalid token.");
    }

    const logoutResponse = await fetch("/api/auth/logout", {
      method: "POST",
      credentials: "same-origin",
      headers: {
        Accept: "application/json",
        "X-XSRF-TOKEN": csrf.token
      }
    });
    if (!logoutResponse.ok) {
      throw new Error(`Could not sign out (${logoutResponse.status}).`);
    }
    window.location.assign("login.html");
  } catch (error) {
    showToast(error instanceof Error ? error.message : "Could not sign out.", "error");
  }
});

document.addEventListener("click", event => {
  const viewLink = event.target.closest("[data-view-link]");
  if (viewLink) navigate(viewLink.dataset.viewLink);

  const libraryAdd = event.target.closest("[data-add-exercise]");
  if (libraryAdd) {
    navigate("daily");
    requestAnimationFrame(() => {
      const select = document.getElementById("dailyExercise");
      if (select) select.value = libraryAdd.dataset.addExercise;
    });
  }

  const removeDaily = event.target.closest("[data-remove-daily]");
  if (removeDaily) {
    state.daily = state.daily.filter(entry => entry.id !== removeDaily.dataset.removeDaily);
    FitnessStorage.save(state);
    showToast("Exercise removed");
    renderAll();
  }

  const addWeek = event.target.closest("[data-add-week]");
  if (addWeek) openWeeklyExerciseDialog(addWeek.dataset.addWeek);

  const removeWeek = event.target.closest("[data-remove-week]");
  if (removeWeek) {
    const day = removeWeek.dataset.weekDay;
    state.weekly[day] = state.weekly[day].filter(entry => entry.id !== removeWeek.dataset.removeWeek);
    FitnessStorage.save(state);
    showToast("Exercise removed");
    renderAll();
  }
});

renderAll();
navigate(activeView);
