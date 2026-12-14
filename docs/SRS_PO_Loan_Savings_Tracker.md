# Software Requirements Specification (SRS)
## PO Loan & Savings Tracker (PLST)
*A practice project to prepare for the PKSF Software Engineer (Full-stack) practical examination*

| Item | Value |
|---|---|
| Version | 1.0 |
| Date | 2026-12-14 |
| Target role | PKSF ITDSD – Software Engineer (Full-stack) |
| Core stack | Java 21, Spring Boot 3, React (TypeScript), PostgreSQL, Redis, MongoDB, Docker |
| Estimated effort | 2–3 weeks part-time (MVP in ~1 week) |

---

## 1. Introduction

### 1.1 Purpose
This document specifies the requirements for **PLST**, a web application that lets a funding apex body (modelled on PKSF) manage its **Partner Organizations (POs)**, their **branches, members, loans, savings and repayments**, and see portfolio-level reports.

### 1.2 Why this project (mapping to the TOR)
| TOR requirement | Where PLST demonstrates it |
|---|---|
| Java Spring Boot (mandatory) | Entire backend (§5, §7) |
| React and/or Angular (mandatory) | Entire frontend (§6) |
| Scalable RESTful APIs | §5 API catalogue |
| JSON / XML / SOAP data exchange | JSON everywhere; XML export of reports (FR-RPT-06) |
| JWT / OAuth2 / Keycloak | §4.1 Authentication & RBAC; Keycloak as optional extension (§12) |
| Microservices | Optional split into services (§12) |
| PostgreSQL schema design, indexing, tuning | §8 Data model, §8.3 indexing, NFR-PERF |
| MongoDB | Audit log + document store (§8.5) |
| Redis caching & sessions | §4.9 Caching, refresh-token/session store |
| Docker, Kubernetes, Git, CI/CD | §9 DevOps |
| Unit/integration tests, README, docker-compose | §10 Testing, §11 Deliverables |
| Security & sensitive financial data | §4.1, §4.10, NFR-SEC |

### 1.3 Scope
**In scope:** PO management, branch & member management, loan products, loan lifecycle (application → approval → disbursement → repayment → closure), savings accounts, repayment schedules, overdue/PAR tracking, dashboards, reports, audit trail, user & role management.

**Out of scope:** real payment gateways, real bank integration, mobile app, accounting/general ledger, SMS gateway (mocked).

### 1.4 Definitions
| Term | Meaning |
|---|---|
| PKSF | Apex funding body (the "Admin" organization in this app) |
| PO | Partner Organization – an NGO/MFI that lends to members |
| Member | Borrower/saver belonging to a PO branch |
| PAR | Portfolio at Risk – outstanding balance of loans overdue > N days ÷ total outstanding |
| Flat / Declining | Interest calculation methods |
| RBAC | Role-based access control |

### 1.5 Users and roles
| Role | Description | Scope |
|---|---|---|
| `SUPER_ADMIN` | Manages users, system settings | Global |
| `PKSF_ADMIN` | Manages POs, products, views all data | Global |
| `PKSF_VIEWER` | Read-only reports/dashboard | Global |
| `PO_MANAGER` | Approves loans, manages branches/officers of own PO | Own PO only |
| `FIELD_OFFICER` | Registers members, applications, records repayments | Own branch only |
| `AUDITOR` | Read-only incl. audit log | Global |

---

## 2. Overall Description

### 2.1 System context
```
 React SPA  ──HTTPS/JSON──▶  Spring Boot API ──▶ PostgreSQL (transactional data)
                                   │──────────▶ Redis      (cache, sessions, rate limit)
                                   │──────────▶ MongoDB    (audit log, documents)
                                   └──────────▶ Mock SMS/Email (log or MailHog)
```

### 2.2 Assumptions
- Currency is BDT, single currency.
- Dates use the Asia/Dhaka timezone; stored as UTC.
- One member belongs to one PO branch at a time.

### 2.3 Constraints
- Must run fully with one command: `docker compose up`.
- Free/open-source tooling only.

---

## 3. Module Overview

1. Authentication & User Management
2. Partner Organization (PO) Management
3. Branch & Staff Management
4. Member Management
5. Loan Product Management
6. Loan Lifecycle
7. Repayment & Schedule
8. Savings Management
9. Dashboard & Reports
10. Audit & Notifications
11. System Administration

