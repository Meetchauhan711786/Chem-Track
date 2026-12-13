CREATE TABLE IF NOT EXISTS user_accounts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    employee_code VARCHAR(30) NOT NULL UNIQUE,
    username VARCHAR(60) NOT NULL UNIQUE,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(120) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(30) NOT NULL,
    department VARCHAR(40) NOT NULL,
    job_title VARCHAR(40) NOT NULL,
    assigned_shift_name VARCHAR(80),
    reporting_to_user_id BIGINT,
    reporting_to_name VARCHAR(120),
    base_salary_inr DECIMAL(14, 2) NOT NULL DEFAULT 30000.00,
    must_change_password BOOLEAN NOT NULL DEFAULT FALSE,
    failed_login_attempts INT NOT NULL DEFAULT 0,
    locked_until DATETIME,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL
);

CREATE TABLE IF NOT EXISTS refresh_tokens (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    token_hash VARCHAR(128) NOT NULL UNIQUE,
    user_id BIGINT NOT NULL,
    username VARCHAR(60) NOT NULL,
    expires_at DATETIME NOT NULL,
    revoked BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME NOT NULL
);

CREATE TABLE IF NOT EXISTS suppliers (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    supplier_code VARCHAR(30) NOT NULL UNIQUE,
    name VARCHAR(150) NOT NULL,
    gstin VARCHAR(30),
    contact_person VARCHAR(100),
    email VARCHAR(120),
    phone VARCHAR(30),
    address VARCHAR(300),
    active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS customers (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_code VARCHAR(30) NOT NULL UNIQUE,
    name VARCHAR(150) NOT NULL,
    gstin VARCHAR(30),
    state_code VARCHAR(10) NOT NULL DEFAULT '24',
    contact_person VARCHAR(100),
    email VARCHAR(120),
    phone VARCHAR(30),
    address VARCHAR(300),
    active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS products (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_code VARCHAR(30) NOT NULL UNIQUE,
    name VARCHAR(150) NOT NULL,
    unit VARCHAR(20) NOT NULL,
    standard_batch_size DECIMAL(14, 3) NOT NULL,
    purity_min DECIMAL(6, 2) NOT NULL,
    purity_max DECIMAL(6, 2) NOT NULL,
    moisture_min DECIMAL(6, 2) NOT NULL,
    moisture_max DECIMAL(6, 2) NOT NULL,
    ph_min DECIMAL(5, 2) NOT NULL,
    ph_max DECIMAL(5, 2) NOT NULL,
    hsn_code VARCHAR(20) NOT NULL,
    unit_price DECIMAL(14, 2) NOT NULL
);

CREATE TABLE IF NOT EXISTS product_bom_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_id BIGINT NOT NULL,
    chemical_id VARCHAR(30) NOT NULL,
    chemical_name VARCHAR(120) NOT NULL,
    standard_quantity DECIMAL(14, 3) NOT NULL,
    unit VARCHAR(20) NOT NULL,
    CONSTRAINT fk_bom_product FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS chemicals (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    chemical_id VARCHAR(30) NOT NULL UNIQUE,
    name VARCHAR(120) NOT NULL,
    cas_number VARCHAR(40) NOT NULL,
    hsn_code VARCHAR(20) NOT NULL DEFAULT '2901',
    hazard_class VARCHAR(30) NOT NULL,
    lot_number VARCHAR(50),
    expiry_date DATE,
    price DECIMAL(14, 2) NOT NULL,
    stock DECIMAL(14, 3) NOT NULL,
    unit VARCHAR(20) NOT NULL,
    status VARCHAR(30) NOT NULL,
    low_stock_threshold DECIMAL(14, 3) NOT NULL,
    sds_file_name VARCHAR(255),
    sds_stored_path VARCHAR(500),
    updated_at DATETIME
);

CREATE TABLE IF NOT EXISTS stock_lots (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    lot_number VARCHAR(60) NOT NULL UNIQUE,
    chemical_id VARCHAR(30) NOT NULL,
    chemical_name VARCHAR(120) NOT NULL,
    supplier_id BIGINT,
    supplier_name VARCHAR(150),
    initial_quantity DECIMAL(14, 3) NOT NULL,
    remaining_quantity DECIMAL(14, 3) NOT NULL,
    unit VARCHAR(20) NOT NULL,
    received_date DATE NOT NULL,
    expiry_date DATE NOT NULL,
    status VARCHAR(30) NOT NULL,
    created_at DATETIME NOT NULL
);

CREATE TABLE IF NOT EXISTS production_batches (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    batch_id VARCHAR(40) NOT NULL UNIQUE,
    product_id BIGINT,
    product_code VARCHAR(30),
    chemical_name VARCHAR(150) NOT NULL,
    quantity DECIMAL(14, 3) NOT NULL,
    unit VARCHAR(20) NOT NULL,
    qc_status VARCHAR(40) NOT NULL,
    yield_percentage DECIMAL(6, 2),
    failure_reason VARCHAR(400),
    approval_notes VARCHAR(400),
    created_by_username VARCHAR(60),
    approved_by_manager VARCHAR(60),
    version BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL,
    updated_at DATETIME
);

CREATE TABLE IF NOT EXISTS batch_chemical_usages (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    batch_id VARCHAR(40) NOT NULL,
    chemical_id VARCHAR(30) NOT NULL,
    chemical_name VARCHAR(120) NOT NULL,
    stock_lot_id BIGINT,
    lot_number VARCHAR(60),
    quantity_used DECIMAL(14, 3) NOT NULL,
    unit VARCHAR(20) NOT NULL,
    logged_by_username VARCHAR(60) NOT NULL,
    used_at DATETIME NOT NULL
);

CREATE TABLE IF NOT EXISTS qc_inspections (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    batch_id VARCHAR(40) NOT NULL,
    chemical_name VARCHAR(150) NOT NULL,
    test_protocol VARCHAR(200) NOT NULL,
    scheduled_date VARCHAR(40) NOT NULL,
    status VARCHAR(40) NOT NULL,
    purity_percent DECIMAL(6, 2),
    moisture_percent DECIMAL(6, 2),
    ph_level DECIMAL(5, 2),
    appearance_result VARCHAR(120),
    out_of_spec BOOLEAN NOT NULL DEFAULT FALSE,
    out_of_spec_details VARCHAR(400),
    out_of_spec_justification VARCHAR(400),
    test_remarks VARCHAR(400),
    tested_by_username VARCHAR(60),
    tested_by_role VARCHAR(30),
    submitted_at DATETIME,
    reviewed_by_manager VARCHAR(60),
    signed_by_full_name VARCHAR(120),
    signature_meaning VARCHAR(120),
    signed_at DATETIME,
    failure_reason VARCHAR(400),
    manager_remarks VARCHAR(400),
    reviewed_at DATETIME,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS procurement_requests (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    request_code VARCHAR(40) NOT NULL UNIQUE,
    chemical_id VARCHAR(30) NOT NULL,
    chemical_name VARCHAR(120) NOT NULL,
    requested_volume DECIMAL(14, 3) NOT NULL,
    unit VARCHAR(20) NOT NULL,
    reason VARCHAR(300) NOT NULL,
    urgency VARCHAR(20) NOT NULL,
    requested_by_username VARCHAR(60) NOT NULL,
    requested_by_role VARCHAR(30) NOT NULL,
    status VARCHAR(30) NOT NULL,
    reviewed_by_username VARCHAR(60),
    review_remarks VARCHAR(300),
    version BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL,
    reviewed_at DATETIME
);

CREATE TABLE IF NOT EXISTS purchase_orders (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    po_number VARCHAR(40) NOT NULL UNIQUE,
    supplier_id BIGINT,
    supplier_name VARCHAR(150),
    chemical_id VARCHAR(30) NOT NULL,
    chemical_name VARCHAR(120) NOT NULL,
    ordered_quantity DECIMAL(14, 3) NOT NULL,
    unit_price DECIMAL(14, 2) NOT NULL,
    total_amount DECIMAL(14, 2) NOT NULL,
    unit VARCHAR(20) NOT NULL,
    status VARCHAR(30) NOT NULL,
    source_request_code VARCHAR(40),
    created_by_username VARCHAR(60) NOT NULL,
    received_lot_number VARCHAR(60),
    version BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL,
    received_at DATETIME
);

CREATE TABLE IF NOT EXISTS invoices (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    invoice_number VARCHAR(40) NOT NULL UNIQUE,
    customer_id BIGINT,
    customer_name VARCHAR(150) NOT NULL,
    customer_gstin VARCHAR(30),
    company_gstin VARCHAR(30) NOT NULL,
    gst_type VARCHAR(30) NOT NULL,
    subtotal DECIMAL(14, 2) NOT NULL,
    cgst_amount DECIMAL(14, 2) NOT NULL,
    sgst_amount DECIMAL(14, 2) NOT NULL,
    igst_amount DECIMAL(14, 2) NOT NULL,
    total_amount DECIMAL(14, 2) NOT NULL,
    issued_by_username VARCHAR(60) NOT NULL,
    issued_at DATETIME NOT NULL
);

CREATE TABLE IF NOT EXISTS invoice_line_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    invoice_id BIGINT NOT NULL,
    chemical_id VARCHAR(30) NOT NULL,
    chemical_name VARCHAR(120) NOT NULL,
    hsn_code VARCHAR(20) NOT NULL,
    lot_number VARCHAR(60),
    quantity DECIMAL(14, 3) NOT NULL,
    unit VARCHAR(20) NOT NULL,
    unit_price DECIMAL(14, 2) NOT NULL,
    gst_rate_percent DECIMAL(5, 2) NOT NULL,
    line_total DECIMAL(14, 2) NOT NULL,
    CONSTRAINT fk_invoice_line FOREIGN KEY (invoice_id) REFERENCES invoices(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS invoice_sequences (
    seq_year INT PRIMARY KEY,
    next_number BIGINT NOT NULL
);

CREATE TABLE IF NOT EXISTS trade_transactions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    transaction_type VARCHAR(30) NOT NULL,
    chemical_id VARCHAR(30) NOT NULL,
    chemical_name VARCHAR(120) NOT NULL,
    stock_lot_id BIGINT,
    lot_number VARCHAR(60),
    volume DECIMAL(14, 3) NOT NULL,
    unit VARCHAR(20) NOT NULL,
    total_amount DECIMAL(14, 2) NOT NULL,
    invoice_number VARCHAR(50) NOT NULL UNIQUE,
    performed_by VARCHAR(60),
    reference_batch_id VARCHAR(40),
    reason VARCHAR(300),
    created_at DATETIME NOT NULL
);

CREATE TABLE IF NOT EXISTS shift_schedules (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    unit_name VARCHAR(100) NOT NULL,
    shift_type VARCHAR(30) NOT NULL,
    shift_name VARCHAR(100) NOT NULL,
    time_range VARCHAR(60) NOT NULL,
    accent_color VARCHAR(20) NOT NULL,
    supervisor_name VARCHAR(100) NOT NULL,
    assigned_operators_count INT NOT NULL
);

CREATE TABLE IF NOT EXISTS operators (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    employee_code VARCHAR(30) NOT NULL UNIQUE,
    full_name VARCHAR(100) NOT NULL,
    role VARCHAR(60) NOT NULL,
    shift_id BIGINT,
    CONSTRAINT fk_operator_shift FOREIGN KEY (shift_id) REFERENCES shift_schedules(id) ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS shift_handovers (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    shift_name VARCHAR(80) NOT NULL,
    shift_type VARCHAR(30) NOT NULL,
    shift_date DATE NOT NULL,
    supervisor_name VARCHAR(100),
    batches_processed VARCHAR(250),
    work_summary VARCHAR(500) NOT NULL,
    handover_notes VARCHAR(400),
    logged_by_username VARCHAR(60) NOT NULL,
    logged_by_role VARCHAR(30) NOT NULL,
    created_at DATETIME NOT NULL
);

CREATE TABLE IF NOT EXISTS shift_coverage_notices (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    notice_code VARCHAR(30) NOT NULL UNIQUE,
    absent_user_id BIGINT NOT NULL,
    absent_username VARCHAR(60) NOT NULL,
    absent_full_name VARCHAR(120) NOT NULL,
    absent_user_role VARCHAR(30) NOT NULL,
    supervisor_user_id BIGINT,
    shift_name VARCHAR(80) NOT NULL,
    absence_date DATE NOT NULL,
    private_reason VARCHAR(300),
    status VARCHAR(30) NOT NULL,
    covering_user_id BIGINT,
    covering_username VARCHAR(60),
    covering_full_name VARCHAR(120),
    assigned_by_username VARCHAR(60),
    created_at DATETIME NOT NULL,
    covered_at DATETIME
);

CREATE TABLE IF NOT EXISTS plant_holidays (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    holiday_date DATE NOT NULL,
    title VARCHAR(150) NOT NULL,
    holiday_type VARCHAR(40) NOT NULL,
    description VARCHAR(300),
    created_by_username VARCHAR(60),
    created_at DATETIME NOT NULL
);

CREATE TABLE IF NOT EXISTS attendance_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    username VARCHAR(60) NOT NULL,
    full_name VARCHAR(120) NOT NULL,
    role VARCHAR(30) NOT NULL,
    shift_name VARCHAR(80),
    work_date DATE NOT NULL,
    punch_in_time DATETIME NOT NULL,
    punch_out_time DATETIME,
    worked_minutes BIGINT,
    status VARCHAR(30) NOT NULL,
    notes VARCHAR(250)
);

CREATE TABLE IF NOT EXISTS leave_balances (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    username VARCHAR(60) NOT NULL,
    full_name VARCHAR(120) NOT NULL,
    leave_year INT NOT NULL,
    cycle_type VARCHAR(30) NOT NULL,
    sick_allocated INT NOT NULL,
    sick_used INT NOT NULL,
    personal_allocated INT NOT NULL,
    personal_used INT NOT NULL,
    assigned_allocated INT NOT NULL,
    assigned_used INT NOT NULL,
    paid_allocated INT NOT NULL,
    paid_used INT NOT NULL,
    monthly_extra_allocated INT NOT NULL DEFAULT 2,
    monthly_extra_used INT NOT NULL DEFAULT 0,
    emergency_used INT NOT NULL DEFAULT 0,
    last_accrual_month VARCHAR(10),
    updated_at DATETIME NOT NULL,
    CONSTRAINT uk_leave_user_year UNIQUE (user_id, leave_year)
);

CREATE TABLE IF NOT EXISTS leave_requests (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    request_code VARCHAR(30) NOT NULL UNIQUE,
    user_id BIGINT NOT NULL,
    username VARCHAR(60) NOT NULL,
    full_name VARCHAR(120) NOT NULL,
    user_role VARCHAR(30) NOT NULL,
    leave_type VARCHAR(30) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    days_count INT NOT NULL,
    reason VARCHAR(300) NOT NULL,
    approver_user_id BIGINT,
    approver_name VARCHAR(120),
    shift_name VARCHAR(80),
    status VARCHAR(30) NOT NULL,
    reviewed_by_username VARCHAR(60),
    review_remarks VARCHAR(300),
    version BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL,
    reviewed_at DATETIME
);

CREATE TABLE IF NOT EXISTS payroll_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    username VARCHAR(60) NOT NULL,
    full_name VARCHAR(120) NOT NULL,
    payroll_month VARCHAR(10) NOT NULL,
    base_salary_inr DECIMAL(14, 2) NOT NULL,
    encashed_days INT NOT NULL,
    encashment_bonus_inr DECIMAL(14, 2) NOT NULL,
    emergency_days INT NOT NULL,
    emergency_deduction_inr DECIMAL(14, 2) NOT NULL,
    net_salary_inr DECIMAL(14, 2) NOT NULL,
    status VARCHAR(20) NOT NULL,
    processed_by_username VARCHAR(60) NOT NULL,
    processed_at DATETIME NOT NULL,
    CONSTRAINT uk_payroll_user_month UNIQUE (user_id, payroll_month)
);

CREATE TABLE IF NOT EXISTS audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    actor_username VARCHAR(60) NOT NULL,
    actor_role VARCHAR(30) NOT NULL,
    action VARCHAR(50) NOT NULL,
    entity_type VARCHAR(60) NOT NULL,
    entity_id VARCHAR(60),
    details VARCHAR(500),
    previous_hash VARCHAR(64) NOT NULL,
    entry_hash VARCHAR(64) NOT NULL,
    created_at DATETIME NOT NULL
);

CREATE TABLE IF NOT EXISTS app_settings (
    id BIGINT PRIMARY KEY,
    operator_name VARCHAR(100) NOT NULL,
    operator_email VARCHAR(120) NOT NULL,
    appearance_theme VARCHAR(30) NOT NULL,
    stock_limit_notifications BOOLEAN NOT NULL,
    default_low_stock_threshold DECIMAL(14, 3) NOT NULL,
    expiry_alert_days INT NOT NULL DEFAULT 30,
    company_gstin VARCHAR(30) NOT NULL DEFAULT '24AABCR1234F1Z5',
    alert_recipient_email VARCHAR(120)
);

CREATE TABLE IF NOT EXISTS alert_notifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    alert_type VARCHAR(30) NOT NULL,
    chemical_id VARCHAR(30),
    lot_number VARCHAR(60),
    message VARCHAR(400) NOT NULL,
    acknowledged BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME NOT NULL
);

CREATE INDEX idx_stock_lots_chem_exp ON stock_lots (chemical_id, status, expiry_date);
CREATE INDEX idx_audit_created ON audit_logs (created_at);
CREATE INDEX idx_audit_actor ON audit_logs (actor_username);
