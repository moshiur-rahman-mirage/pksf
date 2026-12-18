, # Bite-Sized Steps to Build PLST
Follow in order. Each step is about 15–60 minutes. Tick the box only when its **Done when** check passes. Details for each feature are in `SRS_PO_Loan_Savings_Tracker.md`. The FR-xx codes below refer to it.

**Project structure (repo root = `D:\Learning\pksf`)**
```
pksf/
├─ docker-compose.yml          # one central compose file
├─ .env.example  → .env        # compose + container secrets (DB passwords, JWT secret)
├─ .gitignore
├─ README.md
├─ SRS_PO_Loan_Savings_Tracker.md
├─ STEPS.md
├─ .github/workflows/ci.yml
├─ docs/                       # ERD, performance.md, ADRs, screenshots
├─ backend/                    # Spring Boot (Maven)
│  ├─ .env.example → .env.local  # IDE-only run config
│  ├─ Dockerfile
│  ├─ pom.xml
│  └─ src/main/{java,resources/{application*.yml,db/migration}}
└─ frontend/                   # React + Vite + TS
   ├─ .env.example → .env      # public VITE_* values only
   ├─ Dockerfile, nginx.conf
   └─ src/
```

**Rules**
- Commit after every step: `git commit -m "step 2.3: ..."`.
- Write the test in the same step as the code.
- Use MVP items (Must) first. Skip Should/Could until Stage 10.

---

## Stage 0 – Setup (Day 1)

- [x] **0.1 Install tools.** JDK 21, Maven, Node 20+, Docker Desktop, Git, IntelliJ/VS Code. *Done when:* `java -version`, `mvn -v`, `node -v`, `docker -v` all print versions.
- [x] **0.2 Create the repo.** `git init` in `D:\Learning\pksf` (the repo root is this folder, not a nested `plst/`). The folders `backend/`, `frontend/`, `docs/` and `.github/workflows/` already exist, as do `.gitignore`, `docker-compose.yml` and the three `.env.example` files. Add a README with a one-line description. Push to GitHub (public). *Done when:* the repo is visible on GitHub and `.env` is not in it.
- [x] **0.3 Generate the backend.** On start.spring.io pick Maven, Java 21, and the dependencies Web, Validation, JPA, PostgreSQL, Flyway, Security, Redis, MongoDB, Actuator, Lombok. Unzip into `backend/`. *Done when:* `mvn spring-boot:run` starts (it may fail on DB, which is fine for now).
- [x] **0.4 Write `docker-compose.yml`** with only `postgres`, `redis` and `mongo`, plus a `.env` file for the passwords. *Done when:* `docker compose up -d` and `docker compose ps` show all 3 healthy.
- [x] **0.5 Connect the app to the databases** in `application-dev.yml`. *Done when:* the app starts and `GET /actuator/health` returns `UP`.
- [x] **0.6 Create the frontend.** `npm create vite@latest frontend -- --template react-ts`, then install react-router-dom, @tanstack/react-query, axios, react-hook-form, zod. *Done when:* `npm run dev` shows the Vite page.
- [ ] **0.7 Add a CI skeleton.** A `.github/workflows/ci.yml` that runs `mvn -q verify` and `npm run build`. *Done when:* the GitHub Actions run is green.

---

## Stage 1 – Backend foundation (Day 2)

- [x] **1.1 Package layout.** Create `common`, `config`, `auth`, `user`, `po`, `branch`, `member`, `product`, `loan`, `repayment`, `report`, `audit`.
- [x] **1.2 Base entity.** `BaseEntity` with `id`, `createdAt`, `updatedAt`, `createdBy` and `@Version`. Enable JPA auditing.
- [x] **1.3 Flyway V1.** Create the `users` table. Set `ddl-auto=validate`. *Done when:* the app starts and the table exists in Postgres.
- [ ] **1.4 Error handling.** `@RestControllerAdvice` returning RFC 7807 JSON for validation (400), not found (404), conflict (409) and generic (500). *Done when:* a bad request returns the JSON error body.
- [x] **1.5 Swagger.** Add springdoc-openapi. *Done when:* `/swagger-ui.html` opens.
- [x] **1.6 First test.** A `@SpringBootTest` with Testcontainers Postgres that just loads the context. *Done when:* `mvn verify` passes.

---

## Stage 2 – Authentication (Days 2–3) · FR-AUTH-01..05, 08

