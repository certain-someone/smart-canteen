# Smart Canteen Food Ordering and Demand Prediction System
## Source Code (SC) Plan – Version 1.0

**Project status:** Planning / not started  
**Frontend:** React.js  
**Backend:** Java Spring Boot  
**Database:** MySQL  
**Payment:** Pay at canteen counter  
**Collection:** Student collects from canteen  
**Roles:** Student, Canteen Staff, Admin  
**Prediction:** Daily and weekly demand

> This is a source-code implementation blueprint, not completed application code. Add actual source files as the team implements and tests them.

---

## 1. Recommended repository structure

```text
smart-canteen-system/
├── SRS/
│   └── Smart_Canteen_SRS.pdf
├── SC/
│   ├── frontend/
│   │   ├── public/
│   │   ├── src/
│   │   │   ├── api/
│   │   │   │   ├── authApi.js
│   │   │   │   ├── menuApi.js
│   │   │   │   ├── orderApi.js
│   │   │   │   └── predictionApi.js
│   │   │   ├── components/
│   │   │   │   ├── Navbar.jsx
│   │   │   │   ├── ProtectedRoute.jsx
│   │   │   │   ├── FoodCard.jsx
│   │   │   │   └── OrderStatusBadge.jsx
│   │   │   ├── pages/
│   │   │   │   ├── Login.jsx
│   │   │   │   ├── Register.jsx
│   │   │   │   ├── StudentMenu.jsx
│   │   │   │   ├── Cart.jsx
│   │   │   │   ├── MyOrders.jsx
│   │   │   │   ├── StaffOrders.jsx
│   │   │   │   ├── AdminDashboard.jsx
│   │   │   │   ├── MenuManagement.jsx
│   │   │   │   └── DemandReports.jsx
│   │   │   ├── context/
│   │   │   │   ├── AuthContext.jsx
│   │   │   │   └── CartContext.jsx
│   │   │   ├── App.jsx
│   │   │   └── main.jsx
│   │   ├── package.json
│   │   └── .env.example
│   ├── backend/
│   │   ├── src/main/java/.../smartcanteen/
│   │   │   ├── config/
│   │   │   ├── controller/
│   │   │   ├── dto/
│   │   │   ├── entity/
│   │   │   ├── enums/
│   │   │   ├── exception/
│   │   │   ├── repository/
│   │   │   ├── security/
│   │   │   ├── service/
│   │   │   └── SmartCanteenApplication.java
│   │   ├── src/main/resources/
│   │   │   └── application.properties.example
│   │   ├── src/test/java/.../
│   │   └── pom.xml
│   ├── database/
│   │   ├── schema.sql
│   │   └── sample_data.sql
│   └── README.md
├── PPT/
│   └── Smart_Canteen_Presentation.pptx
└── README.md
```

Use the real Java package name in place of `...` after the team chooses its group/package identifier.

## 2. Frontend plan (React.js)

| Page/component | Responsibility |
|---|---|
| Login / Register | Authenticate users and create student accounts |
| StudentMenu | Display active food items, prices and availability |
| FoodCard | Show one food item and add it to cart |
| Cart | Edit quantities, remove items and show estimated total |
| MyOrders | Show the student's orders and status |
| StaffOrders | Show incoming orders and allow valid status updates |
| AdminDashboard | Show high-level order and demand summaries |
| MenuManagement | Add, edit, deactivate and update availability |
| DemandReports | Show daily and weekly per-item estimates |
| ProtectedRoute | Restrict pages according to authenticated role |

**Frontend rules**
- Treat the backend as the source of truth for price, availability, totals and permissions.
- Re-fetch or validate item availability when an order is submitted.
- Do not store passwords or secret keys in browser storage.
- Keep API base URL in an environment variable such as `VITE_API_BASE_URL`.
- Show loading, empty, success and error states.
- Disable the order submit button while a request is in progress to reduce accidental duplicate submissions.

## 3. Backend plan (Java Spring Boot)

Suggested package responsibilities:

| Package | Responsibility |
|---|---|
| config | CORS and application configuration |
| controller | REST endpoint definitions |
| dto | Request and response objects; do not expose entities directly |
| entity | JPA entities mapped to MySQL tables |
| enums | Role, order status, payment status and forecast horizon |
| exception | Centralized validation and error responses |
| repository | Spring Data JPA database access |
| security | Authentication and role-based authorization |
| service | Business rules, order workflow and prediction calculations |

Suggested service classes:
- `AuthService`
- `MenuService`
- `OrderService`
- `PaymentService`
- `UserManagementService`
- `DemandPredictionService`
- `ReportService`

**Order workflow:** `PLACED → ACCEPTED → PREPARING → READY → COLLECTED`

A cancellation state may be allowed before preparation starts, subject to the canteen's policy. Enforce transitions in the backend service.

## 4. Proposed REST API contract

Base path: `/api`

