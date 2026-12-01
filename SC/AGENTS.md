# AGENTS.md — Smart Canteen Food Ordering and Demand Prediction System

This file provides repository-wide instructions for AI coding agents working in `smart-canteen`.

## 1. Project Overview & Status

- **Project:** Smart Canteen Food Ordering and Demand Prediction System (college Software Engineering project).
- **Current status:** **Monorepo implemented (`SC/backend/`, `SC/frontend/`, `docs/`).** Frontend Vite production build verified (`npm run build`); backend Maven test execution verified (`mvn test`).
- **Fixed stack:**
  - **Frontend:** React.js + Vite + Tailwind CSS + Recharts (`SC/frontend/`)
  - **Backend:** Java 17 + Spring Boot 3 + Spring Security (stateless JWT + BCrypt) (`SC/backend/`)
  - **Database:** MySQL (`SC/backend/` JPA entities + H2 MySQL-mode for `dev-h2` & `mvn test`)
- **Core domain scope (v1.0):**
  - **Roles:** `STUDENT`, `STAFF` (Canteen Staff), `ADMIN`.
  - **Ordering & payment:** Students browse the menu, manage a cart, and place orders online; **UPI payment is compulsory at order placement** (`upiTransactionId` / UTR validated server-side) and an **Order ID (`orderNumber` + `#id`)** is generated immediately for in-person canteen collection.
  - **Out of scope for v1.0:** Card/wallet/netbanking gateways and automated refunds, home or classroom delivery, multi-campus/multi-branch support, supplier procurement, and native mobile apps.

## 2. Repository Map

- `AGENTS.md` — Agent instructions (auto-loaded by Antigravity).
- `README.md` — Architecture, setup, demo credentials, API endpoints, and deployment guide.
- `SC/backend/` — Spring Boot 3 backend (`com.smartcanteen.*`), `pom.xml`, `Dockerfile`, and `AT-01`–`AT-12` MockMvc tests.
- `SC/frontend/` — React + Vite + Tailwind CSS frontend, `vercel.json`, and `.env.example`.
- `SC/SC_Source_Code_Plan.md` — Original source-code architecture plan.
- `docs/` — ER diagram (`docs/ER_DIAGRAM.md`) and documentation links.
- `SRS/Smart_Canteen_SRS.md` — Plain-text/Markdown copy of `SRS/Smart_Canteen_SRS.docx` (read this for requirements instead of parsing the `.docx`; keep both aligned if requirements change).
- `PPT/` — Five-slide project presentation.

## 3. Architecture & Implementation Rules

Follow the structure and contracts defined in `SRS/Smart_Canteen_SRS.md` and `SC/SC_Source_Code_Plan.md`.

### Frontend (`SC/frontend/`, React.js)
- Organize code under `src/api/`, `src/components/`, `src/pages/`, and `src/context/` as outlined in `SC/SC_Source_Code_Plan.md`.
- Treat the backend as the single source of truth for item prices, availability, order totals, and role permissions.
- Re-validate item availability at checkout and disable order submission while a request is pending to prevent duplicate orders.
- Store the API base URL in an environment variable (e.g., `VITE_API_BASE_URL`). Never store passwords or secret keys in browser storage.
- Implement loading, empty, success, and error states across views, keeping the UI responsive for desktop and mobile browsers.

### Backend (`SC/backend/`, Java Spring Boot)
- Organize packages under `src/main/java/<group>/smartcanteen/`: `config`, `controller`, `dto`, `entity`, `enums`, `exception`, `repository`, `security`, `service`.
- Expose JSON REST endpoints under `/api` matching Section 4 of `SC/SC_Source_Code_Plan.md`.
- Use validated DTOs in controllers; never expose JPA `@Entity` classes directly in API responses.
- Enforce role authorization (`STUDENT`, `STAFF`, `ADMIN`) and ownership checks server-side (e.g., students must never access another student's orders).
- Recalculate order totals server-side from database `food_items.price` and store `item_name_snapshot` and `unit_price_snapshot` in `order_items`.
- Wrap order creation and counter payment/collection recording in database transactions.
- Enforce valid order state transitions in `OrderService`:
  `PLACED -> ACCEPTED -> PREPARING -> READY -> COLLECTED`
  (allow cancellation only before preparation if enabled by policy). Retain actor IDs and audit timestamps (`created_at`, `updated_at`, `collected_at`, `received_by`, `received_at`).
- Hash passwords with a secure encoder (never plaintext), use parameterized queries/Spring Data JPA, and return clear error responses without leaking stack traces or server internals.

### Database (`SC/database/`, MySQL)
- Maintain `schema.sql` and `sample_data.sql` aligned with the core tables: `users`, `food_items`, `orders`, `order_items`, `payments`, `prediction_runs`, `prediction_items`.
- Enforce positive integer quantities and at least one `order_items` row per order.
- Never hard-delete `food_items` referenced by existing orders; deactivate them (`active = false`) instead.

### Demand Prediction (`DemandPredictionService`)
- Build the v1.0 **transparent historical-average baseline** inside the Spring Boot backend behind a service interface (no separate Python ML service for v1.0):
  - **Daily:** average quantity per item across comparable weekdays in a configurable recent history window, rounded to a non-negative integer.
  - **Weekly:** average weekly quantity per item across recent comparable weeks, rounded to a non-negative integer.
- Use completed/`COLLECTED` orders as demand input; exclude cancelled (and unpaid/abandoned) orders.
- Persist `prediction_runs` (`horizon`, `period_start`, `period_end`, `generated_at`, `method`, `model_version`) and `prediction_items`.
- Return `"Insufficient data"` when history is lacking—never fabricate forecasts or present estimates as guaranteed demand.
- Restrict prediction endpoints/reports to `ADMIN` and authorized `STAFF`.
- Evaluate forecast error with MAE (and optionally MAPE on non-zero actuals) on held-out history before making accuracy claims.

## 4. Open Decisions to Confirm Before Implementing

Check `SRS/Smart_Canteen_SRS.md` (Appendix A) and `SC/SC_Source_Code_Plan.md` before locking in implementation details:
- Java group/package name (replacing `...` in `SC/SC_Source_Code_Plan.md`).
- Spring Security authentication mechanism (session-based vs. token/JWT).
- Account creation policy (student self-registration; admin-created staff accounts).
- Exact pre-preparation order cancellation policy.
- Configurable history window and minimum-data threshold for `"Insufficient data"`.

## 5. Secrets, Git Workflow & Definition of Done

- **Secrets:** Never commit `.env`, `application.properties` with real credentials, database passwords, or tokens. Always provide `.env.example` / `application.properties.example` with placeholders.
- **Git workflow:** Use `main` (stable), `develop` (integration), and feature branches (`feature/student-ordering`, `feature/staff-order-management`, `feature/admin-menu`, `feature/demand-prediction`) with clear commits (`feat:`, `fix:`, `test:`, `docs:`).
- **Definition of Done:** Every feature requires server-side input/role validation, layer integration, passing unit and integration tests (covering acceptance scenarios `AT-01`–`AT-12` in `SRS/Smart_Canteen_SRS.md`, including cross-student order isolation and insufficient-history prediction handling), and updated documentation.
