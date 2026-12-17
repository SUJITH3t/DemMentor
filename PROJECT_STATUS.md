# Den Mentor — Project Status Tracker

Last Updated: 2026-12-07

## Architecture Overview
- **backend/** — Java 21 + Spring Boot 3.2.5 + Spring Security (JWT) + JPA + Flyway + WebSocket + OpenPDF + Razorpay
- **sales-website/** — React + TypeScript + Vite + Tailwind CSS (Marketing, Pricing, Doctor Registration/Login, Razorpay Checkout)
- **doctor-dashboard/** — React + TypeScript + Vite + Tailwind CSS (Doctor Dashboard, Multi-Branch Switcher, Staff Permissions, Super Admin Console)
- **patient-mobile-app/** — Flutter + Dart + Material Design 3 + STOMP WebSocket + FCM (Patient Portal)
- **docs/** — Architecture, API Reference, Setup & Deployment Guides

## Module Progress

| Phase | Module | Status | Tested | Notes |
|---|---|---|---|---|
| 1 | Project Structure & Docker Config | Completed | Verified | `.env.example`, `docker-compose.yml`, Dockerfiles |
| 1 | PostgreSQL Schema (Flyway V1 & V2) | Completed | Tested | 31+ multi-tenant tables + seed defaults validated via Hibernate |
| 2 | Backend Core, JWT Auth & RBAC | Completed | Tested | Super Admin, Doctor, Branch Staff, Patient |
| 2 | Multi-Tenant Isolation & Audit Logs | Completed | Tested | Verified cross-org, staff branch, & patient isolation |
| 2 | Super Admin & Subscription Plans | Completed | Tested | Configurable plans, account suspension, transactions |
| 2 | Razorpay Payment & Invoice PDF | Completed | Tested | Order creation, HMAC verification, webhooks, expiry guard |
| 3 | Organization, Branches & Staff APIs | Completed | Tested | Branch switching, services/pricing, staff permissions |
| 3 | Patients, Medical & Dental History | Completed | Tested | Chronological history, clinic invite code linking |
| 3 | Appointments & Double-Booking Guard | Completed | Tested | Pessimistic-locked overlap validation (`409 Conflict`) |
| 3 | Treatments, Prescriptions & PDF | Completed | Tested | Custom treatments, prescription OpenPDF generation |
| 3 | Private Documents & X-Ray Storage | Completed | Tested | Authenticated streaming, sharing enforcement |
| 3 | Real-Time Chat (WebSocket) & Follow-ups | Completed | Tested | STOMP WebSocket + REST + FCM token/notification flow |
| 4 | Doctor Sales Website | Completed | Built | `tsc && vite build` passed (0 errors) |
| 5 | Doctor Dashboard & Super Admin UI | Completed | Built | `tsc && vite build` passed (0 errors); zero charts/graphs |
| 6 | Patient Mobile App (Flutter) | Completed | Static Review | Flutter SDK not installed on host machine to run `flutter build` |
| 7 | Integration Testing & Documentation | Completed | Tested | `DenMentorIntegrationTest` (2/2 tests passed against PostgreSQL) |
