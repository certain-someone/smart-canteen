# Smart Canteen Food Ordering and Demand Prediction System

A full-stack college Software Engineering project built with **Java 17 + Spring Boot 3**, **React.js (Vite + Tailwind CSS + Recharts)**, and **MySQL**.

Students browse the menu, manage a cart, and place orders online with **compulsory UPI payment at checkout**, receiving an immediate **generated Order ID (`ORD-...`)** for **in-person canteen collection**. Staff process the fulfillment queue and confirm handover, while Admin and Staff view **historical-average daily/weekly demand forecasts** and **held-out MAE evaluation**.

---

## 1. Architecture & Repository Structure

```text
smart-canteen/
├── SC/
│   ├── backend/                 # Spring Boot 3 + Spring Security (JWT + BCrypt) + JPA + MySQL
│   │   ├── src/main/java/com/smartcanteen/
│   │   │   ├── config/          # SecurityConfig, CORS
│   │   │   ├── controller/      # Auth, Menu, Order, StaffOrder, Prediction, Admin, Health
│   │   │   ├── dto/             # Validated request/response records
│   │   │   ├── entity/          # 7 JPA entities matching SRS Section 6
│   │   │   ├── enums/           # Role, OrderStatus, PaymentStatus, PaymentMethod, PredictionHorizon
│   │   │   ├── exception/       # Centralized GlobalExceptionHandler
│   │   │   ├── repository/      # Spring Data JPA repositories
│   │   │   ├── security/        # JwtService, JwtAuthenticationFilter, UserPrincipal
│   │   │   ├── seed/            # DataSeeder (demo users, 12 items, 6 weeks of history)
│   │   │   └── service/         # Business rules, state machine, DemandPredictionService
│   │   ├── src/main/resources/
│   │   │   ├── application.yml
│   │   │   ├── application-dev-h2.yml
│   │   │   └── application-example.yml
│   │   ├── src/test/java/com/smartcanteen/
│   │   │   ├── SmartCanteenAcceptanceTests.java   # AT-01 through AT-12 + NFR-04
│   │   │   └── DemandPredictionServiceTest.java   # Weekly forecast + held-out MAE
│   │   ├── Dockerfile
│   │   └── pom.xml
│   ├── frontend/                # React 18 + Vite + Tailwind CSS + Recharts + Lucide Icons
│   │   ├── src/api/             # Axios client with JWT interceptor & NFR-09 error handling
│   │   ├── src/components/      # Navbar, ProtectedRoute, FoodCard, StatusBadge, ErrorBanner
│   │   ├── src/context/         # AuthContext, CartContext
│   │   ├── src/pages/           # Login, Register, StudentMenu, Cart, MyOrders, StaffOrders,
│   │   │                        # AdminDashboard, MenuManagement, UserManagement, DemandReports
│   │   ├── .env.example
│   │   ├── vercel.json
│   │   └── package.json
│   └── SC_Source_Code_Plan.md
├── docs/                        # ER Diagram & design documentation links
├── SRS/                         # Software Requirements Specification (.docx, .md, and .pdf)
├── PPT/                         # 5-Slide Project Presentation
├── .env.example
└── .gitignore
```

---

## 2. Demo Credentials (Seeded Automatically When DB Is Empty)

| Role | Email | Password |
|---|---|---|
| **Admin** | `admin@canteen.edu` | `Admin@123` |
| **Canteen Staff** | `staff@canteen.edu` | `Staff@123` |
| **Student 1** | `student@canteen.edu` | `Student@123` |
| **Student 2** | `priya@canteen.edu` | `Student@123` |

`DataSeeder` populates **12 Indian canteen menu items** (including `Fresh Lime Soda` marked unavailable and `Cheese Corn Momos` with zero order history to demonstrate `"insufficient data"` live) and **6 weeks of historical `COLLECTED` + `PAID` orders** across weekdays, plus 2 active live orders.

---

## 3. Local Setup & Running

### Prerequisites
- **Java 17+** & **Maven 3.9+**
- **MySQL 8+**
- **Node.js 18+** & **npm**

### Step 1: Configure MySQL & Environment Variables
Create a database (or let `createDatabaseIfNotExist=true` create `smart_canteen`):

```bash
cp .env.example .env
```

Export (or set in IDE) `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, `JWT_SECRET`, and `CORS_ALLOWED_ORIGINS`.

### Step 2: Run the Backend
```bash
cd SC/backend
mvn spring-boot:run
```
*(Or for instant preview without local MySQL password: `mvn spring-boot:run "-Dspring-boot.run.profiles=dev-h2"`)*

Backend starts on `http://localhost:8080`. Health check: `GET http://localhost:8080/api/health`.

