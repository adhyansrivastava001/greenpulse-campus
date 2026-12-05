const API_BASE = "http://localhost:8080/api";
const DEMO_EMAIL = "demo@greenpulse.edu";
const DEMO_PASSWORD = "GreenPulse17!";

const authScreen = document.getElementById("auth-screen");
const appShell = document.getElementById("app-shell");
const toast = document.getElementById("toast");
const authForm = document.getElementById("auth-form");
const actionForm = document.getElementById("action-form");
const views = ["dashboard", "log", "activity", "leaderboard", "profile"];
const pageTitles = {
  dashboard: "Overview",
  log: "Log an action",
  activity: "My activity",
  leaderboard: "Leaderboard",
  profile: "My profile"
};
const state = {
  authMode: "login",
  user: null,
  catalog: [],
  dashboard: null,
  activities: [],
  leaderboard: null,
  activeView: "dashboard",
  toastTimer: null
};

async function api(path, options = {}) {
  let response;
  try {
    response = await fetch(`${API_BASE}${path}`, {
      ...options,
      credentials: "include",
      headers: { "Content-Type": "application/json", ...options.headers }
    });
  } catch {
    throw new Error("Cannot reach GREENPULSE CAMPUS. Check that the Java backend is running on port 8080.");
  }
  const body = await response.json().catch(() => ({}));
  if (!response.ok) {
    throw new Error(body.message || body.detail || body.error || `The server returned ${response.status}.`);
  }
  return body;
}

function showToast(message, type = "success") {
  toast.textContent = message;
  toast.classList.toggle("error", type === "error");
  toast.classList.add("show");
  clearTimeout(state.toastTimer);
  state.toastTimer = setTimeout(() => toast.classList.remove("show"), 4200);
}

function setBusy(button, busy, label) {
  if (!button.dataset.originalLabel) button.dataset.originalLabel = button.querySelector("span")?.textContent || button.textContent;
  button.disabled = busy;
  const text = button.querySelector("span");
  if (text) text.textContent = busy ? label : button.dataset.originalLabel;
}

function setAuthMode(mode) {
  state.authMode = mode;
  const register = mode === "register";
  document.getElementById("login-tab").classList.toggle("active", !register);
  document.getElementById("register-tab").classList.toggle("active", register);
  document.getElementById("login-tab").setAttribute("aria-selected", String(!register));
  document.getElementById("register-tab").setAttribute("aria-selected", String(register));
  document.getElementById("auth-title").textContent = register ? "Start with one good choice." : "Good to have you back.";
  document.getElementById("auth-subtitle").textContent = register
    ? "Create your campus profile and start building better habits."
    : "Sign in and keep your green streak going.";
  document.getElementById("auth-submit").querySelector("span").textContent = register ? "Create my account" : "Sign in";
  const name = document.getElementById("auth-name");
  const nameLabel = document.getElementById("name-label");
  name.hidden = !register;
  nameLabel.hidden = !register;
  name.required = register;
  document.getElementById("auth-password").setAttribute("autocomplete", register ? "new-password" : "current-password");
}

function profileName(user) {
  return user?.name || user?.displayName || user?.fullName || "Student";
}

function initials(name) {
  return (name || "G").trim().charAt(0).toUpperCase() || "G";
}

function formatKg(value) {
  return Number(value || 0).toLocaleString(undefined, { minimumFractionDigits: 1, maximumFractionDigits: 2 });
}

function formatDate(value, options = { month: "short", day: "numeric", year: "numeric" }) {
  if (!value) return "Today";
  const date = new Date(`${String(value).slice(0, 10)}T12:00:00`);
  return Number.isNaN(date.getTime()) ? String(value) : date.toLocaleDateString(undefined, options);
}

function humanizeId(value) {
  return (value || "Campus action").toLowerCase().split(/[_-]+/).map((part) => part.charAt(0).toUpperCase() + part.slice(1)).join(" ");
}

function actionName(action) {
  return action?.name || action?.title || humanizeId(action?.actionId || action?.id);
}