---

## 4. Functional Requirements

> Priority: **M** = Must (MVP), **S** = Should, **C** = Could (stretch)

### 4.1 Authentication, Authorization & Users
| ID | Requirement | Pri |
|---|---|---|
| FR-AUTH-01 | Users log in with username/email + password; passwords hashed with BCrypt/Argon2 | M |
| FR-AUTH-02 | On login return short-lived **JWT access token** (15 min) and **refresh token** (7 days) | M |
| FR-AUTH-03 | Refresh tokens stored in Redis; support rotation and revocation (logout, logout-all) | M |
| FR-AUTH-04 | RBAC enforced on every endpoint via method security (`@PreAuthorize`) | M |
| FR-AUTH-05 | **Data-scope enforcement**: `PO_MANAGER` sees only own PO; `FIELD_OFFICER` only own branch | M |
| FR-AUTH-06 | Account lockout after 5 failed attempts for 15 min (counter in Redis) | S |
| FR-AUTH-07 | Change password, forgot/reset password via emailed one-time token | S |
| FR-AUTH-08 | User CRUD (SUPER_ADMIN), activate/deactivate, assign role & PO/branch | M |
| FR-AUTH-09 | Optional TOTP 2FA for admin roles | C |
| FR-AUTH-10 | Replace local auth with **Keycloak** (OIDC, resource-server mode) | C |

### 4.2 Partner Organization Management
| ID | Requirement | Pri |
|---|---|---|
| FR-PO-01 | Create/update/view/deactivate PO: code (unique), name, registration no., type (NGO/MFI/Cooperative), address, division/district/upazila, contact person, phone, email, status, joined date | M |
| FR-PO-02 | Search & filter POs by name, code, district, status; sortable; paginated | M |
| FR-PO-03 | PO funding record: sanctioned credit limit, funds received, funds returned | S |
| FR-PO-04 | PO document upload (registration certificate, MoU) stored in MongoDB GridFS / local volume | C |
| FR-PO-05 | PO profile page showing KPIs: members, active loans, outstanding, PAR30 | S |

### 4.3 Branch & Staff
| ID | Requirement | Pri |
|---|---|---|
| FR-BR-01 | CRUD branches under a PO (code unique within PO, address, opening date, status) | M |
| FR-BR-02 | CRUD field officers linked to a branch and a user account | M |
| FR-BR-03 | Transfer officer between branches (history kept) | C |
| FR-BR-04 | Samity/Group management: create groups of members under a branch with a meeting day | S |

### 4.4 Member Management
| ID | Requirement | Pri |
|---|---|---|
| FR-MEM-01 | Register member: auto-generated member no., name (EN/BN), father/spouse name, DOB, gender, NID (validated 10/13/17 digits, unique), phone, address, occupation, monthly income, photo (optional) | M |
| FR-MEM-02 | Duplicate detection on NID and phone | M |
| FR-MEM-03 | Member status: `ACTIVE`, `INACTIVE`, `BLACKLISTED`, `EXITED` | M |
| FR-MEM-04 | Nominee/guarantor sub-records (1..n) | S |
| FR-MEM-05 | Search by name/NID/phone/member no. with debounce typeahead | M |
| FR-MEM-06 | Member profile: loans, savings, repayment history | M |
| FR-MEM-07 | Bulk import members from CSV with row-level error report | C |
| FR-MEM-08 | Mask NID in lists (show last 4 digits) unless user has `MEMBER_PII_VIEW` | S |

### 4.5 Loan Product Management
| ID | Requirement | Pri |
|---|---|---|
| FR-PRD-01 | CRUD loan products: name, code, min/max amount, interest rate (% p.a.), interest method (`FLAT`/`DECLINING`), allowed tenures, installment frequency (`WEEKLY`/`MONTHLY`), processing fee %, late fee, grace days, eligible gender/age (optional) | M |
| FR-PRD-02 | Product versioning: edits create a new version; existing loans keep the old terms | S |
| FR-PRD-03 | Activate/retire products | M |

