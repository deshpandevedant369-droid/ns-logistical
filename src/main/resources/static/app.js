const state = {
  company: null,
  token: null,
  expiresAt: null,
  license: null,
  overview: null,
  selectedShipment: null
};

const $ = (selector) => document.querySelector(selector);
const $$ = (selector) => Array.from(document.querySelectorAll(selector));

function escapeHtml(value) {
  return String(value ?? "")
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#039;");
}

async function api(path, options = {}) {
  const authHeaders = state.token ? { Authorization: `Bearer ${state.token}` } : {};
  let response;
  try {
    response = await fetch(path, {
      headers: { "Content-Type": "application/json", ...authHeaders, ...(options.headers || {}) },
      ...options
    });
  } catch (error) {
    showServiceError();
    throw new Error("Service unavailable. Please check internet/backend connection.");
  }
  if (!response.ok) {
    const error = await response.json().catch(() => ({ message: response.statusText }));
    throw new Error(error.message || "Request failed");
  }
  if (response.status === 204) return null;
  return response.json();
}

function showServiceError() {
  const existing = $(".service-error");
  if (existing) return;
  const div = document.createElement("div");
  div.className = "service-error";
  div.innerHTML = `<div><strong>Service unavailable</strong><span>The NS Logistical backend or cloud server is not reachable.</span><button type="button">Retry</button></div>`;
  document.body.appendChild(div);
  div.querySelector("button").addEventListener("click", () => window.location.reload());
}

function formData(form) {
  return Object.fromEntries(new FormData(form).entries());
}

function selectedCompanyId() {
  return state.company?.id || null;
}

function requireCompany() {
  if (!state.company?.id) throw new Error("Login first");
  return state.company.id;
}

function money(value) {
  return Number(value || 0).toLocaleString("en-IN", {
    style: "currency",
    currency: "INR",
    maximumFractionDigits: 2
  });
}

function showNotice(message, type = "info") {
  const notice = $("#notice");
  notice.textContent = message;
  notice.className = `notice ${type === "error" ? "error" : ""}`;
  window.clearTimeout(showNotice.timer);
  showNotice.timer = window.setTimeout(() => notice.classList.add("hidden"), 4200);
}

function showEntryPopup(message) {
  const existing = $(".save-popup");
  if (existing) existing.remove();
  const popup = document.createElement("div");
  popup.className = "save-popup";
  popup.innerHTML = `
    <div class="save-popup-card">
      <strong>${escapeHtml(message)}</strong>
      <span>Records refreshed. The latest entry is now visible in the list.</span>
      <button type="button">OK</button>
    </div>
  `;
  document.body.appendChild(popup);
  const close = () => popup.remove();
  popup.querySelector("button").addEventListener("click", close);
  window.setTimeout(close, 2600);
}

function showLoginMessage(message, type = "error") {
  const existing = $(".login-message");
  if (existing) existing.remove();
  const div = document.createElement("div");
  div.className = `notice login-message ${type === "error" ? "error" : ""}`;
  div.textContent = message;
  $("#loginScreen").prepend(div);
  window.setTimeout(() => div.remove(), 4200);
}

function badge(value) {
  const text = escapeHtml(value);
  const good = ["AVAILABLE", "DELIVERED", "ACTIVE", true].includes(value);
  const warn = ["BOOKED", "IN_TRANSIT", "ON_TRIP"].includes(value);
  const danger = ["MAINTENANCE", "OFF_SHIFT", "CANCELLED"].includes(value);
  return `<span class="badge ${good ? "good" : warn ? "warn" : danger ? "danger" : ""}">${text}</span>`;
}

function rows(items, emptyText, render) {
  if (!items || items.length === 0) {
    return `<tr><td colspan="8">${escapeHtml(emptyText)}</td></tr>`;
  }
  return items.map(render).join("");
}

function showView(viewName) {
  if (!canUseView(viewName)) {
    showSubscriptionRequired();
    viewName = "subscription";
  }
  $$(".nav-item").forEach((item) => item.classList.toggle("active", item.dataset.view === viewName));
  $$(".view").forEach((view) => view.classList.remove("active"));
  $(`#view-${viewName}`).classList.add("active");
}

function hasActiveSubscription() {
  return state.license && state.license.status === "ACTIVE";
}

function canUseView(viewName) {
  return ["dashboard", "subscription", "audit"].includes(viewName) || hasActiveSubscription();
}

function showSubscriptionRequired() {
  showNotice("Subscription key is needed. Enter the admin-issued key in the Subscription tab.", "error");
  const panel = $("#subscriptionPanel");
  if (panel) {
    panel.insertAdjacentHTML("afterbegin", `<section class="notice error subscription-lock">Subscription required before using this function.</section>`);
    window.setTimeout(() => $(".subscription-lock")?.remove(), 5000);
  }
}

function companyPayload(data) {
  return {
    name: data.name,
    contactName: data.contactName,
    phone: data.phone,
    email: data.email,
    address: data.address,
    gstNumber: data.gstNumber || null,
    bankDetails: data.bankDetails || null,
    paymentDetails: data.paymentDetails || null,
    logoPath: data.logoPath || null,
    loginId: data.loginId,
    password: data.password
  };
}

function setSession(sessionOrCompany) {
  const company = sessionOrCompany.company || sessionOrCompany;
  state.company = company;
  state.token = sessionOrCompany.token || state.token;
  state.expiresAt = sessionOrCompany.expiresAt || state.expiresAt;
  state.license = sessionOrCompany.license || state.license;
  window.localStorage.setItem("nsSession", JSON.stringify({
    company: state.company,
    token: state.token,
    expiresAt: state.expiresAt,
    license: state.license
  }));
  $("#loginScreen").classList.add("hidden");
  $("#appShell").classList.remove("hidden");
}

function clearSession() {
  state.company = null;
  state.token = null;
  state.expiresAt = null;
  state.license = null;
  state.overview = null;
  window.localStorage.removeItem("nsSession");
  window.localStorage.removeItem("nsCompany");
  $("#appShell").classList.add("hidden");
  $("#loginScreen").classList.remove("hidden");
}

function deviceId() {
  const existing = window.localStorage.getItem("nsDeviceId");
  if (existing) return existing;
  const generated = crypto.randomUUID ? crypto.randomUUID() : `device-${Date.now()}-${Math.random().toString(16).slice(2)}`;
  window.localStorage.setItem("nsDeviceId", generated);
  return generated;
}

async function login(loginId, password, licenseKey = "") {
  const session = await api("/api/auth/login", {
    method: "POST",
    body: JSON.stringify({
      loginId,
      password,
      licenseKey: licenseKey || null,
      deviceId: deviceId(),
      deviceName: navigator.userAgent.slice(0, 120)
    })
  });
  if (licenseKey) window.localStorage.setItem("nsLicenseKey", licenseKey);
  setSession(session);
  await loadData();
}

async function loadData() {
  if (!state.company?.id) return;
  state.overview = await api(`/api/companies/${state.company.id}/overview`);
  state.company = state.overview.company;
  window.localStorage.setItem("nsSession", JSON.stringify({
    company: state.company,
    token: state.token,
    expiresAt: state.expiresAt,
    license: state.license
  }));
  renderAll();
  $("#connectionStatus").textContent = "System online";
  $(".status-dot").classList.add("online");
}

