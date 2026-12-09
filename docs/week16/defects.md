# Week 16 Defects and Repairs

## DEF-001: Native delete confirmation interrupted acceptance automation

- Reproduction: Manager opens a delete action for a pet or owner. The browser opens `window.confirm()`.
- Expected: A keyboard- and automation-accessible confirmation, followed by the API delete request or a clear conflict message.
- Actual: Native confirmation caused interrupted browser automation and inconsistent handling in the acceptance adapter.
- Responsible layer: Browser UI.
- Root cause: Native modal behavior was coupled directly to delete handlers rather than an accessible page-owned dialog.
- Fix: Added an HTML `<dialog>` in `index.html`, a Promise-based `confirmDelete()` helper in `app.js`, and dialog styles in `styles.css`.
- Retest: Browser confirmed a pet delete, the in-page dialog closed, and the UI displayed the deleted-record status.

No additional defect was reproduced and fixed in this release. The browser adapter itself reported some request-abort events on successful fetch operations, but the application UI reached success or sign-out states; this is recorded as browser-adapter observation, not fabricated application failure.
