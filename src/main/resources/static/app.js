"use strict";

const API_BASE = document.querySelector('meta[name="api-base"]').content.trim()
  || window.location.origin;
const PAGE_SIZE = 10;

const listElement = document.querySelector("#pet-list");
const listStatus = document.querySelector("#list-status");
const detailStatus = document.querySelector("#detail-status");
const detailList = document.querySelector("#detail-list");
const pageIndicator = document.querySelector("#page-indicator");
const previousButton = document.querySelector("#previous-button");
const nextButton = document.querySelector("#next-button");
const speciesFilter = document.querySelector("#species-filter");
const petIdInput = document.querySelector("#pet-id");

speciesFilter.value = "";
petIdInput.value = "";

let currentPage = 0;
let currentSpecies = "";
let lastPage = 0;

class ApiError extends Error {
  constructor(status, message) {
    super(message);
    this.status = status;
  }
}

async function getJson(path) {
  let response;
  try {
    response = await fetch(`${API_BASE}${path}`, {
      headers: { Accept: "application/json" }
    });
  } catch {
    throw new Error("Cannot reach the API. Check the application and API address.");
  }

  const contentType = response.headers.get("content-type") || "";
  let payload = null;
  if (contentType.includes("application/json")) {
    try {
      payload = await response.json();
    } catch {
      throw new Error("The API returned invalid JSON.");
    }
  }

  if (!response.ok) {
    throw new ApiError(response.status, payload?.message || `Request failed (${response.status}).`);
  }
  return payload;
}

function isPet(value) {
  return value !== null
    && typeof value === "object"
    && (typeof value.id === "number" || typeof value.id === "string")
    && typeof value.microchipNumber === "string"
    && typeof value.name === "string"
    && typeof value.species === "string"
    && typeof value.breed === "string";
}

function setStatus(element, message, isError = false) {
  element.textContent = message;
  element.classList.toggle("is-error", isError);
}

function createPetButton(pet) {
  const item = document.createElement("li");
  const button = document.createElement("button");
  const primary = document.createElement("span");
  const name = document.createElement("span");
  const meta = document.createElement("span");
  const id = document.createElement("span");

  button.className = "pet-select";
  button.type = "button";
  button.setAttribute("aria-label", `View details for ${pet.name}, pet ID ${pet.id}`);
  primary.className = "pet-primary";
  name.className = "pet-name";
  meta.className = "pet-meta";
  id.className = "pet-id";
  name.textContent = pet.name;
  meta.textContent = `${pet.species} · ${pet.breed}`;
  id.textContent = `#${pet.id}`;
  primary.append(name, meta);
  button.append(primary, id);
  button.addEventListener("click", () => loadPet(pet.id));
  item.append(button);
  return item;
}

async function loadPets(page = 0) {
  currentPage = page;
  detailList.replaceChildren();
  setStatus(detailStatus, "Select a pet or enter its ID.");
  listElement.replaceChildren();
  listElement.setAttribute("aria-busy", "true");
  previousButton.disabled = true;
  nextButton.disabled = true;
  setStatus(listStatus, "Loading pets…");
  pageIndicator.textContent = `Page ${currentPage + 1}`;

  const params = new URLSearchParams({
    page: String(currentPage),
    size: String(PAGE_SIZE),
    sort: "name,asc"
  });
  if (currentSpecies) {
    params.set("species", currentSpecies);
  }

  try {
    const pageData = await getJson(`/api/pets?${params.toString()}`);
    if (!pageData || !Array.isArray(pageData.content) || !pageData.content.every(isPet)) {
      throw new Error("Unexpected pet list response; expected a page with a content array.");
    }

    pageData.content.forEach((pet) => listElement.append(createPetButton(pet)));
    lastPage = Math.max(0, Number(pageData.totalPages || 0) - 1);
    pageIndicator.textContent = pageData.totalPages > 0
      ? `Page ${Number(pageData.number) + 1} of ${pageData.totalPages}`
      : "Page 1";
    previousButton.disabled = currentPage <= 0;
    nextButton.disabled = currentPage >= lastPage;
    setStatus(listStatus, pageData.content.length === 0 ? "No pets found." : "");
  } catch (error) {
    setStatus(listStatus, `Could not load pets: ${error.message}`, true);
  } finally {
    listElement.setAttribute("aria-busy", "false");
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
    const pet = await getJson(`/api/pets/${encodeURIComponent(String(id))}`);
    if (!isPet(pet)) {
      throw new Error("Unexpected pet detail response.");
    }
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

loadPets();