function renderCompanySelect() {
  $("#companySelect").innerHTML = `<option value="${state.company.id}">${escapeHtml(state.company.name)}</option>`;
}

function renderAll() {
  const overview = state.overview;
  const employees = overview?.employees || [];
  const trucks = overview?.trucks || [];
  const drivers = overview?.drivers || [];
  const clients = overview?.clients || [];
  const bookings = overview?.deliveries || [];

  renderCompanySelect();
  $("#statCompanies").textContent = clients.length;
  $("#statEmployees").textContent = employees.length;
  $("#statTrucks").textContent = trucks.filter((truck) => truck.status === "AVAILABLE").length;
  $("#statDeliveries").textContent = bookings.filter((booking) => ["BOOKED", "IN_TRANSIT"].includes(booking.status)).length;

  $("#companySnapshot").innerHTML = overview
    ? `
      <div class="summary-row"><span>Company</span><strong>${escapeHtml(overview.company.name)}</strong></div>
      <div class="summary-row"><span>Login ID</span><strong>${escapeHtml(overview.company.loginId)}</strong></div>
      <div class="summary-row"><span>Contact</span><strong>${escapeHtml(overview.company.contactName)}</strong></div>
      <div class="summary-row"><span>Phone</span><strong>${escapeHtml(overview.company.phone)}</strong></div>
      <div class="summary-row"><span>GST</span><strong>${escapeHtml(overview.company.gstNumber || "Not set")}</strong></div>
    `
    : `<div class="summary-row"><span>No company</span><strong>Login required</strong></div>`;

  $("#recentDeliveries").innerHTML = bookings.length
    ? bookings.slice(-5).reverse().map((booking) => `
      <div class="summary-row">
        <span>${escapeHtml(booking.origin)} to ${escapeHtml(booking.destination)}</span>
        <strong>${badge(booking.status)}</strong>
      </div>
    `).join("")
    : `<div class="summary-row"><span>No deliveries</span><strong>Ready</strong></div>`;

  $("#employeesTable").innerHTML = rows(employees, "No employees for this company", (employee) => `
    <tr><td>${escapeHtml(employee.fullName)}</td><td>${escapeHtml(employee.role)}</td><td>${escapeHtml(employee.phone)}</td><td>${escapeHtml(employee.email)}</td><td>${badge(employee.active ? "ACTIVE" : "INACTIVE")}</td><td><button class="action-btn" data-edit-employee="${employee.id}">Edit</button> <button class="action-btn danger-btn" data-delete-employee="${employee.id}">Delete</button></td></tr>
  `);

  $("#trucksTable").innerHTML = rows(trucks, "No trucks for this company", (truck) => `
    <tr>
      <td>${escapeHtml(truck.registrationNumber)}</td>
      <td>${escapeHtml(truck.capacityTons)} tons</td>
      <td>${escapeHtml(truck.fuelConsumptionKmPerLiter || 0)}</td>
      <td>${money(truck.fuelCostPerLiter || 0)}</td>
      <td>${badge(truck.status)}</td>
      <td>${escapeHtml(truck.insuranceExpiryDate || "Not set")}</td>
      <td><button class="action-btn" data-edit-truck="${truck.id}">Edit</button> <button class="action-btn danger-btn" data-delete-truck="${truck.id}">Delete</button></td>
    </tr>
  `);

  $("#driversTable").innerHTML = rows(drivers, "No drivers for this company", (driver) => `
    <tr><td>${escapeHtml(driver.fullName)}</td><td>${escapeHtml(driver.licenseNumber)}</td><td>${escapeHtml(driver.assignedTruck?.registrationNumber || "Not assigned")}</td><td>${escapeHtml(driver.licenseExpiryDate)}</td><td>${escapeHtml(driver.phone)}</td><td>${badge(driver.availability)}</td><td><button class="action-btn" data-edit-driver="${driver.id}">Edit</button> <button class="action-btn danger-btn" data-delete-driver="${driver.id}">Delete</button></td></tr>
  `);

  $("#clientsTable").innerHTML = rows(clients, "No clients for this company", (client) => `
    <tr><td><button class="ghost-btn action-btn" data-customer="${escapeHtml(client.customerCode || "")}">${escapeHtml(client.customerCode || "PENDING")}</button></td><td>${escapeHtml(client.name)}</td><td>${escapeHtml(client.contactName)}</td><td>${escapeHtml(client.phone)}</td><td>${escapeHtml(client.email)}</td><td>${escapeHtml(client.billingAddress)}</td><td><button class="action-btn" data-edit-client="${client.id}">Edit</button> <button class="action-btn danger-btn" data-delete-client="${client.id}">Delete</button></td></tr>
  `);

  $("#bookingsTable").innerHTML = rows(bookings, "No deliveries for this company", (booking) => `
    <tr>
      <td><button class="ghost-btn action-btn" data-shipment="${escapeHtml(booking.shipmentCode || "")}">${escapeHtml(booking.shipmentCode || "PENDING")}</button></td>
      <td>${escapeHtml(booking.origin)} to ${escapeHtml(booking.destination)}</td>
      <td>${escapeHtml(booking.client?.name)}</td>
      <td>${escapeHtml(booking.truck?.registrationNumber)}</td>
      <td>${escapeHtml(booking.driver?.fullName)}</td>
      <td>${money(booking.rate)}</td>
      <td>${badge(booking.status)}</td>
      <td>${booking.status !== "DELIVERED" && booking.status !== "CANCELLED" ? `<button class="action-btn" data-deliver="${booking.id}">Mark Delivered</button>` : ""}</td>
    </tr>
  `);

  $("#billingTable").innerHTML = rows(bookings, "No billing records yet", (booking) => `
    <tr>
      <td>${escapeHtml(booking.invoiceNumber || booking.shipmentCode || "PENDING")}</td>
      <td>${escapeHtml(booking.client?.name)}</td>
      <td>${escapeHtml(booking.origin)} to ${escapeHtml(booking.destination)}</td>
      <td>${money(booking.invoiceTotal || booking.rate)}</td>
      <td>${money(booking.amountPaid || 0)}</td>
      <td>${money(booking.outstandingBalance || 0)}</td>
      <td>${badge(booking.paymentStatus || "UNPAID")}</td>
      <td>${badge(booking.status)}</td>
      <td><button class="action-btn" data-edit-billing="${booking.id}">Edit</button> <button class="action-btn" data-invoice="${escapeHtml(booking.shipmentCode || "")}">PDF</button></td>
    </tr>
  `);

  renderBookingSelects(clients, trucks, drivers);
  renderCostSelects(trucks);
  renderDriverTruckSelects(trucks);
  renderAlerts(trucks, drivers);
  renderLedger(clients, bookings);
  renderSubscription();
  loadReports().catch(() => {});
  loadAudit().catch(() => {});
  loadUsers().catch(() => {});
  loadBackupStatus().catch(() => {});
  renderOnboarding(clients, trucks, drivers);
}

function isSoon(dateValue, days = 30) {
  if (!dateValue) return false;
  const date = new Date(dateValue);
  const now = new Date();
  const limit = new Date();
  limit.setDate(limit.getDate() + days);
  return date >= now && date <= limit;
}

