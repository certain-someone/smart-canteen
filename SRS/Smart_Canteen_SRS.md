# SOFTWARE REQUIREMENTS SPECIFICATION

## Smart Canteen Food Ordering and Demand Prediction System

**Version 2.0 | Implemented Website Baseline | 01 December 2026**
**Technology:** React.js (Vite + Tailwind CSS + Recharts) • Java 17 + Spring Boot 3 • MySQL / H2

---

# Document Control

| Item | Details |
| --- | --- |
| Project title | Smart Canteen Food Ordering and Demand Prediction System |
| Document | Software Requirements Specification (SRS) |
| Version | 2.0 – Aligned with implemented full-stack web application |
| Project status | Implemented & verified (`11/11` backend tests passing; frontend Vite build passing) |
| Frontend | React 18, Vite, Tailwind CSS, React Router, Axios, Recharts, Lucide Icons |
| Backend | Java 17+, Spring Boot 3.3.5, Spring Security (Stateless JWT + BCrypt), Spring Data JPA |
| Database | MySQL 8 (production/local) & H2 MySQL-mode (`dev-h2` local preview & tests) |
| Payment model | Per-item configurable: Compulsory UPI prepay (`upi_transaction_id`) or optional UPI / Counter payment |
| Collection model | Immediate generated Order ID (`ORD-...` + `#id`); student collects in person at canteen counter |
| User roles | Student (`STUDENT`), Canteen Staff (`STAFF`), Admin (`ADMIN`) |
| Prediction horizon | Daily and weekly food-item demand + held-out MAE/MAPE evaluation |

## Revision History

| Version | Date | Description |
| --- | --- | --- |
| 1.0 | 24 Nov 2026 | Initial planning-stage SRS baseline. |
| 2.0 | 01 Dec 2026 | Updated to reflect implemented JWT auth, compulsory/per-item UPI checkout, immediate Order ID generation, safe user deletion, MAE evaluation, and deployment setup. |

---

# 1. Introduction

## 1.1 Purpose

This Software Requirements Specification (SRS) defines the functional, non-functional, data, interface, and testing requirements for the **Smart Canteen Food Ordering and Demand Prediction System**. The system enables students to browse the canteen menu, manage a cart, complete UPI or counter checkout with immediate Order ID generation, and track order progress; enables canteen staff to manage the preparation queue, confirm counter payments, and complete handover; and equips administrators and staff with sales analytics, menu/payment-rule controls, user role management, and historical-average daily/weekly demand forecasts.

## 1.2 Scope

The system digitizes the end-to-end ordering, payment tracking, fulfillment, and demand forecasting workflow of a college canteen:
- **React.js Frontend** (`frontend/`): Responsive role-based web portals for Student, Staff, and Admin with Axios JWT interceptors, Recharts visualizations, and network-unavailable error banners.
- **Spring Boot Backend** (`backend/`): Stateless REST APIs under `/api`, `@PreAuthorize` role enforcement, transactional order creation with `Idempotency-Key` deduplication, server-side price snapshots, and `DemandPredictionService`.
- **MySQL Persistence** (`users`, `food_items`, `orders`, `order_items`, `payments`, `prediction_runs`, `prediction_items`): Relational storage with `DataSeeder` populating 4 demo accounts, 12 canteen menu items, and 6 weeks of historical completed orders on empty startup.

## 1.3 In-Scope Features (Version 2.0)

