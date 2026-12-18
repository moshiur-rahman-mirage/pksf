# Frontend Steps – PLST (React + TypeScript)

A guided, learn-as-you-build plan for `D:\Learning\pksf\frontend`. It replaces Stage 9 of `STEPS.md` with smaller steps and matches what the backend already offers (Stages 0–4).

**How to use this file**
- Do the steps in order. Each is 20–60 minutes.
- Every step has: **Goal**, **Learn** (the concept), **Do** (what to build; you write the code), **Done when** (a check you can see in the browser or terminal).
- Tick the box only when *Done when* passes. Commit after each step: `git commit -m "fe 2.3: ..."`.
- Stuck? Paste the error or your code to Claude and ask "explain, don't fix". Try first, ask second.
- After each step, write one line in `docs/fe-notes.md` ("what I learned"). That is your interview material.

---

## 0. What the backend gives us (read once)

| Fact | Value | What it means for the frontend |
|---|---|---|
| API base URL | `http://localhost:8088` | No `/api/v1` prefix. Paths are `/auth/login`, `/pos`, `/members`... |
| CORS | **Not configured** in backend | In dev we use a **Vite proxy** (`/api` → `:8088`), so no backend change is needed |
| Login | `POST /auth/login` body `{email, password}` → `{accessToken, refreshToken, tokenType, expiresIn}` | Login uses **email**, not username |
| Refresh | `POST /auth/refresh` body `{refreshToken}` → same shape as login | Refresh token is in the **JSON body**, not a cookie (the SRS prefers a cookie, but the backend does not do that yet) |
| Logout | `POST /auth/logout` body `{refreshToken}` → 204 | |
| Who am I? | No `/auth/me` endpoint | Decode the JWT: claims `sub` (username), `email`, `role`, `exp` |
| Pagination | Spring `Page`: `content, totalElements, totalPages, number, size` + params `page` (0-based), `size`, `sort=field,asc` | Our table component must speak this format |
| Errors | RFC 7807: `{title, status, detail, errors?: {field: message}}` | Show `detail`; map `errors` onto form fields |
| 401 | Empty body | Trigger refresh or go to login |
| Roles | `SUPER_ADMIN, PddKSF_ADMIN, PKSF_VIEWER, PO_MANAGER, FIELD_OFFICER, AUDITOR` | `PO_MANAGER` and `FIELD_OFFICER` are mostly **locked out** on PO/member endpoints for now. Develop with `PKSF_ADMIN`/`SUPER_ADMIN`. |
| Endpoints ready | `/auth/*`, `/users`, `/pos`, `/pos/{id}/branches`, `/branches/{id}`, `/branches/{id}/officers`, `/officers/{id}`, `/members`, `/loan-products` (+ `/{id}/preview`, `/{id}/status`) | Frontend phases F1–F6 below use only these |
| **Not ready** | Loans, repayments, reports, audit (backend Stages 5–8) | Phases F7–F9 stay blocked until those backend stages are done |

Swagger is the source of truth for request/response shapes: `http://localhost:8088/swagger-ui.html`. Keep it open in a tab.