function isExpired(dateValue) {
  return dateValue && new Date(dateValue) < new Date();
}

function renderAlerts(trucks, drivers) {
  const truckAlerts = trucks.flatMap((truck) => [
    ["Insurance", truck.insuranceExpiryDate],
    ["Fitness", truck.fitnessExpiryDate],
    ["Permit", truck.permitExpiryDate],
    ["PUC", truck.pucExpiryDate],
    ["Road Tax", truck.roadTaxExpiryDate]
  ].filter(([, date]) => isSoon(date) || isExpired(date)).map(([name, date]) => ({ title: `${truck.registrationNumber} ${name}`, date })));
  const driverAlerts = drivers
    .filter((driver) => isSoon(driver.licenseExpiryDate) || isExpired(driver.licenseExpiryDate))
    .map((driver) => ({ title: `${driver.fullName} license`, date: driver.licenseExpiryDate }));
  $("#alertsPanel").innerHTML = `
    <section class="panel"><h3>Truck Documents</h3><div class="summary-list">${truckAlerts.length ? truckAlerts.map((item) => `<div class="summary-row"><span>${escapeHtml(item.title)}</span><strong>${badge(isExpired(item.date) ? "EXPIRED" : item.date)}</strong></div>`).join("") : `<div class="summary-row"><span>No truck document alerts</span><strong>Clear</strong></div>`}</div></section>
    <section class="panel"><h3>Driver Licenses</h3><div class="summary-list">${driverAlerts.length ? driverAlerts.map((item) => `<div class="summary-row"><span>${escapeHtml(item.title)}</span><strong>${badge(isExpired(item.date) ? "EXPIRED" : item.date)}</strong></div>`).join("") : `<div class="summary-row"><span>No driver license alerts</span><strong>Clear</strong></div>`}</div></section>
  `;
}

function renderLedger(clients, bookings) {
  $("#ledgerPanel").innerHTML = clients.length ? clients.map((client) => {
    const clientBookings = bookings.filter((booking) => booking.client?.id === client.id);
    const billed = clientBookings.reduce((sum, booking) => sum + Number(booking.invoiceTotal || booking.rate || 0), 0);
    const paid = clientBookings.reduce((sum, booking) => sum + Number(booking.amountPaid || 0), 0);
    return `
      <section class="detail-card">
        <h3>${escapeHtml(client.name)} <small>${escapeHtml(client.customerCode || "")}</small></h3>
        <dl>
          <dt>Total Billed</dt><dd>${money(billed)}</dd>
          <dt>Paid</dt><dd>${money(paid)}</dd>
          <dt>Balance</dt><dd>${money(billed - paid)}</dd>
          <dt>Shipments</dt><dd>${clientBookings.length}</dd>
        </dl>
      </section>
    `;
  }).join("") : `<section class="detail-card full"><h3>No customer ledger yet</h3></section>`;
}

function renderSubscription() {
  const license = state.license;
  const cachedKey = window.localStorage.getItem("nsLicenseKey");
  $("#subscriptionPanel").innerHTML = `
    <form id="licenseActivationForm" class="panel form-grid">
      <h3 class="wide">Activate Subscription</h3>
      <label class="wide">Subscription Key<input name="licenseKey" required placeholder="NS-XXXX-XXXX-XXXX-XXXX" value="${escapeHtml(cachedKey || "")}"></label>
      <button type="submit">Activate Key</button>
    </form>
    <section class="panel"><h3>Current Plan</h3><div class="summary-list">
      <div class="summary-row"><span>Plan</span><strong>${escapeHtml(license?.plan || "LOCAL / NOT CONNECTED")}</strong></div>
      <div class="summary-row"><span>Status</span><strong>${badge(license?.status || "LOCAL")}</strong></div>
      <div class="summary-row"><span>Package Taken Date</span><strong>${license?.createdAt ? escapeHtml(new Date(license.createdAt).toLocaleDateString()) : "Not activated"}</strong></div>
      <div class="summary-row"><span>Next Renew Date</span><strong>${escapeHtml(license?.expiresOn || "Not activated")}</strong></div>
      <div class="summary-row"><span>Devices</span><strong>${escapeHtml(license ? `${license.activeDevices}/${license.maxDevices}` : "Local mode")}</strong></div>
      <div class="summary-row"><span>Saved License</span><strong>${escapeHtml(cachedKey || "Not stored")}</strong></div>
    </div></section>
    <section class="panel"><h3>Plans</h3><div class="summary-list">
      <div class="summary-row"><span>Starter Fleet</span><strong>Up to 40 vehicles</strong></div>
      <div class="summary-row"><span>Business Fleet</span><strong>Up to 80 vehicles</strong></div>
      <div class="summary-row"><span>Enterprise Fleet</span><strong>100+ vehicles</strong></div>
    </div></section>
    <section class="panel"><h3>Renewal</h3><p class="muted-text">${license ? "Contact NS Technologies before expiry to renew this subscription." : "Enter the subscription key provided by NS admin to unlock employees, trucks, drivers, customers, deliveries, billing, backup, and reports."}</p></section>
  `;
}

function renderOnboarding(clients, trucks, drivers) {
  const missing = [];
  if (!state.company) missing.push("Create company");
  if (!trucks.length) missing.push("Add first truck");
  if (!drivers.length) missing.push("Add first driver");
  if (!clients.length) missing.push("Add first customer");
  const target = $("#companySnapshot");
  if (target && missing.length) {
    target.innerHTML += `<div class="summary-row"><span>Onboarding</span><strong>${escapeHtml(missing.join(" -> "))}</strong></div>`;
  }
}

async function loadReports() {
  if (!state.company?.id || !$("#reportsPanel")) return;
  const report = await api(`/api/reports/dashboard?companyId=${state.company.id}`);
  $("#reportsPanel").innerHTML = `
    <section class="panel"><h3>Financials</h3><div class="summary-list">
      <div class="summary-row"><span>Revenue</span><strong>${money(report.monthlyRevenue)}</strong></div>
      <div class="summary-row"><span>Pending Payments</span><strong>${money(report.pendingPayments)}</strong></div>
      <div class="summary-row"><span>Profit / Loss</span><strong>${money(report.profitLoss)}</strong></div>
    </div></section>
    <section class="panel"><h3>Utilization</h3><div class="summary-list">
      <div class="summary-row"><span>Active Deliveries</span><strong>${escapeHtml(report.activeDeliveries)}</strong></div>
      <div class="summary-row"><span>Available Trucks</span><strong>${escapeHtml(report.availableTrucks)}</strong></div>
      <div class="summary-row"><span>Driver Utilization</span><strong>${escapeHtml(report.driverUtilizationPercent)}%</strong></div>
      <div class="summary-row"><span>Truck Utilization</span><strong>${escapeHtml(report.truckUtilizationPercent)}%</strong></div>
    </div></section>
    <section class="panel"><h3>Top Customers</h3><div class="summary-list">${report.topCustomers.length ? report.topCustomers.map((item) => `<div class="summary-row"><span>${escapeHtml(item.customerName)}</span><strong>${money(item.amount)}</strong></div>`).join("") : `<div class="summary-row"><span>No customer revenue yet</span><strong>New</strong></div>`}</div></section>
  `;
}

