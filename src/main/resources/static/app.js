const state = {
  config: null,
  templates: new Map(),
};

const form = document.getElementById("bookingForm");
const templateSelect = document.getElementById("serviceTemplate");
const taskTitle = document.getElementById("taskTitle");
const preferredDate = document.getElementById("preferredDate");
const earliestDate = document.getElementById("earliestDate");
const latestDate = document.getElementById("latestDate");
const priority = document.getElementById("priority");
const earliestStartTime = document.getElementById("earliestStartTime");
const latestEndTime = document.getElementById("latestEndTime");
const durationMinutes = document.getElementById("durationMinutes");
const requiresLift = document.getElementById("requiresLift");
const requiredCapabilities = document.getElementById("requiredCapabilities");
const resetButton = document.getElementById("resetButton");

const configStatus = document.getElementById("configStatus");
const requestStatus = document.getElementById("requestStatus");
const workshopSummary = document.getElementById("workshopSummary");
const workshopMeta = document.getElementById("workshopMeta");
const bayList = document.getElementById("bayList");
const bookingList = document.getElementById("bookingList");
const recommendationState = document.getElementById("recommendationState");
const recommendationCard = document.getElementById("recommendationCard");
const metricsState = document.getElementById("metricsState");
const metricsGrid = document.getElementById("metricsGrid");
const responseOutput = document.getElementById("responseOutput");

function setBadge(element, text, extraClass = "") {
  element.textContent = text;
  element.className = `badge ${extraClass}`.trim();
}

function formatTime(value) {
  return value ? value.slice(0, 5) : "n/a";
}

function formatBookingWindow(task) {
  const datePart = task.date ? task.date : "date not set";
  const timePart =
    task.startTime && task.endTime
      ? `${formatTime(task.startTime)} - ${formatTime(task.endTime)}`
      : "time not set";
  return `${datePart}, ${timePart}`;
}

function renderWorkshopConfig(config) {
  workshopSummary.textContent =
    `Demo workshop has ${config.bays.length} active bays, ` +
    `${config.existingBookings.length} existing bookings, ` +
    `${config.serviceTemplates.length} service templates, and a ${config.slotMinutes}-minute slot model.`;

  workshopMeta.innerHTML = "";
  [
    `Workday ${formatTime(config.workingDayStart)} - ${formatTime(config.workingDayEnd)}`,
    `Buffer ${config.bufferMinutes} min`,
    `Blocked dates ${config.blockedDates.length}`,
  ].forEach((text) => {
    const pill = document.createElement("div");
    pill.className = "pill";
    pill.textContent = text;
    workshopMeta.appendChild(pill);
  });

  bayList.innerHTML = "";
  config.bays.forEach((bay) => {
    const item = document.createElement("div");
    item.className = "list-item";
    item.innerHTML = `
      <strong>${bay.name}</strong>
      <small>Bay ID: ${bay.bayId}</small>
      <small>${bay.hasLift ? "Lift capable" : "No lift"} • Capabilities: ${bay.capabilities.join(", ")}</small>
    `;
    bayList.appendChild(item);
  });

  bookingList.innerHTML = "";
  config.existingBookings.forEach((booking) => {
    const item = document.createElement("div");
    item.className = "list-item";
    item.innerHTML = `
      <strong>${booking.bookingId}</strong>
      <small>Bay: ${booking.bayId}</small>
      <small>${booking.date} • ${formatTime(booking.startTime)} • ${booking.durationMinutes} min</small>
    `;
    bookingList.appendChild(item);
  });
}

function hydrateTemplates(config) {
  state.templates.clear();
  templateSelect.innerHTML = "";

  config.serviceTemplates.forEach((template) => {
    state.templates.set(template.id, template);
    const option = document.createElement("option");
    option.value = template.id;
    option.textContent = `${template.label} (${template.defaultDurationMinutes} min)`;
    templateSelect.appendChild(option);
  });
}