### 4.6 Loan Lifecycle
State machine:
```
DRAFT → SUBMITTED → UNDER_REVIEW → APPROVED → DISBURSED → ACTIVE → CLOSED
                         │             └→ REJECTED          │
                         └→ RETURNED_FOR_CORRECTION           └→ WRITTEN_OFF / DEFAULTED
```
| ID | Requirement | Pri |
|---|---|---|
| FR-LN-01 | Field officer creates a loan application for an active member: product, amount, tenure, purpose, guarantor | M |
| FR-LN-02 | Validation: amount within product limits; member has no more than `N` active loans (config); member not blacklisted; age eligibility | M |
| FR-LN-03 | Submit → PO manager reviews; actions: approve (optionally with reduced amount), reject (reason mandatory), return for correction | M |
| FR-LN-04 | Illegal state transitions rejected with `409 Conflict` | M |
| FR-LN-05 | Disbursement: records date, amount, method (`CASH`/`BANK`/`MFS`), reference; deducts processing fee; **generates repayment schedule** | M |
| FR-LN-06 | Maker-checker: the approver must differ from the creator | S |
| FR-LN-07 | Loan numbers generated like `PO01-BR02-2026-000123` | M |
| FR-LN-08 | Loan restructuring/rescheduling (new schedule, old preserved) | C |
| FR-LN-09 | Write-off with reason and approval | C |
| FR-LN-10 | Loan closes automatically when outstanding = 0; early settlement with computed payoff amount | S |

### 4.7 Repayment & Schedule
| ID | Requirement | Pri |
|---|---|---|
| FR-RP-01 | Schedule generation for flat and declining-balance methods: installment no., due date, principal, interest, total, outstanding | M |
| FR-RP-02 | Record repayment (amount, date, method, receipt no.) — allocation order: **late fee → interest → principal**, oldest installment first | M |
| FR-RP-03 | Support partial, exact and advance payments | M |
| FR-RP-04 | Idempotency: a repayment request with the same `Idempotency-Key` header is processed once (key stored in Redis/DB) | S |
| FR-RP-05 | Reverse a repayment (admin/manager only, reason required, creates a reversing entry rather than deleting) | S |
| FR-RP-06 | Late fee calculated daily by scheduled job for overdue installments | S |
| FR-RP-07 | Printable receipt (PDF) | C |
| FR-RP-08 | Concurrency safety: two simultaneous repayments on one loan must not corrupt balance (pessimistic lock or optimistic `@Version`) | M |

**Calculation rules (must be unit-tested):**
- *Flat:* `interest_total = P × r × t`; installment = `(P + interest_total) / n`.
- *Declining:* EMI = `P·i·(1+i)^n / ((1+i)^n − 1)` where `i` = periodic rate; interest each period = outstanding × i.
- Round to 2 decimals (HALF_UP); adjust last installment for rounding residue. Use `BigDecimal`, never `double`.

### 4.8 Savings Management
| ID | Requirement | Pri |
|---|---|---|
| FR-SV-01 | Open savings account for a member (types: `GENERAL`, `DPS`) | S |
| FR-SV-02 | Deposit and withdraw; withdraw blocked if balance would go below minimum | S |
| FR-SV-03 | Monthly interest posting job (scheduled) | C |
| FR-SV-04 | Passbook/transaction statement with date filter | S |

### 4.9 Dashboard, Reports & Caching
| ID | Requirement | Pri |
|---|---|---|
| FR-RPT-01 | **Dashboard** KPIs: total POs, members, active loans, disbursed this month, outstanding, collection rate, PAR30 / PAR90 | M |
| FR-RPT-02 | Charts: disbursement trend (12 months), PO-wise outstanding (top 10), loan status distribution, collection vs. target | M |
| FR-RPT-03 | Outstanding report per PO/branch/product with date filter | M |
| FR-RPT-04 | Overdue (aging) report: 1–30, 31–60, 61–90, 90+ buckets | M |
| FR-RPT-05 | Export reports as CSV and XLSX | S |
| FR-RPT-06 | Export a report as **XML** (demonstrates XML exchange) | C |
| FR-RPT-07 | Dashboard & report queries cached in Redis (TTL 5 min) with **targeted eviction** on disbursement/repayment | M |
| FR-RPT-08 | Heavy report generation as an async job; user polls status or gets notified | C |