async function loadAudit() {
  if (!state.company?.id || !$("#auditTable")) return;
  const logs = await api(`/api/audit?companyId=${state.company.id}`);
  $("#auditTable").innerHTML = rows(logs, "No audit entries yet", (log) => `<tr><td>${escapeHtml(new Date(log.createdAt).toLocaleString())}</td><td>${escapeHtml(log.actor)}</td><td>${escapeHtml(log.action)}</td><td>${escapeHtml(log.path)}</td><td>${escapeHtml(log.status)}</td></tr>`);
}

async function loadUsers() {
  if (!state.company?.id || !$("#usersTable")) return;
  const users = await api(`/api/users?companyId=${state.company.id}`);
  $("#usersTable").innerHTML = rows(users, "No users yet", (user) => `<tr><td>${escapeHtml(user.fullName)}</td><td>${escapeHtml(user.email)}</td><td>${escapeHtml(user.role)}</td><td>${badge(user.active ? "ACTIVE" : "INACTIVE")}</td></tr>`);
}

async function loadBackupStatus() {
  if (!$("#backupPanel")) return;
  const status = await api("/api/backups/status");
  const backups = await api("/api/backups").catch(() => []);
  $("#backupPanel").innerHTML = `<section class="panel"><h3>${escapeHtml(status.mode.toUpperCase())} Backup</h3><div class="summary-list">
    <div class="summary-row"><span>Last Backup</span><strong>${escapeHtml(status.lastBackupFile || "None")}</strong></div>
    <div class="summary-row"><span>Time</span><strong>${status.lastBackupAt ? escapeHtml(new Date(status.lastBackupAt).toLocaleString()) : "Not created"}</strong></div>
    <div class="summary-row"><span>Status</span><strong>${escapeHtml(status.message)}</strong></div>
  </div></section>
  <section class="panel"><h3>Restore Backup</h3><div class="summary-list">
    ${backups.length ? backups.map((backup) => `<div class="summary-row"><span>${escapeHtml(backup.fileName)}<small>${escapeHtml(new Date(backup.createdAt).toLocaleString())}</small></span><button type="button" data-restore-backup="${escapeHtml(backup.fileName)}">Restore</button></div>`).join("") : `<div class="summary-row"><span>No backup files yet</span><strong>Create one first</strong></div>`}
  </div></section>`;
}

function renderShipmentDetail(booking) {
  state.selectedShipment = booking;
  const company = booking.company || state.company || {};
  $("#shipmentDetail").innerHTML = `
    <section class="detail-card full print-area">
      <h3>Shipment ${escapeHtml(booking.shipmentCode || "PENDING")}</h3>
      <p class="muted-text">${escapeHtml(company.name || "NS Logistical Solution")} | GST: ${escapeHtml(company.gstNumber || "Not set")}</p>
      <dl>
        <dt>Status</dt><dd>${badge(booking.status)}</dd>
        <dt>Route</dt><dd>${escapeHtml(booking.origin)} to ${escapeHtml(booking.destination)}</dd>
        <dt>Amount</dt><dd>${money(booking.rate)}</dd>
        <dt>Invoice</dt><dd>${escapeHtml(booking.invoiceNumber || "Pending")}</dd>
        <dt>GST</dt><dd>${escapeHtml(booking.gstPercent || 0)}%</dd>
        <dt>Total</dt><dd>${money(booking.invoiceTotal || booking.rate)}</dd>
        <dt>Paid</dt><dd>${money(booking.amountPaid || 0)}</dd>
        <dt>Balance</dt><dd>${money(booking.outstandingBalance || 0)}</dd>
        <dt>Created</dt><dd>${escapeHtml(new Date(booking.createdAt).toLocaleString())}</dd>
        <dt>Delivered</dt><dd>${booking.deliveredAt ? escapeHtml(new Date(booking.deliveredAt).toLocaleString()) : "Not delivered"}</dd>
      </dl>
    </section>
    <section class="detail-card">
      <h3>Billing Details</h3>
      <dl>
        <dt>Billing Name</dt><dd>${escapeHtml(booking.client?.name)}</dd>
        <dt>Contact</dt><dd>${escapeHtml(booking.client?.contactName)}</dd>
        <dt>Phone</dt><dd>${escapeHtml(booking.client?.phone)}</dd>
        <dt>Company</dt><dd>${escapeHtml(booking.company?.name)}</dd>
        <dt>Bank</dt><dd>${escapeHtml(company.bankDetails || "Not set")}</dd>
        <dt>Payment Details</dt><dd>${escapeHtml(company.paymentDetails || "Not set")}</dd>
        <dt>Payment</dt><dd>${badge(booking.paymentStatus || "UNPAID")}</dd>
        <dt>Due Date</dt><dd>${escapeHtml(booking.dueDate || "Not set")}</dd>
      </dl>
    </section>
    <section class="detail-card">
      <h3>Vehicle And Driver</h3>
      <dl>
        <dt>Truck</dt><dd>${escapeHtml(booking.truck?.registrationNumber)}</dd>
        <dt>Capacity</dt><dd>${escapeHtml(booking.truck?.capacityTons)} tons</dd>
        <dt>Driver</dt><dd>${escapeHtml(booking.driver?.fullName)}</dd>
        <dt>License</dt><dd>${escapeHtml(booking.driver?.licenseNumber)}</dd>
        <dt>POD File</dt><dd>${escapeHtml(booking.podFileName || "Not uploaded")}</dd>
        <dt>Receiver</dt><dd>${escapeHtml(booking.receiverName || "Not captured")}</dd>
      </dl>
    </section>
    <section class="detail-card full">
      <button type="button" id="printInvoiceBtn">Print / Save PDF Invoice</button>
    </section>
  `;
  showView("shipment");
}

function renderCustomerDetail(detail) {
  const customer = detail.customer;
  $("#customerDetail").innerHTML = `
    <section class="detail-card full">
      <h3>Customer ${escapeHtml(customer.customerCode || "PENDING")}</h3>
      <dl>
        <dt>Name</dt><dd>${escapeHtml(customer.name)}</dd>
        <dt>Company</dt><dd>${escapeHtml(customer.company?.name)}</dd>
        <dt>Location</dt><dd>${escapeHtml(customer.billingAddress)}</dd>
        <dt>Contact</dt><dd>${escapeHtml(customer.contactName)} / ${escapeHtml(customer.phone)}</dd>
        <dt>Email</dt><dd>${escapeHtml(customer.email)}</dd>
      </dl>
    </section>
    <section class="detail-card">
      <h3>Upcoming Shipments</h3>
      <div class="summary-list">
        ${detail.upcomingShipments.length ? detail.upcomingShipments.map((shipment) => `
          <div class="summary-row"><span>${escapeHtml(shipment.shipmentCode)} ${escapeHtml(shipment.origin)} to ${escapeHtml(shipment.destination)}</span><strong>${badge(shipment.status)}</strong></div>
        `).join("") : `<div class="summary-row"><span>No upcoming shipments</span><strong>Clear</strong></div>`}
      </div>
    </section>
    <section class="detail-card">
      <h3>Past Shipments</h3>
      <div class="summary-list">
        ${detail.pastShipments.length ? detail.pastShipments.map((shipment) => `
          <div class="summary-row"><span>${escapeHtml(shipment.shipmentCode)} ${escapeHtml(shipment.origin)} to ${escapeHtml(shipment.destination)}</span><strong>${badge(shipment.status)}</strong></div>
        `).join("") : `<div class="summary-row"><span>No past shipments</span><strong>New</strong></div>`}
      </div>
    </section>
  `;
}

