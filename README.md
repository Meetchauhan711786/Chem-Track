# Chem-Track Enterprise ERP (v3.0) — RP Industries Group

A full-stack, production-hardened **Chemical Manufacturing, FEFO Inventory, Quality Control, Shift Operations, Leave & Payroll, and ALCOA+ Audit Trail** platform built with **Java 17 + Spring Boot 3.2.5 + Spring Security + Flyway + MySQL 8.0 / H2** and **React 18 + Vite + React Router + TanStack Query + Recharts**.

---

## System Architecture

```mermaid
flowchart LR
  UI["React 18 + Vite SPA<br/>(Router, TanStack Query, Recharts)"]
  API["Spring Boot 3.2.5 REST API<br/>(JWT + HttpOnly Refresh Cookie + RBAC)"]
  FLY["Flyway Migrations<br/>(V1 Baseline, V2 Reference, V3 Triggers)"]
  DB[("MySQL 8.0 / H2<br/>InnoDB + Pessimistic/Optimistic Locks")]
  PDF["OpenPDF & CSV Export<br/>(GST Invoice, CoA, BMR, SDS)"]
  SCH["Spring Scheduler<br/>(Low-Stock & Expiry Alerts + SMTP)"]

  UI -->|"Bearer JWT + Cookies"| API
  API --> FLY --> DB
  API --> PDF
  SCH --> DB
```

---

## Core Entity Relationships

```mermaid
erDiagram
  UserAccount ||--o{ RefreshToken : holds
  UserAccount ||--o{ LeaveBalance : "has yearly quota"
  UserAccount ||--o{ PayrollRecord : "monthly settlement"
  Chemical ||--o{ StockLot : "FEFO inventory lots"
  Supplier ||--o{ PurchaseOrder : fulfills
  Product ||--o{ ProductBomItem : "recipe inputs"
  Product ||--o{ ProductionBatch : "manufactures"
  ProductionBatch ||--o{ BatchChemicalUsage : "consumes FEFO lots"
  ProductionBatch ||--|| QcInspection : "2-step e-sign release"
  Customer ||--o{ Invoice : "sequential GST invoice"
```

---

## Key Enterprise Capabilities (v3.0)

### 1. Security Hardening & Governance
- **Zero Hardcoded Secrets:** Database credentials and JWT secrets load strictly from environment variables (`CHEMTRACK_DB_*`, `CHEMTRACK_JWT_SECRET`, `CHEMTRACK_ADMIN_*`), failing startup outside `dev`/`h2`/`test` if absent.
- **Single Bootstrap Admin:** Only 1 `ADMIN` account exists system-wide (seeded/synced from env vars). Self-signup assigns plain `USER` with `UNASSIGNED` department/job title.
- **Rotating Refresh Cookies:** 15-minute in-memory JWT access tokens + 7-day SHA-256 hashed `httpOnly; SameSite` refresh cookies (`chemtrack_refresh`) with full logout revocation.
- **Lockout & Password Hygiene:** 5 consecutive failed logins lock accounts for 15 minutes (`423 Locked`), logged to audit trail; admin-created staff must change password at first sign-in (`POST /api/v1/auth/change-password`).
- **Strict Validation & Headers:** DTOs annotated with `@JsonIgnoreProperties(ignoreUnknown = false)` reject mass-assignment (`400`); security headers (CSP, `X-Frame-Options: DENY`, nosniff) applied globally.

### 2. Data Correctness & Supply Chain Traceability
- **Financial & Process Precision:** `BigDecimal` (`scale=3` quantities, `scale=2` currency/yields with `RoundingMode.HALF_UP`).
- **Enum-First Schema:** Hibernate `@Enumerated(EnumType.STRING)` stored cleanly in `VARCHAR` columns via Flyway migrations (`ddl-auto=validate`).
- **FEFO Stock Lots & Expiry Blocking:** Purchases and GRNs create `StockLot` rows with `lotNumber` and `expiryDate`. Production and sales deduct earliest-expiring `ACTIVE` lots (`PESSIMISTIC_WRITE`) and strictly block `EXPIRED` stock.
- **Product BOM & Auto Yield %:** Linking `ProductionBatch` to a `Product` auto-scales BOM ingredients and calculates yield % automatically. Finalized (`APPROVED`/`REJECTED`) batches lock against additional chemical consumption.
- **Optimistic Locking (`@Version`):** Prevents double-approval races on `ProcurementRequest`, `PurchaseOrder`, `ProductionBatch`, `QcInspection`, and `LeaveRequest` (`409 Conflict`).

