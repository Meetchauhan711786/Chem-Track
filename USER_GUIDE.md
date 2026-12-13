# Operator & Administrator User Guide — Chem-Track v3.0

Welcome to **Chem-Track**, RP Industries Group's GMP-aligned Chemical Manufacturing, QC, Shift, Leave, and Payroll Portal.

---

## 1. Account Lifecycle & First Sign-In

### Self-Registration (`USER` Role)
1. Click **Sign Up (New User)** on the login portal.
2. Enter Full Name, Username, Email, and Password (minimum 8 characters).
3. New users are unconditionally assigned the **`USER`** role with **`UNASSIGNED`** Department and Job Title. Users cannot select privileges during signup.
4. While in `USER` status, staff can view inventory dashboards, view shift schedules/holidays, punch in/out, submit leave requests, and view their payslips.

### Administrator Provisioning & Promotion (Single `ADMIN` Policy)
1. Sign in with the single bootstrapped **Admin** account (configured via `CHEMTRACK_ADMIN_USERNAME` / `CHEMTRACK_ADMIN_PASSWORD`).
2. Navigate to **User & Role Management** (`/users`).
3. Choose an employee and assign:
   - **Role:** `MANAGER`, `EMPLOYEE`, or `WORKER` (the system preserves strictly 1 `ADMIN` account)
   - **Department:** Enum dropdown (`PRODUCTION`, `QUALITY_CONTROL`, `PROCUREMENT`, `WAREHOUSE`, `SAFETY_AND_MAINTENANCE`, `HR_AND_ADMIN`)
   - **Job Title:** Enum dropdown (`PLANT_MANAGER`, `SHIFT_SUPERVISOR`, `CHEMICAL_ENGINEER`, `QC_CHEMIST`, `REACTOR_OPERATOR`, etc.)
   - **Shift & Reporting Supervisor:** Who supervises whom
   - **Base Salary (INR):** Monthly salary used for leave encashment and emergency deductions
4. Admin-provisioned users are forced to update their temporary password immediately upon first login.

### Security Controls
- Click the **Eye** icon inside any password input to toggle masked visibility.
- Accounts lock for **15 minutes** after **5 consecutive failed logins**.
- Use **Forgot / Reset Password?** on the login page by verifying your Username, Registered Email, and Employee Code.

---

## 2. Inventory, FEFO Stock Lots, Procurement & GST Invoices

- **Inventory & FEFO Lots (`/trade` -> Inventory Tab):**
  - Inspect paginated chemicals, HSN codes, hazard badges, and Safety Data Sheet (SDS) PDFs.
  - Click **FEFO Lots** on any chemical to inspect individual supplier lots ordered by earliest expiry date.
  - Expired lots (`expiryDate < today`) are automatically marked `EXPIRED` and **blocked** from production or sale.
  - Use **Adjust / Wastage / Return** (Admin/Manager) to log spills, write-offs, or customer returns with mandatory audit reasons.
- **Requisitions & Purchase Orders (`/trade` -> Requisitions & POs Tab):**
  - Workers and Employees submit **Purchase Requisitions** (`NORMAL`, `HIGH`, `CRITICAL`).
  - Managers/Admin review requests, issue formal **Purchase Orders**, and record **Goods Receipt (GRN)** by entering Supplier Lot Number and Expiry Date — automatically creating an active FEFO Stock Lot.
- **Direct Sale & Sequential GST Billing:**
  - Managers/Admin sell chemicals to B2B Customers (`INTRA_STATE_CGST_SGST` 9%+9% or `INTER_STATE_IGST` 18%), generating sequential tax invoices (`INV-YYYY-00001`) downloadable as PDFs.

---

## 3. Master Data, BOM & Production Batches

1. Navigate to **Master Data & BOM** (`/master-data`) to manage Suppliers, B2B Customers, and Finished Products (including Bill of Materials ingredient quantities and Purity/Moisture/pH tolerances).
2. On **Inventory System** (`/inventory`), click **+ Add New Batch**:
   - Link a **Product** and enable **Auto-consume Bill of Materials** to deduct raw chemicals automatically in proportion to batch output via FEFO lots.
   - Yield % is calculated automatically from total material inputs versus batch output.
3. Click any **Batch ID** to inspect exact FEFO lot traceability, log additional inputs (blocked once `APPROVED`/`REJECTED`), and download **BMR PDF** or **CoA PDF**.

---

## 4. Two-Step Quality Control & 21 CFR Part 11 E-Signature

1. Floor staff (`WORKER` / `EMPLOYEE`) open **Batch Testing & QC** (`/testing`) and click **Submit Test Results** to record Purity %, Moisture %, pH, Appearance, and Observations.
2. Backend automatically validates values against the Product's QC tolerances and highlights **OUT OF SPEC** warnings if any reading fails specification.
3. A **Manager / Admin** clicks **E-Sign Pass** or **E-Sign Fail**:
   - Must re-enter their account **password** (electronic signature verification) and specify **Signature Meaning**.
   - Passing an Out-of-Spec batch requires a mandatory written **Out-of-Spec Justification**.
   - Failing a batch requires a mandatory **Failure Reason**.

---

## 5. Operator Shifts, Absence Coverage, Leaves & Payroll

- **Shifts & Biometric Punch (`/shifts`):** View Morning, Evening, and **Night** shifts with supervisor hierarchy, punch in/out daily, report shift absences (reason kept confidential to Supervisor/Manager while colleagues see shift open for coverage), volunteer/assign replacements, log shift handovers, and manage Plant Holidays.
- **Leaves (`/leaves`):** Every user has **30 paid annual days** (`SICK`: 8, `PERSONAL`: 7, `ASSIGNED`: 5, `PAID`: 10) + **2 `MONTHLY_EXTRA` days/month**, plus **`EMERGENCY` leave**. Leave `used` counts update strictly upon Manager/Supervisor approval.
- **Payroll & Encashment (`/payroll`):** At month-end, Manager/Admin runs **Process Month-End Payroll**:
  - Unused `MONTHLY_EXTRA` leaves convert into a cash bonus: `(BaseSalary / 30) * unusedMonthlyExtra`.
  - Approved `EMERGENCY` leaves deduct daily pay: `(BaseSalary / 30) * emergencyDays`.

---

## 6. ALCOA+ Audit Trail Verification

Admin and Managers inspect `/audit` with filters (Actor, Action, Entity, Date Range), export filtered CSVs, and click **Verify Chain Integrity** to cryptographically verify every entry's SHA-256 hash chain from `GENESIS` to latest.