async function findCustomer(code) {
  const cleanCode = code.trim().toUpperCase();
  if (!/^[A-Z0-9]{6}$/.test(cleanCode)) {
    throw new Error("Enter a 6 character customer code");
  }
  const detail = await api(`/api/clients/search/${cleanCode}`);
  if (detail.customer.company?.id !== state.company?.id) {
    throw new Error("This customer does not belong to the logged-in company");
  }
  renderCustomerDetail(detail);
  showView("clients");
  showNotice(`Customer ${cleanCode} loaded`);
}

async function findShipment(code) {
  const cleanCode = code.trim().toUpperCase();
  if (!/^[A-Z0-9]{6}$/.test(cleanCode)) {
    throw new Error("Enter a 6 character shipment code");
  }
  const booking = await api(`/api/bookings/search/${cleanCode}`);
  if (booking.company?.id !== state.company?.id) {
    throw new Error("This shipment does not belong to the logged-in company");
  }
  renderShipmentDetail(booking);
  showNotice(`Shipment ${cleanCode} loaded`);
}

async function globalSearch(query) {
  const value = query.trim();
  if (!value) throw new Error("Enter search text");
  const results = await api(`/api/search?companyId=${requireCompany()}&q=${encodeURIComponent(value)}`);
  if (!results.length) {
    throw new Error("No matching shipment, customer, truck, driver, or invoice found");
  }
  const exactShipment = results.find((item) => item.type === "SHIPMENT" && [item.code, item.booking?.invoiceNumber].some((code) => String(code || "").toLowerCase() === value.toLowerCase()));
  const exactCustomer = results.find((item) => item.type === "CUSTOMER" && String(item.code || "").toLowerCase() === value.toLowerCase());
  const selected = exactShipment || exactCustomer || results[0];
  if (selected.booking) {
    renderShipmentDetail(selected.booking);
    showNotice(`${selected.type} ${selected.code || ""} loaded`);
    return;
  }
  if (selected.customer?.customerCode) {
    await findCustomer(selected.customer.customerCode);
    return;
  }
  showSearchResults(results);
}

function showSearchResults(results) {
  $("#shipmentDetail").innerHTML = `
    <section class="detail-card full">
      <h3>Search Results</h3>
      <div class="summary-list">
        ${results.map((item) => `
          <button class="summary-row search-result-row" data-result-type="${escapeHtml(item.type)}" data-result-code="${escapeHtml(item.code || "")}">
            <span>${escapeHtml(item.type)} ${escapeHtml(item.code || "")} - ${escapeHtml(item.title)}</span>
            <strong>${escapeHtml(item.subtitle)}</strong>
          </button>
        `).join("")}
      </div>
    </section>
  `;
  showView("shipment");
}

function renderBookingSelects(clients, trucks, drivers) {
  const clientSelect = $('#bookingForm select[name="clientId"]');
  const truckSelect = $('#bookingForm select[name="truckId"]');
  const driverSelect = $('#bookingForm select[name="driverId"]');
  clientSelect.innerHTML = clients.map((client) => `<option value="${client.id}">${escapeHtml(client.name)}</option>`).join("");
  truckSelect.innerHTML = trucks
    .filter((truck) => truck.status === "AVAILABLE")
    .map((truck) => `<option value="${truck.id}">${escapeHtml(truck.registrationNumber)}</option>`)
    .join("");
  driverSelect.innerHTML = drivers
    .filter((driver) => driver.availability === "AVAILABLE")
    .map((driver) => `<option value="${driver.id}">${escapeHtml(driver.fullName)}</option>`)
    .join("");
}

function renderCostSelects(trucks) {
  const select = $('#costForm select[name="truckId"]');
  select.innerHTML = trucks.map((truck) => `<option value="${truck.id}">${escapeHtml(truck.registrationNumber)}</option>`).join("");
  $("#costResult").innerHTML = `
    <div class="cost-box"><span>Fuel Needed</span><strong>0 L</strong></div>
    <div class="cost-box"><span>Fuel Cost</span><strong>${money(0)}</strong></div>
    <div class="cost-box"><span>Extra Charges</span><strong>${money(0)}</strong></div>
    <div class="cost-box"><span>Total Quote</span><strong>${money(0)}</strong></div>
  `;
}

function renderDriverTruckSelects(trucks) {
  const select = $('#driverForm select[name="assignedTruckId"]');
  select.innerHTML = [
    `<option value="">No fixed truck</option>`,
    ...trucks.map((truck) => `<option value="${truck.id}">${escapeHtml(truck.registrationNumber)}</option>`)
  ].join("");
}

function bindNavigation() {
  $$(".nav-item").forEach((button) => {
    button.addEventListener("click", () => {
      showView(button.dataset.view);
    });
  });
}

function bindForms() {
  $("#loginForm").addEventListener("submit", async (event) => {
    event.preventDefault();
    const data = formData(event.currentTarget);
    try {
      await login(data.loginId, data.password);
      event.currentTarget.reset();
    } catch (error) {
      showLoginMessage(error.message);
    }
  });

  $("#quickCompanyForm").addEventListener("submit", async (event) => {
    event.preventDefault();
    try {
      const data = formData(event.currentTarget);
      await api("/api/companies", {
        method: "POST",
        body: JSON.stringify(companyPayload(data))
      });
      await login(data.loginId, data.password);
      event.currentTarget.reset();
    } catch (error) {
      showLoginMessage(error.message);
    }
  });

  $("#employeeForm").addEventListener("submit", submitJson("/api/employees", (data) => ({ ...data, companyId: requireCompany() })));
  $("#truckForm").addEventListener("submit", submitJson("/api/trucks", (data) => ({
    ...data,
    companyId: requireCompany(),
    capacityTons: Number(data.capacityTons),
    fuelConsumptionKmPerLiter: Number(data.fuelConsumptionKmPerLiter),
    fuelCostPerLiter: Number(data.fuelCostPerLiter),
    insuranceExpiryDate: data.insuranceExpiryDate || null,
    fitnessExpiryDate: data.fitnessExpiryDate || null,
    permitExpiryDate: data.permitExpiryDate || null,
    pucExpiryDate: data.pucExpiryDate || null,
    roadTaxExpiryDate: data.roadTaxExpiryDate || null
  })));
  $("#driverForm").addEventListener("submit", submitJson("/api/drivers", (data) => ({
    ...data,
    companyId: requireCompany(),
    assignedTruckId: data.assignedTruckId ? Number(data.assignedTruckId) : null
  })));
  $("#clientForm").addEventListener("submit", submitJson("/api/clients", (data) => ({ ...data, companyId: requireCompany() })));
  $("#userForm").addEventListener("submit", submitJson(() => `/api/users?companyId=${requireCompany()}`, (data) => data));
  $("#bookingForm").addEventListener("submit", submitJson("/api/bookings", (data) => ({
    clientId: Number(data.clientId),
    truckId: Number(data.truckId),
    driverId: Number(data.driverId),
    origin: data.origin,
    destination: data.destination,
    rate: Number(data.rate),
    gstPercent: Number(data.gstPercent || 0),
    dueDate: data.dueDate || null,
    fuelExpense: Number(data.fuelExpense || 0),
    tollExpense: Number(data.tollExpense || 0),
    driverAllowance: Number(data.driverAllowance || 0),
    loadingExpense: Number(data.loadingExpense || 0),
    maintenanceExpense: Number(data.maintenanceExpense || 0),
    miscellaneousExpense: Number(data.miscellaneousExpense || 0)
  })));

  $("#costForm").addEventListener("submit", (event) => {
    event.preventDefault();
    const data = formData(event.currentTarget);
    const truck = (state.overview?.trucks || []).find((item) => item.id === Number(data.truckId));
    if (!truck) {
      showNotice("Add a truck first", "error");
      return;
    }
    const distanceKm = Number(data.distanceKm);
    const mileage = Number(truck.fuelConsumptionKmPerLiter || 0);
    const fuelRate = Number(truck.fuelCostPerLiter || 0);
    const extra = Number(data.extraCharges || 0);
    const margin = Number(data.profitMargin || 0);
    if (mileage <= 0 || fuelRate <= 0) {
      showNotice("Set truck KM per liter and fuel cost first", "error");
      return;
    }
    const liters = distanceKm / mileage;
    const fuelCost = liters * fuelRate;
    const subtotal = fuelCost + extra;
    const total = subtotal + subtotal * (margin / 100);
    $("#costResult").innerHTML = `
      <div class="cost-box"><span>Fuel Needed</span><strong>${liters.toFixed(2)} L</strong></div>
      <div class="cost-box"><span>Fuel Cost</span><strong>${money(fuelCost)}</strong></div>
      <div class="cost-box"><span>Extra Charges</span><strong>${money(extra)}</strong></div>
      <div class="cost-box"><span>Total Quote</span><strong>${money(total)}</strong></div>
    `;
  });
}

