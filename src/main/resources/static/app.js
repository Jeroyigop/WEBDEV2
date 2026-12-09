"use strict";

const API_BASE = document.querySelector('meta[name="api-base"]').content.trim()
  || window.location.origin;
const PAGE_SIZE = 10;

const petList = document.querySelector("#pet-list");
const ownerList = document.querySelector("#owner-list");
const visitList = document.querySelector("#visit-list");
const listStatus = document.querySelector("#list-status");
const ownerListStatus = document.querySelector("#owner-list-status");
const visitListStatus = document.querySelector("#visit-list-status");
const detailStatus = document.querySelector("#detail-status");
const detailList = document.querySelector("#detail-list");
const pageIndicator = document.querySelector("#page-indicator");
const previousButton = document.querySelector("#previous-button");
const nextButton = document.querySelector("#next-button");
const speciesFilter = document.querySelector("#species-filter");
const petIdInput = document.querySelector("#pet-id");
const petSelect = document.querySelector("#visit-pet");
const ownerSelect = document.querySelector("#visit-owner");
const petForm = document.querySelector("#pet-form");
const ownerForm = document.querySelector("#owner-form");
const loginForm = document.querySelector("#login-form");
const dashboard = document.querySelector("#dashboard");
const sessionActions = document.querySelector("#session-actions");
const authStatus = document.querySelector("#auth-status");

let currentPage = 0;
let currentSpecies = "";
let lastPage = 0;
let editingPetId = null;
let editingOwnerId = null;
let currentUser = null;
let csrfToken = null;

class ApiError extends Error {
  constructor(status, message, details) {
    super(message);
    this.status = status;
    this.details = details;
  }
}

async function request(path, options = {}) {
  const method = (options.method || "GET").toUpperCase();
  const headers = {
    Accept: "application/json",
    ...options.headers
  };
  if (options.body && !headers["Content-Type"]) {
    headers["Content-Type"] = options.body instanceof URLSearchParams
      ? "application/x-www-form-urlencoded"
      : "application/json";
  }
  if (!["GET", "HEAD", "OPTIONS"].includes(method)) {
    const csrf = await getCsrfToken();
    headers[csrf.headerName] = csrf.token;
  }

  let response;
  try {
    response = await fetch(`${API_BASE}${path}`, {
      ...options,
      credentials: "same-origin",
      headers
    });
  } catch {
    throw new Error("Cannot reach the API. Check the application and try again.");
  }

  const contentType = response.headers.get("content-type") || "";
  let body = null;
  if (response.status !== 204) {
    if (contentType.includes("application/json")) {
      try {
        body = await response.json();
      } catch {
        throw new Error("The API returned invalid JSON.");
      }
    } else {
      body = await response.text();
    }
  }

  if (!response.ok) {
    const message = body && typeof body === "object" && typeof body.message === "string"
      ? body.message
      : `Request failed (${response.status}).`;
    if (response.status === 401) {
      setSignedOut("Your session expired or is not signed in. Sign in to continue.");
    }
    throw new ApiError(response.status, message, body);
  }
  return body;
}

async function getCsrfToken(forceRefresh = false) {
  if (csrfToken && !forceRefresh) return csrfToken;
  let response;
  try {
    response = await fetch(`${API_BASE}/api/csrf`, {
      credentials: "same-origin",
      headers: { Accept: "application/json" }
    });
  } catch {
    throw new Error("Cannot reach the API to initialize session security.");
  }
  if (!response.ok) throw new ApiError(response.status, `Could not load CSRF token (${response.status}).`);
  const body = await response.json();
  if (!body || typeof body.headerName !== "string" || typeof body.token !== "string") {
    throw new Error("The API returned an invalid CSRF token response.");
  }
  csrfToken = body;
  return csrfToken;
}

function clearDashboardData() {
  petList.replaceChildren();
  ownerList.replaceChildren();
  visitList.replaceChildren();
  detailList.replaceChildren();
  resetPetEditor();
  resetOwnerEditor();
  document.querySelector("#visit-form").reset();
  document.querySelector("#intake-form").reset();
  petSelect.replaceChildren(new Option("Sign in to load pets", ""));
  ownerSelect.replaceChildren(new Option("Sign in to load owners", ""));
  editingPetId = null;
  editingOwnerId = null;
  setStatus(listStatus, "");
  setStatus(ownerListStatus, "");
  setStatus(visitListStatus, "");
  setStatus(detailStatus, "Sign in to view pet details.");
}