### 3. GMP Compliance, QC E-Signature & ALCOA+ Audit Trail
- **Cryptographic SHA-256 Hash Chain:** `AuditLog` is `@Immutable` (append-only repository + MySQL `BEFORE UPDATE`/`DELETE` triggers) chaining each row to `previousHash`. Verify anytime via `GET /api/v1/audit/verify`.
- **Two-Step QC & Out-of-Spec Alerts:** Analyst submissions compare readings against Product specs. Manager release/rejection requires **password re-entry e-signature**, **signature meaning**, and mandatory written justification to pass any Out-of-Spec batch.
- **PDF & Excel-Compatible Documents:** Downloadable **CoA PDF**, **BMR PDF**, **Sequential GST Tax Invoices**, **SDS PDFs**, and CSV exports.

### 4. Shift Roster, Leave Quotas & Monthly Payroll Settlement
- **Morning / Evening / Night Shifts** with reporting hierarchy, biometric Punch In/Out, shift handovers, holiday calendar, and **confidential absence coverage notices** (reasons visible only to supervisors/managers).
- **Automated Leave & Payroll Rules:**
  - **30 Annual Paid Leaves** (`SICK`: 8, `PERSONAL`: 7, `ASSIGNED`: 5, `PAID`: 10) + **2 Monthly Extra Leaves** per month + **Emergency Leave**.
  - Unused Monthly Extra leaves encash automatically into an INR bonus `(BaseSalary / 30) * unusedDays` during month-end payroll (`POST /api/v1/payroll/process`).
  - Approved Emergency leaves deduct `(BaseSalary / 30) * emergencyDays`.
  - Leave `used` counts mutate strictly through approved leave workflows.

---

## Role & Permission Matrix

| Capability | `USER` | `WORKER` | `EMPLOYEE` | `MANAGER` | `ADMIN` |
|---|---|---|---|---|---|
| Self-Signup / Login / Password Change | Yes | Yes | Yes | Yes | Yes |
| Assign Roles / Dept / JobTitle / Salary / Quotas | No | No | No | No | **Yes (Only 1 Admin)** |
| View Inventory, Batches, Shifts, Holidays, Payslips | Yes | Yes | Yes | Yes | Yes |
| Punch In/Out, Shift Cover Alert, Apply Leave | Yes | Yes | Yes | Yes | Yes |
| Register Batch / Log BOM Usage / Submit QC | No | Yes | Yes | Yes | Yes |
| Submit Purchase Requisition | No | Yes | Yes | Yes | Yes |
| Approve Leaves (Workers assigned / Plant-wide) | No | No | Workers Only | Yes | Yes |
| Buy/Sell Chemical, PO/GRN, QC E-Sign, Payroll Process | No | No | No | Yes | Yes |
| View / Verify / Export ALCOA+ Audit Trail | No | No | No | Yes | Yes |

---

## Honest Compliance & Regulatory Scope Note

Chem-Track implements **engineering controls inspired by ALCOA+ data integrity and 21 CFR Part 11 patterns** (append-only hash-chained audit logs, database-level update/delete triggers, password re-entry e-signatures with meaning attribution, FEFO lot traceability, and Out-of-Spec justifications). However, software alone does not certify GxP/FDA/Schedule-M compliance: full regulatory validation also requires organizational SOPs, IQ/OQ/PQ qualification protocols, physical access controls, and independent QA validation.

---

## Quick Start

See [DEPLOYMENT.md](./DEPLOYMENT.md) for Docker Compose, local H2 `dev` mode, and MySQL 8.0 setup instructions, and [USER_GUIDE.md](./USER_GUIDE.md) for daily operational workflows.