function submitJson(path, buildPayload) {
  return async (event) => {
    event.preventDefault();
    try {
      if (!hasActiveSubscription()) {
        showSubscriptionRequired();
        showView("subscription");
        return;
      }
      const payload = buildPayload(formData(event.currentTarget));
      const resolvedPath = typeof path === "function" ? path() : path;
      const created = await api(resolvedPath, { method: "POST", body: JSON.stringify(payload) });
      if (resolvedPath === "/api/companies") {
        setSession(created);
      }
      event.currentTarget.reset();
      await loadData();
      showNotice("Saved successfully");
      showEntryPopup("Entry saved successfully");
    } catch (error) {
      showNotice(error.message, "error");
    }
  };
}

function bindActions() {
  $("#refreshBtn").addEventListener("click", () => loadData().then(() => showNotice("Dashboard refreshed")));
  $("#subscriptionPanel").addEventListener("submit", async (event) => {
    if (!event.target.matches("#licenseActivationForm")) return;
    event.preventDefault();
    try {
      const data = formData(event.target);
      const license = await api("/api/auth/activate-license", {
        method: "POST",
        body: JSON.stringify({
          licenseKey: data.licenseKey,
          deviceId: deviceId(),
          deviceName: navigator.userAgent.slice(0, 120)
        })
      });
      state.license = license;
      window.localStorage.setItem("nsLicenseKey", data.licenseKey);
      window.localStorage.setItem("nsSession", JSON.stringify({
        company: state.company,
        token: state.token,
        expiresAt: state.expiresAt,
        license: state.license
      }));
      renderSubscription();
      showEntryPopup("Subscription activated successfully");
    } catch (error) {
      showNotice(error.message, "error");
    }
  });
  $("#createBackupBtn").addEventListener("click", async () => {
    if (!hasActiveSubscription()) {
      showSubscriptionRequired();
      showView("subscription");
      return;
    }
    try {
      const backup = await api("/api/backups", { method: "POST" });
      await loadBackupStatus();
      showEntryPopup(backup.message);
    } catch (error) {
      showNotice(error.message, "error");
    }
  });
  $("#backupPanel").addEventListener("click", async (event) => {
    const button = event.target.closest("[data-restore-backup]");
    if (!button) return;
    if (!hasActiveSubscription()) {
      showSubscriptionRequired();
      showView("subscription");
      return;
    }
    const fileName = button.dataset.restoreBackup;
    if (!window.confirm(`Restore backup ${fileName}? Current data will be replaced after an automatic safety backup.`)) return;
    try {
      const restored = await api(`/api/backups/restore/${encodeURIComponent(fileName)}`, { method: "POST" });
      showEntryPopup(restored.message);
      window.setTimeout(() => window.location.reload(), 1200);
    } catch (error) {
      showNotice(error.message, "error");
    }
  });
  $("#exportDataBtn").addEventListener("click", exportCompanyData);
  $("#logoutBtn").addEventListener("click", async () => {
    try {
      if (state.token) await api("/api/auth/logout", { method: "POST" });
    } finally {
      clearSession();
    }
  });
  $("#shipmentSearchForm").addEventListener("submit", async (event) => {
    event.preventDefault();
    try {
      await globalSearch(formData(event.currentTarget).shipmentCode);
      event.currentTarget.reset();
    } catch (error) {
      showNotice(error.message, "error");
    }
  });
  $("#customerSearchForm").addEventListener("submit", async (event) => {
    event.preventDefault();
    try {
      await findCustomer(formData(event.currentTarget).customerCode);
      event.currentTarget.reset();
    } catch (error) {
      showNotice(error.message, "error");
    }
  });
  $("#bookingsTable").addEventListener("click", async (event) => {
    if (!hasActiveSubscription()) {
      showSubscriptionRequired();
      showView("subscription");
      return;
    }
    const shipmentButton = event.target.closest("[data-shipment]");
    if (shipmentButton && shipmentButton.dataset.shipment) {
      try {
        await findShipment(shipmentButton.dataset.shipment);
      } catch (error) {
        showNotice(error.message, "error");
      }
      return;
    }
    const button = event.target.closest("[data-deliver]");
    if (!button) return;
    const booking = state.overview.deliveries.find((item) => item.id === Number(button.dataset.deliver));
    openModal("Delivery Proof", [
      { name: "receiverName", label: "Receiver Name", value: booking?.receiverName || "", required: false },
      { name: "receiverPhone", label: "Receiver Phone", value: booking?.receiverPhone || "", required: false },
      { name: "deliveryNotes", label: "Delivery Notes", value: booking?.deliveryNotes || "", required: false },
      { name: "podFileName", label: "POD Photo/PDF File Name", value: booking?.podFileName || "", required: false }
    ], async (data) => {
      await api(`/api/bookings/${button.dataset.deliver}/status`, {
        method: "PUT",
        body: JSON.stringify({ status: "DELIVERED", ...data })
      });
    });
  });
  $("#billingTable").addEventListener("click", async (event) => {
    if (!hasActiveSubscription()) {
      showSubscriptionRequired();
      showView("subscription");
      return;
    }
    const edit = event.target.closest("[data-edit-billing]");
    if (edit) {
      const booking = state.overview.deliveries.find((item) => item.id === Number(edit.dataset.editBilling));
      openModal("Edit Billing", [
        { name: "gstPercent", label: "GST %", type: "number", step: "0.01", value: booking.gstPercent || 0 },
        { name: "amountPaid", label: "Amount Paid", type: "number", step: "0.01", value: booking.amountPaid || 0 },
        { name: "paymentStatus", label: "Payment Status", type: "select", value: booking.paymentStatus || "UNPAID", options: ["UNPAID", "PARTIAL", "PAID"].map((value) => ({ value, label: value })) },
        { name: "paymentMode", label: "Payment Mode", value: booking.paymentMode || "", required: false },
        { name: "dueDate", label: "Due Date", type: "date", value: booking.dueDate || "", required: false },
        { name: "fuelExpense", label: "Fuel Expense", type: "number", step: "0.01", value: booking.fuelExpense || 0 },
        { name: "tollExpense", label: "Toll Expense", type: "number", step: "0.01", value: booking.tollExpense || 0 },
        { name: "driverAllowance", label: "Driver Allowance", type: "number", step: "0.01", value: booking.driverAllowance || 0 },
        { name: "loadingExpense", label: "Loading Expense", type: "number", step: "0.01", value: booking.loadingExpense || 0 },
        { name: "maintenanceExpense", label: "Maintenance Expense", type: "number", step: "0.01", value: booking.maintenanceExpense || 0 },
        { name: "miscellaneousExpense", label: "Misc Expense", type: "number", step: "0.01", value: booking.miscellaneousExpense || 0 }
      ], async (data) => {
        await api(`/api/bookings/${booking.id}/billing`, {
          method: "PUT",
          body: JSON.stringify({
            ...data,
            gstPercent: Number(data.gstPercent || 0),
            amountPaid: Number(data.amountPaid || 0),
            dueDate: data.dueDate || null,
            fuelExpense: Number(data.fuelExpense || 0),
            tollExpense: Number(data.tollExpense || 0),
            driverAllowance: Number(data.driverAllowance || 0),
            loadingExpense: Number(data.loadingExpense || 0),
            maintenanceExpense: Number(data.maintenanceExpense || 0),
            miscellaneousExpense: Number(data.miscellaneousExpense || 0)
          })
        });
      });
      return;
    }
    const button = event.target.closest("[data-invoice]");
    if (!button || !button.dataset.invoice) return;
    try {
      await findShipment(button.dataset.invoice);
      window.setTimeout(() => window.print(), 250);
    } catch (error) {
      showNotice(error.message, "error");
    }
  });
  $("#shipmentDetail").addEventListener("click", (event) => {
    if (event.target.closest("#printInvoiceBtn")) {
      window.print();
    }
    const result = event.target.closest("[data-result-type]");
    if (result) {
      if (result.dataset.resultType === "SHIPMENT") findShipment(result.dataset.resultCode).catch((error) => showNotice(error.message, "error"));
      if (result.dataset.resultType === "CUSTOMER") findCustomer(result.dataset.resultCode).catch((error) => showNotice(error.message, "error"));
    }
  });
  $("#employeesTable").addEventListener("click", handleEmployeeActions);
  $("#trucksTable").addEventListener("click", handleTruckActions);
  $("#driversTable").addEventListener("click", handleDriverActions);
  $("#clientsTable").addEventListener("click", handleClientActions);
}