### 4.10 Audit & Notifications
| ID | Requirement | Pri |
|---|---|---|
| FR-AUD-01 | Every create/update/delete/state change writes an audit document to **MongoDB**: who, when, IP, entity, entity id, action, before/after JSON diff | M |
| FR-AUD-02 | Audit viewer with filters (user, entity, date range, action); read-only | S |
| FR-AUD-03 | Login/logout/failed-login events logged | S |
| FR-NTF-01 | Event-driven notifications (loan approved, repayment due tomorrow, overdue) via Spring Application Events → mock SMS/email (MailHog) | C |
| FR-NTF-02 | In-app notification bell with unread count | C |

### 4.11 System Administration
| ID | Requirement | Pri |
|---|---|---|
| FR-SYS-01 | Configurable parameters (max active loans per member, late-fee rate, PAR thresholds) stored in DB and cached | S |
| FR-SYS-02 | Health endpoints (`/actuator/health`, `/info`, `/metrics`) | M |
| FR-SYS-03 | Holiday calendar used when generating due dates | C |

---

## 5. REST API Specification (summary)

Base path: `/api/v1`. JSON, UTF-8. Errors follow **RFC 7807 Problem Details**.

### 5.1 Conventions
- Pagination: `?page=0&size=20&sort=createdAt,desc` → response `{content[], page, size, totalElements, totalPages}`
- Filtering: query params (`?status=ACTIVE&poId=3`).
- Dates ISO-8601; money as string/decimal with 2 places.
- Status codes: 200, 201 (+`Location`), 204, 400 (validation), 401, 403, 404, 409 (state/duplicate), 422, 429, 500.
- Validation error body:
```json
{ "type":"about:blank","title":"Validation failed","status":400,
  "errors":[{"field":"nid","message":"must be 10, 13 or 17 digits"}] }
```

### 5.2 Endpoint catalogue
| Area | Method & Path | Roles |
|---|---|---|
| Auth | `POST /auth/login`, `POST /auth/refresh`, `POST /auth/logout`, `POST /auth/change-password`, `POST /auth/forgot-password`, `POST /auth/reset-password` | public / authenticated |
| Users | `GET/POST /users`, `GET/PUT/PATCH /users/{id}` | SUPER_ADMIN |
| POs | `GET/POST /pos`, `GET/PUT /pos/{id}`, `PATCH /pos/{id}/status`, `GET /pos/{id}/summary` | PKSF_*, PO_MANAGER(own) |
| Branches | `GET/POST /pos/{poId}/branches`, `GET/PUT /branches/{id}` | PO_MANAGER, PKSF_ADMIN |
| Groups | `GET/POST /branches/{id}/groups` | FIELD_OFFICER+ |
| Members | `GET/POST /members`, `GET/PUT /members/{id}`, `PATCH /members/{id}/status`, `POST /members/import` | FIELD_OFFICER+ |
| Products | `GET/POST /loan-products`, `GET/PUT /loan-products/{id}` | PKSF_ADMIN (write) |
| Loans | `GET/POST /loans`, `GET /loans/{id}`, `POST /loans/{id}/submit`, `/approve`, `/reject`, `/return`, `/disburse`, `/close`, `/write-off` | per state & role |
| Schedule | `GET /loans/{id}/schedule`, `GET /loans/{id}/payoff-quote` | FIELD_OFFICER+ |
| Repayments | `POST /loans/{id}/repayments`, `GET /loans/{id}/repayments`, `POST /repayments/{id}/reverse` | FIELD_OFFICER+ / PO_MANAGER |
| Savings | `POST /savings-accounts`, `POST /savings-accounts/{id}/deposit`, `/withdraw`, `GET /savings-accounts/{id}/statement` | FIELD_OFFICER+ |
| Reports | `GET /dashboard`, `GET /reports/outstanding`, `/reports/aging`, `/reports/collection`, `?format=csv\|xlsx\|xml` | PKSF_*, PO_MANAGER |
| Audit | `GET /audit-logs` | AUDITOR, SUPER_ADMIN |
| Config | `GET/PUT /settings` | SUPER_ADMIN |

Document all endpoints with **springdoc-openapi** (Swagger UI at `/swagger-ui.html`).

---

## 6. Frontend Requirements (React + TypeScript)

### 6.1 Tech
Vite, React 18, TypeScript, React Router, TanStack Query (server state), React Hook Form + Zod (forms/validation), Axios (with interceptor for refresh), a UI kit (MUI / Ant Design / Tailwind), Recharts/Chart.js, Vitest + React Testing Library.

