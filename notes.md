# CinePass: Movie Ticket Booking Microservices Project Notes

This document provides complete details on the architecture, setup, code flow, and testing procedures for the **CinePass Movie Ticket Booking Microservices System**.

---

## 🏗️ 1. Architecture Overview

CinePass is built using a **Spring Cloud** microservices architecture with a **Shared Database** and a **Minimalist Gateway-Authenticated JWT** security model.

```mermaid
graph TD
    Client[Client / Postman] -->|1. Request with Bearer Token| Gateway[API Gateway :8080]
    
    Gateway -->|2. Validates JWT via Secret Key| Gateway
    Gateway -->|3. Extracts username & role| Gateway
    
    Gateway -->|4. Appends headers & forwards| Downstream{Service Router}
    
    Eureka[Eureka Server :8761] <-->|Discovery| Gateway
    Eureka <-->|Registration| AuthService
    Eureka <-->|Registration| MovieService
    Eureka <-->|Registration| BookingService

    Downstream -->|X-User-Name, X-User-Roles| AuthService[Auth Service :8081]
    Downstream -->|X-User-Name, X-User-Roles| MovieService[Movie Service :8082]
    Downstream -->|X-User-Name, X-User-Roles| BookingService[Booking Service :8083]

    BookingService -->|5. SYNC WebClient Call to deduct seats| MovieService

    AuthService -->|Tables: users| DB[(Local PostgreSQL: cinepass_db)]
    MovieService -->|Tables: movies, showtimes| DB
    BookingService -->|Tables: bookings| DB
```

### 🛰️ Service Port Mapping

| Service Name | Port | Database | Purpose |
| :--- | :--- | :--- | :--- |
| **`eureka-server`** | `8761` | None | Service Discovery & Registry |
| **`api-gateway`** | `8080` | None | Unified API Entry Point, Router & JWT Validator |
| **`auth-service`** | `8081` | `cinepass_db` | User Registration, Login & JWT Issuer |
| **`movie-service`** | `8082` | `cinepass_db` | Movie Catalogue, Showtimes & Seat Audits |
| **`booking-service`** | `8083` | `cinepass_db` | Ticket Bookings & Sales Records |

---

## 🔒 2. How the Minimal JWT Authentication Works

We avoid decrypting tokens or calling databases in every microservice. Instead, we use a **Gateway-Offloaded Authentication** pattern:

1. **Authentication:**
   * The client sends registration/login request directly to the API Gateway `/auth/register` or `/auth/login`, which routes them to `auth-service`.
   * `auth-service` registers users (passwords are hashed with **BCrypt**) or validates logins.
   * Upon successful login, `auth-service` builds a JWT token containing:
     * Subject: `<username>`
     * Claim: `"role": "ROLE_CUSTOMER"` or `"ROLE_ADMIN"`
   * The token is returned to the client.

2. **API Gateway Interception (`JwtAuthenticationFilter`):**
   * Every request to a protected URL (like `/api/movies/**` or `/api/bookings/**`) must include the header `Authorization: Bearer <token>`.
   * The Gateway intercepts the request, validates the signature using the shared secret key, and parses the claims.
   * If valid, the Gateway **mutates** the request headers before forwarding:
     * Appends header `X-User-Name` = `<username>`
     * Appends header `X-User-Roles` = `<role>`

3. **Downstream Authentication (`SecurityContextFilter`):**
   * Services like `movie-service` and `booking-service` do **not** have the JWT library or secret keys.
   * They intercept incoming HTTP requests using a custom `SecurityContextFilter`.
   * The filter extracts `X-User-Name` and `X-User-Roles`.
   * If present, it creates a `UsernamePasswordAuthenticationToken` and sets it in Spring Security's `SecurityContextHolder`.
   * This enables method-level security (like `@PreAuthorize("hasRole('ADMIN')")`) to work immediately!

---

## 🗄️ 3. Database Schema

All microservices connect to a single local PostgreSQL database named `cinepass_db` on port `5432`. Spring Boot automatically creates these tables using `spring.jpa.hibernate.ddl-auto: update`:

### `users` Table (Managed by `auth-service`)
* `id` (Primary Key, Serial)
* `username` (VARCHAR, Unique, Not Null)
* `password` (VARCHAR, Not Null - BCrypt hashed)
* `role` (VARCHAR, Not Null - e.g., `ROLE_CUSTOMER`, `ROLE_ADMIN`)

### `movies` Table (Managed by `movie-service`)
* `id` (Primary Key, Serial)
* `title` (VARCHAR, Not Null)
* `genre` (VARCHAR)
* `duration_minutes` (INTEGER)

### `showtimes` Table (Managed by `movie-service`)
* `id` (Primary Key, Serial)
* `movie_id` (Foreign Key -> movies.id)
* `show_time` (VARCHAR, Not Null - e.g. "6:30 PM")
* `price` (DOUBLE PRECISION, Not Null)
* `available_seats` (INTEGER, Not Null)