function setSignedOut(message) {
  currentUser = null;
  csrfToken = null;
  dashboard.hidden = true;
  loginForm.hidden = false;
  sessionActions.hidden = true;
  document.querySelector("#header-note").textContent = "Sign in to access clinic records.";
  document.querySelectorAll("[data-manager-only]").forEach((section) => {
    section.hidden = true;
  });
  clearDashboardData();
  if (message) setStatus(authStatus, message, false);
}

async function initializeAuth() {
  try {
    await getCsrfToken(true);
    const user = await request("/api/me");
    await setSignedIn(user);
  } catch (error) {
    if (error instanceof ApiError && error.status === 401) {
      setSignedOut("Sign in with a provisioned clinic account.");
      return;
    }
    setSignedOut("The clinic API is unavailable. You can retry signing in when it is back online.");
    setStatus(authStatus, error.message || "Could not initialize the session.", true);
  }
}

async function setSignedIn(user) {
  if (!user || typeof user.username !== "string" || !["READER", "MANAGER"].includes(user.role)) {
    throw new Error("The API returned an invalid current-user response.");
  }
  currentUser = user;
  loginForm.hidden = true;
  sessionActions.hidden = false;
  dashboard.hidden = false;
  document.querySelector("#session-identity").textContent = `${user.username} · ${user.role}`;
  document.querySelector("#header-note").textContent = `Signed in as ${user.username} · ${user.role}`;
  document.querySelectorAll("[data-manager-only]").forEach((section) => {
    section.hidden = user.role !== "MANAGER";
  });
  setStatus(authStatus, "Signed in. Clinic records are loaded from the API.");
  await refreshAll();
}

function setStatus(element, message, isError = false) {
  element.textContent = message;
  element.classList.toggle("is-error", isError);
}

function errorMessage(error) {
  if (error.details && Array.isArray(error.details.errors) && error.details.errors.length) {
    const details = error.details.errors
      .filter((item) => item && typeof item.field === "string" && typeof item.message === "string")
      .map((item) => `${item.field}: ${item.message}`);
    if (details.length) return `${error.message} ${details.join(" ")}`;
  }
  return error.message || "The request could not be completed.";
}

function isPet(value) {
  return value !== null && typeof value === "object"
    && (typeof value.id === "number" || typeof value.id === "string")
    && typeof value.microchipNumber === "string"
    && typeof value.name === "string"
    && typeof value.species === "string"
    && typeof value.breed === "string";
}

function isOwner(value) {
  return value !== null && typeof value === "object"
    && (typeof value.id === "number" || typeof value.id === "string")
    && typeof value.fullName === "string"
    && typeof value.email === "string";
}

function actionButton(label, className, action) {
  const button = document.createElement("button");
  button.type = "button";
  button.className = `button button-quiet compact-button ${className}`;
  button.textContent = label;
  button.addEventListener("click", action);
  return button;
}

function createPetRow(pet) {
  const item = document.createElement("li");
  const summary = document.createElement("button");
  const actions = document.createElement("div");
  const text = document.createElement("span");
  const meta = document.createElement("span");
  const id = document.createElement("span");
  item.className = "record-row";
  summary.className = "record-summary";
  summary.type = "button";
  summary.setAttribute("aria-label", `View details for ${pet.name}, pet ID ${pet.id}`);
  text.className = "record-name";
  text.textContent = pet.name;
  meta.className = "record-meta";
  meta.textContent = `${pet.species} · ${pet.breed} · ${pet.microchipNumber}`;
  id.className = "record-id";
  id.textContent = `#${pet.id}`;
  summary.append(text, meta, id);
  summary.addEventListener("click", () => loadPet(pet.id));
  actions.className = "record-actions";
  actions.hidden = !currentUser || currentUser.role !== "MANAGER";
  actions.append(
    actionButton("Edit", "edit-button", () => beginPetEdit(pet)),
    actionButton("Delete", "delete-button", () => deletePet(pet))
  );
  item.append(summary, actions);
  return item;
}

function createOwnerRow(owner) {
  const item = document.createElement("li");
  const summary = document.createElement("div");
  const name = document.createElement("span");
  const email = document.createElement("span");
  const actions = document.createElement("div");
  item.className = "record-row";
  summary.className = "record-summary";
  name.className = "record-name";
  name.textContent = owner.fullName;
  email.className = "record-meta";
  email.textContent = owner.email;
  summary.append(name, email);
  actions.className = "record-actions";
  actions.hidden = !currentUser || currentUser.role !== "MANAGER";
  actions.append(
    actionButton("Edit", "edit-button", () => beginOwnerEdit(owner)),
    actionButton("Delete", "delete-button", () => deleteOwner(owner))
  );
  item.append(summary, actions);
  return item;
}

