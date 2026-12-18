# Audit log and MongoDB: how it works

A learning note for Stage 8. It explains what the audit log is, why it lives in MongoDB, and how one change travels from a REST call to a document in the database. Delete it when you no longer need it.

---

## 1. What problem does it solve?

A loan system must be able to answer: **who changed what, when, from where, and what did it look like before and after?**

Examples:
- "Who approved loan 301, and what was its status before?"
- "Who changed the PO's credit limit from 5,000,000 to 8,000,000?"
- "Show everything user `po_manager` did last Tuesday."

This is the **audit log** (also called an audit trail). It is append-only: entries are written and read, never edited or deleted. Auditors (role `AUDITOR`) read it. They cannot change it.

SRS requirements covered: FR-AUD-01 (write an entry for every change) and FR-AUD-02 (viewer with filters). FR-AUD-03 (login events) is **not** built.

---

## 2. Why MongoDB and not PostgreSQL?

The app already has PostgreSQL. The audit log goes to MongoDB because its data looks different from the rest.

| | Business data (loans, members) | Audit entries |
|---|---|---|
| Shape | Fixed columns, same for every row | Different for every entity: a PO snapshot has different fields than a loan snapshot |
| Changes | Updated all the time | Written once, never updated |
| Relations | Foreign keys, joins | None: an entry is self-contained |
| Volume | Moderate | Grows with every action, forever |

The key point is **before/after**. A PO and a loan have different fields. In PostgreSQL you would need one table per entity, or one table with a JSON column. In MongoDB a document can hold any shape, so one collection stores every entity's snapshots without a schema change when a new field is added.

A second benefit: audit writes never slow down or lock the main database, and a Mongo outage does not stop loans from being approved (see section 6).

Trade-off to mention when explaining: Mongo gives no foreign-key guarantee. `entityId` is just a number. If a row were hard-deleted in PostgreSQL, the audit entry still exists, which is what you want for an audit trail.

### Vocabulary
- **Collection**: like a table. Ours is called `audit_logs`.
- **Document**: like a row, but a JSON-like object. One audit entry = one document.
- **Index**: a lookup structure that makes filters fast.

---

## 3. What one audit document looks like

Class: `audit/AuditLog.java`, stored in collection `audit_logs`.

```json
{
  "_id": "6761b0f2c3a1d84e5f0a1b2c",
  "ts": "2026-12-18T06:15:30.120Z",
  "username": "po_manager",
  "ip": "10.0.0.5",
  "entity": "Loan",
  "entityId": 301,
  "action": "APPROVE",
  "before": { "status": "SUBMITTED", "approvedAmount": null, "...": "..." },
  "after":  { "status": "APPROVED",  "approvedAmount": 12000.00, "...": "..." }
}
```

| Field | Meaning |
|---|---|
| `_id` | Unique id Mongo creates itself |
| `ts` | When it happened (UTC) |
| `username` | Who did it. Taken from the logged-in user. `system` for scheduled jobs |
| `ip` | Client IP of the request. `null` when there was no request |
| `entity` | What kind of thing: `PO`, `Member`, `Loan`, `Repayment` |
| `entityId` | The id of that thing in PostgreSQL |
| `action` | What happened: `CREATE`, `UPDATE`, `STATUS_CHANGE`, `SUBMIT`, `APPROVE`, `REJECT`, `RETURN`, `DISBURSE`, `PAYMENT`, `REVERSAL` |
| `before` | The thing before the change (`null` for a CREATE) |
| `after` | The thing after the change |

`before` and `after` are plain maps of field name to value. The reader compares them to see exactly what changed. (The frontend can show them side by side as a diff.)

### Indexes
Created at startup by `audit/AuditIndexes.java`:

| Index | Speeds up |
|---|---|
| `{entity, entityId}` | "history of loan 301" |
| `{username, ts desc}` | "what did this user do, newest first" |
| `{ts desc}` | date range filters and the default newest-first order |

---

## 4. The journey of one change

Example: a manager approves a loan.

```
 1. PUT/POST request arrives          LoanController.approve(...)
 2. Service does the business work    LoanService.approve(...)
        |  takes a "before" snapshot of the loan
        |  changes the loan in PostgreSQL
        |  takes an "after" snapshot
        v
 3. Service calls                     audit.publish("Loan", id, "APPROVE", before, after)
        |
 4. AuditPublisher adds who/when/IP   (reads the security context + the HTTP request)
        |  and publishes an AuditEvent  --> Spring's event bus
        v
 5. PostgreSQL transaction COMMITS    (the loan is really saved)
        |
 6. AuditListener receives the event  (only now, because of AFTER_COMMIT)
        |  runs on a background thread (@Async)
        v
 7. Saves an AuditLog document        --> MongoDB, collection audit_logs
```

### Why each step is done this way

**Events instead of calling Mongo directly (the Observer pattern).**
The service only says "this happened" by publishing an `AuditEvent`. It does not know about MongoDB. The listener decides what to do with it. If you later also wanted to send a notification, you would add another listener and not touch the services.

**Who/when/IP are captured in `AuditPublisher`, not in the listener.**
The listener runs on a different thread (step 6). On that thread the logged-in user and the HTTP request no longer exist. So they are read early (step 4), stored inside the `AuditEvent`, and carried along.

**After commit (`@TransactionalEventListener(AFTER_COMMIT)`).**
If the PostgreSQL transaction fails and rolls back, the change never happened, so it must not appear in the audit log. Waiting for the commit guarantees the log only contains real changes.
`fallbackExecution = true` means: if there is no transaction at all, save immediately.