### 6.2 Pages
| Page | Features |
|---|---|
| Login | Form validation, error display, redirect to intended page |
| Dashboard | KPI cards, 4 charts, date-range filter, auto-refresh |
| POs list / detail / form | Server-side pagination, sort, filter, debounce search, KPI tab |
| Branches & officers | Nested under PO, inline create/edit modal |
| Members list / detail / form | Typeahead search, NID masking, status chip, guarantor sub-form |
| Loan products | Table + form with live "sample schedule" preview |
| Loans list | Status tabs, filters, bulk-status badges |
| Loan application wizard | Multi-step (member → product → terms → guarantor → review) with schedule preview |
| Loan detail | Timeline of state changes, schedule table, repayment history, action buttons shown by role/state |
| Repayment entry | Quick-collect screen: search member → show due → submit |
| Savings | Account list, deposit/withdraw modals, statement |
| Reports | Parameter form, table, export buttons |
| Audit log | Filterable table, JSON diff viewer |
| Users & roles | Admin-only CRUD |
| 403 / 404 / error boundary | Friendly fallbacks |

### 6.3 Frontend non-functional rules
- **Route guards** and role-based menu rendering (UI hiding is cosmetic; server enforces).
- Access token in memory; refresh token in `HttpOnly; Secure; SameSite=Strict` cookie (preferred) — never in `localStorage`.
- Global loading/error handling, optimistic UI where safe, form dirty-state warning.
- Responsive (≥360 px), keyboard accessible, labels on inputs.
- Optional Bangla/English i18n toggle (C).

---

## 7. Backend Architecture

### 7.1 Layout (modular monolith – package-by-feature)
```
com.example.plst
 ├─ common/        (exceptions, ApiError, BaseEntity, pagination, utils)
 ├─ config/        (Security, Redis, Mongo, OpenAPI, Scheduling, CORS)
 ├─ auth/          (controller, service, jwt, refresh store)
 ├─ user/ po/ branch/ member/ product/
 ├─ loan/          (controller, service, state machine, schedule calculator)
 ├─ repayment/ savings/ report/ audit/ notification/
 └─ PlstApplication.java
```
Each feature: `controller → service → repository`, DTOs (records) with MapStruct mappers, entities never exposed directly.

### 7.2 Key technical decisions
| Topic | Decision |
|---|---|
| Build | Maven or Gradle (wrapper committed) |
| ORM | Spring Data JPA/Hibernate; `@EntityGraph`/fetch joins to avoid **N+1** |
| Migrations | Flyway (`V1__init.sql`, …); `ddl-auto=validate` |
| Validation | Jakarta Bean Validation + custom validators (NID, phone) |
| Auditing | `@CreatedBy/@LastModifiedBy`, `@Version` optimistic locking |
| Transactions | `@Transactional` at service layer; repayment & disbursement are atomic |
| Money | `BigDecimal`, `NUMERIC(14,2)` |
| Scheduling | `@Scheduled` for late fees, PAR snapshot, due reminders; ShedLock (Redis) to prevent double-run on multiple instances (C) |
| Logging | SLF4J + JSON logs with `traceId` (MDC), no PII/passwords in logs |
| Rate limiting | Bucket4j + Redis on `/auth/**` (S) |
| Profiles | `dev`, `test`, `prod` with env-based secrets |

### 7.3 Design patterns to showcase
Strategy (flat vs declining interest calculators), State (loan transitions), Factory (loan number generator), Observer (Spring events for audit/notifications), Repository, DTO/Mapper, Specification (dynamic filters).

---

## 8. Data Design

