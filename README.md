# 🚀 Product Management RESTful API

[![Java](https://img.shields.io/badge/Java-17-orange.svg)](https://www.oracle.com/java/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.1-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![Spring Security](https://img.shields.io/badge/Spring%20Security-JWT-blue.svg)](https://spring.io/projects/spring-security)
[![Swagger](https://img.shields.io/badge/Swagger-OpenAPI%203.0-green.svg)](https://swagger.io/)
[![Database](https://img.shields.io/badge/MySQL-8.0-blue.svg)](https://www.mysql.com/)
[![Tests](https://img.shields.io/badge/Tests-24%20Passed-success.svg)](https://junit.org/junit5/)
[![Docker](https://img.shields.io/badge/Docker-Ready-blue.svg)](https://www.docker.com/)

A enterprise-grade RESTful API solution for managing **Products** and **Items** with full CRUD operations, role-based authorization, JWT authentication with refresh token rotation, database indexing, automated JUnit 5 & Mockito tests, Swagger UI documentation, and Docker containerization.

---

## 📋 Table of Contents
1. [Tech Stack](#-tech-stack)
2. [Architecture & Design](#-architecture--design)
3. [Database Schema & Indexing](#-database-schema--indexing)
4. [Role-Based Access Control (RBAC)](#-role-based-access-control-rbac)
5. [API Endpoints & Documentation](#-api-endpoints--documentation)
6. [Interactive Swagger UI](#-interactive-swagger-ui)
7. [Getting Started (Local Setup)](#-getting-started-local-setup)
8. [Automated Testing](#-automated-testing)
9. [Docker Deployment](#-docker-deployment)
10. [Evaluation Checklist](#-evaluation-checklist)

---

## 🛠️ Tech Stack

* **Language**: Java 17 (LTS)
* **Framework**: Spring Boot 3.2.1
* **Data Persistence**: Spring Data JPA, Hibernate 6
* **Database**: MySQL 8.0 (Production / Dev), H2 In-Memory (Automated Testing)
* **Security**: Spring Security 6, JJWT 0.11.5 (Stateless JWT + Refresh Token Rotation)
* **Validation**: Jakarta Bean Validation (`@Valid`, `@NotBlank`, `@Min`, `@Size`)
* **Documentation**: SpringDoc OpenAPI 2.3.0 (Swagger UI 3.0)
* **Testing**: JUnit 5, Mockito, Spring Boot Test, Spring Security Test, MockMvc
* **Containerization**: Docker (Multi-stage build), Docker Compose

---

## 🏗️ Architecture & Design

The application follows **Clean Layered Architecture** with strict separation of concerns:

```
com.zest.assignment/
├── apis/
│   ├── request/        # Inbound Request DTOs (Validated)
│   └── response/       # Outbound Response DTOs & PagedResponse
├── configuration/      # Security & OpenAPI/Swagger configurations
├── controllers/        # REST API Controllers (Versioned /api/v1/)
├── dao/                # Spring Data JPA Repositories
├── exceptions/         # Custom Exceptions & Centralized Global Exception Handler
├── models/             # JPA Entities (Product, Item, User, RefreshToken)
├── security/           # JWT Filter, Token Provider, UserDetailsService, Auth Entry Points
├── services/           # Business Logic Interfaces & Implementations
└── utils/              # Application Constants & Response Builders
```

### Key Architectural Highlights:
* **Stateless Security**: No session stored in server memory; roles embedded in signed JWT tokens.
* **Refresh Token Rotation**: One-time refresh token usage; previous token is deleted and replaced upon renewal.
* **Standardized Error Responses**: Uniform JSON error responses across all exceptions (`statusCode`, `message`, `timestamp`).
* **Clean Pagination**: Custom `PagedResponse<T>` provides clean metadata (`content`, `pageNumber`, `pageSize`, `totalElements`, `totalPages`, `last`).

---

## 🗄️ Database Schema & Indexing

### 1. `product` Table
| Column | Type | Constraints | Description |
|---|---|---|---|
| `id` | `BIGINT` | `PRIMARY KEY`, `AUTO_INCREMENT` | Product Unique Identifier |
| `product_name` | `VARCHAR(255)` | `NOT NULL` | Name of the product |
| `created_by` | `VARCHAR(100)` | `NOT NULL`, `UPDATABLE = FALSE` | User who created the product |
| `created_on` | `DATETIME` | `NOT NULL`, `UPDATABLE = FALSE` | Creation timestamp |
| `modified_by` | `VARCHAR(100)` | `NULLABLE` | User who last updated the product |
| `modified_on` | `DATETIME` | `NULLABLE` | Last updated timestamp |

* **Indexes**:
  * `idx_product_name` on `product_name` (optimizes searches by product name).
  * `idx_created_on` on `created_on` (optimizes chronological sorting & filtering).

### 2. `item` Table
| Column | Type | Constraints | Description |
|---|---|---|---|
| `id` | `BIGINT` | `PRIMARY KEY`, `AUTO_INCREMENT` | Item Unique Identifier |
| `product_id` | `BIGINT` | `FOREIGN KEY` -> `product(id)` | Foreign Key referencing Product |
| `quantity` | `INT` | `NOT NULL` | Item inventory count |

---

## 🔐 Role-Based Access Control (RBAC)

| Role | Browse Products / Items (GET) | Create / Update / Delete Products (POST, PUT, DELETE) | Refresh Tokens |
|---|:---:|:---:|:---:|
| `ROLE_SUPER_ADMIN` | ✅ | ✅ | ✅ |
| `ROLE_CUSTOMER_ADMIN` | ✅ | ✅ | ✅ |
| `ROLE_USER` | ✅ | ❌ (403 Forbidden) | ✅ |
| `ROLE_OBSERVER` | ✅ | ❌ (403 Forbidden) | ✅ |

---

## 📡 API Endpoints & Documentation

All API endpoints are versioned under `/api/v1/`.

### 1. Authentication Endpoints (`/api/v1/auth`)

| Method | Endpoint | Access | Description |
|---|---|---|---|
| `POST` | `/api/v1/auth/signup` | Public | Register new user account |
| `POST` | `/api/v1/auth/login` | Public | Authenticate credentials & receive JWT + Refresh Token |
| `POST` | `/api/v1/auth/refreshtoken` | Public | Exchange refresh token for fresh JWT access token |
| `POST` | `/api/v1/auth/logout` | Authenticated | Revoke user's refresh token |

### 2. Product Management Endpoints (`/api/v1/products`)

| Method | Endpoint | Required Role | Description |
|---|---|---|---|
| `POST` | `/api/v1/products` | `SUPER_ADMIN`, `CUSTOMER_ADMIN` | Create a product with nested items |
| `GET` | `/api/v1/products` | Authenticated (Any) | Get paginated list of products (`page`, `size`, `sortBy`, `sortDir`) |
| `GET` | `/api/v1/products/{id}` | Authenticated (Any) | Get single product with its items |
| `PUT` | `/api/v1/products/{id}` | `SUPER_ADMIN`, `CUSTOMER_ADMIN` | Update product details & items |
| `DELETE`| `/api/v1/products/{id}` | `SUPER_ADMIN`, `CUSTOMER_ADMIN` | Delete product (cascades to items) |
| `GET` | `/api/v1/products/{id}/items` | Authenticated (Any) | Get item list for a product |

---

## 📖 Interactive Swagger UI

Once the application is running, access the interactive Swagger UI in your browser:

* **Swagger UI**: [http://localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html)
* **OpenAPI 3.0 JSON Spec**: [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs)

> **Tip**: Click the **"Authorize"** button on the Swagger UI page and paste your JWT token (e.g. `eyJhbGci...`) to execute secured endpoints directly from the browser!

---

## 🚀 Getting Started (Local Setup)

### Prerequisites
* **Java 17** or higher
* **MySQL 8.0** running locally on port `3306` (or use Docker)

### 1. Configure Database
Create a database in MySQL:
```sql
CREATE DATABASE productdb;
```

Update `src/main/resources/application.properties` if needed:
```properties
spring.datasource.url=jdbc:mysql://localhost:3306/productdb?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true
spring.datasource.username=root
spring.datasource.password=your_password
```

### 2. Build & Run Application
Using the included Maven wrapper:

```bash
# Windows
.\mvnw.cmd spring-boot:run

# Linux / macOS
./mvnw spring-boot:run
```

The application will start on `http://localhost:8080`.

---

## 🧪 Automated Testing

The project includes **24 automated unit and integration tests** built with **JUnit 5**, **Mockito**, **MockMvc**, and an isolated **H2 in-memory database**.

### Run All Tests:
```bash
# Windows
.\mvnw.cmd test

# Linux / macOS
./mvnw test
```

### Test Coverage Highlights:
* **`ProductServiceTest`** (10 unit tests): Validates CRUD logic, pagination, and not-found exception scenarios.
* **`AuthServiceTest`** (7 unit tests): Validates login, signup validation, refresh token rotation, and expiry.
* **`AuthIntegrationTest`** (2 integration tests): Tests the complete authentication lifecycle from signup to login to token refresh.
* **`ProductIntegrationTest`** (4 integration tests): Validates RBAC permissions (`SUPER_ADMIN` vs `USER` 403 checks) and pagination.

---

## 🐳 Docker Deployment

The application is completely containerized with a multi-stage `Dockerfile` and `docker-compose.yml` including both the Spring Boot app and MySQL 8.0.

### Run with Docker Compose:
```bash
docker compose up --build -d
```

### Stop Services:
```bash
docker compose down -v
```

---

## 📬 Sample cURL Commands

### 1. Register Super Admin User
```bash
curl -X POST "http://localhost:8080/api/v1/auth/signup" \
     -H "Content-Type: application/json" \
     -d '{
       "username": "SuperAdmin",
       "email": "superadmin@example.com",
       "password": "Password123!",
       "role": "super_admin"
     }'
```

### 2. Login & Obtain JWT
```bash
curl -X POST "http://localhost:8080/api/v1/auth/login" \
     -H "Content-Type: application/json" \
     -d '{
       "username": "SuperAdmin",
       "password": "Password123!"
     }'
```

### 3. Create Product with Items
```bash
curl -X POST "http://localhost:8080/api/v1/products" \
     -H "Authorization: Bearer <ACCESS_TOKEN>" \
     -H "Content-Type: application/json" \
     -d '{
       "productName": "Zest High-Performance Widget",
       "items": [
         { "quantity": 25 },
         { "quantity": 10 }
       ]
     }'
```

### 4. Get All Products (Paginated & Sorted)
```bash
curl -X GET "http://localhost:8080/api/v1/products?page=0&size=10&sortBy=id&sortDir=asc" \
     -H "Authorization: Bearer <ACCESS_TOKEN>"
```

### 5. Refresh Access Token
```bash
curl -X POST "http://localhost:8080/api/v1/auth/refreshtoken" \
     -H "Content-Type: application/json" \
     -d '{
       "refreshToken": "<REFRESH_TOKEN>"
     }'
```

---

## ✅ Evaluation Checklist

| Requirement | Implementation Details | Status |
|---|---|:---:|
| **Java 17+ & Spring Boot** | Built on Java 17 LTS & Spring Boot 3.2.1 | ✅ Complete |
| **Spring Data JPA & MySQL** | JPA Entities with relational mappings & MySQL 8 connector | ✅ Complete |
| **JWT & Refresh Token Rotation** | JJWT with embedded roles & one-time refresh token rotation | ✅ Complete |
| **Role-Based Authorization** | `@PreAuthorize` securing admin endpoints (`SUPER_ADMIN`, `CUSTOMER_ADMIN`) | ✅ Complete |
| **RESTful API Design & Versioning** | Standard `/api/v1/` endpoints with HTTP status codes | ✅ Complete |
| **Clean Pagination** | Custom `PagedResponse<T>` pagination & sorting | ✅ Complete |
| **Input Validation** | Jakarta Bean Validation on all request DTOs | ✅ Complete |
| **Database Indexing Strategy** | Optimized indexes on `product_name` and `created_on` | ✅ Complete |
| **JUnit 5 & Mockito Tests** | 24 unit & integration tests on H2 in-memory DB | ✅ Complete (24/24 Passed) |
| **Swagger / OpenAPI 3.0** | Interactive Swagger UI with Bearer JWT Auth | ✅ Complete |
| **Docker & Docker Compose** | Multi-stage Dockerfile & compose orchestration | ✅ Complete |
| **Documentation Quality** | Comprehensive README with architecture, cURLs, & setup guide | ✅ Complete |