function createVisitRow(visit) {
  const item = document.createElement("li");
  const summary = document.createElement("div");
  const title = document.createElement("span");
  const meta = document.createElement("span");
  item.className = "record-row";
  summary.className = "record-summary";
  title.className = "record-name";
  title.textContent = visit.visitType;
  meta.className = "record-meta";
  meta.textContent = `${visit.petName} · ${visit.ownerName} · ${visit.visitAt} · ${visit.fee}`;
  summary.append(title, meta);
  item.append(summary);
  return item;
}

async function loadPets(page = currentPage) {
  currentPage = Math.max(0, page);
  petList.replaceChildren();
  petList.setAttribute("aria-busy", "true");
  previousButton.disabled = true;
  nextButton.disabled = true;
  setStatus(listStatus, "Loading pets…");
  pageIndicator.textContent = `Page ${currentPage + 1}`;

  const params = new URLSearchParams({
    page: String(currentPage),
    size: String(PAGE_SIZE),
    sort: "name,asc"
  });
  if (currentSpecies) params.set("species", currentSpecies);

  try {
    const pageData = await request(`/api/pets?${params.toString()}`);
    if (!pageData || !Array.isArray(pageData.content) || !pageData.content.every(isPet)) {
      throw new Error("Unexpected pet list response; expected a page with a content array.");
    }
    lastPage = Math.max(0, Number(pageData.totalPages || 0) - 1);
    if (currentPage > lastPage) {
      return loadPets(lastPage);
    }
    pageData.content.forEach((pet) => petList.append(createPetRow(pet)));
    pageIndicator.textContent = pageData.totalPages > 0
      ? `Page ${Number(pageData.number) + 1} of ${pageData.totalPages}`
      : "Page 1";
    previousButton.disabled = currentPage <= 0;
    nextButton.disabled = currentPage >= lastPage;
    setStatus(listStatus, pageData.content.length === 0 ? "No pets found." : "");
  } catch (error) {
    setStatus(listStatus, `Could not load pets: ${error.message}`, true);
  } finally {
    petList.setAttribute("aria-busy", "false");
  }
}

async function loadOwners() {
  ownerList.replaceChildren();
  ownerList.setAttribute("aria-busy", "true");
  setStatus(ownerListStatus, "Loading owners…");
  try {
    const pageData = await request("/api/owners?page=0&size=100");
    if (!pageData || !Array.isArray(pageData.content) || !pageData.content.every(isOwner)) {
      throw new Error("Unexpected owner list response.");
    }
    pageData.content.forEach((owner) => ownerList.append(createOwnerRow(owner)));
    setStatus(ownerListStatus, pageData.content.length ? "" : "No owners found.");
  } catch (error) {
    setStatus(ownerListStatus, `Could not load owners: ${error.message}`, true);
  } finally {
    ownerList.setAttribute("aria-busy", "false");
  }
}

async function loadVisits() {
  visitList.replaceChildren();
  visitList.setAttribute("aria-busy", "true");
  setStatus(visitListStatus, "Loading visits…");
  try {
    const pageData = await request("/api/visits?page=0&size=100");
    if (!pageData || !Array.isArray(pageData.content)) {
      throw new Error("Unexpected visit list response.");
    }
    pageData.content.forEach((visit) => visitList.append(createVisitRow(visit)));
    setStatus(visitListStatus, pageData.content.length ? "" : "No visits recorded.");
  } catch (error) {
    setStatus(visitListStatus, `Could not load visits: ${error.message}`, true);
  } finally {
    visitList.setAttribute("aria-busy", "false");
  }
}

function addDetailRow(label, value) {
  const row = document.createElement("div");
  const term = document.createElement("dt");
  const description = document.createElement("dd");
  row.className = "detail-row";
  term.textContent = label;
  description.textContent = value;
  row.append(term, description);
  detailList.append(row);
}

