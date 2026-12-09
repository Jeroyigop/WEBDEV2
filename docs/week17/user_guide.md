# Week 17 User Guide

## Start

Open `http://localhost:8080/` or the deployed same-origin HTTPS URL. The interface is served with the API; no separate frontend server is required.

## Roles

| Role | Allowed workflows |
|---|---|
| Reader | Sign in, list and look up pets/owners/visits |
| Manager | Reader workflows plus create, edit, delete, and atomic intake |

The application does not offer public registration or role selection.

## Sign in and sign out

Use a provisioned fictional reader or manager username and password. The page loads a CSRF session token before login. Sign-out uses the current session and CSRF token. A stale/expired session returns `401` and the sign-in prompt.

## Pets

Readers can filter by species, page through results, and look up a pet by ID. Managers can create, edit, and delete pets. Microchip numbers must be unique and all primary pet fields are required. Delete is blocked when visit history references the pet.

## Owners

Managers can create and edit owners and delete owners with no visit history. Email is required and unique; phone is optional.

## Visits

Readers can view the visit report with related pet and owner names. Managers can record a visit for existing pet/owner records. Required fields include visit date/time, visit type, and fee.

## Atomic new-patient intake

Managers enter a pet, owner, visit date/type/notes/fee, and submit once. The backend creates pet, owner, and visit as one transaction. Duplicate microchip or owner email returns `409`; no partial pet/owner/visit record should remain.

## Validation and errors

The interface preserves form values and shows status text. `400` identifies invalid fields, `401` means sign-in/session failure, `403` means reader denial or invalid CSRF, `404` means missing data, and `409` means conflict or referenced-history protection.
