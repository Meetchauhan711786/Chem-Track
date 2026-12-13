INSERT INTO suppliers (supplier_code, name, gstin, contact_person, email, phone, address, active)
VALUES
    ('SUP-001', 'Gujarat Alkalies & Chemicals Ltd', '24AAACG8991K1Z8', 'Hitesh Shah', 'orders@gacl.example.com', '+91-2642-224001', 'GIDC Dahej, Bharuch, Gujarat', TRUE),
    ('SUP-002', 'Deepak Nitrite Industrial Supply', '24AAACD2341M1Z2', 'Meera Desai', 'supply@deepaknitrite.example.com', '+91-265-2331002', 'Nandesari GIDC, Vadodara, Gujarat', TRUE);

INSERT INTO customers (customer_code, name, gstin, state_code, contact_person, email, phone, address, active)
VALUES
    ('CUS-001', 'Sun Pharma Bulk Formulations', '24AAACS4421P1Z9', '24', 'R. Subramanian', 'procurement@sunpharma.example.com', '+91-2646-271100', 'Ankleshwar GIDC, Gujarat', TRUE),
    ('CUS-002', 'Cipla API Manufacturing Division', '27AAACC1199D1Z4', '27', 'Ananya Kulkarni', 'api-buy@cipla.example.com', '+91-22-24826000', 'Kurkumbh MIDC, Maharashtra', TRUE);

INSERT INTO products (product_code, name, unit, standard_batch_size, purity_min, purity_max, moisture_min, moisture_max, ph_min, ph_max, hsn_code, unit_price)
VALUES
    ('PRD-OMP', 'Omeprazole (Intermediate)', 'kg', 500.000, 98.50, 100.00, 0.00, 1.00, 6.50, 7.80, '2933', 2400.00),
    ('PRD-PRZ', 'Pantoprazole Sodium', 'kg', 350.000, 98.00, 100.00, 0.00, 1.00, 8.50, 10.20, '2933', 2850.00),
    ('PRD-HCL', 'Hydrochloric Acid (37%)', 'L', 1200.000, 36.00, 38.50, 0.00, 64.00, 0.50, 2.00, '2806', 75.00);

INSERT INTO product_bom_items (product_id, chemical_id, chemical_name, standard_quantity, unit)
SELECT p.id, 'CHM-001', 'Acetone', 120.000, 'kg' FROM products p WHERE p.product_code = 'PRD-OMP';
INSERT INTO product_bom_items (product_id, chemical_id, chemical_name, standard_quantity, unit)
SELECT p.id, 'CHM-005', 'Ethanol', 180.000, 'L' FROM products p WHERE p.product_code = 'PRD-OMP';
INSERT INTO product_bom_items (product_id, chemical_id, chemical_name, standard_quantity, unit)
SELECT p.id, 'CHM-002', 'Sodium Hydroxide', 65.000, 'kg' FROM products p WHERE p.product_code = 'PRD-PRZ';

INSERT INTO chemicals (chemical_id, name, cas_number, hsn_code, hazard_class, lot_number, expiry_date, price, stock, unit, status, low_stock_threshold, updated_at)
VALUES
    ('CHM-001', 'Acetone', '67-64-1', '2914', 'FLAMMABLE', 'LOT-AC-2601', '2027-06-30', 50.00, 1000.000, 'kg', 'APPROVED', 150.000, CURRENT_TIMESTAMP),
    ('CHM-002', 'Sodium Hydroxide', '1310-73-2', '2815', 'CORROSIVE', 'LOT-SH-2604', '2027-12-15', 80.00, 500.000, 'kg', 'APPROVED', 120.000, CURRENT_TIMESTAMP),
    ('CHM-003', 'Hydrochloric Acid', '7647-01-0', '2806', 'CORROSIVE', 'LOT-HC-2611', '2027-03-20', 70.00, 300.000, 'kg', 'IN_TESTING', 100.000, CURRENT_TIMESTAMP),
    ('CHM-004', 'Sulfuric Acid', '7664-93-9', '2807', 'CORROSIVE', 'LOT-SA-2602', '2027-08-10', 90.00, 200.000, 'kg', 'APPROVED', 100.000, CURRENT_TIMESTAMP),
    ('CHM-005', 'Ethanol', '64-17-5', '2207', 'FLAMMABLE', 'LOT-ET-2609', '2027-05-01', 60.00, 800.000, 'L', 'APPROVED', 150.000, CURRENT_TIMESTAMP);