async function loadPet(id) {
  detailList.replaceChildren();
  petIdInput.value = String(id);
  setStatus(detailStatus, "Loading pet details…");
  try {
    const pet = await request(`/api/pets/${encodeURIComponent(String(id))}`);
    if (!isPet(pet)) throw new Error("Unexpected pet detail response.");
    addDetailRow("Pet ID", String(pet.id));
    addDetailRow("Name", pet.name);
    addDetailRow("Species", pet.species);
    addDetailRow("Breed", pet.breed);
    addDetailRow("Microchip", pet.microchipNumber);
    setStatus(detailStatus, "");
  } catch (error) {
    const message = error instanceof ApiError && error.status === 404
      ? "Pet not found."
      : `Could not load pet details: ${error.message}`;
    setStatus(detailStatus, message, true);
  }
}

async function loadRelationshipOptions() {
  const previousPet = petSelect.value;
  const previousOwner = ownerSelect.value;
  try {
    const [pets, owners] = await Promise.all([
      request("/api/pets?page=0&size=100"),
      request("/api/owners?page=0&size=100")
    ]);
    if (!pets || !Array.isArray(pets.content) || !pets.content.every(isPet)
        || !owners || !Array.isArray(owners.content) || !owners.content.every(isOwner)) {
      throw new Error("The API returned unexpected relationship options.");
    }
    populateSelect(petSelect, pets.content, previousPet, "Select a pet", (pet) => ({
      value: pet.id,
      label: `${pet.name} · ${pet.species} · #${pet.id}`
    }));
    populateSelect(ownerSelect, owners.content, previousOwner, "Select an owner", (owner) => ({
      value: owner.id,
      label: `${owner.fullName} · ${owner.email}`
    }));
  } catch (error) {
    populateSelect(petSelect, [], "", "Could not load pets");
    populateSelect(ownerSelect, [], "", "Could not load owners");
    setStatus(document.querySelector("#visit-form-status"), error.message, true);
  }
}

function populateSelect(select, items, selected, placeholder, optionDetails) {
  select.replaceChildren(new Option(placeholder, ""));
  items.forEach((item) => {
    const details = optionDetails(item);
    select.add(new Option(details.label, String(details.value)));
  });
  if (items.some((item) => String(item.id) === selected)) select.value = selected;
}

function resetPetEditor() {
  editingPetId = null;
  petForm.reset();
  document.querySelector("#pet-form-heading").textContent = "Add a pet";
  petForm.querySelector('button[type="submit"]').textContent = "Create pet";
  document.querySelector("#cancel-pet-edit").hidden = true;
  setStatus(document.querySelector("#pet-form-status"), "");
}

function beginPetEdit(pet) {
  editingPetId = pet.id;
  petForm.elements.microchipNumber.value = pet.microchipNumber;
  petForm.elements.name.value = pet.name;
  petForm.elements.species.value = pet.species;
  petForm.elements.breed.value = pet.breed;
  document.querySelector("#pet-form-heading").textContent = `Edit pet #${pet.id}`;
  petForm.querySelector('button[type="submit"]').textContent = "Save pet";
  document.querySelector("#cancel-pet-edit").hidden = false;
  setStatus(document.querySelector("#pet-form-status"), "Editing existing values. Cancel to discard changes.");
  petForm.scrollIntoView({ behavior: "smooth", block: "center" });
}

function confirmDelete(message) {
  const dialog = document.querySelector("#delete-dialog");
  document.querySelector("#delete-dialog-message").textContent = message;
  if (typeof dialog.showModal !== "function") {
    return Promise.resolve(false);
  }
  dialog.showModal();
  return new Promise((resolve) => {
    dialog.addEventListener("close", function handleClose() {
      dialog.removeEventListener("close", handleClose);
      resolve(dialog.returnValue === "confirm");
    }, { once: true });
  });
}

async function deletePet(pet) {
  if (!(await confirmDelete(`Delete pet "${pet.name}" (#${pet.id})? Visit history may prevent deletion.`))) return;
  try {
    await request(`/api/pets/${encodeURIComponent(String(pet.id))}`, { method: "DELETE" });
    if (editingPetId === pet.id) resetPetEditor();
    detailList.replaceChildren();
    setStatus(detailStatus, "Select a pet or enter its ID.");
    await Promise.all([loadPets(currentPage), loadRelationshipOptions()]);
    setStatus(listStatus, `Pet #${pet.id} deleted.`);
  } catch (error) {
    setStatus(listStatus, errorMessage(error), true);
  }
}

function resetOwnerEditor() {
  editingOwnerId = null;
  ownerForm.reset();
  document.querySelector("#owner-form-heading").textContent = "Add an owner";
  ownerForm.querySelector('button[type="submit"]').textContent = "Create owner";
  document.querySelector("#cancel-owner-edit").hidden = true;
  setStatus(document.querySelector("#owner-form-status"), "");
}