| Method | Endpoint | Access | Purpose |
|---|---|---|---|
| POST | `/auth/register` | Public | Register student |
| POST | `/auth/login` | Public | Login |
| GET | `/menu` | Authenticated | List active menu items |
| GET | `/menu/{id}` | Authenticated | Get menu item details |
| POST | `/admin/menu` | Admin | Create food item |
| PUT | `/admin/menu/{id}` | Admin | Update food item |
| PATCH | `/admin/menu/{id}/availability` | Admin/authorized staff | Change availability |
| POST | `/orders` | Student | Place order |
| GET | `/orders/my` | Student | View own orders |
| GET | `/staff/orders` | Staff/Admin | View order queue |
| PATCH | `/staff/orders/{id}/status` | Staff/Admin | Update order status |
| POST | `/staff/orders/{id}/payment` | Staff/Admin | Record counter payment |
| POST | `/staff/orders/{id}/collection` | Staff/Admin | Confirm handover/collection |
| GET | `/admin/orders` | Admin | View all orders |
| GET | `/predictions/daily?date=YYYY-MM-DD` | Staff/Admin | Daily demand estimate |
| GET | `/predictions/weekly?weekStart=YYYY-MM-DD` | Staff/Admin | Weekly demand estimate |
| GET | `/admin/reports` | Admin | Order and sales summaries |

Use DTO validation for request fields. Return appropriate HTTP status codes and consistent error responses. The exact authentication mechanism (Spring Security session or token-based authentication) must be selected and documented before implementation.

## 5. Proposed MySQL schema

### `users`
- `id` – primary key
- `name`
- `email` – unique
- `password_hash`
- `role` – STUDENT / STAFF / ADMIN
- `active`
- `created_at`

### `food_items`
- `id` – primary key
- `name`
- `description`
- `price`
- `available`
- `active`
- `created_at`
- `updated_at`

### `orders`
- `id` – primary key
- `order_number` – unique
- `student_id` – foreign key to users
- `status`
- `payment_status`
- `total_amount`
- `created_at`
- `updated_at`
- `collected_at`

### `order_items`
- `id` – primary key
- `order_id` – foreign key to orders
- `food_item_id` – foreign key to food_items
- `item_name_snapshot`
- `unit_price_snapshot`
- `quantity`
- `line_total`

### `payments`
- `id` – primary key
- `order_id` – foreign key to orders
- `amount`
- `method` – COUNTER
- `status`
- `received_by` – foreign key to users
- `received_at`

### `prediction_runs`
- `id` – primary key
- `horizon` – DAILY / WEEKLY
- `period_start`
- `period_end`
- `generated_at`
- `method`
- `model_version`
- `notes`

### `prediction_items`
- `id` – primary key
- `prediction_run_id` – foreign key to prediction_runs
- `food_item_id` – foreign key to food_items
- `predicted_quantity`
- `lower_bound` (optional)
- `upper_bound` (optional)

Use foreign keys, indexes on common search fields and database transactions for order creation and payment recording. Deactivate menu items instead of deleting items referenced by historical orders.

## 6. Demand prediction implementation plan

**First version recommendation: transparent historical-average baseline.**

Daily:
1. Select a target date.
2. Find completed/collected orders from comparable weekdays in a configurable recent history window.
3. Sum each food item's quantity for each comparable day.
4. Calculate the average quantity for that item.
5. Round to a non-negative integer and save the estimate with the target date and method.

Weekly:
1. Select the target week.
2. Aggregate completed/collected quantities by item for recent comparable weeks.
3. Calculate the average weekly quantity per item.
4. Save and display the forecast period and method.

**Important rules**
- Exclude cancelled orders.
- Use completed/collected orders as the initial demand source.
- Show “Insufficient data” if there is not enough history.
- Do not present a forecast as guaranteed demand.
- Evaluate forecasts against held-out actual data using MAE; report accuracy only after testing.
- Keep prediction calculation behind a service interface so the method can be replaced later.

A separate Python machine-learning service is not needed for the first baseline. Consider a more complex model only if the team has enough data and can demonstrate better measured performance.

## 7. Security and quality checklist

- Hash passwords with a secure password encoder.
- Enforce authorization on backend endpoints.
- Validate IDs, quantities, prices and status transitions server-side.
- Calculate totals on the server using database prices; never trust client totals.
- Do not commit database passwords, tokens or `.env` files.
- Use `.env.example` or an example properties file with placeholders.
- Add unit tests for services and integration tests for REST/database workflows.
- Test that students cannot access another student's order.
- Test daily and weekly prediction calculations, including insufficient-history cases.

## 8. Development sequence

1. Create GitHub repository and project skeleton.
2. Finalize ER diagram, API contract and UI wireframes.
3. Build MySQL schema and sample menu data.
4. Implement login and role authorization.
5. Implement menu browsing and admin menu management.
6. Implement cart, order placement and student order history.
7. Implement staff order queue, counter payment and collection.
8. Implement daily and weekly baseline forecasts.
9. Integrate frontend and backend.
10. Test, fix defects, write setup documentation and prepare demo.

## 9. GitHub workflow

Suggested branches:
- `main` – stable submission-ready version
- `develop` – integrated development
- `feature/student-ordering`
- `feature/staff-order-management`
- `feature/admin-menu`
- `feature/demand-prediction`

Use meaningful commits, for example:
- `feat: add student menu page`
- `feat: implement order creation API`
- `fix: validate item availability at checkout`
- `test: add demand prediction service tests`
- `docs: add local setup instructions`

## 10. Definition of Done

A feature is complete only when:
- Its code is committed to the correct branch.
- Inputs and permissions are validated.
- Relevant tests pass.
- The feature is integrated with the other layers where required.
- README/API documentation is updated.
- No secrets or real user credentials are committed.