### `bookings` Table (Managed by `booking-service`)
* `id` (Primary Key, Serial)
* `username` (VARCHAR, Not Null - tracks who booked it)
* `showtime_id` (BIGINT, Not Null)
* `seats_booked` (INTEGER, Not Null)
* `total_cost` (DOUBLE PRECISION, Not Null)

---

## 🚀 4. Local Setup Guide

### Step 1: Create the Database
Open your pgAdmin or PostgreSQL terminal (`psql`) and run:
```sql
CREATE DATABASE cinepass_db;
```

### Step 2: Configure Credentials (Optional)
If your local PostgreSQL username/password is different from the default (`postgres` / `Malik@1`), edit the database credentials in the following files:
* `auth-service/src/main/resources/application.yml`
* `movie-service/src/main/resources/application.yml`
* `booking-service/src/main/resources/application.yml`

### Step 3: Run the Services
Import the project into your IDE (IntelliJ IDEA or Eclipse/STS) as a Maven project. Run each application class as a Java Application in this order:
1. **`EurekaServerApplication`** (port 8761)
2. **`ApiGatewayApplication`** (port 8080)
3. **`AuthServiceApplication`** (port 8081)
4. **`MovieServiceApplication`** (port 8082)
5. **`BookingServiceApplication`** (port 8083)

Verify all services register successfully at: [http://localhost:8761](http://localhost:8761)

---

## 🧪 5. Testing & API Walkthrough

Use Postman or Curl to test the workflow. **All requests should go through the API Gateway (port 8080).**

### 1. User Registration (Admin)
Create an Admin account to add movies and showtimes:
* **POST** `http://localhost:8080/auth/register`
* **JSON Body:**
```json
{
  "username": "theater_owner",
  "password": "AdminPassword123",
  "role": "ADMIN"
}
```

### 2. User Login (Admin)
Log in to receive your JWT token:
* **POST** `http://localhost:8080/auth/login`
* **JSON Body:**
```json
{
  "username": "theater_owner",
  "password": "AdminPassword123"
}
```
* **Response:**
```json
{
  "token": "eyJhbGciOiJIUzI1NiIsIn...",
  "username": "theater_owner",
  "role": "ROLE_ADMIN"
}
```
*Copy the token for subsequent requests.*

### 3. Add a Movie (Requires Admin Token)
* **POST** `http://localhost:8080/api/movies`
* **Header:** `Authorization: Bearer <ADMIN_TOKEN>`
* **JSON Body:**
```json
{
  "title": "Interstellar",
  "genre": "Sci-Fi",
  "durationMinutes": 169
}
```
* **Response:** Returns the saved movie details with `id` (e.g. `1`).

### 4. Add a Showtime (Requires Admin Token)
* **POST** `http://localhost:8080/api/movies/1/showtimes` (replace `1` with movie ID)
* **Header:** `Authorization: Bearer <ADMIN_TOKEN>`
* **JSON Body:**
```json
{
  "showTime": "7:30 PM",
  "price": 12.50,
  "availableSeats": 100
}
```
* **Response:** Returns showtime details with `id` (e.g. `1`).

### 5. User Registration (Customer)
Create a regular customer account to book tickets:
* **POST** `http://localhost:8080/auth/register`
* **JSON Body:**
```json
{
  "username": "john_doe",
  "password": "CustomerPassword123",
  "role": "CUSTOMER"
}
```

### 6. User Login (Customer)
Get the Customer JWT:
* **POST** `http://localhost:8080/auth/login`
* **JSON Body:**
```json
{
  "username": "john_doe",
  "password": "CustomerPassword123"
}
```
*Save the customer token.*

### 7. Book a Ticket (Requires Customer Token)
Place a ticket order. The `booking-service` will call `movie-service` via WebClient to deduct seats:
* **POST** `http://localhost:8080/api/bookings`
* **Header:** `Authorization: Bearer <CUSTOMER_TOKEN>`
* **JSON Body:**
```json
{
  "showtimeId": 1,
  "seatsToBook": 3
}
```
* **Response:**
```json
{
  "id": 1,
  "username": "john_doe",
  "showtimeId": 1,
  "seatsBooked": 3,
  "totalCost": 37.5
}
```

### 8. Verify Seat Deduction
Query showtimes for the movie to check if seats reduced from 100 to 97:
* **GET** `http://localhost:8080/api/movies/1/showtimes`
* **Header:** `Authorization: Bearer <CUSTOMER_TOKEN>` (or Admin token)
* **Response:** Check the `"availableSeats"` value!

### 9. Verify Role Security
Try to add another movie using the **Customer Token**:
* **POST** `http://localhost:8080/api/movies`
* **Header:** `Authorization: Bearer <CUSTOMER_TOKEN>`
* **JSON Body:** (any movie details)
* **Response:** `403 Forbidden` (role validation successful!).
