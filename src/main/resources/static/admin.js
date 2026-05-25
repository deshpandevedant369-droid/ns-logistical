const adminState = {
  token: null,
  expiresAt: null,
  licenses: []
};

const $ = (selector) => document.querySelector(selector);

function escapeHtml(value) {
  return String(value ?? "")
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#039;");
}

function notice(message, type = "info") {
  const target = $("#adminNotice") || $("#adminLoginMessage");
  target.textContent = message;
  target.className = `notice ${type === "error" ? "error" : ""}`;
  target.classList.remove("hidden");
}

async function adminApi(path, options = {}) {
  const response = await fetch(path, {
    ...options,
    headers: {
      "Content-Type": "application/json",
      Authorization: `Bearer ${adminState.token}`,
      ...(options.headers || {})
    }
  });
  if (!response.ok) {
    const error = await response.json().catch(() => ({ message: response.statusText }));
    throw new Error(error.message || "Request failed");
  }
  if (response.status === 204) return null;
  return response.json();
}

function formData(form) {
  return Object.fromEntries(new FormData(form).entries());
}

function setAdminSession(session) {
  adminState.token = session.token;
  adminState.expiresAt = session.expiresAt;
  localStorage.setItem("nsAdminSession", JSON.stringify(session));
  $("#adminLogin").classList.add("hidden");
  $("#adminShell").classList.remove("hidden");
}

function clearAdminSession() {
  adminState.token = null;
  adminState.expiresAt = null;
  localStorage.removeItem("nsAdminSession");
  $("#adminShell").classList.add("hidden");
  $("#adminLogin").classList.remove("hidden");
}

async function loadLicenses() {
  const licenses = await adminApi("/api/admin/licenses");
  adminState.licenses = licenses;
  $("#licensesTable").innerHTML = licenses.length ? licenses.map((license) => `
    <tr data-license-id="${license.id}">
      <td>${escapeHtml(license.licenseKey)}</td>
      <td>${escapeHtml(license.company?.name || "Unassigned")}</td>
      <td>${escapeHtml(planLabel(license.plan))}</td>
      <td>${escapeHtml(license.status)}</td>
      <td>${escapeHtml(license.expiresOn)}</td>
      <td>${escapeHtml(license.maxUsers)}</td>
      <td>${escapeHtml(license.activeDevices)}/${escapeHtml(license.maxDevices)}</td>
      <td>
        <button class="action-btn" data-license-action="extend">Extend 30d</button>
        <button class="action-btn" data-license-action="activate">Activate</button>
        <button class="action-btn danger-btn" data-license-action="revoke">Revoke</button>
      </td>
    </tr>
  `).join("") : `<tr><td colspan="8">No licenses yet</td></tr>`;
}

function planLabel(plan) {
  return {
    STARTER: "Starter - 40 vehicles",
    BUSINESS: "Business - 80 vehicles",
    ENTERPRISE: "Enterprise - 100+ vehicles",
    LOCAL: "Local"
  }[plan] || plan;
}

function addDays(dateText, days) {
  const date = new Date(`${dateText}T00:00:00`);
  date.setDate(date.getDate() + days);
  return date.toISOString().slice(0, 10);
}

function bindAdmin() {
  $("#adminLoginForm").addEventListener("submit", async (event) => {
    event.preventDefault();
    try {
      const data = formData(event.currentTarget);
      const session = await fetch("/api/admin/login", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(data)
      }).then(async (response) => {
        if (!response.ok) {
          const error = await response.json().catch(() => ({ message: response.statusText }));
          throw new Error(error.message || "Login failed");
        }
        return response.json();
      });
      setAdminSession(session);
      await loadLicenses();
      notice("Admin login successful");
    } catch (error) {
      const target = $("#adminLoginMessage");
      target.textContent = error.message;
      target.className = "notice error";
      target.classList.remove("hidden");
    }
  });

  $("#licenseForm").addEventListener("submit", async (event) => {
    event.preventDefault();
    try {
      const data = formData(event.currentTarget);
      await adminApi("/api/admin/licenses", {
        method: "POST",
        body: JSON.stringify({
          companyId: data.companyId ? Number(data.companyId) : null,
          plan: data.plan,
          expiresOn: data.expiresOn,
          maxUsers: Number(data.maxUsers),
          maxDevices: Number(data.maxDevices),
          offlineGraceDays: Number(data.offlineGraceDays)
        })
      });
      event.currentTarget.reset();
      await loadLicenses();
      notice("License created successfully");
    } catch (error) {
      notice(error.message, "error");
    }
  });

  $("#adminPasswordForm").addEventListener("submit", async (event) => {
    event.preventDefault();
    try {
      const data = formData(event.currentTarget);
      await adminApi("/api/admin/change-password", {
        method: "POST",
        body: JSON.stringify(data)
      });
      event.currentTarget.reset();
      notice("Admin password updated. Use the new password next login.");
    } catch (error) {
      notice(error.message, "error");
    }
  });

  $("#licensesTable").addEventListener("click", async (event) => {
    const button = event.target.closest("[data-license-action]");
    if (!button) return;
    const row = event.target.closest("[data-license-id]");
    const license = adminState.licenses.find((item) => item.id === Number(row.dataset.licenseId));
    if (!license) return;
    const action = button.dataset.licenseAction;
    const payload = {
      status: action === "revoke" ? "SUSPENDED" : "ACTIVE",
      plan: license.plan,
      expiresOn: action === "extend" ? addDays(license.expiresOn, 30) : license.expiresOn,
      maxUsers: license.maxUsers,
      maxDevices: license.maxDevices,
      offlineGraceDays: license.offlineGraceDays
    };
    try {
      await adminApi(`/api/admin/licenses/${license.id}`, {
        method: "PUT",
        body: JSON.stringify(payload)
      });
      await loadLicenses();
      notice(`License ${action} completed`);
    } catch (error) {
      notice(error.message, "error");
    }
  });

  $("#adminRefreshBtn").addEventListener("click", () => loadLicenses().then(() => notice("Refreshed")).catch((error) => notice(error.message, "error")));
  $("#adminLogoutBtn").addEventListener("click", clearAdminSession);
}

async function initAdmin() {
  bindAdmin();
  const cached = localStorage.getItem("nsAdminSession");
  if (cached) {
    const session = JSON.parse(cached);
    if (session.expiresAt && new Date(session.expiresAt).getTime() > Date.now()) {
      setAdminSession(session);
      await loadLicenses().catch(() => clearAdminSession());
    }
  }
}

initAdmin();