**Tech choices (decided so you don't waste time)**
- Vite + React 19 + TypeScript (already created)
- React Router (pages), TanStack Query (server data), Axios (HTTP)
- React Hook Form + Zod (forms and validation)
- Tailwind CSS (styling, no component kit, so you learn the basics)
- Recharts (charts, later), Vitest + React Testing Library + MSW (tests)

**Target folder layout** (grow into it, don't create everything on day 1)
```
frontend/src/
├─ api/          # axios instance, one file per resource (pos.ts, members.ts ...)
├─ auth/         # AuthContext, ProtectedRoute, token helpers
├─ components/   # reusable UI: DataTable, Modal, FormField, Badge ...
├─ features/     # po/, branch/, member/, product/ ... (pages + hooks + schemas)
├─ layouts/      # AppLayout (sidebar + header)
├─ lib/          # small helpers: formatMoney, formatDate, useDebounce
├─ routes/       # router config
├─ types/        # shared TS types (Page<T>, ApiError, Role ...)
└─ main.tsx

```
---

## Phase F0 – Project setup and warm-up

- [x] **F0.1 Run backend and frontend side by side.**
  *Goal:* both servers up. *Do:* `docker compose up -d` at the repo root, start the backend (IntelliJ or `mvnw spring-boot:run`), then `npm run dev` in `frontend/`. Open Swagger and log in once there with the seeded admin (see the Flyway seed migration for the email).
  *Done when:* Swagger shows endpoints, Vite page opens on `localhost:5173`.

- [x] **F0.2 Install the libraries.** Step 0.6 of `STEPS.md` was ticked, but `package.json` does not list them yet.
  *Do:* `npm i react-router-dom @tanstack/react-query axios react-hook-form zod @hookform/resolvers` and `npm i -D tailwindcss @tailwindcss/vite`. Follow the Tailwind + Vite guide (add the plugin in `vite.config.ts`, add `@import "tailwindcss";` to `index.css`).
  *Learn:* what a dependency vs devDependency is.
  *Done when:* a `<h1 className="text-3xl font-bold text-blue-600">` renders big and blue.

- [x] **F0.3 Clean the template.** Delete `App.css`, the demo logos and the counter code. Make `App.tsx` render just "PLST".
  *Done when:* page shows only "PLST" and `npm run build` and `npm run lint` pass.

- [x] **F0.4 Env file and path alias.** Create `frontend/.env.example` and `.env` with `VITE_API_URL=/api`. Add the alias `@` → `src` in `vite.config.ts` and `tsconfig.app.json` (`paths`).
  *Learn:* only `VITE_*` variables reach the browser; never put secrets here.
  *Done when:* `import x from '@/lib/x'` works and `import.meta.env.VITE_API_URL` prints `/api`.

- [x] **F0.5 Vite dev proxy (replaces CORS).** In `vite.config.ts` add `server.proxy` so `/api/*` goes to `http://localhost:8088/*` (strip the `/api` prefix with `rewrite`).
  *Learn:* the browser thinks it talks to its own origin, so no CORS. In production nginx will do the same job (Stage 11.2).
  *Done when:* opening `http://localhost:5173/api/actuator/health` in the browser shows `{"status":"UP"}`.

- [x] **F0.6 Create the folder skeleton** from the layout above (empty folders with a `.gitkeep` are fine) and write the shared types in `src/types/`: `Page<T>`, `ApiError`, `Role`, `PageParams`.
  *Done when:* `tsc` passes and you can explain what `Page<T>` is for.

---

## Phase F1 – Axios and authentication (maps to 9.1, 9.2)

- [x] **F1.1 Plain Axios instance.** `src/api/client.ts`: `axios.create({ baseURL: import.meta.env.VITE_API_URL })`.
  *Done when:* calling `client.get('/actuator/health')` from `App.tsx` (temporary `useEffect`) logs `UP` in the console. Remove after.

- [x] **F1.2 Token store.** `src/auth/tokenStore.ts`: module-level variables for `accessToken` and `refreshToken` with `get/set/clear`.
  *Learn:* why not `localStorage` (XSS can read it). The SRS wants access token in memory. Because the backend returns the refresh token in the body, keep it in memory too for now, and accept that a page reload logs the user out. Decide later whether to use `sessionStorage` for the refresh token (write the trade-off in your notes).
  *Done when:* you can set and read tokens from the browser console via a temporary `window.__t = tokenStore`.

- [x] **F1.3 Login API + JWT decode.** `src/api/auth.ts` with `login(email, password)`, `refresh()`, `logout()`. Write `decodeJwt(token)` (split on `.`, base64url-decode the middle part, `JSON.parse`) returning `{sub, email, role, exp}`.
  *Learn:* a JWT is three base64 parts; decoding is **not** verifying. The server verifies.
  *Done when:* a temporary button logs the decoded role `SUPER_ADMIN` after logging in with the seeded admin.

- [x] **F1.4 Request interceptor.** Add `Authorization: Bearer <token>` on every request if a token exists.
  *Done when:* after login, `GET /users` through the client returns 200 (and 401 before login).

- [x] **F1.5 Response interceptor with refresh and retry.** On 401 (and the request is not `/auth/*` and not already retried): call refresh once, store the new tokens, replay the original request. If refresh fails, clear tokens and redirect to `/login`. Make sure 5 parallel 401s trigger **one** refresh (share a single "refresh promise").
  *Learn:* interceptors, promises, race conditions. This is the hardest step in the phase; take your time.
  *Done when:* temporarily set the access token to `"garbage"`, call `/users`, and it still succeeds (the network tab shows 401 → refresh → 200).

- [x] **F1.6 AuthContext.** `AuthProvider` exposing `user` (`{email, role}` or `null`), `login()`, `logout()`, `isAuthenticated`. Derive `user` from the decoded access token.
  *Learn:* React context, custom hook `useAuth()`.
  *Done when:* any component can call `useAuth()` and show the current email.

- [x] **F1.7 Query client setup.** Wrap the app in `QueryClientProvider`. Set sane defaults (`retry: false` for 4xx, `staleTime` 30 s).
  *Learn:* server state vs UI state. Read the TanStack Query "Important defaults" page.
  *Done when:* the app still renders, and the React Query devtools (optional) open.

- [x] **F1.8 Login page.** Route `/login`. Form with email + password using React Hook Form + Zod (email format, password required). Show the server error (wrong password, locked account after 5 failures) in a red box. Disable the button while submitting.
  *Learn:* controlled vs uncontrolled inputs, `zodResolver`, `useMutation`.
  *Done when:* wrong password shows an error, right password logs the role in the console and navigates to `/`. Test the lockout by failing 5 times.

---

## Phase F2 – Layout, routing and guards (maps to 9.3)

- [x] **F2.1 Router skeleton.** Use `createBrowserRouter`. Routes: `/login`, `/` (dashboard placeholder), `/pos`, `/members`, `/products`, `/403`, `*` → 404 page.
  *Done when:* typing each URL shows its placeholder page.

- [x] **F2.2 ProtectedRoute.** If not authenticated, redirect to `/login` and remember the wanted URL (`state.from`). After login, go back there.
  *Done when:* opening `/pos` while logged out sends you to login, then returns to `/pos`.

- [x] **F2.3 RoleRoute.** `<RoleRoute allow={['SUPER_ADMIN','PKSF_ADMIN']}>`: wrong role → `/403`.
  *Learn:* hiding UI is cosmetic; the server still enforces (SRS §6.3).
  *Done when:* log in as a `PKSF_VIEWER` (create one via Swagger `/users`) and see the 403 page on an admin-only route.

- [x] **F2.4 AppLayout.** Sidebar + top bar + `<Outlet />`. Top bar shows email, role badge and a Logout button (calls `/auth/logout`, clears tokens, goes to `/login`).
  *Done when:* logout works and the refresh token is rejected afterwards (try it in Swagger).

- [x] **F2.5 Role-based menu.** One config array: `{label, path, roles[]}`. Sidebar renders only what the role may see.
  *Done when:* admin sees Users; viewer does not.

- [x] **F2.6 Error boundary + 403/404 pages.** Add a root `errorElement` so a thrown error shows a friendly page instead of a white screen.
  *Done when:* throwing inside a component shows the fallback page.

- [x] **F2.7 Session on reload.** Decide and implement what happens on F5: either (a) logged out, or (b) refresh token in `sessionStorage` and an initial "restoring session" screen that calls refresh.
  *Done when:* behaviour matches your decision, and the notes explain why.

---

## Phase F3 – Reusable building blocks (maps to 9.4)

Build these once; every later page reuses them.

- [x] **F3.1 Small UI kit.** `Button` (variants, loading state), `Input`, `Select`, `Badge`, `Spinner`, `EmptyState`, `ErrorMessage`. Plain Tailwind.
  *Done when:* a temporary `/playground` route shows every component.

- [x] **F3.2 FormField wrapper.** Label + input + error text, wired for React Hook Form, with `htmlFor`/`id` for accessibility.
  *Done when:* clicking the label focuses the input; error text appears under the field.

- [x] **F3.3 `useDebounce` hook.** Returns a value that updates 400 ms after the last change.
  *Done when:* a test page logs only once after you stop typing.

- [x] **F3.4 `usePageParams` hook.** Keeps `page`, `size`, `sort`, `search` in the **URL query string** (`useSearchParams`).
  *Learn:* why URL state is better than `useState` for lists (refresh, back button, shareable).
  *Done when:* changing a value changes the URL, and reloading keeps it.

- [x] **F3.5 `DataTable<T>`.** Generic table: `columns`, `data`, loading, empty state, clickable sortable headers (asc/desc arrow), pagination bar (prev/next, page size, "1–20 of 134").
  *Learn:* TypeScript generics.
  *Done when:* works with fake data in `/playground`.

- [x] **F3.6 Money / date / status helpers.** `formatMoney` (BDT, 2 decimals), `formatDate`, status → badge colour map.
  *Done when:* `formatMoney("12000")` gives `৳12,000.00` (or your chosen format) with a unit test.

- [x] **F3.7 Modal and ConfirmDialog.** Closes on Esc and backdrop click; traps focus (a simple version is fine).
  *Done when:* a "Deactivate?" confirm works by mouse and keyboard.

- [x] **F3.8 Toasts.** Tiny toast provider: `toast.success(msg)`, `toast.error(msg)`.
  *Done when:* toasts appear and auto-dismiss.

- [x] **F3.9 API error helper.** `getErrorMessage(err)` and `applyFieldErrors(err, setError)` that maps the backend `errors` map onto form fields.
  *Done when:* a fake 400 with `errors: {nid: "..."}` marks the `nid` field red.

---

## Phase F4 – Partner Organizations (maps to 9.5)

Pattern for every resource: **api file → types + zod schema → list page → form → detail**. Do PO thoroughly; later phases repeat it faster.

- [x] **F4.1 PO types and API.** `types`: `Po`, `PoType`, `PoStatus` (copy shapes from Swagger). `api/pos.ts`: `searchPos(params)`, `getPo(id)`, `createPo`, `updatePo`, `changePoStatus`.
  *Done when:* each function typed with no `any`.

- [x] **F4.2 PO list (read-only).** `/pos` with `useQuery(['pos', params], ...)` and `DataTable`. Columns: code, name, type, district, status, joined date.
  *Learn:* query keys, `placeholderData: keepPreviousData` so the table doesn't flash when paging.
  *Done when:* real POs appear (create 2–3 via Swagger first).

- [x] **F4.3 Sorting + pagination wired to the server.** Header click sends `sort=name,asc`; pager changes `page`.
  *Done when:* the Network tab shows the matching query string; only whitelisted columns sort (backend rejects others).

- [x] **F4.4 Filters.** Name (debounced), code, district, status dropdown. Changing a filter resets to page 0. "Clear filters" button.
  *Done when:* `?district=Dhaka&page=0&size=10` appears in the URL and results match.

- [x] **F4.5 PO form schema.** Zod schema mirroring `CreatePoRequest` (check Swagger for required fields and limits).
  *Done when:* invalid input shows messages before any request is sent.

- [x] **F4.6 Create PO.** `/pos/new` with the form. `useMutation` + `invalidateQueries(['pos'])`. Server 409 (duplicate code) shows on the `code` field.
  *Done when:* new PO appears in the list; duplicate code shows a clean error.

- [x] **F4.7 PO detail page.** `/pos/:id` shows all fields, status badge, and tabs (empty "Branches" tab for now).
  *Learn:* `useParams`, loading and 404 states.
  *Done when:* a non-existing id shows a "not found" state, not a crash.

- [x] **F4.8 Edit PO.** Same form component in edit mode, prefilled (`reset(data)`). Warn on leaving with unsaved changes (`useBlocker` or `beforeunload`).
  *Done when:* edit saves, list refreshes, and dirty-warning appears.

- [x] **F4.9 Activate/deactivate.** Button + `ConfirmDialog` → `PATCH /pos/{id}/status`.
  *Done when:* status badge flips without a full reload.

- [x] **F4.10 Role-aware actions.** Hide Create/Edit/Status for `PKSF_VIEWER` and `AUDITOR`. Confirm the server still blocks them (try via Swagger as viewer).
  *Done when:* viewer sees a read-only UI.

---

## Phase F5 – Branches and field officers (maps to 9.6)

- [x] **F5.1 Branch API + types.** `GET/POST /pos/{poId}/branches`, `GET/PUT /branches/{id}`.
- [x] **F5.2 Branches tab on PO detail.** Table inside the tab, filtered by PO.
  *Done when:* branches of that PO list correctly.
- [x] **F5.3 Branch create/edit in a modal.** Inline, no page change. Unique code per PO: show the server's 409 on the field.
  *Done when:* create and edit both work and the tab refreshes.
- [x] **F5.4 Branch detail page** `/branches/:id` with an "Officers" section.
- [x] **F5.5 Officer API + types.** `/branches/{branchId}/officers`, `/officers/{id}`, `/officers/{id}/status`.
- [x] **F5.6 Officer list + create/edit modal.** Officer links to a **user account**: check `CreateOfficerRequest` in Swagger. You may need a user picker (`GET /users`) or a "create user first" flow. Decide and note it.
  *Done when:* you can create an officer and see them under the branch.
- [x] **F5.7 Breadcrumbs.** PO → Branch → Officer, built from the route.
  *Done when:* clicking a crumb navigates up.

---

## Phase F6 – Members (maps to 9.7)

- [x] **F6.1 Member types, API, zod schema.** Include gender enum, status enum, NID rule (10, 13 or 17 digits), phone format. Match `CreateMemberRequest`.
- [x] **F6.2 Member list** with server paging and sorting.
- [x] **F6.3 Search box (debounced).** One input searching name / NID / phone (backend Step 3.6). Show "no results" and "searching..." states.
  *Done when:* typing quickly sends only one request per pause.
- [x] **F6.4 Status filter + status chip** (`ACTIVE`, `INACTIVE`, `BLACKLISTED`, `EXITED`) with colours.
- [x] **F6.5 NID masking.** Show only the last 4 digits in lists (`*********1234`). Full NID only on the detail page (note: FR-MEM-08 says by permission; do the simple version first).
  *Done when:* the list never shows a full NID.
- [x] **F6.6 Create member form.** Includes branch selection: needs a **PO → Branch** dependent dropdown (pick a PO, then load its branches).
  *Learn:* dependent queries (`enabled: !!poId`).
  *Done when:* duplicate NID → 409 shown on the NID field.
- [x] **F6.7 Member profile page** with tabs: Details, Loans (placeholder), Savings (placeholder).
- [x] **F6.8 Edit member + change status** (`PATCH /members/{id}/status`).

---

## Phase F7 – Loan products with live preview (maps to 9.8)

- [x] **F7.1 Product types, API and list** (`/loan-products`). Show rate, method (FLAT/DECLINING), frequency, min/max, status.
- [x] **F7.2 Product form.** Zod rules: `min <= max`, rate > 0, tenure > 0. Money fields are strings or numbers? Decide; never use floating maths for money (display only).
- [x] **F7.3 Create/edit/retire product** (`/{id}/status`).
- [x] **F7.4 Schedule preview panel.** Inputs: principal, tenure (`n`), start date → `POST /loan-products/{id}/preview` → table of installments (no., due date, principal, interest, total, outstanding) plus totals row.
  *Done when:* 12,000 at 12% for 12 months FLAT matches the number in your backend test.
- [x] **F7.5 Debounced live preview** while typing, with loading and error states.
- [x] **F7.6 Compare Flat vs Declining** side by side (call preview for two products). Optional but great for understanding the domain.

---

## Phase F8 – Users admin and polish (supports 2.8)

- [x] **F8.1 Users list** (`SUPER_ADMIN` only): username, email, role, enabled.
- [x] **F8.2 Create user form** (role dropdown, password rules from `CreateUserRequest`).
- [x] **F8.3 Edit user + change password + deactivate** (`PATCH /users/{id}`, `PUT /users/{id}/password`, `DELETE /users/{id}`).
- [x] **F8.4 Global loading/error polish.** Top progress bar on fetching (`useIsFetching`), consistent empty states, no unhandled promise errors.
- [ ] **F8.5 Responsive + accessibility pass.** Works at 360 px width; every input has a label; everything reachable by keyboard; no console warnings.

---

## Phase F9 – Frontend tests (maps to 9.13)

Do a first round now (login, guard, table), the rest after new features exist.

- [ ] **F9.1 Set up Vitest + RTL + jsdom + MSW.** Add a `test` script, a `setupTests.ts`, and one trivial passing test.
  *Done when:* `npm test` is green.
- [ ] **F9.2 Login form test.** Invalid input shows messages; wrong password shows the server error; success calls the handler (mock `/auth/login` with MSW).
- [ ] **F9.3 ProtectedRoute / RoleRoute test.** Redirects when logged out or wrong role.
- [ ] **F9.4 Interceptor test.** 401 → one refresh → request retried; refresh failure → logout.
- [ ] **F9.5 DataTable test.** Renders rows, click on header calls `onSort`, pager buttons behave.
- [ ] **F9.6 PO form test.** Validation messages and a 409 mapped to a field.
- [ ] **F9.7 Add `npm run lint`, `npm test` and `npm run build` to CI** (ties to `STEPS.md` 0.7 and 11.4).

---

## Blocked phases (start after the matching backend stage)

These need endpoints that do not exist yet.

### Phase F10 – Loans (needs backend Stage 5) · maps to 9.9
- [x] **F10.1 Loans list** with status tabs and filters.
- [x] **F10.2 Application wizard, step 1–2:** pick member (typeahead) → pick product.
- [x] **F10.3 Wizard step 3:** amount + tenure with validation against product limits and a live schedule preview.
- [x] **F10.4 Wizard step 4:** guarantor + review → submit. Keep wizard state in one `useReducer`/form object; allow Back without losing data.
- [x] **F10.5 Loan detail:** summary, schedule table, status **timeline**.
- [x] **F10.6 Role-aware action buttons** (submit / approve / reject with reason / return / disburse), shown only when the state machine allows it for that role. Show 409 errors nicely.
  *Note: no guarantor yet (the backend has no guarantor field), so step 4 is review and submit only. F8.5 (360 px and keyboard pass) is not ticked because it has not been checked in a browser.*

### Phase F11 – Repayments (needs backend Stage 6) · maps to 9.10
- [x] **F11.1 Repayment history table** on the loan page.
- [x] **F11.2 Quick-collect screen:** search member → pick loan → show amount due → submit.
- [x] **F11.3 Send an `Idempotency-Key` header** (generate a UUID per form submit); double-click must not double-post.
- [x] **F11.4 Reverse repayment** (manager only, reason required).

### Phase F12 – Dashboard and reports (needs backend Stage 7) · maps to 9.11, 9.12
- [ ] **F12.1 KPI cards** (outstanding, PAR30, disbursed this month, collection rate).
- [ ] **F12.2 Charts with Recharts:** monthly trend (line), top POs (bar), status distribution (pie/donut). Handle empty data.
- [ ] **F12.3 Date-range filter + auto-refresh** (`refetchInterval`).
- [ ] **F12.4 Aging report table** and **CSV download button** (blob download via Axios).

### Phase F13 – Audit viewer (needs backend Stage 8)
- [ ] **F13.1 Filterable audit table** (user, entity, action, date range) for the `AUDITOR` role.
- [ ] **F13.2 JSON before/after diff viewer.**

### Phase F14 – Docker (matches `STEPS.md` 11.2)
- [ ] **F14.1 `frontend/Dockerfile`:** Node build stage → nginx stage.
- [ ] **F14.2 `nginx.conf`:** serve the SPA (fallback to `index.html`) and proxy `/api/` to the backend, the same idea as your Vite proxy.
  *Done when:* `docker compose up` serves the app on one port with working login.

---

## Suggested pace

| Week | Phases |
|---|---|
| 1 | F0, F1, F2 (setup, login, layout) |
| 2 | F3, F4 (building blocks, PO pages) |
| 3 | F5, F6 (branches, officers, members) |
| 4 | F7, F8, F9 (products, users, tests) |
| After backend Stage 5–8 | F10–F13 |
| Last | F14 |

## Backend gaps to remember (not frontend bugs)
- No CORS config. Fine in dev with the proxy; production uses nginx.
- No `/auth/me`. We decode the JWT.
- Refresh token is returned in the JSON body, not an HttpOnly cookie. This is weaker than the SRS goal (§6.3). Possible improvement later: backend sets the cookie, frontend stops storing the refresh token.
- `PO_MANAGER` / `FIELD_OFFICER` cannot yet call most read endpoints (see `AccessRules`). UI for those roles can only be tested after the data-scope work.
- Backend steps 1.4 (error handling) and 2.9 (auth tests) are unticked in `STEPS.md` even though the handler exists. Tick them if done.
