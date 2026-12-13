# Cardline: Automated Credit Card Origination System

Apply for a credit card, get an instant decision, and activate a virtual card with a 4-digit PIN.

Built by **Team_911** (Team Lead: K. Varshith Reddy,Team Members:Arun,Dileep) with Spring Boot, PostgreSQL and a plain HTML/CSS/JavaScript frontend.

> Demo project. Card numbers and CVVs are randomly generated and are not real payment cards.

## Features

- Account registration, login and logout with an HttpOnly session cookie
- Credit card application with server-side validation and an instant decision
- Virtual card issued on approval (STANDARD or PREMIUM)
- Card activation with a BCrypt-hashed PIN, and PIN change
- Dashboard with application history, latest updates and a flippable card
- Account settings (name and password), light and dark mode
- Swagger UI for the API

## Screenshots

### Log in
![Login page](docs/screenshots/login.png)

### Application form
![Application form](docs/screenshots/application.png)

### Dashboard
![Dashboard](docs/screenshots/dashboard.png)

### Virtual card
| Front | Back |
|---|---|
| ![Card front](docs/screenshots/card-front.png) | ![Card back](docs/screenshots/card-back.png) |

### Card flip and PIN change
![Card demo](docs/screenshots/card-demo.gif)

## Tech stack

| Area | Technology |
|---|---|
| Backend | Java 17, Spring Boot 4.2 (Web MVC, Validation, Data JPA) |
| Database | PostgreSQL |
| Security | BCrypt, SecureRandom, SHA-256 hashed session tokens |
| Frontend | HTML, CSS, JavaScript (Fetch API), served by Spring Boot |
| API docs | springdoc OpenAPI / Swagger UI |
| Testing | JUnit, Mockito |
| Build | Maven |

## Architecture

```mermaid
flowchart TD
    A[Browser: index.html] -->|JSON over HTTP| B[Controllers]
    B --> C[Services: business rules]
    C --> D[Repositories: Spring Data JPA]
    D --> E[(PostgreSQL)]
```

## Business rules

| Condition | Result |
|---|---|
| Credit score below 600 | Rejected |
| Annual income below 20,000 | Rejected |
| Passes, income below 80,000 | STANDARD, limit 3,000 |
| Passes, income 80,000 or more | PREMIUM, limit 10,000 |

A rejected applicant may apply again. A new application is blocked if the email already has a card, or the national ID already has an approved application.

## Getting started

### Prerequisites
- JDK 17 or newer
- PostgreSQL on `localhost:5432`

### Configuration

| Variable | Default |
|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/postgres` |
| `DB_USERNAME` | `postgres` |
| `DB_PASSWORD` | `root` |
| `COOKIE_SECURE` | `false` (set `true` behind HTTPS) |

### Run

```bash
./mvnw spring-boot:run      # Windows: mvnw.cmd spring-boot:run
```

- App: http://localhost:8081
- Swagger UI: http://localhost:8081/swagger-ui.html

The Swagger settings in `application.properties` point to `/proxy/8081` for a code-server environment. When running locally, remove `springdoc.swagger-ui.config-url`, `springdoc.swagger-ui.url` and `app.server-url`.

## API

| Method | Endpoint | Purpose | Login needed |
|---|---|---|---|
| POST | `/api/account/register` | Create account | No |
| POST | `/api/account/login` | Log in | No |
| POST | `/api/account/logout` | Log out | No |
| GET / PUT | `/api/account/profile` | View or update profile | Yes |
| GET | `/api/account/applications` | Application history | Yes |
| GET | `/api/account/card` | Card details | Yes |
| PUT | `/api/account/card/pin` | Change PIN | Yes |
| POST | `/api/applications` | Submit application | No (email must match if logged in) |
| POST | `/api/cards/{cardId}/activate` | Activate card | No |

### Sample request

```json
POST /api/applications
{
  "applicantName": "John Doe",
  "email": "john@example.com",
  "nationalId": "DEMO123456",
  "annualIncome": 90000,
  "creditScore": 750
}
```

```json
201 Created
{ "applicationId": 1, "status": "APPROVED", "cardId": 1, "cardTier": "PREMIUM", "creditLimit": 10000 }
```

### Error codes
`400` invalid input, `401` not logged in, `403` email mismatch, `404` card not found, `409` duplicate or already active, `500` unexpected error.

## Database tables

`user_accounts`, `login_sessions`, `applications`, `virtual_cards`. Hibernate creates them; `schema.sql` adds a partial unique index allowing only one approved application per national ID.

## Project structure

```
src/main/java/com/example/demo
  controller/  service/  repository/  entity/
  dto/  enums/  exception/  config/
src/main/resources
  static/index.html  application.properties  schema.sql
src/test/java/com/example/demo
```

## Tests

```bash
./mvnw test
```

Covers eligibility boundaries, application approval, rejection and duplicates, card activation, and error responses.



## Future scope

Ownership checks with Spring Security, activation from the dashboard, rate limiting, encrypted card data, credit bureau integration and email notifications.