function actionImpact(action) {
  return Number(action?.co2KgPerUnit ?? action?.estimatedCo2Kg ?? action?.co2SavedKg ?? 0);
}

function activityName(item) {
  return item?.actionName || item?.name || humanizeId(item?.actionId);
}

function activityIcon(item) {
  const action = state.catalog.find((candidate) => (candidate.id || candidate.actionId) === item?.actionId);
  return item?.icon || action?.icon || "✳";
}

function activityRow(item) {
  const row = document.createElement("article");
  row.className = "activity-row";
  const icon = document.createElement("span");
  icon.className = "activity-icon";
  icon.textContent = activityIcon(item);
  const main = document.createElement("span");
  main.className = "activity-main";
  const title = document.createElement("strong");
  title.textContent = activityName(item);
  const detail = document.createElement("span");
  const quantity = Number(item.quantity || 1);
  const unit = item.unitLabel || item.unit || "action";
  detail.textContent = `${formatDate(item.actionDate || item.date)} · ${quantity} ${unit}${item.note ? ` · ${item.note}` : ""}`;
  main.append(title, detail);
  const points = document.createElement("span");
  points.className = "activity-points";
  points.textContent = `+${Number(item.points || 0)} pts`;
  const impact = document.createElement("span");
  impact.className = "activity-impact";
  impact.textContent = `~${formatKg(item.co2SavedKg)} kg CO₂`;
  row.append(icon, main, points, impact);
  return row;
}

function showEmpty(container, title, detail) {
  const empty = document.createElement("div");
  empty.className = "empty-state";
  const heading = document.createElement("strong");
  heading.textContent = title;
  const copy = document.createElement("span");
  copy.textContent = detail;
  empty.append(heading, copy);
  container.replaceChildren(empty);
}

function renderActivity(items, container, limit) {
  container.replaceChildren();
  const displayed = limit ? items.slice(0, limit) : items;
  if (!displayed.length) {
    showEmpty(container, "Your story starts with one small step.", "Log a real-world sustainability action and it will appear here.");
    return;
  }
  displayed.forEach((item) => container.append(activityRow(item)));
}

function renderCatalog() {
  const quickActions = document.getElementById("quick-actions");
  const select = document.getElementById("action-select");
  if (!state.catalog.length) {
    showEmpty(quickActions, "Action catalog unavailable", "Retry after reconnecting to the Java backend.");
    select.innerHTML = '<option value="">Actions could not be loaded</option>';
    return;
  }

  select.replaceChildren(new Option("Choose a real-world action…", ""));
  state.catalog.forEach((action) => {
    const option = new Option(actionName(action), action.id || action.actionId);
    select.add(option);
  });

  quickActions.replaceChildren();
  state.catalog.slice(0, 4).forEach((action) => {
    const item = document.createElement("div");
    item.className = "quick-action";
    const icon = document.createElement("span");
    icon.className = "quick-icon";
    icon.textContent = action.icon || "✳";
    const copy = document.createElement("span");
    const title = document.createElement("strong");
    title.className = "quick-title";
    title.textContent = actionName(action);
    const meta = document.createElement("small");
    meta.className = "quick-meta";
    meta.textContent = `${action.pointsPerUnit ?? action.points ?? 0} pts · per ${action.unitLabel || "action"}`;
    copy.append(title, meta);
    const impact = document.createElement("span");
    impact.className = "quick-impact";
    impact.textContent = `~${formatKg(actionImpact(action))} kg`;
    item.append(icon, copy, impact);
    quickActions.append(item);
  });
  updateSelectedAction();
}