function applyTemplate(templateId) {
  const template = state.templates.get(templateId);
  if (!template) {
    return;
  }

  if (!taskTitle.value || taskTitle.dataset.autofill === "true") {
    taskTitle.value = template.label;
    taskTitle.dataset.autofill = "true";
  }

  durationMinutes.value = String(template.defaultDurationMinutes);
  requiresLift.value = String(template.requiresLift);
  priority.value = String(template.defaultPriority);
  requiredCapabilities.value = template.requiredCapabilities.join(",");
}

function resolveDateRange() {
  const preferred = preferredDate.value;
  const earliest = earliestDate.value || preferred;
  const latest = latestDate.value || preferred;

  if (!preferred) {
    throw new Error("Preferred date is required.");
  }

  if (earliest > latest) {
    throw new Error("Earliest date cannot be after latest date.");
  }

  return { preferred, earliest, latest };
}

function buildPayload() {
  if (!state.config) {
    throw new Error("Demo config is not loaded yet.");
  }

  const template = state.templates.get(templateSelect.value);
  if (!template) {
    throw new Error("Please select a service template.");
  }

  const { preferred, earliest, latest } = resolveDateRange();
  const capabilitySet = requiredCapabilities.value
    .split(",")
    .map((value) => value.trim())
    .filter(Boolean);

  const task = {
    taskId: `task-${Date.now()}`,
    title: taskTitle.value.trim(),
    durationMinutes: Number(durationMinutes.value),
    requiresLift: requiresLift.value === "true",
    priority: Number(priority.value),
    preferredDate: preferred,
    earliestDate: earliest,
    latestDate: latest,
    requiredCapabilities: capabilitySet,
  };

  if (!task.title) {
    throw new Error("Task title is required.");
  }

  if (earliestStartTime.value) {
    task.earliestStartTime = `${earliestStartTime.value}:00`;
  }

  if (latestEndTime.value) {
    task.latestEndTime = `${latestEndTime.value}:00`;
  }

  return {
    startDate: earliest,
    endDate: latest,
    slotMinutes: state.config.slotMinutes,
    bufferMinutes: state.config.bufferMinutes,
    workingDayStart: state.config.workingDayStart,
    workingDayEnd: state.config.workingDayEnd,
    blockedDates: state.config.blockedDates,
    bays: state.config.bays,
    existingBookings: state.config.existingBookings,
    newTasks: [task],
    searchNodeLimit: 10000,
  };
}

function renderRecommendation(result) {
  recommendationCard.innerHTML = "";
  metricsGrid.innerHTML = "";

  if (result.assignments && result.assignments.length > 0) {
    const best = result.assignments[0];
    recommendationState.classList.add("hidden");
    recommendationCard.classList.remove("hidden");

    recommendationCard.innerHTML = `
      <div class="recommendation-highlight">
        <div class="recommendation-chip">
          <strong>Bay</strong>
          <span>${best.bayId}</span>
        </div>
        <div class="recommendation-chip">
          <strong>Date</strong>
          <span>${best.date}</span>
        </div>
        <div class="recommendation-chip">
          <strong>Start</strong>
          <span>${formatTime(best.startTime)}</span>
        </div>
        <div class="recommendation-chip">
          <strong>Reserved until</strong>
          <span>${formatTime(best.reservedUntil)}</span>
        </div>
      </div>
      <div class="list-item">
        <strong>${best.title}</strong>
        <small>${formatBookingWindow({ date: best.date, startTime: best.startTime, endTime: best.endTime })}</small>
        <small>Heuristics: ${best.appliedHeuristics.join(", ")}</small>
      </div>
    `;
  } else {
    const rejection = result.rejectedTasks?.[0];
    recommendationCard.classList.remove("hidden");
    recommendationState.classList.add("hidden");
    recommendationCard.innerHTML = `
      <div class="list-item">
        <strong>No feasible recommendation</strong>
        <small>${rejection?.title ?? "The booking could not be placed."}</small>
        <small>${rejection?.violations?.[0]?.message ?? "No feasible slot remained after constraints were applied."}</small>
      </div>
    `;
  }

  const metrics = result.metrics ?? {};
  metricsState.classList.add("hidden");
  metricsGrid.classList.remove("hidden");

  const metricEntries = [
    ["Scheduled tasks", metrics.scheduledCount],
    ["Rejected tasks", metrics.rejectedCount],
    ["Occupancy %", metrics.occupancyRate],
    ["Avg gap min", metrics.averageGapMinutes],
    ["Evaluated placements", metrics.evaluatedPlacements],
    ["Backtracks", metrics.backtrackCount],
    ["Runtime ms", metrics.runtimeMillis],
    ["Score", metrics.score],
  ];

  metricEntries.forEach(([label, value]) => {
    const item = document.createElement("div");
    item.className = "metric";
    item.innerHTML = `<strong>${label}</strong><span>${value ?? "n/a"}</span>`;
    metricsGrid.appendChild(item);
  });
}