**In the background (`@Async`).**
Writing to MongoDB should not make the user wait. `config/AsyncConfig.java` turns on `@EnableAsync`.

**Failure does not break the request.**
If MongoDB is down, `AuditListener` logs an error and moves on. The loan is still approved. This is a deliberate choice: availability of the business function over completeness of the log. The downside to be honest about: that entry is lost. A stricter design would put events in a queue and retry.

**Mongo can be switched off.**
`AuditListener`, `AuditIndexes` and `AuditService` ask for `MongoTemplate` through `ObjectProvider`. If there is no Mongo (some tests), they quietly do nothing instead of crashing the application.

---

## 5. Where audit entries are written

| Entity | Actions | Where |
|---|---|---|
| `PO` | CREATE, UPDATE, STATUS_CHANGE | `PoService` |
| `Member` | CREATE, UPDATE, STATUS_CHANGE | `MemberService` |
| `Loan` | CREATE, UPDATE, SUBMIT, APPROVE, REJECT, RETURN, DISBURSE | `LoanService` |
| `Repayment` | PAYMENT, REVERSAL | `RepaymentService` |

Not covered yet: branches, field officers, loan products, users, login/logout.

### Snapshots (`audit/Snapshots.java`)
`before` and `after` are built from the existing response records (`PoResponse`, `LoanResponse`, ...). `Snapshots.of(record)` reads each field of the record and puts it in a map. Numbers, booleans and text stay as they are; dates and enums become text. This avoids writing a second set of classes just for auditing.

### Privacy: NID is never stored
For members the service uses the **masked** response (`toMaskedResponse`). So the audit log, which many people can read, never contains a full national ID.

### Repayments are special
A repayment entry does not store the whole record. It stores what matters:
- `before`: loan status and outstanding amount before the payment
- `after`: loan id, receipt number, amount, method, loan status and outstanding amount after

So you can see "this payment moved the outstanding from 12,720 to 12,020".

---

## 6. Reading the log: `GET /audit-logs`

Code: `AuditController` (the endpoint) and `AuditService` (the Mongo query).

**Who can call it:** `AUDITOR` and `SUPER_ADMIN`. Everyone else gets 403.

**Filters (all optional, combined with AND):**

| Parameter | Example | Matches |
|---|---|---|
| `username` | `po_manager` | exact name, case-insensitive |
| `entity` | `Loan` | exact, case-insensitive |
| `entityId` | `301` | that id |
| `action` | `APPROVE` | exact, case-insensitive |
| `from` | `2026-12-01` | entries on or after this day (UTC) |
| `to` | `2026-12-18` | entries up to and including this day |
| `page`, `size` | `0`, `20` | paging, max 100 per page |

Results are always **newest first**. Any `sort` parameter is ignored on purpose.

Example: everything that happened to loan 301 this month.
```
GET /audit-logs?entity=Loan&entityId=301&from=2026-12-01
```

How the filters become a Mongo query: each filter adds a `Criteria`, and `AuditService` joins them with `andOperator`. Text filters use a case-insensitive regex wrapped in `Pattern.quote(...)`, so a user typing `.*` is treated as literal text and cannot inject a regex.

---

## 7. Configuration

| What | Where |
|---|---|
| Dependency | `spring-boot-starter-data-mongodb` in `pom.xml` |
| Connection | `spring.mongodb.uri=${MONGO_URI:mongodb://localhost:27017/pksf_audit}` in `application.properties` |
| Docker | `docker-compose.yml` service `mongo` (image `mongo:7`), API gets `SPRING_MONGODB_URI` |
| Async | `config/AsyncConfig.java` |

Note for Spring Boot 4: the property is `spring.mongodb.uri`. Older versions used `spring.data.mongodb.uri`. The compose file had the old name, so it was changed.

Quick check by hand, after some actions in the app:
```
docker exec -it <mongo-container> mongosh -u <MONGO_USER> -p <MONGO_PASSWORD> --authenticationDatabase admin
use <MONGO_DB>
db.audit_logs.find().sort({ts:-1}).limit(5).pretty()
db.audit_logs.getIndexes()
```

---

## 8. Testing

`AuditIT` starts real PostgreSQL and MongoDB containers (Testcontainers) and checks:
1. A full loan lifecycle (create, submit, approve, disburse) produces four entries. The APPROVE entry has `before.status = SUBMITTED`, `after.status = APPROVED`, and the right user.
2. The filters work (user + action finds one entry, wrong action finds none, a future `from` date finds none).
3. Updating a PO records the old and new name.

Because saving is asynchronous, the test polls for up to 10 seconds until the entries appear.

---

## 9. Talking points and limits

Good things to explain to others:
- **Separation of concerns:** services publish facts; a listener stores them.
- **Consistency:** only committed changes are logged.
- **Right tool:** flexible, write-once data in a document database, relational business data in PostgreSQL.
- **Privacy:** masked snapshots.

Honest limits (what you would improve next):
- If Mongo is down, entries are lost (no retry queue).
- The log is "append-only by convention": there is no endpoint to edit it, but nothing in Mongo itself stops an admin with database access from changing it.
- No `userId`, only `username`. If a username is changed later, old entries keep the old name.
- Login/logout and failed logins (FR-AUD-03) are not logged.
- No retention policy. The SRS mentions an optional TTL index to delete old entries after some time.