function updateSelectedAction() {
  const action = state.catalog.find((item) => (item.id || item.actionId) === document.getElementById("action-select").value);
  const preview = document.getElementById("selected-action-preview");
  if (!action) {
    preview.innerHTML = '<span class="preview-icon">✳</span><span>Choose an action to see its estimated impact.</span>';
    return;
  }
  const quantity = Math.max(1, Number(document.getElementById("action-quantity").value) || 1);
  const points = Number(action.pointsPerUnit ?? action.points ?? 0) * quantity;
  const impact = actionImpact(action) * quantity;
  const icon = document.createElement("span");
  icon.className = "preview-icon";
  icon.textContent = action.icon || "✳";
  const copy = document.createElement("span");
  copy.className = "preview-copy";
  const title = document.createElement("strong");
  title.textContent = actionName(action);
  const detail = document.createElement("span");
  detail.textContent = `${action.description || "A small choice that makes a difference."} · ${points} pts · ~${formatKg(impact)} kg CO₂`;
  copy.append(title, detail);
  preview.replaceChildren(icon, copy);
}

function renderDashboard(dashboard) {
  state.dashboard = dashboard;
  const user = dashboard.user || state.user || {};
  state.user = { ...state.user, ...user };
  const name = profileName(state.user);
  document.getElementById("welcome-name").textContent = name.split(/\s+/)[0];
  document.getElementById("sidebar-name").textContent = name;
  document.getElementById("sidebar-email").textContent = state.user.email || "";
  document.getElementById("sidebar-avatar").textContent = initials(name);
  document.getElementById("mobile-avatar").textContent = initials(name);
  document.getElementById("stat-points").textContent = Number(dashboard.totalPoints || 0).toLocaleString();
  document.getElementById("stat-carbon").textContent = formatKg(dashboard.co2SavedKg || 0);
  document.getElementById("stat-actions").textContent = Number(dashboard.actionCount || 0).toLocaleString();
  document.getElementById("stat-streak").textContent = Number(dashboard.streak || 0);
  document.getElementById("globe-action-count").textContent = Number(dashboard.actionCount || 0);
  state.activities = dashboard.recentActivities || state.activities;
  renderActivity(state.activities, document.getElementById("recent-activity"), 4);
}

function renderLeaderboard(data) {
  state.leaderboard = data;
  const list = document.getElementById("leaderboard-list");
  const entries = Array.isArray(data) ? data : (data.entries || data.rankings || []);
  const currentUserId = String(state.user?.id ?? data.currentUserId ?? "");
  const currentRank = data.currentUserRank;
  if (!entries.length) {
    showEmpty(list, "The leaderboard is ready for its first action.", "Log an action to add your profile to the campus community.");
    return;
  }
  list.replaceChildren();
  entries.forEach((entry, index) => {
    const row = document.createElement("div");
    const isCurrent = entry.currentUser === true || entry.isCurrentUser === true ||
      (currentUserId && String(entry.userId ?? entry.id ?? "") === currentUserId) ||
      (currentRank != null && Number(entry.rank ?? index + 1) === Number(currentRank));
    row.className = `leader-row${isCurrent ? " current-user" : ""}`;
    const rank = document.createElement("span");
    rank.className = `leader-rank${index < 3 ? " top" : ""}`;
    rank.textContent = `#${entry.rank ?? index + 1}`;
    const person = document.createElement("span");
    person.className = "leader-person";
    const avatar = document.createElement("span");
    avatar.className = "leader-avatar";
    avatar.textContent = initials(entry.name || entry.displayName);
    const nameWrap = document.createElement("span");
    const name = document.createElement("strong");
    name.textContent = entry.name || entry.displayName || "Student";
    nameWrap.append(name);
    if (isCurrent) {
      const you = document.createElement("small");
      you.className = "leader-you";
      you.textContent = "THAT'S YOU";
      nameWrap.append(you);
    }
    person.append(avatar, nameWrap);
    const count = document.createElement("span");
    count.textContent = Number(entry.actionCount || 0).toLocaleString();
    const carbon = document.createElement("span");
    carbon.textContent = `${formatKg(entry.co2SavedKg)} kg`;
    const points = document.createElement("span");
    points.className = "leader-points";
    points.textContent = `${Number(entry.totalPoints ?? entry.points ?? 0).toLocaleString()} pts`;
    row.append(rank, person, count, carbon, points);
    list.append(row);
  });
}