To run the automated acceptance & prediction tests (`AT-01`–`AT-12` using H2 MySQL-mode):
```bash
cd SC/backend
mvn test
```

### Step 3: Run the Frontend
```bash
cd SC/frontend
cp .env.example .env
npm install
npm run dev
```
Frontend starts on `http://localhost:5173`.

To create a production build:
```bash
cd SC/frontend
npm run build
```

---

## 4. REST API Endpoints (`/api`)

| Method | Endpoint | Access | Purpose |
|---|---|---|---|
| `GET` | `/api/health` | Public | Service health check |
| `POST` | `/api/auth/register` | Public | Student self-registration |
| `POST` | `/api/auth/login` | Public | JWT authentication |
| `GET` | `/api/auth/me` | Authenticated | Current user profile |
| `GET` | `/api/menu` | Authenticated | List active menu items |
| `GET` | `/api/menu/{id}` | Authenticated | Get active menu item |
| `GET` | `/api/admin/menu` | Admin | List all items (including deactivated) |
| `POST` | `/api/admin/menu` | Admin | Create food item |
| `PUT` | `/api/admin/menu/{id}` | Admin | Update food item |
| `PATCH` | `/api/admin/menu/{id}/availability` | Admin / Staff | Toggle availability |
| `PATCH` | `/api/admin/menu/{id}/compulsory-payment` | Admin | Toggle compulsory UPI prepay |
| `DELETE` | `/api/admin/menu/{id}` | Admin | Soft-deactivate item (`active=false`) |
| `PATCH` | `/api/admin/menu/{id}/reactivate` | Admin | Reactivate item (`active=true`) |
| `POST` | `/api/orders` | Student | Place order (`Idempotency-Key` supported) |
| `GET` | `/api/orders/my` | Student | View own order history |
| `GET` | `/api/orders/{id}` | Owner / Staff / Admin | View single order (IDOR protected) |
| `POST` | `/api/orders/{id}/cancel` | Owner / Staff / Admin | Cancel while status is `PLACED` |
| `GET` | `/api/staff/orders` | Staff / Admin | View order queue |
| `PATCH` | `/api/staff/orders/{id}/status` | Staff / Admin | Transition `PLACED -> ACCEPTED -> PREPARING -> READY -> COLLECTED` |
| `POST` | `/api/staff/orders/{id}/payment` | Staff / Admin | Record counter payment (`PAID`) |
| `POST` | `/api/staff/orders/{id}/collection` | Staff / Admin | Confirm in-person collection |
| `GET` | `/api/predictions/daily?date=YYYY-MM-DD` | Staff / Admin | Daily historical-weekday forecast |
| `GET` | `/api/predictions/weekly?weekStart=YYYY-MM-DD` | Staff / Admin | Weekly historical-average forecast |
| `GET` | `/api/predictions/evaluate` | Staff / Admin | Held-out MAE/MAPE evaluation |
| `GET` | `/api/predictions/runs` | Staff / Admin | Recent forecast run logs |
| `GET` | `/api/admin/orders` | Admin | View all orders |
| `GET` | `/api/admin/reports?from=&to=` | Admin | Sales & top-items report |
| `GET` | `/api/admin/users` | Admin | List users |
| `POST` | `/api/admin/users` | Admin | Create user/staff account |
| `PATCH` | `/api/admin/users/{id}/role` | Admin | Update user role |
| `PATCH` | `/api/admin/users/{id}/active` | Admin | Enable/disable user |

---

## 5. Cloud Deployment Guide

### Backend (Render / Koyeb + Managed MySQL)
1. Provision a MySQL 8 database (e.g., Railway MySQL, Aiven for MySQL).
2. Create a Web Service pointing to `SC/backend/` using `SC/backend/Dockerfile`.
3. Set environment variables:
   - `SPRING_DATASOURCE_URL`
   - `SPRING_DATASOURCE_USERNAME`
   - `SPRING_DATASOURCE_PASSWORD`
   - `JWT_SECRET` (32+ random characters)
   - `CORS_ALLOWED_ORIGINS=https://your-app.vercel.app`
   - `SEED_ENABLED=true`

### Frontend (Vercel)
1. Import the repository in Vercel with Root Directory set to `SC/frontend`.
2. Set `VITE_API_BASE_URL=https://your-backend-host/api`.
3. `SC/frontend/vercel.json` handles SPA routing automatically.