INSERT INTO stock_lots (lot_number, chemical_id, chemical_name, supplier_id, supplier_name, initial_quantity, remaining_quantity, unit, received_date, expiry_date, status, created_at)
VALUES
    ('LOT-AC-2601', 'CHM-001', 'Acetone', 1, 'Gujarat Alkalies & Chemicals Ltd', 600.000, 600.000, 'kg', '2026-06-01', '2027-06-30', 'ACTIVE', CURRENT_TIMESTAMP),
    ('LOT-AC-2608', 'CHM-001', 'Acetone', 2, 'Deepak Nitrite Industrial Supply', 400.000, 400.000, 'kg', '2026-07-01', '2027-11-30', 'ACTIVE', CURRENT_TIMESTAMP),
    ('LOT-SH-2604', 'CHM-002', 'Sodium Hydroxide', 1, 'Gujarat Alkalies & Chemicals Ltd', 500.000, 500.000, 'kg', '2026-06-10', '2027-12-15', 'ACTIVE', CURRENT_TIMESTAMP),
    ('LOT-HC-2611', 'CHM-003', 'Hydrochloric Acid', 1, 'Gujarat Alkalies & Chemicals Ltd', 300.000, 300.000, 'kg', '2026-06-15', '2027-03-20', 'ACTIVE', CURRENT_TIMESTAMP),
    ('LOT-SA-2602', 'CHM-004', 'Sulfuric Acid', 2, 'Deepak Nitrite Industrial Supply', 200.000, 200.000, 'kg', '2026-06-18', '2027-08-10', 'ACTIVE', CURRENT_TIMESTAMP),
    ('LOT-ET-2609', 'CHM-005', 'Ethanol', 2, 'Deepak Nitrite Industrial Supply', 800.000, 800.000, 'L', '2026-06-20', '2027-05-01', 'ACTIVE', CURRENT_TIMESTAMP);

INSERT INTO production_batches (batch_id, product_id, product_code, chemical_name, quantity, unit, qc_status, yield_percentage, failure_reason, approval_notes, created_by_username, approved_by_manager, version, created_at, updated_at)
SELECT 'OMP-2026-01', p.id, p.product_code, p.name, 500.000, 'kg', 'APPROVED', 94.50, NULL, 'Passed all GMP assay thresholds.', 'system', 'system', 0, '2026-07-01 09:14:00', CURRENT_TIMESTAMP FROM products p WHERE p.product_code = 'PRD-OMP';

INSERT INTO production_batches (batch_id, product_id, product_code, chemical_name, quantity, unit, qc_status, yield_percentage, failure_reason, approval_notes, created_by_username, approved_by_manager, version, created_at, updated_at)
SELECT 'HCL-2026-44', p.id, p.product_code, p.name, 1200.000, 'L', 'PENDING_MANAGER_REVIEW', 96.20, NULL, NULL, 'system', NULL, 0, '2026-07-02 11:30:00', CURRENT_TIMESTAMP FROM products p WHERE p.product_code = 'PRD-HCL';

INSERT INTO production_batches (batch_id, product_id, product_code, chemical_name, quantity, unit, qc_status, yield_percentage, failure_reason, approval_notes, created_by_username, approved_by_manager, version, created_at, updated_at)
SELECT 'PRZ-2026-89', p.id, p.product_code, p.name, 350.500, 'kg', 'REJECTED', 79.40, 'Moisture content 2.40% exceeded GMP limit (<= 1.00%) and off-white discoloration observed.', 'Quarantined in Bay B4.', 'system', 'system', 0, '2026-07-05 14:10:00', CURRENT_TIMESTAMP FROM products p WHERE p.product_code = 'PRD-PRZ';

INSERT INTO batch_chemical_usages (batch_id, chemical_id, chemical_name, stock_lot_id, lot_number, quantity_used, unit, logged_by_username, used_at)
VALUES
    ('OMP-2026-01', 'CHM-001', 'Acetone', 1, 'LOT-AC-2601', 120.000, 'kg', 'system', CURRENT_TIMESTAMP),
    ('OMP-2026-01', 'CHM-005', 'Ethanol', 6, 'LOT-ET-2609', 180.000, 'L', 'system', CURRENT_TIMESTAMP),
    ('PRZ-2026-89', 'CHM-002', 'Sodium Hydroxide', 3, 'LOT-SH-2604', 65.000, 'kg', 'system', CURRENT_TIMESTAMP);