- Student self-registration (`POST /api/auth/register`) and stateless JWT login (`POST /api/auth/login`).
- Role-based authorization (`STUDENT`, `STAFF`, `ADMIN`) enforced on backend endpoints and frontend routes.
- Menu browsing with category filters, search, live availability badges, and **UPI Compulsory** indicator badges.
- Cart management with live menu synchronization, duplicate-submit protection (`Idempotency-Key`), and compulsory/optional **UPI checkout** (`upi_transaction_id` / UTR uniqueness validation + `upi://pay` deep link + demo UTR helper).
- Immediate **Order ID generation** (`ORD-YYYYMMDDHHMMSS-XXXXXX` and numeric `#id`) with confirmation receipt and live 5-step tracker (`PLACED -> ACCEPTED -> PREPARING -> READY -> COLLECTED`).
- Pre-preparation order cancellation allowed strictly while status is `PLACED`.
- Staff fulfillment queue ordered by creation time, strict transition controls, counter-payment confirmation (for `COUNTER` orders), collection confirmation, and quick stock toggle.
- Admin dashboard with date-range KPI cards and Recharts charts, Menu CRUD with **per-item Compulsory UPI toggle** and soft-deactivation (`active = false`), and User Management (create, role update, enable/disable, and safe deletion when unreferenced).
- Daily and weekly demand forecasting using a transparent historical-average baseline (`"insufficient data"` when `< 2` comparable periods) plus held-out **MAE / MAPE** evaluation.

## 1.4 Out-of-Scope for Version 2.0

- Credit/debit card, netbanking, or wallet payment gateways and automated online refunds.
- Home or classroom delivery; all orders are collected in person at the canteen counter.
- Multi-campus or multi-branch canteen management.
- Automated supplier procurement or ingredient-level inventory tracking.
- Native Android/iOS mobile apps.

## 1.5 Definitions and Acronyms

| Term | Meaning |
| --- | --- |
| SRS | Software Requirements Specification |
| JWT | JSON Web Token used for stateless Bearer authentication |
| UPI / UTR | Unified Payments Interface / Unique Transaction Reference (`upi_transaction_id`) |
| IDOR | Insecure Direct Object Reference (prevented by server-side student ownership checks) |
| MAE / MAPE | Mean Absolute Error / Mean Absolute Percentage Error for forecast evaluation |
| Idempotency-Key | Client-generated UUID header preventing duplicate order creation on retries |

---

# 2. Overall Description

## 2.1 Product Perspective

The system is a three-tier web application:
1. **Presentation Tier:** React 18 SPA built with Vite and Tailwind CSS, hosted on Vercel (`frontend/vercel.json`).
2. **Application Tier:** Java 17 + Spring Boot 3 REST service (`backend/`), containerized via multi-stage `backend/Dockerfile` for Render/Koyeb.
3. **Data Tier:** MySQL 8 in production/local MySQL setups, with an H2 MySQL-compatibility profile (`dev-h2`) for instant local previews and automated JUnit 5 integration testing.

## 2.2 Operating Environment

| Layer | Technology & Environment |
| --- | --- |
| Client | Modern desktop or mobile browser; React 18 + Vite + Tailwind CSS + Recharts |
| Server | Java 17+ runtime (`verified on Java 25.0.2`), Spring Boot 3.3.5, embedded Tomcat |
| Database | MySQL 8 (`mysql-connector-j`) or H2 (`MODE=MySQL`) for `dev-h2` / `mvn test` |
| Security | Stateless JWT (`jjwt 0.12.6`), `BCryptPasswordEncoder`, CORS allow-listing |
| Deployment | Docker (`backend/Dockerfile`), Vercel (`frontend/vercel.json`), `.env` configuration |

## 2.3 Design and Implementation Constraints

- Backend acts as the single source of truth for item prices, stock availability, compulsory-payment rules, order totals, and role permissions.
- Passwords are hashed with BCrypt; secrets (`JWT_SECRET`, DB credentials) are externalized via environment variables and never committed.
- Menu items referenced by historical orders must never be hard-deleted; they are soft-deactivated (`active = false`).
- Demand forecasts must explicitly be labeled as decision-support estimates, not guaranteed demand.

---

# 3. User Classes and Roles