- [x] **2.1 User entity + repository + roles enum.**
- [x] **2.2 Seed an admin user** via a Flyway migration, with a BCrypt hash.
- [x] **2.3 `POST /auth/login`.** Verify the password and return an access JWT (15 min). Use the jjwt library.
- [x] **2.4 JWT filter.** Parse the token and set the SecurityContext. *Done when:* a protected endpoint returns 401 without a token and 200 with one.
- [x] **2.5 Refresh token.** Store `refresh:{userId}:{jti}` in Redis (7 days). Add `POST /auth/refresh` with rotation.
- [x] **2.6 `POST /auth/logout`.** Delete the refresh token from Redis.
- [x] **2.7 Method security.** `@EnableMethodSecurity` and `@PreAuthorize("hasRole('SUPER_ADMIN')")` on a `/users` endpoint. *Done when:* a non-admin gets 403.
- [x] **2.8 User CRUD** (admin only), with validation.
- [ ] **2.9 Tests.** Login success, login failure, expired token, wrong role.
- [x] **2.10 Optional lockout** (FR-AUTH-06): count failures in Redis.

---

## Stage 3 – PO, Branch and Member (Days 4–6) · FR-PO, FR-BR, FR-MEM

Repeat this mini-loop for each entity (PO → Branch → Member):

1. Flyway migration with constraints and indexes.
2. Entity and repository.
3. Request/response DTO records plus a MapStruct mapper.
4. Service with business rules (unique code, NID check).
5. Controller with pagination, sort and filters, using `Specification`.
6. Unit test for the service and a `@WebMvcTest` for the controller.

- [x] **3.1 PO** (FR-PO-01/02). *Done when:* `GET /pos?district=Dhaka&page=0&size=10` works.
- [x] **3.2 Branch** under a PO (FR-BR-01).
- [x] **3.3 Field officer** linked to user and branch (FR-BR-02).
- [x] **3.4 Data-scope rule** (FR-AUTH-05). Resolve the current user's PO/branch and filter every query by it. *Done when:* a test shows an officer from Branch A gets 403/404 for Branch B data.
- [x] **3.5 Member** (FR-MEM-01/02/03/05). Add a custom NID validator and duplicate detection. *Done when:* a duplicate NID returns 409.
- [x] **3.6 Member search.** Search by name, NID or phone.

---

## Stage 4 – Loan products and schedule engine (Days 7–8) · FR-PRD, FR-RP-01

- [x] **4.1 Loan product** CRUD (FR-PRD-01/03).
- [x] **4.2 `ScheduleCalculator` interface** with `schedule(principal, rate, n, frequency, startDate)`.
- [x] **4.3 `FlatCalculator`.** Test with a hand-calculated example, for example 12,000 at 12% for 12 months.
- [x] **4.4 `DecliningCalculator`.** Use the EMI formula. Test that the sum of principal equals the loan amount exactly.
- [x] **4.5 Rounding.** `BigDecimal`, HALF_UP, with the last installment absorbing the residue. Add a test.
- [x] **4.6 Preview endpoint.** `POST /loan-products/{id}/preview` returns a sample schedule.

---

## Stage 5 – Loan lifecycle (Days 9–10) · FR-LN

- [x] **5.1 Loan and loan_schedule tables** (Flyway) and entities.
- [x] **5.2 Loan number generator** (FR-LN-07).
- [x] **5.3 Create application** (FR-LN-01/02). Validate amount limits, member status and max active loans.
- [x] **5.4 State machine.** An enum with allowed transitions. Illegal moves throw a conflict error (FR-LN-04). *Done when:* a unit test covers every valid and invalid transition.
- [x] **5.5 Submit, approve, reject, return** endpoints. Reject needs a reason. The approver must differ from the creator.
- [x] **5.6 Disburse** (FR-LN-05). In one transaction: set the status, generate and save the schedule, record the fee.
- [x] **5.7 Integration test:** member → application → approve → disburse → schedule rows exist.

---

## Stage 6 – Repayments (Days 11–12) · FR-RP

- [x] **6.1 Repayment and allocation tables and entities.**
- [x] **6.2 Allocation logic.** Late fee, then interest, then principal, oldest installment first. Unit-test partial, exact and advance payments.
- [x] **6.3 `POST /loans/{id}/repayments`** in one transaction. Update the schedule and loan outstanding.
- [x] **6.4 Locking** (FR-RP-08). Use a pessimistic lock on the loan row. *Done when:* a test running 20 parallel payments leaves the balance correct.
- [x] **6.5 Auto-close** when outstanding reaches 0.
- [x] **6.6 Idempotency** (FR-RP-04). Use an `Idempotency-Key` header with a Redis key. *Done when:* sending the same request twice records one payment.
- [x] **6.7 Reversal** (FR-RP-05), as a reversing entry.
- [x] **6.8 Nightly job.** `@Scheduled` job that marks overdue installments.

---

## Stage 7 – Reports and Redis cache (Days 13–14) · FR-RPT