### 8.1 PostgreSQL entities (simplified)
```
users(id, username*, email*, password_hash, role, po_id?, branch_id?, enabled, failed_attempts, created_at …)
partner_organizations(id, code*, name, reg_no, type, division, district, upazila, address, contact_name, phone, email, status, joined_on, credit_limit, version)
branches(id, po_id→, code, name, address, opened_on, status)   UNIQUE(po_id, code)
groups(id, branch_id→, name, meeting_day)
members(id, member_no*, branch_id→, group_id→?, name_en, name_bn, father_name, dob, gender, nid*, phone, address, occupation, monthly_income, status, version)
guarantors(id, member_id→, name, relation, nid, phone)
loan_products(id, code*, name, version_no, min_amt, max_amt, rate_pa, method, frequency, proc_fee_pct, late_fee_pct, grace_days, active)
loans(id, loan_no*, member_id→, product_id→, branch_id→, principal, rate_pa, method, tenure_n, frequency, status,
      applied_on, approved_by, approved_on, disbursed_on, outstanding_principal, outstanding_interest, version)
loan_schedule(id, loan_id→, inst_no, due_date, principal_due, interest_due, principal_paid, interest_paid, fee_due, status)
repayments(id, loan_id→, amount, paid_on, method, receipt_no*, idempotency_key*, reversed, reversal_of→?, created_by)
repayment_allocations(id, repayment_id→, schedule_id→, principal, interest, fee)
savings_accounts(id, member_id→, type, balance, min_balance, status)
savings_txns(id, account_id→, type, amount, balance_after, txn_on, ref)
system_settings(key*, value)
refresh/idempotency data → Redis
```
`*` = unique.

### 8.2 Constraints
- FK everywhere, `CHECK (principal > 0)`, `CHECK (balance >= 0)`, enum columns as `VARCHAR` + check constraint.
- Soft delete (`deleted_at`) for POs, members; financial rows are never hard-deleted.

### 8.3 Indexing & tuning tasks (document in README with `EXPLAIN ANALYZE` before/after)
| Query | Index |
|---|---|
| Members by NID/phone | unique B-tree on `nid`, index on `phone` |
| Loans by branch + status | composite `(branch_id, status)` |
| Overdue installments | **partial index** `ON loan_schedule(due_date) WHERE status IN ('PENDING','PARTIAL')` |
| Name search | `pg_trgm` GIN index on `lower(name_en)` |
| Repayments per loan by date | `(loan_id, paid_on DESC)` |
| Dashboard monthly disbursement | index on `disbursed_on`; consider a **materialized view** refreshed nightly |

Seed script generating ≥ 100k members / 200k loans / 1M schedule rows (via `generate_series` or a Java seeder) to make tuning measurable.

### 8.4 Sample analytic queries (practice SQL)
- Outstanding & PAR30 per PO using `GROUP BY` + `FILTER (WHERE …)`.
- Top 5 branches by collection rate per PO using `ROW_NUMBER() OVER (PARTITION BY po_id …)`.
- Month-over-month disbursement growth using `LAG()`.
- Aging buckets with `CASE WHEN`.
- Members with more than one active loan (`HAVING COUNT(*) > 1`).

### 8.5 MongoDB collections
```json
// audit_logs
{ "_id": "...", "ts": "2026-12-14T10:00:00Z", "userId": 12, "username": "rahim",
  "ip": "10.0.0.5", "entity": "Loan", "entityId": 301, "action": "APPROVE",
  "before": {"status":"UNDER_REVIEW"}, "after": {"status":"APPROVED"} }
```
Indexes: `{entity:1, entityId:1}`, `{userId:1, ts:-1}`, TTL optional. A second collection `po_documents` metadata (file name, type, uploader, path).

### 8.6 Redis usage
| Key pattern | Purpose | TTL |
|---|---|---|
| `refresh:{userId}:{jti}` | refresh tokens | 7 d |
| `login:fail:{username}` | lockout counter | 15 m |
| `cache:dashboard:{scope}` | dashboard cache | 5 m |
| `cache:report:{hash}` | report cache | 5 m |
| `idem:{key}` | idempotent repayment | 24 h |
| `rl:{ip}:{route}` | rate limit bucket | 1 m |
| `lock:{job}` | scheduler lock | job time |

---

## 9. DevOps & Deployment

| Item | Requirement |
|---|---|
| Dockerfile (backend) | Multi-stage (Maven build → slim JRE), non-root user, healthcheck |
| Dockerfile (frontend) | Node build → nginx serving static + `/api` reverse proxy |
| `docker-compose.yml` | services: `api`, `web`, `postgres`, `redis`, `mongo`, `mailhog`, (opt.) `pgadmin`; volumes, healthchecks, `depends_on: condition: service_healthy`, `.env` file |
| CI (GitHub Actions) | On push/PR: checkout → setup JDK → `mvn verify` (unit + integration) → frontend `lint`, `test`, `build` → build Docker images → (opt.) push to GHCR |
| CD (optional) | Deploy on tag to a VPS via SSH/compose or to Kubernetes |
| Kubernetes (C) | `Deployment`, `Service`, `ConfigMap`, `Secret`, `Ingress`, liveness/readiness probes (`/actuator/health/liveness`), `HorizontalPodAutoscaler`; test on kind/minikube |
| Observability (C) | Actuator + Micrometer → Prometheus → Grafana |
| Git workflow | Feature branches, conventional commits, PR template, semantic version tags |