| Role | Responsibilities | Permitted Actions |
| --- | --- | --- |
| **Student / Campus User** (`STUDENT`) | Browse menu and place orders | Self-register & login (Students, Faculty & College Staff), browse active menu, manage cart, pay via UPI (mandatory for compulsory items) or Counter (where allowed), cancel `PLACED` orders, view own Order IDs and live status |
| **Canteen Staff** (`STAFF`) | Fulfil active orders at counter | View active/completed queue, advance status (`PLACED -> ACCEPTED -> PREPARING -> READY -> COLLECTED`), record counter payment (`COUNTER` orders), confirm collection, toggle item availability, view demand forecasts |
| **Admin** (`ADMIN`) | System oversight and configuration | All Staff capabilities plus date-range sales reports, Menu CRUD, per-item `compulsoryPayment` rule toggle, soft-deactivate/reactivate items, create/manage/delete users |

---

# 4. Functional Requirements

| ID | Requirement | Description |
| --- | --- | --- |
| FR-01 | User registration | Students self-register via `POST /api/auth/register`. Duplicate emails return `409 Conflict`. |
| FR-02 | User authentication | Registered active users authenticate via `POST /api/auth/login` and receive a signed JWT (`24h` default). |
| FR-03 | Role & ownership authorization | Spring Security `@PreAuthorize` restricts `/api/staff/**`, `/api/predictions/**`, and `/api/admin/**`. Students cannot view or cancel another student's order (`403 Forbidden`). |
| FR-04 | View menu | `GET /api/menu` returns active items with category, price, `available`, and `compulsoryPayment` flags. |
| FR-05 | Cart management | Students add/remove items and edit quantities in `CartContext`; cart syncs with live menu rules on load and checkout. |
| FR-06 | Order validation & idempotency | Server verifies active/available items, positive quantities, and `Idempotency-Key` uniqueness before creating an order. |
| FR-07 | Place order & generate ID | `POST /api/orders` generates a unique `order_number` (`ORD-...`) and `#id`, snapshots `item_name_snapshot` and `unit_price_snapshot`, and calculates `total_amount` server-side. |
| FR-08 | Compulsory / per-item UPI payment | If any ordered item has `compulsoryPayment = true`, `COUNTER` is rejected and a unique `upiTransactionId` (6–50 chars) is required; payment is marked `PAID` (`UPI`) immediately. Non-compulsory carts may choose `UPI` or `COUNTER` (`PENDING`). |
| FR-09 | Pre-prep cancellation | `POST /api/orders/{id}/cancel` cancels an order only while `status == PLACED`; blocked once `ACCEPTED` or later. |
| FR-10 | Student live tracking | `MyOrders` displays Order ID, UPI Ref/payment status, itemized snapshot, and 5-step progress bar with auto-refresh. |
| FR-11 | Staff fulfillment queue | `GET /api/staff/orders` lists active orders chronologically (`created_at ASC`), with toggle to view completed/cancelled orders. |
| FR-12 | Strict state transitions | `OrderService` enforces `PLACED -> ACCEPTED -> PREPARING -> READY -> COLLECTED` (or `PLACED -> CANCELLED`). Collection requires `paymentStatus == PAID`. |
| FR-13 | Counter payment & handover | `POST /api/staff/orders/{id}/payment` marks `COUNTER` orders `PAID` (storing `received_by` and `received_at`); `POST /api/staff/orders/{id}/collection` sets `COLLECTED` and `collected_at`. |
| FR-14 | Menu & payment-rule CRUD | Admin creates/edits items, toggles availability (`PATCH .../availability`), toggles `compulsoryPayment` (`PATCH .../compulsory-payment`), and soft-deactivates/reactivates items. |
| FR-15 | User role & safe deletion | Admin lists users, creates Staff/Admin/Student accounts, updates roles/active status, and deletes unreferenced users (`DELETE /api/admin/users/{id}`). |
| FR-16 | Daily demand prediction | `GET /api/predictions/daily` averages `COLLECTED` + `PAID` quantities across up to 4 comparable prior weekdays and persists `prediction_runs`/`prediction_items`. |
| FR-17 | Weekly demand prediction | `GET /api/predictions/weekly` aggregates weekly `COLLECTED` + `PAID` quantities across up to 4 prior weeks and persists forecast metadata. |
| FR-18 | Insufficient data handling | Items with `< 2` comparable historical periods return `statusMessage = "insufficient data"` and `predictedQuantity = null`. |
| FR-19 | Held-out MAE evaluation | `GET /api/predictions/evaluate` compares prior-week forecast vs. actuals on the latest completed week using MAE and non-zero MAPE. |
| FR-20 | Admin sales reports | `GET /api/admin/reports` computes date-range order counts, paid revenue, pending counter amounts, top items, and daily revenue series. |
| FR-21 | Safe error feedback | `GlobalExceptionHandler` returns structured JSON errors without exposing stack traces; frontend shows friendly offline banners (NFR-09). |