function exportCompanyData() {
  if (!hasActiveSubscription()) {
    showSubscriptionRequired();
    showView("subscription");
    return;
  }
  const overview = state.overview;
  if (!overview) {
    showNotice("Login and load data first", "error");
    return;
  }
  const lines = [];
  addCsvSection(lines, "Customers", overview.clients || [], ["customerCode", "name", "contactName", "phone", "email", "billingAddress"]);
  addCsvSection(lines, "Shipments", overview.deliveries || [], ["shipmentCode", "invoiceNumber", "origin", "destination", "status", "rate", "invoiceTotal", "paymentStatus", "amountPaid"]);
  addCsvSection(lines, "Trucks", overview.trucks || [], ["registrationNumber", "capacityTons", "status", "fuelConsumptionKmPerLiter", "fuelCostPerLiter"]);
  addCsvSection(lines, "Drivers", overview.drivers || [], ["fullName", "licenseNumber", "licenseExpiryDate", "phone", "availability"]);
  addCsvSection(lines, "Employees", overview.employees || [], ["fullName", "role", "phone", "email", "active"]);
  const blob = new Blob([lines.join("\n")], { type: "text/csv;charset=utf-8" });
  const link = document.createElement("a");
  link.href = URL.createObjectURL(blob);
  link.download = `ns-logistical-export-${new Date().toISOString().slice(0, 10)}.csv`;
  link.click();
  URL.revokeObjectURL(link.href);
  showNotice("Export file created");
}

function addCsvSection(lines, title, rows, fields) {
  lines.push("");
  lines.push(title);
  lines.push(fields.join(","));
  rows.forEach((row) => {
    lines.push(fields.map((field) => csvCell(row[field])).join(","));
  });
}

function csvCell(value) {
  const clean = String(value ?? "").replaceAll('"', '""');
  return `"${clean}"`;
}

function openModal(title, fields, onSubmit) {
  const root = $("#modalRoot");
  root.classList.remove("hidden");
  root.innerHTML = `
    <div class="modal-backdrop" data-close-modal></div>
    <section class="modal-card">
      <div class="modal-header">
        <h3>${escapeHtml(title)}</h3>
        <button type="button" class="ghost-btn" data-close-modal>Close</button>
      </div>
      <form id="modalForm" class="form-grid">
        ${fields.map((field) => {
          const value = escapeHtml(field.value ?? "");
          if (field.type === "select") {
            return `<label>${escapeHtml(field.label)}<select name="${escapeHtml(field.name)}">${field.options.map((option) => `<option value="${escapeHtml(option.value)}" ${String(option.value) === String(field.value) ? "selected" : ""}>${escapeHtml(option.label)}</option>`).join("")}</select><small></small></label>`;
          }
          return `<label>${escapeHtml(field.label)}<input name="${escapeHtml(field.name)}" type="${escapeHtml(field.type || "text")}" value="${value}" ${field.required === false ? "" : "required"} ${field.step ? `step="${escapeHtml(field.step)}"` : ""}><small></small></label>`;
        }).join("")}
        <button type="submit">Save</button>
      </form>
    </section>
  `;
  root.querySelectorAll("[data-close-modal]").forEach((item) => item.addEventListener("click", closeModal));
  $("#modalForm").addEventListener("submit", async (event) => {
    event.preventDefault();
    try {
      await onSubmit(formData(event.currentTarget));
      closeModal();
      await loadData();
      showNotice("Updated successfully");
      showEntryPopup("Details updated successfully");
    } catch (error) {
      const firstHelp = $("#modalForm small");
      if (firstHelp) firstHelp.textContent = error.message;
      showNotice(error.message, "error");
    }
  });
}

function closeModal() {
  $("#modalRoot").classList.add("hidden");
  $("#modalRoot").innerHTML = "";
}

function confirmModal(title, message, onConfirm) {
  openModal(title, [{ name: "confirm", label: message, value: "YES", required: true }], async (data) => {
    if (data.confirm.trim().toUpperCase() !== "YES") throw new Error("Type YES to confirm");
    await onConfirm();
  });
}