---

## 10. Testing Requirements

| Level | Tooling | What to cover | Target |
|---|---|---|---|
| Unit (backend) | JUnit 5, Mockito, AssertJ | Schedule calculators (flat/declining, rounding), allocation order, state machine, validators | ≥ 80 % on service layer |
| Slice | `@WebMvcTest`, `@DataJpaTest` | Controllers (status codes, validation, security), repository queries | key endpoints |
| Integration | **Testcontainers** (Postgres, Redis, Mongo) + `@SpringBootTest` | Login → create PO → member → loan → approve → disburse → repay → close; role/scope violations return 403 | happy + 5 failure paths |
| Concurrency | `ExecutorService` test | 20 parallel repayments keep balance consistent | 1 test |
| API contract | OpenAPI snapshot / REST Assured | Schema stable | optional |
| Frontend | Vitest + RTL, MSW for API mocks | Login form, guarded routes, loan wizard validation, table pagination | key flows |
| E2E (C) | Playwright | Login → create member → apply loan | 1–2 scenarios |
| Static | Checkstyle/Spotless, ESLint, SonarLint | clean build | pass |

---

## 11. Non-Functional Requirements

| ID | Category | Requirement |
|---|---|---|
| NFR-SEC-01 | Security | OWASP Top 10 addressed: parameterized queries (JPA), output encoding, CSRF strategy documented (cookie flow vs. bearer), CORS whitelist, security headers |
| NFR-SEC-02 | Security | No secrets in repo; env vars / Docker secrets; JWT signing key ≥ 256-bit |
| NFR-SEC-03 | Security | PII (NID, phone) masked in logs and responses by role |
| NFR-SEC-04 | Security | Dependency scanning (Dependabot / OWASP dependency-check) |
| NFR-PERF-01 | Performance | List endpoints p95 < 300 ms at 100k members with indexes |
| NFR-PERF-02 | Performance | Cached dashboard p95 < 100 ms |
| NFR-PERF-03 | Performance | No N+1 queries on list endpoints (verify with Hibernate statistics/log) |
| NFR-REL-01 | Reliability | Financial writes are atomic; failures roll back fully |
| NFR-REL-02 | Reliability | Graceful startup/shutdown; health checks reflect DB/Redis state |
| NFR-MNT-01 | Maintainability | Layered, package-by-feature code; no business logic in controllers |
| NFR-MNT-02 | Maintainability | README + architecture diagram + ADRs for major decisions |
| NFR-USA-01 | Usability | Consistent UI, inline validation messages, empty/loading/error states |
| NFR-PORT-01 | Portability | Runs identically via Docker on Windows/Linux/macOS |

---

## 12. Extension Tracks (pick after MVP)

1. **Microservices split:** `auth-service`, `loan-service`, `report-service` + API Gateway (Spring Cloud Gateway); inter-service REST (OpenFeign) with resilience (Resilience4j retry/circuit breaker); optional RabbitMQ/Kafka for `LoanDisbursed` events.
2. **Keycloak:** realm export in repo, roles mapped to Spring authorities, Authorization Code + PKCE from React (`oidc-client-ts`).
3. **SOAP integration:** consume a mock SOAP "NID verification" service (WireMock) via Spring-WS — demonstrates the TOR's SOAP mention.
4. **Kubernetes + Helm chart**, HPA, Ingress.
5. **Cloud:** deploy to AWS/GCP free tier (e.g., ECS/Cloud Run + managed Postgres); document steps.
6. **Angular alternative:** re-implement a few pages in Angular to show both frameworks.

---

## 13. Delivery Plan

