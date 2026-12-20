# CineBook: Movie Ticket Booking System

A full-stack movie ticket booking application. Customers browse movies, select showtimes, choose seats on an interactive seat map, and pay with Razorpay. Seats are held for 5 minutes while payment is in progress, and database constraints prevent double booking.

[![CI](https://github.com/Omkarsingh001/Movie-Booking-System/actions/workflows/ci.yml/badge.svg)](https://github.com/Omkarsingh001/Movie-Booking-System/actions/workflows/ci.yml)
![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4-6DB33F)
![React](https://img.shields.io/badge/React-Vite-61DAFB)
![MySQL](https://img.shields.io/badge/MySQL-8-4479A1)

## Features

### Customers

- Browse movies with search, genre, and language filters
- Find showtimes by date and city
- Choose seats from a live seat map
- Hold seats for 5 minutes during checkout
- Pay through Razorpay Test Mode
- View upcoming, past, and cancelled bookings
- Cancel eligible bookings and receive an automatic refund

### Booking engine

- Seat availability is tracked per show
- Holds expire automatically and are released on demand
- Database constraints prevent simultaneous double booking
- All pricing and totals are calculated by the backend
- Razorpay signatures and payment status are verified by the server
- Duplicate payment callbacks are handled safely

### Admin

- Manage movies, cinemas, screens, seats, and showtimes
- Prevent overlapping shows on the same screen
- View booking and payment dashboards
- Search, filter, and paginate bookings and payments
- Protect every write endpoint through Spring Security

## Tech stack

| Layer | Technology |
|---|---|
| Frontend | React, Vite, React Router, Axios, CSS |
| Backend | Java 21, Spring Boot 4, Spring Web, Spring Data JPA, Bean Validation |
| Security | Spring Security, JWT, BCrypt, role-based access |
| Database | MySQL 8, Flyway |
| Payments | Razorpay Test Mode |
| Testing | JUnit 5, Mockito, AssertJ, MockMvc |
| DevOps | Docker, Docker Compose, nginx, GitHub Actions |

## Architecture

```mermaid
flowchart LR
    Browser["React app served by nginx"] -->|"REST + JWT"| API["Spring Boot API"]
    API -->|"JPA / Hibernate"| DB[("MySQL 8")]
    API -->|"REST API"| RZP["Razorpay Test Mode"]
    RZP -->|"Signed webhook"| API
    Browser -->|"Checkout popup"| RZP
```

The backend follows a layered structure:

```text
Controller -> Service -> Repository -> MySQL
HTTP/JSON     Business rules  Spring Data JPA
```

- Controllers handle HTTP requests and validation.
- Services implement transactions and business rules.
- Repositories persist entities with Spring Data JPA.
- DTOs prevent clients from setting protected fields.
- A global exception handler returns consistent JSON errors.

## Database

```mermaid
erDiagram
    USERS ||--o{ BOOKINGS : makes
    MOVIES ||--o{ SHOWS : shown_as
    CINEMAS ||--o{ SCREENS : has
    SCREENS ||--o{ SEATS : contains
    SCREENS ||--o{ SHOWS : hosts
    SHOWS ||--o{ BOOKINGS : contains
    BOOKINGS ||--o{ BOOKING_SEATS : holds
    SEATS ||--o{ BOOKING_SEATS : locks
    SHOWS ||--o{ BOOKING_SEATS : scopes
    BOOKINGS ||--o{ PAYMENTS : paid_by
```

Key rules:

- Prices use `DECIMAL` in MySQL and `BigDecimal` in Java.
- A physical seat is not permanently marked booked; availability is resolved per show.
- The price is stored in `booking_seats` when a seat is held.
- Flyway migrations manage database schema changes.

## Preventing double booking

1. The booking service checks whether each requested seat is available.
2. `booking_seats` uses a unique constraint across `show_id`, `seat_id`, and `active`.
3. Only active locks use `active = true`; released or expired locks use `NULL`.
4. MySQL rejects a second active lock even if multiple requests pass the application check simultaneously.
5. Scheduled and on-demand cleanup release expired holds.

## Booking lifecycle

```mermaid
stateDiagram-v2
    [*] --> PENDING: hold seats for 5 minutes
    PENDING --> CONFIRMED: payment verified
    PENDING --> EXPIRED: hold timed out
    PENDING --> RELEASED: hold released
    CONFIRMED --> CANCELLED: cancelled 2+ hours before show
    EXPIRED --> [*]
    RELEASED --> [*]
    CANCELLED --> [*]
```

## Payment flow

```mermaid
sequenceDiagram
    actor C as Customer
    participant R as React
    participant A as Spring Boot API
    participant D as MySQL
    participant P as Razorpay

    C->>R: Select seats
    R->>A: POST /api/bookings/holds
    A->>D: Insert booking and seat locks
    A-->>R: Hold and server-calculated total
    R->>A: POST /api/payments/orders
    A->>P: Create order
    A-->>R: Order ID and public key
    R->>P: Open Checkout
    P-->>R: Payment ID and signature
    R->>A: POST /api/payments/verify
    A->>A: Verify HMAC signature
    A->>P: Verify order and payment
    A->>D: Confirm booking and payment
    P-->>A: Signed webhook
```

The browser never sends a price, user ID, role, or payment status. The server owns those decisions.

## Getting started

### Prerequisites

- Docker Desktop, or
- JDK 21, Node.js 22, and MySQL 8
- Razorpay Test Mode API keys for payment testing

### Docker

```bash
git clone https://github.com/Omkarsingh001/Movie-Booking-System.git
cd Movie-Booking-System
cp .env.example .env
docker compose up --build
```

Open `http://localhost:3000`.

### Local development

```bash
# Create the database
mysql -u root -p -e "CREATE DATABASE movie_booking;"

# Backend
cd movie-booking-backend/movie-booking-backend
./mvnw spring-boot:run

# Frontend, from another terminal
cd movie-booking-frontend/movie-booking-frontend
npm install
npm run dev
```

The frontend uses `http://localhost:5173` and the backend uses `http://localhost:8080` by default.

### Configuration

Copy `.env.example` to `.env`, then set:

| Variable | Purpose |
|---|---|
| `DB_ROOT_PASSWORD`, `DB_USERNAME`, `DB_PASSWORD` | MySQL credentials |
| `JWT_SECRET` | JWT signing secret |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | Initial administrator credentials |
| `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET` | Razorpay test credentials |
| `RAZORPAY_WEBHOOK_SECRET` | Razorpay webhook signature secret |
| `CORS_ALLOWED_ORIGINS` | Allowed frontend origins |

Never commit `.env` or real payment credentials.

## Testing

```bash
cd movie-booking-backend/movie-booking-backend
./mvnw test
```

The test suite covers pricing, JWT security, show scheduling, booking rules, payment verification, webhooks, refunds, seat concurrency, and integration behavior.

GitHub Actions runs the backend CI workflow on pushes and pull requests.

## API documentation

See [docs/api-documentation.md](docs/api-documentation.md) for endpoint paths, authentication rules, request examples, responses, and error handling.

## Deployment

The application is containerized and can run on any Docker-compatible host.

- Frontend: nginx or a static host
- Backend: Docker host such as Render
- Database: hosted MySQL
- Health endpoint: `/actuator/health`
- Razorpay webhook: `/api/payments/webhook`

## Project structure

```text
.
├── database-exports/
├── docs/
│   └── api-documentation.md
├── movie-booking-backend/
│   └── movie-booking-backend/
│       ├── src/main/java/
│       ├── src/main/resources/
│       ├── src/test/
│       └── Dockerfile
├── movie-booking-frontend/
│   └── movie-booking-frontend/
│       ├── src/
│       ├── public/
│       └── Dockerfile
├── docker-compose.yml
└── .github/workflows/
```

## Design decisions and trade-offs

- Database uniqueness is used instead of application-only seat locking.
- Prices and payment amounts are calculated or retrieved by the backend.
- JWT authentication keeps the API stateless.
- Razorpay calls are made directly through the REST API.
- Optimistic locking protects booking state transitions.
- A single timezone simplifies showtime handling.

## Known limitations

- JWTs are stored in browser storage.
- Email and SMS confirmations are not implemented.
- The seat map uses polling rather than WebSockets or SSE.
- No login rate limiting or account lockout is implemented.
- A reconciliation job could improve recovery for interrupted refunds.

## License

MIT, see [LICENSE](LICENSE).