---

# 5. External Interface Requirements

## 5.1 User Interface

- **Student Views:** Login (with 1-click demo credential fill), Student Registration, Menu (search, category chips, `UPI Compulsory` / `Available` / `Unavailable` badges), Cart & UPI/Counter Checkout + Order ID Receipt, and Live Order Tracker.
- **Staff Views:** Active Fulfillment Queue (with status buttons, UPI reference display, counter-payment button when pending, and quick stock toggle) and Demand Forecast / MAE view.
- **Admin Views:** Sales & Order Dashboard (KPIs + Recharts Area/Bar charts), Menu Management (CRUD + `UPI Compulsory` toggle + soft-deactivate), User Management (create, role, enable/disable, delete), Staff Order Queue, and Demand Forecast / MAE view.

## 5.2 Software & REST API Interfaces

| Method | Endpoint | Access | Purpose |
| --- | --- | --- | --- |
| `GET` | `/api/health` | Public | Backend health check |
| `POST` | `/api/auth/register` | Public | Student self-registration |
| `POST` | `/api/auth/login` | Public | JWT login |
| `GET` | `/api/auth/me` | Authenticated | Current user profile |
| `GET` | `/api/menu` | Authenticated | List active menu items |
| `GET` | `/api/admin/menu` | Admin | List all items including deactivated |
| `POST` / `PUT` | `/api/admin/menu` / `/{id}` | Admin | Create or update menu item |
| `PATCH` | `/api/admin/menu/{id}/availability` | Admin / Staff | Toggle item availability |
| `PATCH` | `/api/admin/menu/{id}/compulsory-payment` | Admin | Toggle compulsory UPI prepay rule |
| `DELETE` / `PATCH` | `/api/admin/menu/{id}` / `/reactivate` | Admin | Soft-deactivate or reactivate item |
| `POST` | `/api/orders` | Student | Place order (`Idempotency-Key` + UPI/Counter) |
| `GET` | `/api/orders/my` | Student | List own orders |
| `GET` / `POST` | `/api/orders/{id}` / `/cancel` | Owner / Staff / Admin | View order (IDOR protected) or cancel `PLACED` |
| `GET` | `/api/staff/orders` | Staff / Admin | View order queue |
| `PATCH` | `/api/staff/orders/{id}/status` | Staff / Admin | Advance order workflow status |
| `POST` | `/api/staff/orders/{id}/payment` | Staff / Admin | Record counter payment |
| `POST` | `/api/staff/orders/{id}/collection` | Staff / Admin | Confirm in-person collection |
| `GET` | `/api/predictions/daily` | Staff / Admin | Daily demand estimate |
| `GET` | `/api/predictions/weekly` | Staff / Admin | Weekly demand estimate |
| `GET` | `/api/predictions/evaluate` | Staff / Admin | Held-out MAE / MAPE evaluation |
| `GET` | `/api/admin/reports` | Admin | Date-range sales & top-items summary |
| `GET` / `POST` / `PATCH` / `DELETE` | `/api/admin/users/**` | Admin | Manage user accounts and roles |

---

# 6. Data Requirements and Database Design