async function deleteRecord(path, label) {
  confirmModal(`Delete ${label}`, `Type YES to delete this ${label}`, async () => {
    await api(path, { method: "DELETE" });
  });
}

async function handleEmployeeActions(event) {
  const edit = event.target.closest("[data-edit-employee]");
  const del = event.target.closest("[data-delete-employee]");
  if (del) return deleteRecord(`/api/employees/${del.dataset.deleteEmployee}`, "employee").catch((error) => showNotice(error.message, "error"));
  if (!edit) return;
  const employee = state.overview.employees.find((item) => item.id === Number(edit.dataset.editEmployee));
  openModal("Edit Employee", [
    { name: "fullName", label: "Full Name", value: employee.fullName },
    { name: "role", label: "Role", type: "select", value: employee.role, options: ["DISPATCHER", "ADMIN", "ACCOUNTANT", "MECHANIC", "OPERATIONS_MANAGER"].map((value) => ({ value, label: value })) },
    { name: "phone", label: "Phone", value: employee.phone },
    { name: "email", label: "Email", type: "email", value: employee.email },
    { name: "active", label: "Status", type: "select", value: String(employee.active), options: [{ value: "true", label: "ACTIVE" }, { value: "false", label: "INACTIVE" }] }
  ], async (data) => {
    await api(`/api/employees/${employee.id}`, {
      method: "PUT",
      body: JSON.stringify({ ...data, active: data.active === "true" })
    });
  });
}

async function handleTruckActions(event) {
  const edit = event.target.closest("[data-edit-truck]");
  const del = event.target.closest("[data-delete-truck]");
  if (del) return deleteRecord(`/api/trucks/${del.dataset.deleteTruck}`, "truck").catch((error) => showNotice(error.message, "error"));
  if (!edit) return;
  const truck = state.overview.trucks.find((item) => item.id === Number(edit.dataset.editTruck));
  openModal("Edit Truck", [
    { name: "registrationNumber", label: "Registration", value: truck.registrationNumber },
    { name: "capacityTons", label: "Capacity Tons", type: "number", step: "0.01", value: truck.capacityTons },
    { name: "fuelConsumptionKmPerLiter", label: "KM Per Liter", type: "number", step: "0.01", value: truck.fuelConsumptionKmPerLiter || 0 },
    { name: "fuelCostPerLiter", label: "Fuel Cost/Liter", type: "number", step: "0.01", value: truck.fuelCostPerLiter || 0 },
    { name: "status", label: "Status", type: "select", value: truck.status, options: ["AVAILABLE", "ON_TRIP", "MAINTENANCE"].map((value) => ({ value, label: value })) },
    { name: "insuranceExpiryDate", label: "Insurance Expiry", type: "date", value: truck.insuranceExpiryDate || "", required: false },
    { name: "fitnessExpiryDate", label: "Fitness Expiry", type: "date", value: truck.fitnessExpiryDate || "", required: false },
    { name: "permitExpiryDate", label: "Permit Expiry", type: "date", value: truck.permitExpiryDate || "", required: false },
    { name: "pucExpiryDate", label: "PUC Expiry", type: "date", value: truck.pucExpiryDate || "", required: false },
    { name: "roadTaxExpiryDate", label: "Road Tax Expiry", type: "date", value: truck.roadTaxExpiryDate || "", required: false }
  ], async (data) => {
    await api(`/api/trucks/${truck.id}`, {
      method: "PUT",
      body: JSON.stringify({
        ...data,
        capacityTons: Number(data.capacityTons),
        fuelConsumptionKmPerLiter: Number(data.fuelConsumptionKmPerLiter || 0),
        fuelCostPerLiter: Number(data.fuelCostPerLiter || 0),
        insuranceExpiryDate: data.insuranceExpiryDate || null,
        fitnessExpiryDate: data.fitnessExpiryDate || null,
        permitExpiryDate: data.permitExpiryDate || null,
        pucExpiryDate: data.pucExpiryDate || null,
        roadTaxExpiryDate: data.roadTaxExpiryDate || null
      })
    });
  });
}

async function handleDriverActions(event) {
  const edit = event.target.closest("[data-edit-driver]");
  const del = event.target.closest("[data-delete-driver]");
  if (del) return deleteRecord(`/api/drivers/${del.dataset.deleteDriver}`, "driver").catch((error) => showNotice(error.message, "error"));
  if (!edit) return;
  const driver = state.overview.drivers.find((item) => item.id === Number(edit.dataset.editDriver));
  const truckOptions = [{ value: "", label: "No fixed truck" }, ...(state.overview.trucks || []).map((truck) => ({ value: truck.id, label: truck.registrationNumber }))];
  openModal("Edit Driver", [
    { name: "fullName", label: "Full Name", value: driver.fullName },
    { name: "licenseNumber", label: "License Number", value: driver.licenseNumber },
    { name: "licenseExpiryDate", label: "License Expiry", type: "date", value: driver.licenseExpiryDate },
    { name: "phone", label: "Phone", value: driver.phone },
    { name: "availability", label: "Availability", type: "select", value: driver.availability, options: ["AVAILABLE", "ON_TRIP", "OFF_SHIFT"].map((value) => ({ value, label: value })) },
    { name: "assignedTruckId", label: "Assigned Truck", type: "select", value: driver.assignedTruck?.id || "", options: truckOptions }
  ], async (data) => {
    await api(`/api/drivers/${driver.id}`, {
      method: "PUT",
      body: JSON.stringify({
        ...data,
        assignedTruckId: data.assignedTruckId ? Number(data.assignedTruckId) : null
      })
    });
  });
}

async function handleClientActions(event) {
  const customer = event.target.closest("[data-customer]");
  if (customer && customer.dataset.customer) {
    try {
      await findCustomer(customer.dataset.customer);
    } catch (error) {
      showNotice(error.message, "error");
    }
    return;
  }
  const edit = event.target.closest("[data-edit-client]");
  const del = event.target.closest("[data-delete-client]");
  if (del) return deleteRecord(`/api/clients/${del.dataset.deleteClient}`, "client").catch((error) => showNotice(error.message, "error"));
  if (!edit) return;
  const client = state.overview.clients.find((item) => item.id === Number(edit.dataset.editClient));
  openModal("Edit Customer", [
    { name: "name", label: "Name", value: client.name },
    { name: "contactName", label: "Contact Name", value: client.contactName },
    { name: "phone", label: "Phone", value: client.phone },
    { name: "email", label: "Email", type: "email", value: client.email },
    { name: "billingAddress", label: "Billing Address", value: client.billingAddress }
  ], async (data) => {
    await api(`/api/clients/${client.id}`, {
      method: "PUT",
      body: JSON.stringify(data)
    });
  });
}

async function init() {
  bindNavigation();
  bindForms();
  bindActions();
  showLoginMessage("Login or create your company first. Enter the NS subscription key later in the Subscription tab.", "info");
  const cached = window.localStorage.getItem("nsSession") || window.localStorage.getItem("nsCompany");
  if (cached) {
    try {
      const session = JSON.parse(cached);
      if (session.expiresAt && new Date(session.expiresAt).getTime() < Date.now()) {
        throw new Error("Session expired");
      }
      setSession(session);
      await loadData();
    } catch (error) {
      clearSession();
      showLoginMessage("Please login again");
    }
  }
}

init();
