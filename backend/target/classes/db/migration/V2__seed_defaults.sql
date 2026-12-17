-- ============================================================================
-- DEN MENTOR - DEFAULT SEED DATA (FLYWAY V2)
-- Roles, Granular Permissions, Subscription Plans, Default Medicines, Settings
-- ============================================================================

-- Roles
INSERT INTO roles (code, name, description) VALUES
('SUPER_ADMIN', 'Super Admin', 'Den Mentor platform owner managing plans, doctors, and billing.'),
('DOCTOR', 'Doctor / Clinic Owner', 'Independent dental practitioner owning an organization and its branches.'),
('BRANCH_STAFF', 'Branch Staff', 'Configurable clinic staff assigned to one or more branches.'),
('PATIENT', 'Patient', 'Dental patient accessing personal records via Den Mentor mobile app.');

-- Granular Permissions
INSERT INTO permissions (code, name, category, description) VALUES
('PATIENT_REGISTER', 'Patient Registration', 'PATIENTS', 'Register new patients and edit basic demographics'),
('PATIENT_VIEW_CLINICAL', 'View Clinical Records', 'CLINICAL', 'View restricted medical history, dental notes, and X-rays'),
('APPOINTMENT_MANAGE', 'Appointment Management', 'APPOINTMENTS', 'Create, edit, reschedule, and cancel appointments'),
('APPOINTMENT_CONFIRM', 'Appointment Confirmation', 'APPOINTMENTS', 'Confirm or mark no-show on appointments'),
('PATIENT_CHECKIN', 'Patient Check-In', 'APPOINTMENTS', 'Check in arriving patients and mark completed'),
('BILLING_BASIC', 'Basic Billing Operations', 'BILLING', 'View service prices and record basic clinic charges'),
('TREATMENT_MANAGE', 'Treatment Management', 'CLINICAL', 'Create and update dental treatments and records'),
('PRESCRIPTION_CREATE', 'Create Prescriptions', 'CLINICAL', 'Write and print digital prescriptions'),
('DOCUMENT_UPLOAD', 'Upload X-Rays & Documents', 'CLINICAL', 'Upload and manage patient dental X-rays and documents'),
('CHAT_PATIENT', 'Chat with Patients', 'COMMUNICATION', 'Communicate with patients in real-time chat'),
('FOLLOWUP_MANAGE', 'Follow-up Management', 'CLINICAL', 'Schedule and complete patient follow-ups');

-- Default Role-Permission mappings for DOCTOR
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p WHERE r.code = 'DOCTOR';

-- Default Subscription Plans (Configurable by Super Admin)
INSERT INTO subscription_plans (
    code, name, tagline, description,
    monthly_price_inr, yearly_price_inr,
    max_branches, max_staff_per_branch,
    patient_mobile_app_enabled, doctor_patient_chat_enabled,
    xray_document_vault_enabled, followup_reminders_enabled,
    staff_permissions_enabled, priority_support_enabled,
    features_json, is_popular, is_active, sort_order
) VALUES
(
    'STARTER',
    'Starter Plan',
    'Essential clinic operations for solo dental practices',
    'Designed for independent dental clinics starting their digital practice.',
    1499.00, 14990.00,
    1, 2,
    TRUE, FALSE, FALSE, FALSE, FALSE, FALSE,
    '["1 Clinic Branch","Patient Management & Profiles","Smart Appointment Scheduling & Double-Booking Prevention","Chronological Dental History","Digital Prescriptions with PDF Print"]',
    FALSE, TRUE, 1
),
(
    'PROFESSIONAL',
    'Professional Plan',
    'Multi-branch power with Patient App, Chat & X-Ray Vault',
    'Built for growing multi-branch dental practices offering connected patient care.',
    3499.00, 34990.00,
    5, 8,
    TRUE, TRUE, TRUE, TRUE, TRUE, FALSE,
    '["Up to 5 Clinic Branches","All Starter Plan Features","Den Mentor Patient Mobile App Access","Real-Time Doctor-Patient Chat","Private X-Ray & Document Vault","Automated Follow-Up Reminders"]',
    TRUE, TRUE, 2
),
(
    'ENTERPRISE',
    'Enterprise Plan',
    'Unlimited branches, granular staff RBAC & priority onboarding',
    'Tailored for established dental chains with unlimited locations and advanced permissions.',
    6999.00, 69990.00,
    -1, -1,
    TRUE, TRUE, TRUE, TRUE, TRUE, TRUE,
    '["Unlimited Clinic Branches","All Professional Plan Features","Unlimited Branch Staff Accounts","Granular Staff Role & Permission Controls","Dedicated Priority Support","Organization-Wide Operations Control"]',
    FALSE, TRUE, 3
);

-- Default Global Dental Medicines Catalog
INSERT INTO medicines (organization_id, name, generic_name, default_dosage, default_frequency, default_duration, instructions) VALUES
(NULL, 'Amoxicillin 500mg', 'Amoxicillin', '500 mg', '1-0-1 (Twice daily)', '5 days', 'Take after meals'),
(NULL, 'Augmentin 625 Duo', 'Amoxicillin + Clavulanic Acid', '625 mg', '1-0-1 (Twice daily)', '5 days', 'Take after food'),
(NULL, 'Metronidazole 400mg', 'Metronidazole', '400 mg', '1-1-1 (Thrice daily)', '5 days', 'Take after meals; avoid alcohol'),
(NULL, 'Ketorol-DT 10mg', 'Ketorolac Tromethamine', '10 mg', 'SOS / Twice daily', '3 days', 'Dissolve in water; take after food for severe pain'),
(NULL, 'Zerodol-P', 'Aceclofenac + Paracetamol', '100mg/325mg', '1-0-1 (Twice daily)', '3 days', 'Take after food for pain and swelling'),
(NULL, 'Dolo 650', 'Paracetamol', '650 mg', '1-0-1 (SOS)', '3 days', 'Take after food for fever or mild pain'),
(NULL, 'Pan-D', 'Pantoprazole + Domperidone', '40mg/30mg', '1-0-0 (Before breakfast)', '5 days', 'Take 30 minutes before breakfast'),
(NULL, 'Chlorhexidine Mouthwash 0.2%', 'Chlorhexidine Gluconate', '10 ml rinse', '1-0-1 (Twice daily)', '7 days', 'Rinse for 30 seconds after brushing; do not swallow'),
(NULL, 'Sensodyne Repair Gel', 'Sodium Monofluorophosphate', 'Pea-sized', '1-0-1 (Twice daily)', '30 days', 'Brush gently for 2 minutes');

-- Default Platform Settings
INSERT INTO platform_settings (setting_key, setting_value, description) VALUES
('PLATFORM_NAME', 'Den Mentor', 'Public SaaS product brand name'),
('SUPPORT_EMAIL', 'support@denmentor.com', 'Platform support email visible to clinics'),
('SUPPORT_PHONE', '+91 98765 43210', 'Platform support contact number'),
('GST_PERCENTAGE', '18', 'Tax percentage applied on subscription invoices'),
('TRIAL_DAYS', '0', 'Optional trial duration in days when enabled by platform owner'),
('MAINTENANCE_MODE', 'false', 'Put platform operational endpoints into maintenance mode');