function beginOwnerEdit(owner) {
  editingOwnerId = owner.id;
  ownerForm.elements.fullName.value = owner.fullName;
  ownerForm.elements.email.value = owner.email;
  ownerForm.elements.phone.value = owner.phone || "";
  document.querySelector("#owner-form-heading").textContent = `Edit owner #${owner.id}`;
  ownerForm.querySelector('button[type="submit"]').textContent = "Save owner";
  document.querySelector("#cancel-owner-edit").hidden = false;
  setStatus(document.querySelector("#owner-form-status"), "Editing existing values. Cancel to discard changes.");
  ownerForm.scrollIntoView({ behavior: "smooth", block: "center" });
}

async function deleteOwner(owner) {
  if (!(await confirmDelete(`Delete owner "${owner.fullName}" (#${owner.id})? Visit history may prevent deletion.`))) return;
  try {
    await request(`/api/owners/${encodeURIComponent(String(owner.id))}`, { method: "DELETE" });
    if (editingOwnerId === owner.id) resetOwnerEditor();
    await Promise.all([loadOwners(), loadRelationshipOptions()]);
    setStatus(ownerListStatus, `Owner #${owner.id} deleted.`);
  } catch (error) {
    setStatus(ownerListStatus, errorMessage(error), true);
  }
}

async function refreshAll() {
  await Promise.all([
    loadPets(currentPage),
    loadOwners(),
    loadVisits(),
    loadRelationshipOptions()
  ]);
}

document.querySelector("#filter-form").addEventListener("submit", (event) => {
  event.preventDefault();
  currentSpecies = speciesFilter.value.trim();
  loadPets(0);
});

document.querySelector("#clear-filter-button").addEventListener("click", () => {
  speciesFilter.value = "";
  currentSpecies = "";
  loadPets(0);
});

document.querySelector("#refresh-button").addEventListener("click", () => loadPets(currentPage));
document.querySelector("#refresh-owners").addEventListener("click", loadOwners);
document.querySelector("#refresh-visits").addEventListener("click", loadVisits);
previousButton.addEventListener("click", () => {
  if (currentPage > 0) loadPets(currentPage - 1);
});
nextButton.addEventListener("click", () => {
  if (currentPage < lastPage) loadPets(currentPage + 1);
});
document.querySelector("#lookup-form").addEventListener("submit", (event) => {
  event.preventDefault();
  if (petIdInput.reportValidity()) loadPet(petIdInput.value.trim());
});
document.querySelector("#cancel-pet-edit").addEventListener("click", resetPetEditor);
document.querySelector("#cancel-owner-edit").addEventListener("click", resetOwnerEditor);

loginForm.addEventListener("submit", async (event) => {
  event.preventDefault();
  const submitButton = loginForm.querySelector('button[type="submit"]');
  if (submitButton.disabled || !loginForm.reportValidity()) return;
  submitButton.disabled = true;
  const credentials = new URLSearchParams({
    username: loginForm.elements.username.value.trim(),
    password: loginForm.elements.password.value
  });
  try {
    await getCsrfToken(true);
    const user = await request("/api/login", { method: "POST", body: credentials });
    csrfToken = null;
    await getCsrfToken(true);
    loginForm.reset();
    await setSignedIn(user);
  } catch (error) {
    loginForm.elements.password.value = "";
    setStatus(authStatus, error.status === 401
      ? "Invalid username or password."
      : error.message || "Sign-in failed. Check the API and try again.", true);
  } finally {
    submitButton.disabled = false;
  }
});

document.querySelector("#logout-button").addEventListener("click", async () => {
  const button = document.querySelector("#logout-button");
  if (button.disabled) return;
  button.disabled = true;
  try {
    await request("/api/logout", { method: "POST" });
    setSignedOut("You have signed out.");
    await getCsrfToken(true);
  } catch (error) {
    setStatus(authStatus, errorMessage(error), true);
  } finally {
    button.disabled = false;
  }
});