| Table | Key Columns | Purpose |
| --- | --- | --- |
| `users` | `id` (PK), `name`, `email` (UK), `password_hash`, `role`, `active`, `created_at` | Student, Staff, and Admin accounts |
| `food_items` | `id` (PK), `name`, `description`, `category`, `price`, `available`, `compulsory_payment`, `active`, `created_at`, `updated_at` | Menu catalog, stock status, and compulsory UPI rule |
| `orders` | `id` (PK), `order_number` (UK), `idempotency_key` (UK), `student_id` (FK), `status`, `payment_status`, `total_amount`, `created_at`, `updated_at`, `collected_at`, `updated_by` (FK) | Order lifecycle, total, and audit actors |
| `order_items` | `id` (PK), `order_id` (FK), `food_item_id` (FK), `item_name_snapshot`, `unit_price_snapshot`, `quantity`, `line_total` | Immutable item/price snapshots per order |
| `payments` | `id` (PK), `order_id` (FK, UK), `amount`, `method`, `status`, `upi_transaction_id` (UK), `upi_vpa`, `received_by` (FK), `received_at` | UPI UTR or counter payment settlement record |
| `prediction_runs` | `id` (PK), `horizon`, `period_start`, `period_end`, `generated_at`, `method`, `model_version`, `notes` | Forecast run audit metadata |
| `prediction_items` | `id` (PK), `prediction_run_id` (FK), `food_item_id` (FK), `predicted_quantity`, `lower_bound`, `upper_bound`, `status_message`, `periods_used` | Per-item forecast, min/max bounds, or `"insufficient data"` |

---

# 7. Demand Prediction Requirements

## 7.1 Baseline Algorithm (`HistoricalBaselineDemandPredictionService`)

- **Eligible Input:** Only `COLLECTED` + `PAID` orders are included; `CANCELLED`, `PENDING`, and unpaid orders are excluded.
- **Daily Horizon:** Averages item quantities across up to `4` comparable prior weekdays (`targetDate.minusWeeks(1..4)`), rounded to a non-negative integer, with `lower_bound` = min and `upper_bound` = max.
- **Weekly Horizon:** Aggregates 7-day completed quantities across up to `4` prior completed weeks (`weekStart.minusWeeks(1..4)`), averaged and rounded.
- **Insufficient History Guard:** When `periods_used < 2`, `predicted_quantity` is `null` and `status_message` is `"insufficient data"` (demonstrated live via zero-history `Cheese Corn Momos` and 1-day `Fresh Lime Soda`).
- **Held-out Evaluation:** `/api/predictions/evaluate` evaluates the most recent completed week strictly from the 4 prior weeks (zero data leakage), computing per-item absolute error, overall **MAE**, and **MAPE** on non-zero actuals.

---

# 8. Non-Functional Requirements

| ID | Quality Attribute | Requirement & Implementation |
| --- | --- | --- |
| NFR-01 | Usability | Clean Tailwind UI, role-filtered navbar, category/search filters, and 1-click demo login buttons |
| NFR-02 | Performance | Indexed MySQL/JPA queries with `@EntityGraph` fetch joins to prevent N+1 query overhead |
| NFR-03 | Security | BCrypt password hashing, stateless HMAC-SHA JWT, `@PreAuthorize`, parameterized JPA, and IDOR checks |
| NFR-04 | Reliability | `Idempotency-Key` header deduplication + disabled submit button while checkout request is pending |
| NFR-05 | Data Integrity | `@Transactional` order + payment persistence, immutable price snapshots, and soft-deactivation |
| NFR-06 | Maintainability | Layered Spring packages (`controller`, `service`, `repository`, `dto`, `entity`, `security`) and modular React components |
| NFR-07 | Compatibility | Responsive desktop and mobile layout across modern Chromium, Firefox, and Safari browsers |
| NFR-08 | Availability | Friendly offline error banner (`ErrorBanner`) via Axios interceptor when backend is unreachable |
| NFR-09 | Auditability | Retains `created_at`, `updated_at`, `collected_at`, `updated_by`, `received_by`, `received_at`, and `generated_at` |

---

# 9. Use Cases

