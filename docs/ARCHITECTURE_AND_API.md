# Den Mentor — Architecture, Security & API Documentation

## 1. Multi-Tenant Data Isolation Rules
1. **Organization Ownership**: Every clinic-owned entity (`branches`, `branch_staff`, `patients`, `appointments`, `treatment_records`, `prescriptions`, `patient_documents`, `dental_xrays`, `follow_ups`, `chat_conversations`, `subscriptions`, `payments`, `invoices`) carries `organization_id`.
2. **Backend Enforcement**: `TenantAccessService` resolves the authenticated user's `organizationId` directly from the database via `JwtAuthenticationFilter` on every request—never trusting a client-supplied `organization_id`.
3. **Branch Staff Permissions**: `BRANCH_STAFF` accounts are scoped to explicitly assigned `branch_id` records and permission codes (`PATIENT_REGISTER`, `PATIENT_VIEW_CLINICAL`, `APPOINTMENT_MANAGE`, `APPOINTMENT_CONFIRM`, `PATIENT_CHECKIN`, `BILLING_BASIC`, etc.).
4. **Super Admin Boundary**: `SUPER_ADMIN` manages SaaS plans, organizations, accounts, and payments (`/api/v1/admin/**`) and is denied access to private patient clinical records (`/api/v1/patients/**`).
5. **Private Medical Vault**: X-rays, before/after photos, and clinical PDFs are stored with UUID keys outside public static hosting and streamed exclusively through JWT-authenticated endpoints.
6. **Subscription Enforcement**:
   - Missing or expired subscriptions block operational write endpoints (`402 Payment Required`), while preserving existing patient records in read-only mode and keeping `/api/v1/subscriptions/**` open for renewal.
   - Branch and staff limits (`maxBranches`, `maxStaffPerBranch`) and plan features (`doctorPatientChatEnabled`, `xrayDocumentVaultEnabled`, `followupRemindersEnabled`) are enforced server-side.

## 2. Core REST & WebSocket Endpoints

### Auth & Public
- `POST /api/v1/auth/register/doctor` — Register doctor, organization, main branch, and default dental services/treatments
- `POST /api/v1/auth/register/patient` — Register patient mobile user (optional `clinicCode`)
- `POST /api/v1/auth/login` — Email/password login returning access + refresh tokens
- `POST /api/v1/auth/refresh` — Rotate refresh token
- `GET /api/v1/auth/me` — Current user profile, org info, subscription status, accessible branches
- `GET /api/v1/public/plans` — Active subscription plans
- `POST /api/v1/public/contact` — Sales inquiry submission

### Subscriptions & Razorpay Payments
- `GET /api/v1/subscriptions/current` — Current org subscription
- `POST /api/v1/subscriptions/checkout/order` — Create Razorpay order (`MONTHLY` / `YEARLY` + GST)
- `POST /api/v1/subscriptions/checkout/verify` — Server-side HMAC-SHA256 verification, activation & invoice generation
- `POST /api/v1/payments/webhook/razorpay` — Idempotent webhook handler verified with `X-Razorpay-Signature`
- `GET /api/v1/subscriptions/invoices/{id}/pdf` — Download GST Invoice PDF

### Doctor & Branch Operations
- `GET /api/v1/dashboard/summary?branchId=...` — Summary cards & recent clinic lists
- `GET/POST/PUT/DELETE /api/v1/branches` — Manage clinic branches
- `GET/POST/PATCH /api/v1/staff` — Manage branch staff & configurable permissions
- `GET/POST /api/v1/services`, `GET/PUT /api/v1/branches/{branchId}/services` — Services & branch pricing
- `GET/POST/PUT/DELETE /api/v1/patients` — Patient directory & profiles
- `PUT /api/v1/patients/{id}/medical-history`, `POST /api/v1/patients/{id}/dental-history`
- `GET/POST/PUT /api/v1/appointments`, `PATCH /api/v1/appointments/{id}/status` — Pessimistic-locked double-booking guard
- `GET/POST /api/v1/treatments/catalog`, `GET/POST /api/v1/treatments/records`
- `GET/POST /api/v1/prescriptions`, `GET /api/v1/prescriptions/{id}/pdf`
- `GET/POST /api/v1/patients/{id}/documents`, `GET /api/v1/documents/{id}/download`
- `GET/POST /api/v1/patients/{id}/xrays`, `GET /api/v1/xrays/{id}/download`
- `GET/POST /api/v1/follow-ups`, `POST /api/v1/follow-ups/{id}/remind`
- `GET/POST /api/v1/chat/conversations`, `/api/v1/chat/messages`, STOMP `/ws` (`/topic/chat/{conversationId}`)

### Patient Mobile Portal (`/api/v1/patient/**`)
- `POST /api/v1/patient/clinics/connect`, `GET /api/v1/patient/clinics`
- `GET/POST /api/v1/patient/appointments`, `PATCH .../reschedule`, `PATCH .../cancel`
- `GET /api/v1/patient/dental-history`, `/treatments`, `/prescriptions`, `/prescriptions/{id}/pdf`
- `GET /api/v1/patient/xrays`, `/xrays/{id}/download`, `/documents`, `/documents/{id}/download`
- `POST /api/v1/patient/chat/start/{organizationId}`, `PUT /api/v1/patient/profile`

### Super Admin (`/api/v1/admin/**`)
- `GET /api/v1/admin/overview`, `/organizations`, `PATCH /doctors/{id}/status`
- `GET/POST/PUT /api/v1/admin/plans`, `GET /payments`, `GET/PUT /settings/{key}`, `GET/PATCH /inquiries`