petForm.addEventListener("submit", async (event) => {
  event.preventDefault();
  const submitButton = petForm.querySelector('button[type="submit"]');
  if (submitButton.disabled || !petForm.reportValidity()) return;
  submitButton.disabled = true;
  const payload = {
    microchipNumber: petForm.elements.microchipNumber.value.trim(),
    name: petForm.elements.name.value.trim(),
    species: petForm.elements.species.value.trim(),
    breed: petForm.elements.breed.value.trim()
  };
  try {
    const isEditing = editingPetId !== null;
    const result = await request(isEditing
      ? `/api/pets/${encodeURIComponent(String(editingPetId))}`
      : "/api/pets", {
      method: isEditing ? "PUT" : "POST",
      body: JSON.stringify(payload)
    });
    resetPetEditor();
    setStatus(document.querySelector("#pet-form-status"),
      isEditing ? `Pet #${result.id} updated.` : `Pet #${result.id} created.`);
    await Promise.all([loadPets(0), loadRelationshipOptions()]);
    if (isEditing) await loadPet(result.id);
  } catch (error) {
    setStatus(document.querySelector("#pet-form-status"), errorMessage(error), true);
  } finally {
    submitButton.disabled = false;
  }
});

ownerForm.addEventListener("submit", async (event) => {
  event.preventDefault();
  const submitButton = ownerForm.querySelector('button[type="submit"]');
  if (submitButton.disabled || !ownerForm.reportValidity()) return;
  submitButton.disabled = true;
  const payload = {
    fullName: ownerForm.elements.fullName.value.trim(),
    email: ownerForm.elements.email.value.trim(),
    phone: ownerForm.elements.phone.value.trim() || null
  };
  try {
    const isEditing = editingOwnerId !== null;
    const result = await request(isEditing
      ? `/api/owners/${encodeURIComponent(String(editingOwnerId))}`
      : "/api/owners", {
      method: isEditing ? "PUT" : "POST",
      body: JSON.stringify(payload)
    });
    resetOwnerEditor();
    setStatus(document.querySelector("#owner-form-status"),
      isEditing ? `Owner #${result.id} updated.` : `Owner #${result.id} created.`);
    await Promise.all([loadOwners(), loadRelationshipOptions()]);
  } catch (error) {
    setStatus(document.querySelector("#owner-form-status"), errorMessage(error), true);
  } finally {
    submitButton.disabled = false;
  }
});

document.querySelector("#visit-form").addEventListener("submit", async (event) => {
  event.preventDefault();
  const form = event.currentTarget;
  const submitButton = form.querySelector('button[type="submit"]');
  if (submitButton.disabled || !form.reportValidity()) return;
  submitButton.disabled = true;
  const payload = {
    petId: Number(petSelect.value),
    ownerId: Number(ownerSelect.value),
    visitAt: form.elements.visitAt.value,
    visitType: form.elements.visitType.value.trim(),
    notes: form.elements.notes.value.trim() || null,
    fee: Number(form.elements.fee.value)
  };
  try {
    const visit = await request("/api/visits", { method: "POST", body: JSON.stringify(payload) });
    form.reset();
    form.elements.fee.value = "0.00";
    setStatus(document.querySelector("#visit-form-status"), `Visit #${visit.id} saved.`);
    await loadVisits();
  } catch (error) {
    setStatus(document.querySelector("#visit-form-status"), errorMessage(error), true);
  } finally {
    submitButton.disabled = false;
  }
});

document.querySelector("#intake-form").addEventListener("submit", async (event) => {
  event.preventDefault();
  const form = event.currentTarget;
  const submitButton = form.querySelector('button[type="submit"]');
  if (submitButton.disabled || !form.reportValidity()) return;
  submitButton.disabled = true;
  const payload = {
    pet: {
      microchipNumber: form.elements.microchipNumber.value.trim(),
      name: form.elements.name.value.trim(),
      species: form.elements.species.value.trim(),
      breed: form.elements.breed.value.trim()
    },
    owner: {
      fullName: form.elements.fullName.value.trim(),
      email: form.elements.email.value.trim(),
      phone: form.elements.phone.value.trim() || null
    },
    visitAt: form.elements.visitAt.value,
    visitType: form.elements.visitType.value.trim(),
    notes: form.elements.notes.value.trim() || null,
    fee: Number(form.elements.fee.value)
  };
  try {
    const intake = await request("/api/pet-intakes", { method: "POST", body: JSON.stringify(payload) });
    form.reset();
    form.elements.visitType.value = "Initial examination";
    form.elements.fee.value = "0.00";
    setStatus(document.querySelector("#intake-form-status"),
      `Intake complete: pet #${intake.pet.id}, owner #${intake.owner.id}, visit #${intake.visit.id}.`);
    await refreshAll();
  } catch (error) {
    setStatus(document.querySelector("#intake-form-status"), errorMessage(error), true);
  } finally {
    submitButton.disabled = false;
  }
});

initializeAuth();