- **UC-01 Student Places Order:** Student logs in, adds menu items to cart, pays via UPI (compulsory if any cart item has `compulsoryPayment = true`, or optionally selects Counter if none do), receives immediate generated Order ID (`ORD-...`), and tracks status live.
- **UC-02 Staff Fulfils Order:** Staff views active queue, advances `PLACED -> ACCEPTED -> PREPARING -> READY`, verifies UPI ref (or records counter payment for `COUNTER` orders), and marks `COLLECTED` upon handover.
- **UC-03 Admin Manages Menu & Payment Rules:** Admin adds/edits items, marks specific items as `UPI Compulsory`, toggles stock availability, or soft-deactivates retired items.
- **UC-04 Staff/Admin Views Demand Forecast & MAE:** Staff or Admin views daily/weekly predictions, identifies `"insufficient data"` items, and inspects held-out MAE accuracy charts.

---

# 10. Acceptance Criteria and Automated Verification

All 12 SRS Acceptance Scenarios are automated in `backend/src/test/java/com/smartcanteen/SmartCanteenAcceptanceTests.java` and `DemandPredictionServiceTest.java`:

| Test ID | Scenario | Verified Result |
| --- | --- | --- |
| AT-01 | Student registers and logs in with valid credentials | `201 Created` / `200 OK` with JWT and `STUDENT` role |
| AT-02 | Student attempts to access admin or prediction endpoints | Denied with `403 Forbidden` |
| AT-03 | Compulsory UPI item blocks `COUNTER`; valid UPI generates Order ID (`ORD-...` + `#id`) & `PAID`; non-compulsory item allows `COUNTER` | Enforced server-side; duplicate UTR returns `409 Conflict` |
| AT-04 | Student submits an unavailable item | Rejected with `400 Bad Request` and clear message |
| AT-05 | Staff updates order through valid transitions (`PLACED -> ACCEPTED -> PREPARING -> READY`) | Invalid jumps return `400`; valid transitions persist |
| AT-06 | Staff records counter payment on `COUNTER` order | `paymentStatus` becomes `PAID` with `receivedByName` & `receivedAt` |
| AT-07 | Staff confirms food collection | `status` becomes `COLLECTED` with `collectedAt`; blocked if unpaid |
| AT-08 | Admin toggles availability, `compulsoryPayment`, and soft-deactivates ordered item | Reflected in `/api/menu`; item stays in DB with `active = false` |
| AT-09 | Authorized user requests daily/weekly forecast with sufficient history | Rounded average returned; `CANCELLED` orders excluded |
| AT-10 | Forecast requested for item with `< 2` periods | Returns `statusMessage = "insufficient data"` and `predictedQuantity = null` |
| AT-11 | Order total recalculated from snapshot after menu price edit | Original order retains `unitPriceSnapshot` and `totalAmount` |
| AT-12 | Student requests another student's order by ID | Denied with `403 Forbidden` (IDOR prevented) |

---

# Appendix A – Confirmed Design Decisions (Implemented)

| Decision | Confirmed Choice |
| --- | --- |
| Java Package | `com.smartcanteen` |
| Authentication | Stateless JWT (`jjwt`) + `BCryptPasswordEncoder` + `@PreAuthorize` |
| Account Creation | Student self-registration + startup `DataSeeder` + Admin user management (`POST`/`DELETE`) |
| Payment Model | Per-item `compulsory_payment` toggle: compulsory UPI (`upi_transaction_id` + Order ID) or optional UPI / Counter |
| Order Cancellation | Allowed strictly in `PLACED` status; blocked once `ACCEPTED` or later |
| Duplicate Prevention | `Idempotency-Key` header on `POST /api/orders` + frontend button lock |
| Prediction Parameters | `history_weeks = 4`, `min_periods = 2` for `"insufficient data"`, plus held-out weekly MAE/MAPE evaluation |
| Deployment Targets | Docker (`backend/Dockerfile`) for Render/Koyeb + MySQL, and Vercel (`frontend/vercel.json`) |
