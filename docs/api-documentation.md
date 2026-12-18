# CineBook API

Base URL for local development: `http://localhost:8080/api`

All request and response bodies use JSON.

## Conventions

Send a JWT on protected requests:

```text
Authorization: Bearer <token>
```

| Access level | Meaning |
|---|---|
| Public | No token required |
| User | Any authenticated user |
| Admin | Authenticated user with the `ADMIN` role |

Standard error response:

```json
{
  "timestamp": "2026-11-21T14:02:11",
  "status": 404,
  "error": "Movie not found"
}
```

Validation errors include a map of field names to messages.

| Status | Meaning |
|---|---|
| 400 | Invalid input or broken business rule |
| 401 | Missing, invalid, or expired token |
| 403 | Logged in, but missing the required role |
| 404 | Resource not found or not owned by the user |
| 409 | Conflict, such as a taken seat or overlapping show |
| 502 | Payment provider failure |

Dates use ISO local cinema time, for example `2026-11-25T18:30:00`. Money is represented with two decimal places in API responses and in paise in Razorpay orders.

## Authentication

| Method | Path | Access | Description |
|---|---|---|---|
| POST | `/auth/register` | Public | Create a customer account |
| POST | `/auth/login` | Public | Log in and receive a JWT |
| GET | `/auth/me` | User | Get the current user |

### Register

```json
{
  "fullName": "Asha Verma",
  "email": "asha@example.com",
  "password": "Strong@123"
}
```

Returns `201`:

```json
{
  "token": "<jwt>",
  "user": {
    "id": 7,
    "fullName": "Asha Verma",
    "email": "asha@example.com",
    "role": "USER"
  }
}
```

## Movies

| Method | Path | Access | Description |
|---|---|---|---|
| GET | `/movies` | Public | List movies |
| GET | `/movies/{id}` | Public | Get one movie |
| POST | `/movies` | Admin | Create a movie |
| PUT | `/movies/{id}` | Admin | Update a movie |
| DELETE | `/movies/{id}` | Admin | Delete a movie |

Example request:

```json
{
  "title": "Inception",
  "description": "A thief who steals secrets through dreams.",
  "genre": "Sci-Fi",
  "language": "English",
  "durationMinutes": 148,
  "releaseDate": "2010-07-16",
  "posterUrl": "/posters/inception.jpg"
}
```

## Cinemas and screens

| Method | Path | Access | Description |
|---|---|---|---|
| GET | `/cinemas?city=` | Public | List cinemas |
| GET | `/cinemas/{id}` | Public | Get one cinema |
| POST | `/cinemas` | Admin | Create a cinema |
| PUT | `/cinemas/{id}` | Admin | Update a cinema |
| DELETE | `/cinemas/{id}` | Admin | Delete a cinema |
| GET | `/cinemas/{cinemaId}/screens` | Public | List cinema screens |
| POST | `/cinemas/{cinemaId}/screens` | Admin | Create a screen |
| GET | `/screens/{id}` | Public | Get one screen |
| DELETE | `/screens/{id}` | Admin | Delete a screen |
| POST | `/screens/{screenId}/seats/generate` | Admin | Generate seats |
| GET | `/screens/{screenId}/seats` | Public | List physical seats |

Generate-seat request:

```json
{
  "rows": 8,
  "seatsPerRow": 12,
  "premiumRows": 2
}
```

Rows run from A to H. The final configured rows use the `PREMIUM` seat type.

## Shows

| Method | Path | Access | Description |
|---|---|---|---|
| GET | `/shows?movieId=&city=&date=` | Public | List showtimes |
| GET | `/shows/{id}` | Public | Get one show |
| GET | `/shows/{id}/seats` | Public | Get the live seat map |
| POST | `/admin/shows` | Admin | Schedule a show |
| DELETE | `/admin/shows/{id}` | Admin | Delete a show |
| GET | `/admin/shows?upcomingOnly=&search=&page=&size=` | Admin | Paginated show list |

Schedule-show request:

```json
{
  "movieId": 2,
  "screenId": 1,
  "startTime": "2026-11-25T18:00:00",
  "price": 250.00
}
```

Seat-map response:

```json
[
  {
    "seatId": 41,
    "rowLabel": "A",
    "seatNumber": 5,
    "seatType": "REGULAR",
    "status": "AVAILABLE",
    "price": 250.00
  }
]
```

Status values are `AVAILABLE`, `HELD`, or `BOOKED`. Price multipliers are:

- `REGULAR`: 1.0x
- `PREMIUM`: 1.5x
- `RECLINER`: 2.0x

## Bookings

| Method | Path | Access | Description |
|---|---|---|---|
| POST | `/bookings/holds` | User | Hold seats for 5 minutes |
| GET | `/bookings/{id}` | User | Get a booking owned by the user |
| GET | `/bookings/my` | User | List the user's bookings |
| DELETE | `/bookings/holds/{id}` | User | Release a pending hold |
| POST | `/bookings/{id}/cancel` | User | Cancel and refund an eligible booking |

Create hold:

```json
{
  "showId": 3,
  "seatIds": [41, 42]
}
```

The hold response includes the booking reference, selected seats, total amount, hold expiry time, seconds remaining, and payment status.

Only a confirmed booking starting more than two hours in the future can be cancelled.

Booking statuses:

- `PENDING`
- `CONFIRMED`
- `CANCELLED`
- `EXPIRED`
- `RELEASED`

## Payments

| Method | Path | Access | Description |
|---|---|---|---|
| POST | `/payments/orders` | User | Create a Razorpay order |
| POST | `/payments/verify` | User | Verify checkout payment |
| POST | `/payments/failure` | User | Record a failed payment attempt |
| POST | `/payments/webhook` | Razorpay | Process signed payment events |

Create order:

```json
{
  "bookingId": 12
}
```

Order response:

```json
{
  "keyId": "rzp_test_xxxx",
  "orderId": "order_Abc123",
  "amount": 25000,
  "currency": "INR",
  "bookingId": 12,
  "reference": "CB7F3A91C2"
}
```

Verify payment:

```json
{
  "razorpayOrderId": "order_Abc123",
  "razorpayPaymentId": "pay_Xyz789",
  "razorpaySignature": "<hmac-signature>"
}
```

The backend verifies the HMAC signature, fetches the payment from Razorpay, and checks the order ID, amount, and captured status before confirming the booking.

Payment statuses:

- `CREATED`
- `PAID`
- `FAILED`
- `REFUNDED`

Webhook requests require a valid `X-Razorpay-Signature` header. Unsupported events are acknowledged and ignored.

## Admin

All admin endpoints require the `ADMIN` role.

| Method | Path | Description |
|---|---|---|
| GET | `/admin/stats` | Dashboard totals |
| GET | `/admin/bookings?status=&search=&page=&size=` | Search and paginate bookings |
| GET | `/admin/payments?status=&search=&page=&size=` | Search and paginate payments |
| GET | `/admin/shows?upcomingOnly=&search=&page=&size=` | Search and paginate shows |
| POST | `/admin/shows` | Schedule a show |
| DELETE | `/admin/shows/{id}` | Delete a show |

Example stats response:

```json
{
  "movies": 6,
  "cinemas": 2,
  "screens": 4,
  "upcomingShows": 40,
  "confirmedBookings": 12,
  "customers": 9,
  "revenue": 4750.00,
  "refunded": 500.00
}
```

## Health

`GET /actuator/health`

```json
{
  "status": "UP"
}
```

This endpoint is public and is used for hosting health checks.