INSERT INTO qc_inspections (batch_id, chemical_name, test_protocol, scheduled_date, status, purity_percent, moisture_percent, ph_level, appearance_result, out_of_spec, test_remarks, tested_by_username, tested_by_role, submitted_at, reviewed_by_manager, signed_by_full_name, signature_meaning, signed_at, failure_reason, manager_remarks, reviewed_at, version)
VALUES
    ('HCL-2026-44', 'Hydrochloric Acid (37%)', 'Purity Test & Acidic Concentration Check', 'Jul 02, 2026', 'SUBMITTED_TO_MANAGER', 37.40, 62.10, 1.10, 'Clear colorless fuming liquid', FALSE, 'Titration verified twice.', 'qc-chemist', 'EMPLOYEE', CURRENT_TIMESTAMP, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 0),
    ('PRZ-2026-90', 'Pantoprazole Sodium', 'Heavy Metal & Moisture Screening', 'Jul 04, 2026', 'PENDING_SAMPLING', NULL, NULL, NULL, NULL, FALSE, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 0),
    ('OMP-2026-01', 'Omeprazole (Intermediate)', 'HPLC Assay & Purity Verification', 'Jul 01, 2026', 'PASSED', 99.60, 0.30, 7.10, 'White crystalline powder', FALSE, 'Within USP/IP limits.', 'qc-chemist', 'EMPLOYEE', CURRENT_TIMESTAMP, 'plant-manager', 'Rajesh Sharma', 'Approved for Commercial Release', CURRENT_TIMESTAMP, NULL, 'Cleared for dispatch.', CURRENT_TIMESTAMP, 0),
    ('PRZ-2026-89', 'Pantoprazole Sodium', 'Karl Fischer Moisture & Appearance Test', 'Jul 05, 2026', 'FAILED', 94.10, 2.40, 9.80, 'Off-white lumpy powder', TRUE, 'Moisture exceeds limit.', 'floor-tech', 'WORKER', CURRENT_TIMESTAMP, 'plant-manager', 'Rajesh Sharma', 'Rejected and Quarantined', CURRENT_TIMESTAMP, 'Moisture content 2.40% exceeded GMP limit (<= 1.00%).', 'Batch quarantined.', CURRENT_TIMESTAMP, 0);

INSERT INTO shift_schedules (unit_name, shift_type, shift_name, time_range, accent_color, supervisor_name, assigned_operators_count)
VALUES
    ('Plant Floor Roster - Panoli Unit', 'MORNING', 'MORNING SHIFT', '06:00 AM - 02:00 PM', 'blue', 'Rajesh Sharma', 14),
    ('Plant Floor Roster - Panoli Unit', 'EVENING', 'EVENING SHIFT', '02:00 PM - 10:00 PM', 'orange', 'Amit Patel', 10),
    ('Plant Floor Roster - Panoli Unit', 'NIGHT', 'NIGHT SHIFT', '10:00 PM - 06:00 AM', 'purple', 'Karan Parmar', 8);

INSERT INTO plant_holidays (holiday_date, title, holiday_type, description, created_by_username, created_at)
VALUES
    ('2026-12-05', 'Reactor Unit-2 Scheduled Preventive Maintenance', 'MAINTENANCE', 'Reactor cleanroom shutdown & pressure valve calibration.', 'system', CURRENT_TIMESTAMP),
    ('2026-12-25', 'GIDC Panoli Annual Safety & GMP Audit Holiday', 'PUBLIC_HOLIDAY', 'Plant closed for non-essential shifts.', 'system', CURRENT_TIMESTAMP);

INSERT INTO app_settings (id, operator_name, operator_email, appearance_theme, stock_limit_notifications, default_low_stock_threshold, expiry_alert_days, company_gstin, alert_recipient_email)
VALUES (1, 'Plant Admin', 'admin@rpindustries.com', 'Light Mode', TRUE, 150.000, 30, '24AABCR1234F1Z5', 'alerts@rpindustries.com');