function resetFormToDefaults() {
  form.reset();

  if (templateSelect.options.length > 0) {
    templateSelect.selectedIndex = 0;
    applyTemplate(templateSelect.value);
  }

  const firstBookingDate = state.config?.existingBookings?.[0]?.date;
  const fallbackDate = firstBookingDate ?? "2026-05-04";
  preferredDate.value = fallbackDate;
  earliestDate.value = fallbackDate;
  latestDate.value = fallbackDate;
  earliestStartTime.value = "09:00";
  latestEndTime.value = "18:00";
  taskTitle.dataset.autofill = "true";

  setBadge(requestStatus, "Staatus: valmis");
  responseOutput.textContent = "Ootan optimizeri vastust.";
  recommendationCard.classList.add("hidden");
  metricsGrid.classList.add("hidden");
  recommendationState.classList.remove("hidden");
  metricsState.classList.remove("hidden");
}

async function loadDemoConfig() {
  setBadge(configStatus, "Config: laen...");

  const response = await fetch("/api/v1/demo/config");
  if (!response.ok) {
    throw new Error(`Config request failed with status ${response.status}`);
  }

  const config = await response.json();
  state.config = config;
  hydrateTemplates(config);
  renderWorkshopConfig(config);
  resetFormToDefaults();
  setBadge(configStatus, "Config: valmis", "status-ok");
}

async function submitBooking(event) {
  event.preventDefault();

  try {
    const payload = buildPayload();
    setBadge(requestStatus, "Staatus: päring käib...");
    responseOutput.textContent = "Laen optimizeri vastust...";

    const response = await fetch("/api/v1/schedule/optimize", {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
      },
      body: JSON.stringify(payload),
    });

    const text = await response.text();
    let result;
    try {
      result = JSON.parse(text);
    } catch {
      result = { raw: text };
    }

    responseOutput.textContent = JSON.stringify(result, null, 2);

    if (!response.ok) {
      const message = result.error ?? `HTTP ${response.status}`;
      throw new Error(message);
    }

    renderRecommendation(result);
    setBadge(requestStatus, "Staatus: õnnestus", "status-ok");
  } catch (error) {
    recommendationState.classList.remove("hidden");
    metricsState.classList.remove("hidden");
    recommendationCard.classList.add("hidden");
    metricsGrid.classList.add("hidden");
    recommendationState.textContent = error.message;
    responseOutput.textContent = `Viga:\n${error.message}`;
    setBadge(requestStatus, "Staatus: viga", "status-error");
  }
}

templateSelect.addEventListener("change", () => {
  taskTitle.dataset.autofill = "true";
  applyTemplate(templateSelect.value);
});

taskTitle.addEventListener("input", () => {
  taskTitle.dataset.autofill = "false";
});

form.addEventListener("submit", submitBooking);
resetButton.addEventListener("click", resetFormToDefaults);

loadDemoConfig().catch((error) => {
  setBadge(configStatus, "Config: viga", "status-error");
  workshopSummary.textContent = error.message;
  responseOutput.textContent = `Config error:\n${error.message}`;
});