function renderProfile(user) {
  state.user = { ...state.user, ...user };
  const name = profileName(state.user);
  document.getElementById("profile-heading").textContent = name;
  document.getElementById("profile-email").textContent = state.user.email || "";
  document.getElementById("profile-name").value = name;
  document.getElementById("profile-email-input").value = state.user.email || "";
  document.getElementById("profile-avatar").textContent = initials(name);
}

async function refreshDashboard(showLoading = false) {
  const loading = document.getElementById("page-loading");
  if (showLoading) loading.classList.remove("hidden");
  try {
    const dashboard = await api("/dashboard");
    renderDashboard(dashboard);
  } finally {
    if (showLoading) loading.classList.add("hidden");
  }
}

async function loadView(view) {
  if (!views.includes(view)) return;
  state.activeView = view;
  document.querySelectorAll(".page-view").forEach((section) => section.classList.add("hidden"));
  document.getElementById(`view-${view}`).classList.remove("hidden");
  document.querySelectorAll(".nav-link[data-view]").forEach((button) => {
    button.classList.toggle("active", button.dataset.view === view);
  });
  document.getElementById("page-label").textContent = pageTitles[view];

  if (view === "dashboard") {
    await refreshDashboard(true);
  } else if (view === "log") {
    await ensureCatalog();
  } else if (view === "activity") {
    const response = await api("/activities");
    state.activities = Array.isArray(response) ? response : (response.entries || response.activities || []);
    document.getElementById("history-count").textContent = `${state.activities.length} ${state.activities.length === 1 ? "action" : "actions"}`;
    renderActivity(state.activities, document.getElementById("full-activity"));
  } else if (view === "leaderboard") {
    renderLeaderboard(await api("/leaderboard"));
  } else if (view === "profile") {
    renderProfile(await api("/profile"));
  }
}

async function ensureCatalog() {
  if (!state.catalog.length) {
    const response = await api("/actions");
    state.catalog = Array.isArray(response) ? response : (response.actions || []);
    renderCatalog();
  }
}

async function enterApp(user) {
  state.user = user;
  await ensureCatalog();
  await loadView("dashboard");
  authScreen.classList.add("hidden");
  appShell.classList.remove("hidden");
}

async function handleAuth(event) {
  event.preventDefault();
  const button = document.getElementById("auth-submit");
  const formData = new FormData(authForm);
  const payload = {
    email: String(formData.get("email") || "").trim(),
    password: String(formData.get("password") || "")
  };
  if (state.authMode === "register") payload.name = String(formData.get("name") || "").trim();
  setBusy(button, true, state.authMode === "register" ? "Creating account…" : "Signing in…");
  try {
    const user = await api(state.authMode === "register" ? "/auth/register" : "/auth/login", {
      method: "POST",
      body: JSON.stringify(payload)
    });
    await enterApp(user);
    showToast(state.authMode === "register" ? "Welcome to GreenPulse. Your profile is ready." : "Welcome back. Let’s keep the good energy going.");
  } catch (error) {
    showToast(error.message, "error");
  } finally {
    setBusy(button, false, "");
  }
}

async function handleDemo() {
  document.getElementById("auth-email").value = DEMO_EMAIL;
  document.getElementById("auth-password").value = DEMO_PASSWORD;
  setAuthMode("login");
  await handleAuth(new Event("submit", { cancelable: true }));
}

