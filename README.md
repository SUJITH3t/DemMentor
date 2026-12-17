# Den Mentor — Multi-Tenant Dental Clinic Management SaaS Platform

**Den Mentor** is a production-ready Dental Clinic Management SaaS platform built exclusively for independent dental practitioners and multi-branch dental clinic organizations.

## Platform Products

1. **`sales-website/`** — Doctor Sales Website (React + TypeScript + Vite + Tailwind CSS, port `5173`)
   - Premium healthcare SaaS landing page, About, Core Features, How It Works, Multi-Branch showcase, Patient App preview, Dynamic Pricing (Monthly & Yearly), FAQ, Contact Us, Terms & Privacy, Doctor Registration, Doctor Login, and Razorpay Checkout.
2. **`doctor-dashboard/`** — Doctor & Super Admin Web Dashboard (React + TypeScript + Vite + Tailwind CSS, port `5174`)
   - Header Branch Switcher (`All Branches` or specific branch without logging out)
   - All 12 clinical/operational modules: Dashboard Home, Branches & Staff Permissions, Patients & Profiles, Appointments (double-booking proof), Treatments & Custom Treatments, Chronological Dental History, Digital Prescriptions + PDF, Private X-Ray & Document Vault, Real-Time WebSocket Patient Chat, Follow-Ups & Reminders, Clinic Services & Branch Pricing, and Subscription & Billing (Razorpay + GST Invoices PDF).
   - Super Admin Console (`/admin`): Platform Overview, Doctors & Clinic Organizations (Activate/Suspend), Configurable Subscription Plans, Payment Transactions, Sales Inquiries, Platform Settings.
3. **`patient-mobile-app/`** — Patient Mobile Application (Flutter + Dart + Material 3 + FCM)
   - Patient Registration/Login, Clinic Invitation Code linking, Home summary, Appointment Booking/Rescheduling/Cancellation, Read-Only Dental History & Shared X-Rays/Documents, Prescriptions & PDF download, Real-Time Doctor Chat, Notifications, and Profile management.
4. **`backend/`** — Spring Boot 3.2.5 + Java 21 + PostgreSQL 15 + Flyway + Spring Security (JWT) + STOMP WebSocket + OpenPDF + Razorpay REST/HMAC.

---

## Environment Configuration

Copy `.env.example` to `.env` and configure your credentials:

```bash
cp .env.example .env
```

Required environment variables:
- `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD` — PostgreSQL connection
- `JWT_SECRET` — Minimum 32-character secret for HS256 JWT signing
- `SUPER_ADMIN_EMAIL`, `SUPER_ADMIN_PASSWORD` — Initial platform owner credentials (bootstrapped on first run)
- `STORAGE_LOCAL_PATH` — Private local medical vault directory (non-public)
- `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET`, `RAZORPAY_WEBHOOK_SECRET` — Leave blank in dev for HMAC-signed test-mode checkout, or set real Razorpay keys for live Indian payments
- `FCM_SERVICE_ACCOUNT_PATH` — Path to Firebase Admin service account JSON for push notifications

---

## Local Setup & Running

### 1. Database Setup (PostgreSQL 15)
```bash
psql -h localhost -p 5432 -d postgres -c "CREATE ROLE den_mentor_user WITH LOGIN PASSWORD 'den_mentor_pass';"
psql -h localhost -p 5432 -d postgres -c "CREATE DATABASE den_mentor OWNER den_mentor_user;"
```
Flyway automatically applies `V1__initial_schema.sql` (31+ normalized tables) and `V2__seed_defaults.sql` on backend startup.

### 2. Backend API (`http://localhost:8080`)
```bash
cd backend
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/den_mentor \
SPRING_DATASOURCE_USERNAME=den_mentor_user \
SPRING_DATASOURCE_PASSWORD=den_mentor_pass \
mvn spring-boot:run
```
Swagger UI: `http://localhost:8080/swagger-ui.html`

### 3. Doctor Sales Website (`http://localhost:5173`)
```bash
cd sales-website
npm install
npm run dev
```

### 4. Doctor Dashboard & Super Admin (`http://localhost:5174`)
```bash
cd doctor-dashboard
npm install
npm run dev
```

### 5. Patient Mobile App (Flutter)
```bash
cd patient-mobile-app
flutter pub get
# For Android Emulator (points to 10.0.2.2:8080 by default):
flutter run
# Or specify custom backend URL:
flutter run --dart-define=API_BASE_URL=http://YOUR_LAN_IP:8080/api/v1 --dart-define=WS_URL=ws://YOUR_LAN_IP:8080/ws
```
For FCM push notifications on mobile, place `google-services.json` (`android/app/`) and `GoogleService-Info.plist` (`ios/Runner/`).

---

## Testing

Run the complete Spring Boot integration test suite against PostgreSQL:
```bash
cd backend
mvn test
```

Build and typecheck both frontend web applications:
```bash
cd sales-website && npm run build
cd ../doctor-dashboard && npm run build
```

---

## Production Docker Deployment

```bash
cp .env.example .env
# Edit .env with strong production secrets and Razorpay keys
docker compose up -d --build
```
Services exposed:
- Backend API: `:8080`
- Doctor Sales Website: `:5173`
- Doctor Dashboard & Super Admin: `:5174`
- PostgreSQL 15: `:5432`

See [docs/ARCHITECTURE_AND_API.md](file:///Users/assujith/Desktop/dental_project/docs/ARCHITECTURE_AND_API.md) for detailed API endpoints, multi-tenant security architecture, and database tables.
