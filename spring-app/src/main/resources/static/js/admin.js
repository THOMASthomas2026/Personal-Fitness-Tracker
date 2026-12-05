const API = "/api";
const PAGE_TITLES = {
  overview: "Overview",
  users: "User management",
  activity: "Activity overview",
  reports: "Reports & audit",
  profile: "Admin profile"
};
const pageState = { users: 0, audit: 0, sort: "desc", overview: null, account: null, detailId: null };
const userPageSize = 20;
const auditPageSize = 20;
let usersRequestId = 0;
let userSearchTimer = null;

async function api(path, options = {}) {
  const method = (options.method || "GET").toUpperCase();
  const headers = {
    ...(options.body ? { "Content-Type": "application/json" } : {}),
    ...options.headers
  };
  if (!["GET", "HEAD", "OPTIONS"].includes(method)) {
    const cookie = document.cookie.split("; ").find(item => item.startsWith("XSRF-TOKEN="));
    if (cookie) headers["X-XSRF-TOKEN"] = decodeURIComponent(cookie.slice("XSRF-TOKEN=".length));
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
        const body = JSON.parse(text);
        message = body.error || body.detail || body.message || message;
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

function formatDate(value) {
  if (!value) return "Never";
  const date = new Date(value);
  return Number.isNaN(date.getTime())
    ? "Unavailable"
    : new Intl.DateTimeFormat("en-US", { dateStyle: "medium" }).format(date);
}

function initials(email) {
  return (email || "Admin").split("@")[0].slice(0, 1).toUpperCase();
}

function showAlert(message) {
  const alert = document.getElementById("adminAlert");
  alert.textContent = message;
  alert.hidden = false;
}

function clearAlert() {
  const alert = document.getElementById("adminAlert");
  alert.textContent = "";
  alert.hidden = true;
}

function renderStats(elementId, values) {
  document.getElementById(elementId).innerHTML = values.map(item => `
    <article class="admin-stat">
      <span class="admin-stat-label">${escapeHtml(item.label)}</span>
      <strong class="admin-stat-value">${escapeHtml(item.value)}</strong>
      <span class="admin-stat-note">${escapeHtml(item.note)}</span>
    </article>`).join("");
}

function renderBars(elementId, points, labelKey, valueKey) {
  const host = document.getElementById(elementId);
  if (!Array.isArray(points) || points.length === 0) {
    host.innerHTML = '<p class="admin-empty">No activity data available.</p>';
    return;
  }
  const max = Math.max(1, ...points.map(point => Number(point[valueKey]) || 0));
  host.innerHTML = points.map((point, index) => {
    const value = Number(point[valueKey]) || 0;
    const height = value === 0 ? 0 : Math.max(5, Math.round((value / max) * 100));
    const label = labelKey === "date"
      ? new Intl.DateTimeFormat("en-US", { weekday: "short" }).format(new Date(`${point[labelKey]}T12:00:00`))
      : point[labelKey];
    return `<div class="bar-column" title="${escapeHtml(label)}: ${formatNumber(value)}">
      <div class="bar-track"><span class="bar-fill${index === points.length - 1 ? " latest" : ""}" style="height:${height}%"></span></div>
      <strong>${formatNumber(value)}</strong><small>${escapeHtml(label)}</small>
    </div>`;
  }).join("");
}

function renderStatusChart(statuses) {
  const total = statuses.reduce((sum, item) => sum + item.count, 0);
  document.getElementById("statusChart").innerHTML = statuses.map(item => {
    const percent = total ? (item.count / total) * 100 : 0;
    const cssClass = item.status === "SUSPENDED" ? " suspended" : "";
    return `<div class="status-row"><span>${escapeHtml(item.status === "ACTIVE" ? "Active" : "Suspended")}</span>
      <span class="status-track" role="img" aria-label="${formatNumber(item.count)} ${escapeHtml(item.status.toLowerCase())} accounts">
        <span class="status-fill${cssClass}" style="display:block;width:${percent}%"></span>
      </span><strong class="status-count">${formatNumber(item.count)}</strong></div>`;
  }).join("");
}

function auditRowsMarkup(actions) {
  return actions.map(action => `<tr>
    <td>${escapeHtml(action.action.replaceAll("_", " ").toLowerCase().replace(/(^| )\w/g, text => text.toUpperCase()))}</td>
    <td>${escapeHtml(action.actorEmail)}</td>
    <td>${escapeHtml(action.targetEmail)}</td>
    <td>${escapeHtml(formatDate(action.createdAt))}</td>
  </tr>`).join("");
}

function renderOverview(data) {
  pageState.overview = data;
  const total = Number(data.totalUsers) || 0;
  renderStats("overviewStats", [
    { label: "Registered users", value: formatNumber(total), note: "All platform accounts" },
    { label: "Active accounts", value: formatNumber(data.activeUsers), note: "Currently able to sign in" },
    { label: "Suspended accounts", value: formatNumber(data.suspendedUsers), note: "Access currently disabled" },
    { label: "New this month", value: formatNumber(data.newUsersThisMonth), note: "Registrations this month" },
    { label: "Recorded workouts", value: formatNumber(data.totalWorkouts), note: "All recorded workouts" },
    { label: "Average per user", value: formatNumber(data.averageWorkoutsPerUser, 1), note: "Workouts divided by all accounts" }
  ]);
  renderBars("registrationChart", data.registrations, "month", "registrations");
  renderStatusChart(data.accountStatuses || []);
  const actions = data.recentAdminActions || [];
  document.getElementById("recentAuditRows").innerHTML = auditRowsMarkup(actions);
  document.getElementById("recentAuditEmpty").hidden = actions.length > 0;
}

async function loadOverview() {
  const data = await api("/admin/overview");
  renderOverview(data);
  renderStats("activityStats", [
    { label: "Recorded workouts", value: formatNumber(data.totalWorkouts), note: "All recorded workouts" },
    { label: "Registered users", value: formatNumber(data.totalUsers), note: "All platform accounts" },
    { label: "Average workouts per user", value: formatNumber(data.averageWorkoutsPerUser, 1), note: "Platform-wide average" }
  ]);
  renderBars("workoutChart", data.workoutActivity, "date", "workouts");
  renderBars("reportRegistrationChart", data.registrations, "month", "registrations");
}

function userRowsMarkup(users) {
  return users.map(user => {
    const statusClass = user.status === "ACTIVE" ? "active" : "suspended";
    const toggleLabel = user.status === "ACTIVE" ? "Suspend" : "Activate";
    return `<tr>
      <td>${formatNumber(user.id)}</td>
      <td><span class="admin-user-name">${escapeHtml(user.name || "Name not provided")}</span><span class="admin-user-email">${escapeHtml(user.email)}</span></td>
      <td><span class="role-badge">${escapeHtml(user.role)}</span></td>
      <td>${escapeHtml(formatDate(user.registeredAt))}</td>
      <td><span class="status-badge ${statusClass}">${escapeHtml(user.status)}</span></td>
      <td>${escapeHtml(formatDate(user.lastLoginAt))}</td>
      <td>${formatNumber(user.workoutCount)}</td>
      <td><button class="table-action" type="button" data-user-details="${user.id}">Details</button>
        <button class="table-action${user.status === "ACTIVE" ? " danger" : ""}" type="button" data-change-status="${user.id}" data-next-status="${user.status === "ACTIVE" ? "SUSPENDED" : "ACTIVE"}">${toggleLabel}</button></td>
    </tr>`;
  }).join("");
}

function setUsersMessage(message, showTable = false) {
  document.getElementById("usersMessage").textContent = message;
  document.getElementById("usersMessage").hidden = showTable;
  document.getElementById("usersTableWrap").hidden = !showTable;
}

async function loadUsers() {
  const requestId = ++usersRequestId;
  const message = document.getElementById("usersMessage");
  message.textContent = "Loading accounts…";
  message.hidden = false;
  document.getElementById("usersTableWrap").hidden = true;
  document.getElementById("usersEmpty").hidden = true;
  document.getElementById("usersPagination").hidden = true;
  const params = new URLSearchParams({
    page: String(pageState.users),
    size: String(userPageSize),
    sort: "createdAt",
    direction: pageState.sort
  });
  const query = document.getElementById("userSearch").value.trim();
  const role = document.getElementById("roleFilter").value;
  const status = document.getElementById("statusFilter").value;
  if (query) params.set("q", query);
  if (role) params.set("role", role);
  if (status) params.set("status", status);
  try {
    const result = await api(`/admin/users?${params}`);
    if (requestId !== usersRequestId) return;
    const users = result.content || [];
    document.getElementById("userRows").innerHTML = userRowsMarkup(users);
    document.getElementById("usersEmpty").hidden = users.length > 0;
    setUsersMessage("", users.length > 0);
    if (users.length === 0) message.hidden = true;
    const pagination = document.getElementById("usersPagination");
    pagination.hidden = result.totalElements === 0;
    document.getElementById("paginationSummary").textContent =
      `Page ${result.totalPages ? result.number + 1 : 0} of ${result.totalPages} · ${formatNumber(result.totalElements)} accounts`;
    document.getElementById("previousPage").disabled = result.first;
    document.getElementById("nextPage").disabled = result.last || result.totalPages === 0;
  } catch (error) {
    if (requestId !== usersRequestId) return;
    message.textContent = error.message || "Unable to load accounts.";
    message.hidden = false;
    throw error;
  }
}

async function loadAudit() {
  const message = document.getElementById("auditMessage");
  message.textContent = "Loading audit records…";
  message.hidden = false;
  document.getElementById("auditTableWrap").hidden = true;
  document.getElementById("auditEmpty").hidden = true;
  document.getElementById("auditPagination").hidden = true;
  let result;
  try {
    result = await api(`/admin/audit?page=${pageState.audit}&size=${auditPageSize}`);
  } catch (error) {
    message.textContent = error.message || "Unable to load audit records.";
    throw error;
  }
  const rows = result.content || [];
  document.getElementById("auditRows").innerHTML = rows.map(item => `<tr>
    <td>${escapeHtml(formatDate(item.createdAt))}</td>
    <td>${escapeHtml(item.action.replaceAll("_", " ").toLowerCase().replace(/(^| )\w/g, text => text.toUpperCase()))}</td>
    <td>${escapeHtml(item.actorEmail)}</td>
    <td>${escapeHtml(item.targetEmail)}</td>
    <td>${formatNumber(item.targetAccountId)}</td>
  </tr>`).join("");
  message.hidden = true;
  document.getElementById("auditTableWrap").hidden = rows.length === 0;
  document.getElementById("auditEmpty").hidden = rows.length > 0;
  const pagination = document.getElementById("auditPagination");
  pagination.hidden = result.totalElements === 0;
  document.getElementById("auditPaginationSummary").textContent =
    `Page ${result.totalPages ? result.number + 1 : 0} of ${result.totalPages} · ${formatNumber(result.totalElements)} records`;
  document.getElementById("previousAuditPage").disabled = result.first;
  document.getElementById("nextAuditPage").disabled = result.last || result.totalPages === 0;
}

async function showUserDetails(id) {
  const user = await api(`/admin/users/${id}`);
  pageState.detailId = user.id;
  document.getElementById("detailTitle").textContent = user.name || user.email;
  document.getElementById("userDetailBody").innerHTML = `<div class="detail-grid">
    <div class="detail-item"><span>Full name</span><strong>${escapeHtml(user.name || "Not provided")}</strong></div>
    <div class="detail-item"><span>Email address</span><strong>${escapeHtml(user.email)}</strong></div>
    <div class="detail-item"><span>Account ID</span><strong>${formatNumber(user.id)}</strong></div>
    <div class="detail-item"><span>Role</span><strong>${escapeHtml(user.role)}</strong></div>
    <div class="detail-item"><span>Account status</span><strong>${escapeHtml(user.status)}</strong></div>
    <div class="detail-item"><span>Registration date</span><strong>${escapeHtml(formatDate(user.registeredAt))}</strong></div>
    <div class="detail-item"><span>Last login</span><strong>${escapeHtml(formatDate(user.lastLoginAt))}</strong></div>
    <div class="detail-item"><span>Recorded workouts</span><strong>${formatNumber(user.workoutCount)}</strong></div>
  </div>`;
  const actionHost = document.getElementById("detailStatusAction");
  const nextStatus = user.status === "ACTIVE" ? "SUSPENDED" : "ACTIVE";
  actionHost.innerHTML = `<button class="${nextStatus === "SUSPENDED" ? "danger-button" : "primary-button"}" type="button" data-change-status="${user.id}" data-next-status="${nextStatus}">${nextStatus === "SUSPENDED" ? "Suspend account" : "Reactivate account"}</button>`;
  document.getElementById("userDetailDialog").showModal();
}

function confirmStatusChange(email, status) {
  const dialog = document.getElementById("confirmDialog");
  const title = document.getElementById("confirmTitle");
  const message = document.getElementById("confirmMessage");
  const accept = document.getElementById("confirmAccept");
  const suspended = status === "SUSPENDED";
  title.textContent = suspended ? "Suspend this account?" : "Reactivate this account?";
  message.textContent = suspended
    ? `Suspend ${email}? They will no longer be able to access their account.`
    : `Reactivate ${email}? They will be able to sign in again.`;
  accept.textContent = suspended ? "Suspend account" : "Reactivate account";
  accept.classList.toggle("danger-button", suspended);
  accept.classList.toggle("primary-button", !suspended);
  dialog.showModal();
  return new Promise(resolve => {
    const finish = value => {
      dialog.close();
      resolve(value);
    };
    dialog.querySelector("[data-confirm-cancel]").onclick = () => finish(false);
    accept.onclick = () => finish(true);
    dialog.addEventListener("cancel", event => {
      event.preventDefault();
      finish(false);
    }, { once: true });
  });
}

async function updateUserStatus(id, status) {
  let user;
  try {
    user = await api(`/admin/users/${id}`);
  } catch (error) {
    showAlert(error.message || "Unable to load this account.");
    return;
  }
  const confirmed = await confirmStatusChange(user.email, status);
  if (!confirmed) return;
  try {
    await api(`/admin/users/${id}/status`, {
      method: "PATCH",
      body: JSON.stringify({ status })
    });
    clearAlert();
    await Promise.all([loadUsers(), loadOverview()]);
    if (pageState.detailId === user.id) await showUserDetails(user.id);
  } catch (error) {
    showAlert(error.message || "Unable to update account status.");
  }
}

function closeMobileNav() {
  document.getElementById("adminSidebar").classList.remove("open");
  document.getElementById("adminBackdrop").classList.remove("open");
  document.getElementById("adminMenuButton").setAttribute("aria-expanded", "false");
}

async function showPage(page) {
  if (!PAGE_TITLES[page]) return;
  document.querySelectorAll(".admin-view").forEach(section => {
    section.hidden = section.dataset.section !== page;
  });
  document.querySelectorAll(".admin-nav-item[data-page]").forEach(button => {
    button.classList.toggle("active", button.dataset.page === page);
  });
  document.getElementById("adminPageTitle").textContent = PAGE_TITLES[page];
  document.getElementById("adminEyebrow").textContent = "STRIDE ADMINISTRATION";
  closeMobileNav();
  clearAlert();
  try {
    if (page === "overview" || page === "activity") await loadOverview();
    if (page === "users") await loadUsers();
    if (page === "reports") {
      await Promise.all([loadOverview(), loadAudit()]);
    }
  } catch (error) {
    showAlert(error.message || "Unable to load this section.");
  }
}

async function refreshCurrentPage() {
  const active = document.querySelector(".admin-nav-item.active[data-page]");
  if (active) await showPage(active.dataset.page);
}

async function startAdmin() {
  try {
    await api("/auth/csrf");
    const account = await api("/auth/me");
    if (account.role !== "ADMIN") {
      throw new Error("This account is not authorized to use the administrator dashboard.");
    }
    pageState.account = account;
    document.getElementById("adminEmail").textContent = account.email;
    document.getElementById("adminAvatar").textContent = initials(account.email);
    document.getElementById("profileEmail").textContent = account.email;
    document.getElementById("profileAvatar").textContent = initials(account.email);
    document.querySelectorAll(".admin-nav-item[data-page]").forEach(button => {
      button.disabled = false;
    });
    document.getElementById("adminLoading").hidden = true;
    document.querySelector('[data-section="overview"]').hidden = false;
    await showPage("overview");
  } catch (error) {
    document.getElementById("adminLoading").hidden = true;
    showAlert(error.message || "Unable to verify administrator access.");
    if (error.status === 401) {
      const link = document.createElement("a");
      link.href = "/";
      link.className = "admin-return-link";
      link.textContent = "Return to sign in";
      document.getElementById("adminAlert").append(" ", link);
    }
  }
}

document.querySelectorAll(".admin-nav-item[data-page]").forEach(button => {
  button.addEventListener("click", () => void showPage(button.dataset.page));
});
document.querySelectorAll("[data-page-link]").forEach(button => {
  button.addEventListener("click", () => void showPage(button.dataset.pageLink));
});
document.querySelectorAll("[data-refresh]").forEach(button => {
  button.addEventListener("click", () => void refreshCurrentPage());
});
document.getElementById("adminMenuButton").addEventListener("click", () => {
  document.getElementById("adminSidebar").classList.add("open");
  document.getElementById("adminBackdrop").classList.add("open");
  document.getElementById("adminMenuButton").setAttribute("aria-expanded", "true");
});
document.getElementById("adminBackdrop").addEventListener("click", closeMobileNav);
document.addEventListener("keydown", event => {
  if (event.key === "Escape") closeMobileNav();
});
document.getElementById("userSearch").addEventListener("input", () => {
  pageState.users = 0;
  clearTimeout(userSearchTimer);
  userSearchTimer = setTimeout(() => void loadUsers().catch(error => showAlert(error.message)), 250);
});
["roleFilter", "statusFilter"].forEach(id => {
  document.getElementById(id).addEventListener("change", () => {
    pageState.users = 0;
    void loadUsers().catch(error => showAlert(error.message));
  });
});
document.getElementById("sortUsers").addEventListener("click", event => {
  pageState.sort = pageState.sort === "desc" ? "asc" : "desc";
  event.currentTarget.textContent = `Registered: ${pageState.sort === "desc" ? "newest" : "oldest"} first`;
  event.currentTarget.setAttribute("aria-label", `Sort by registration date, ${pageState.sort === "desc" ? "newest" : "oldest"} first`);
  pageState.users = 0;
  void loadUsers().catch(error => showAlert(error.message));
});
document.getElementById("previousPage").addEventListener("click", () => {
  pageState.users = Math.max(0, pageState.users - 1);
  void loadUsers().catch(error => showAlert(error.message));
});
document.getElementById("nextPage").addEventListener("click", () => {
  pageState.users += 1;
  void loadUsers().catch(error => showAlert(error.message));
});
document.getElementById("previousAuditPage").addEventListener("click", () => {
  pageState.audit = Math.max(0, pageState.audit - 1);
  void loadAudit().catch(error => showAlert(error.message));
});
document.getElementById("nextAuditPage").addEventListener("click", () => {
  pageState.audit += 1;
  void loadAudit().catch(error => showAlert(error.message));
});
document.addEventListener("click", event => {
  const details = event.target.closest("[data-user-details]");
  if (details) {
    void showUserDetails(details.dataset.userDetails).catch(error => showAlert(error.message));
    return;
  }
  const statusAction = event.target.closest("[data-change-status]");
  if (statusAction) {
    void updateUserStatus(statusAction.dataset.changeStatus, statusAction.dataset.nextStatus);
  }
});
document.querySelectorAll("[data-close-detail]").forEach(button => {
  button.addEventListener("click", () => document.getElementById("userDetailDialog").close());
});
document.getElementById("userDetailDialog").addEventListener("click", event => {
  if (event.target === event.currentTarget) event.currentTarget.close();
});
document.querySelectorAll("[data-confirm-cancel]").forEach(button => {
  button.addEventListener("click", () => document.getElementById("confirmDialog").close());
});
document.getElementById("adminLogout").addEventListener("click", async () => {
  try {
    await api("/auth/logout", { method: "POST" });
    window.location.assign("/");
  } catch (error) {
    showAlert(error.message || "Unable to sign out.");
  }
});

void startAdmin();