- [x] **7.1 Dashboard SQL.** Write the KPI queries in plain SQL first (outstanding, PAR30, disbursed this month). See `docs/sql/dashboard_kpis.sql`.
- [ ] **7.2 Dashboard endpoint** (FR-RPT-01) via a repository native query or projection.
- [ ] **7.3 Chart endpoints** (FR-RPT-02): monthly trend, top POs, status distribution.
- [ ] **7.4 Aging report** (FR-RPT-04). Use `CASE WHEN` buckets.
- [ ] **7.5 Cache-aside** (FR-RPT-07). `@Cacheable` with Redis and a 5 min TTL. *Done when:* the second call is much faster.
- [ ] **7.6 Eviction.** Clear the affected cache keys after a disbursement or repayment. Add a test.
- [ ] **7.7 CSV export** (FR-RPT-05).

---

## Stage 8 – Audit with MongoDB (Day 15) · FR-AUD

- [ ] **8.1 `AuditLog` document** and repository.
- [ ] **8.2 Publish events.** Services publish an `AuditEvent`, and an `@EventListener` saves it to Mongo (use `@Async`).
- [ ] **8.3 Record before/after** for loan state changes and PO/member updates.
- [ ] **8.4 `GET /audit-logs`** with filters, for the `AUDITOR` role only.

---

## Stage 9 – Frontend (Days 16–21)

- [x] **9.1 Axios instance** with a request interceptor (token) and a response interceptor (refresh on 401, then retry).
- [x] **9.2 Auth context and login page.** Keep the access token in memory.
- [x] **9.3 Layout and router** with a sidebar and a role-based menu. Add `ProtectedRoute` and 403/404 pages.
- [x] **9.4 Reusable table component** with server-side pagination and sort. Add a debounced search input.
- [x] **9.5 PO pages:** list, form with Zod validation, detail.
- [x] **9.6 Branch and officer pages** (nested under PO).
- [x] **9.7 Member pages:** list, form, profile, NID masking.
- [x] **9.8 Loan product pages** with a live schedule preview.
- [x] **9.9 Loan application wizard** (4 steps) plus the loan detail page with status timeline and role-aware action buttons.
- [x] **9.10 Repayment collect screen.**
- [ ] **9.11 Dashboard** with KPI cards and 3 charts (Recharts).
- [ ] **9.12 Reports page** with a CSV download button.
- [ ] **9.13 Frontend tests.** Login form, a protected route, and wizard validation.

---

## Stage 10 – Performance and tuning (Day 22) · NFR-PERF

- [ ] **10.1 Seed 100k members and 200k loans** with a SQL `generate_series` script.
- [ ] **10.2 Run `EXPLAIN ANALYZE`** on 3 slow queries (member search, loans by branch/status, overdue installments). Save the output in `docs/performance.md`.
- [ ] **10.3 Add indexes** from SRS §8.3 (composite, partial, trigram). Re-run and record the before/after timings.
- [ ] **10.4 Find N+1.** Turn on `hibernate.generate_statistics` and fix with `@EntityGraph` or fetch joins.

---

## Stage 11 – Docker and CI/CD (Days 23–24)

- [ ] **11.1 Backend Dockerfile** (multi-stage, non-root user).
- [ ] **11.2 Frontend Dockerfile** (build, then nginx with an `/api` proxy).
- [ ] **11.3 Add `api` and `web` to compose** with healthchecks and `depends_on: condition: service_healthy`. *Done when:* a fresh clone plus `docker compose up` gives a working system.
- [ ] **11.4 Full CI.** Backend tests with Testcontainers, frontend lint/test/build, Docker image build. Add the badge to the README.
- [ ] **11.5 README polish:** architecture diagram, ERD image, run steps, env vars, screenshots, test commands.

---

## Stage 12 – Extensions (pick what time allows)

- [ ] **12.1 Keycloak** in compose, switch the API to a resource server, and log in from React with OIDC.
- [ ] **12.2 Split into services:** `auth` and `loan`, with Spring Cloud Gateway.
- [ ] **12.3 Kubernetes manifests** (Deployment, Service, ConfigMap, Secret, Ingress), tested on kind or minikube.
- [ ] **12.4 XML report export** (FR-RPT-06) and a mocked SOAP NID check.
- [ ] **12.5 Savings module** (FR-SV).

---

## Daily routine (about 2 hours)
1. 5 min: read the next unchecked step and its SRS references.
2. 80 min: build it.
3. 20 min: write or fix tests.
4. 10 min: commit, push, tick the box.
5. 5 min: write down one thing you learned. These notes become your interview answers.

## Timed drills (weekly, once you pass Stage 6)
- Secured CRUD from scratch in 60 min.
- JWT filter in 30 min.
- React list + form in 45 min.
- Dockerfile + compose in 20 min.
- 5 SQL queries in 30 min.
