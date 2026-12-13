# Phase 8 — Deferred manual browser tests

All items are pending. Run on an isolated development database with consenting test accounts. Use two verified colleges and separate browser profiles. Keep credentials, tokens, personal data and reset links out of evidence. Record date, browser, result and issue reference for each check.

## Administrator and Phase 6

* \[ ] Sign in with the privately provisioned administrator, open the admin dashboard and users page, then log out. Confirm Back and direct URLs cannot restore access. Do not provision a second admin just to repeat setup.
* \[ ] Open pending colleges, inspect details, cancel a decision, approve one request and reject another with a reason. Check required inputs, status, reviewer and time after reload.
* \[ ] Repeat for representatives. Confirm neither approval alone grants access. Repeat a decision from a stale tab and check conflict feedback.
* \[ ] Search, filter and page through users and college records. Test empty results, edits, validation, slow loading and retry after network failure.
* \[ ] Change an authorized role and deactivate a disposable account. Check existing sessions lose access. Confirm last-admin protection and denied admin routes for other roles.

## College dashboard and directory

* \[ ] Open /college/dashboard as a verified representative. Compare counts and departmental totals with known records including unassigned students. Check the empty college state.
* \[ ] Follow dashboard cards and sidebar links. Verify /college/students shows only verified students of this college. Search by name and roll number, combine department and year, clear, page forward and back, and check invalid years.
* \[ ] Open /college/students?review=1 and check limited pending details. Cancel, verify and reject separate requests. Check profile status, directory membership and dashboard counts after refresh.
* \[ ] Review a stale request after a profile change or decision in another tab. Confirm conflict handling. Check access after representative revocation, logout and switching colleges. No prior college data should remain.
* \[ ] Compare /college/participation to confirmed registrations, including a mixed-college team, repeated participants and cancelled events. Verify pagination. Check attendance and awards separately when those data sources are available.
* \[ ] Check denied direct routes for students and unapproved users, empty results, network errors, retry, loading states and double submission.

## Regression checks

* \[ ] Run student registration, duplicate email, invalid and valid login, token refresh, expired session and logout. Exercise forgot/reset, invalid or reused link, old password rejection and new login.
* \[ ] Edit a student profile, change college and department, verify completeness and renewed review. Submit college and representative requests, test duplicates, view status, edit the approved college and manage departments.
* \[ ] Check landing page, navigation, dashboard layout, keyboard focus, confirmations, light and dark themes, narrow mobile and desktop layouts across these flows.
## Manual smoke test results — 12 December 2026
* \### Passed
* \- Frontend production build.
* \- Backend automated tests: 29 passed, 0 failures, 0 errors.
* \- Student registration and login.
* \- Student dashboard and profile retrieval.
* \- Student profile update.
* \- Logout.
* \- College representative request submission.
* \- Administrator login and dashboard access.
* \- Representative approval and decision history.
* \- Approved representative login.
* \- College dashboard and student directory.
* \- Student verification.
* \### Pending
* \- Complete password recovery testing.
* \- New college registration testing.
* \- Profile persistence after refresh.
* \- Exhaustive security and regression testing.
* \- Full team integration and dashboard data integration.
* \### Integration notes
* \- Member 1 uses database migrations V4–V7.
* \- No duplicate migration versions detected in the fetched remote branches.
* \- Final migration allocation must be coordinated with teammates.