async function handleAction(event) {
  event.preventDefault();
  const form = event.currentTarget;
  if (!form.reportValidity()) return;
  const button = document.getElementById("action-submit");
  const data = new FormData(form);
  const payload = {
    actionId: String(data.get("actionId")),
    quantity: Number(data.get("quantity")),
    date: String(data.get("date")),
    note: String(data.get("note") || "").trim()
  };
  setBusy(button, true, "Saving your action…");
  const message = document.getElementById("action-message");
  message.textContent = "";
  message.classList.remove("error");
  try {
    const saved = await api("/activities", { method: "POST", body: JSON.stringify(payload) });
    state.activities.unshift(saved);
    form.reset();
    document.getElementById("action-date").value = new Date().toISOString().slice(0, 10);
    document.getElementById("action-quantity").value = "1";
    updateSelectedAction();
    message.textContent = `Saved: +${Number(saved.points || 0)} points and ~${formatKg(saved.co2SavedKg)} kg CO₂ estimated.`;
    await refreshDashboard();
    showToast("Action saved. Your impact totals are up to date.");
  } catch (error) {
    message.textContent = error.message;
    message.classList.add("error");
  } finally {
    setBusy(button, false, "");
  }
}

async function handleProfileSave(event) {
  event.preventDefault();
  const button = document.getElementById("profile-save");
  const message = document.getElementById("profile-message");
  const name = document.getElementById("profile-name").value.trim();
  if (!name) {
    message.textContent = "Please enter your display name.";
    message.classList.add("error");
    return;
  }
  message.textContent = "";
  message.classList.remove("error");
  setBusy(button, true, "Saving…");
  try {
    const user = await api("/profile", { method: "PUT", body: JSON.stringify({ name }) });
    renderProfile(user);
    renderDashboard({ ...state.dashboard, user });
    message.textContent = "Your profile has been updated.";
    showToast("Profile saved.");
  } catch (error) {
    message.textContent = error.message;
    message.classList.add("error");
  } finally {
    setBusy(button, false, "");
  }
}

async function logout() {
  try {
    await api("/auth/logout", { method: "POST", body: "{}" });
  } catch (error) {
    showToast(error.message, "error");
    return;
  }
  state.user = null;
  state.dashboard = null;
  appShell.classList.add("hidden");
  authScreen.classList.remove("hidden");
  authForm.reset();
  setAuthMode("login");
  showToast("You’ve signed out. See you next time.");
}

async function bootstrap() {
  try {
    const user = await api("/auth/me");
    await enterApp(user);
  } catch (error) {
    if (!/401|unauthorized|authentication|log in/i.test(error.message)) showToast(error.message, "error");
  }
}

document.getElementById("login-tab").addEventListener("click", () => setAuthMode("login"));
document.getElementById("register-tab").addEventListener("click", () => setAuthMode("register"));
authForm.addEventListener("submit", handleAuth);
document.getElementById("demo-login").addEventListener("click", handleDemo);
actionForm.addEventListener("submit", handleAction);
document.getElementById("action-select").addEventListener("change", updateSelectedAction);
document.getElementById("action-quantity").addEventListener("input", updateSelectedAction);
document.getElementById("quantity-minus").addEventListener("click", () => {
  const input = document.getElementById("action-quantity");
  input.value = String(Math.max(1, Number(input.value || 1) - 1));
  updateSelectedAction();
});
document.getElementById("quantity-plus").addEventListener("click", () => {
  const input = document.getElementById("action-quantity");
  input.value = String(Math.min(100, Number(input.value || 1) + 1));
  updateSelectedAction();
});
document.getElementById("profile-form").addEventListener("submit", handleProfileSave);
document.getElementById("logout-button").addEventListener("click", logout);
document.getElementById("profile-logout").addEventListener("click", logout);
document.querySelectorAll("[data-view]").forEach((button) => {
  button.addEventListener("click", async () => {
    try {
      await loadView(button.dataset.view);
      window.scrollTo({ top: 0, behavior: "smooth" });
    } catch (error) {
      showToast(error.message, "error");
    }
  });
});
document.querySelectorAll("[data-go]").forEach((button) => {
  button.addEventListener("click", async () => {
    try {
      await loadView(button.dataset.go);
      window.scrollTo({ top: 0, behavior: "smooth" });
    } catch (error) {
      showToast(error.message, "error");
    }
  });
});
document.getElementById("action-date").value = new Date().toISOString().slice(0, 10);
bootstrap();