| Phase | Days | Deliverables |
|---|---|---|
| 0. Setup | 1 | Repo, Docker compose (Postgres/Redis/Mongo), skeleton Spring Boot + Vite app, CI hello-world |
| 1. Auth & users | 2 | JWT login/refresh/logout, RBAC, scope rules, Flyway V1, tests |
| 2. PO/Branch/Member | 2–3 | CRUD, search, pagination, validation, React pages |
| 3. Products & Loans | 3–4 | Product CRUD, calculators + unit tests, state machine, wizard UI |
| 4. Repayments | 2 | Allocation, idempotency, locking, concurrency test, UI |
| 5. Reports & Redis | 2 | Dashboard, aging, caching + eviction, charts, CSV export |
| 6. Audit (Mongo) | 1 | Event listener → Mongo, audit viewer |
| 7. Performance | 1 | Seed data, indexes, `EXPLAIN ANALYZE` evidence |
| 8. DevOps & polish | 2 | Dockerfiles, full compose, CI pipeline, README, screenshots |
| 9. Extensions | open | Section 12 items |

**MVP cut (1 week):** FR items marked **M** in 4.1, 4.2, 4.3 (BR-01/02), 4.4, 4.5, 4.6, 4.7 (RP-01/02/03/08), 4.9 (RPT-01..04, 07), 4.10 (AUD-01), 4.11 (SYS-02).

---

## 14. Acceptance Criteria (Definition of Done)

1. `docker compose up` brings the entire system up; seeded admin can log in.
2. End-to-end flow works in UI: create PO → branch → officer → member → product → loan → approve → disburse → collect repayments → loan auto-closes.
3. A `FIELD_OFFICER` from Branch A cannot read or modify Branch B data (API returns 403/404, covered by test).
4. Flat and declining schedules match hand-calculated examples in tests; sum of installments' principal equals loan principal exactly.
5. Dashboard served from Redis on second call; cache is invalidated after a repayment.
6. Every state change has an audit record in MongoDB.
7. Swagger UI documents all endpoints with auth.
8. CI pipeline green; coverage report published; README contains setup, architecture, ER diagram, API overview, test instructions, and screenshots.
9. Index/EXPLAIN evidence for at least 3 queries included in `docs/performance.md`.

---

## 15. Exam-Preparation Checklist (what to be able to explain/do live)

**Practical drills (time-boxed)**
- [ ] Build a secured CRUD (entity → repo → service → controller → DTO → validation → test) in **≤ 60 min**.
- [ ] Add JWT filter + role-based endpoint from scratch in **≤ 30 min**.
- [ ] Write a React list page with search, pagination and a validated form in **≤ 45 min**.
- [ ] Write a Dockerfile + compose for app + Postgres + Redis in **≤ 20 min**.
- [ ] Write 5 SQL queries (join, group by, window function, CTE, index fix) in **≤ 30 min**.

**Concepts to explain confidently**
- Spring: bean lifecycle, DI, `@Transactional` propagation/isolation/rollback rules, lazy vs eager, N+1 and fixes, filter vs interceptor, exception handling with `@ControllerAdvice`, Spring Security filter chain, profiles.
- REST: idempotency, status codes, versioning, pagination strategies (offset vs keyset), HATEOAS (brief).
- Security: JWT structure/validation, refresh rotation, OAuth2 flows, CSRF/XSS/SQL injection, password hashing.
- DB: normalization, ACID, isolation levels, optimistic vs pessimistic locking, B-tree vs GIN, covering/partial indexes, reading `EXPLAIN`.
- Redis: cache-aside, TTL, eviction policies, cache stampede, distributed lock.
- MongoDB: when to choose over SQL, schema design, indexes.
- React: hooks, state vs server state, memoization, keys, controlled forms, error boundaries.
- DevOps: image layers, multi-stage builds, compose networking, K8s objects, CI vs CD.
- Microservices: sync vs async communication, API gateway, saga/eventual consistency, circuit breaker.

---

## 16. Deliverables Checklist
- [ ] Public GitHub repo with meaningful commit history
- [ ] `README.md` (overview, features, tech, architecture diagram, run steps, env vars, test commands, screenshots)
- [ ] `docker-compose.yml` + `.env.example`
- [ ] `docs/`: ERD, API overview, performance notes, ADRs
- [ ] Flyway migrations + seed data
- [ ] Postman/Swagger collection
- [ ] CI workflow badge in README
- [ ] Test reports/coverage
