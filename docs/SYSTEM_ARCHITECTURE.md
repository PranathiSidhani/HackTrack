# HackTrack – System Architecture

## 1. Architecture Overview

HackTrack follows a **Modular Monolithic Architecture**.

The application is developed as one integrated platform with separate functional modules. Each module handles a specific responsibility while sharing the same backend application and database.

This approach simplifies development, testing and integration within the hackathon timeline.

## 2. Technology Stack

### Frontend

- React
- TypeScript
- Vite
- Tailwind CSS
- React Router
- Axios
- TanStack Query
- React Hook Form
- Zod
- Lucide React
- Recharts

### Backend

- Java 21
- Spring Boot 3.x
- Spring Security
- JWT Authentication
- Spring Data JPA
- Hibernate
- Maven

### Database

- PostgreSQL
- Flyway for database migrations

### External Integrations

- Razorpay – Payment gateway
- ZXing – QR code generation
- html5-qrcode – QR code scanning
- Brevo or SMTP – Email notifications
- Local file storage for the initial demo
- S3-compatible storage for future deployment

### Development and Testing

- Git and GitHub
- Visual Studio Code
- Postman
- Swagger / OpenAPI
- JUnit 5

## 3. High-Level Architecture

```text
                  HACKTRACK USERS
                         |
        -------------------------------------
        |          |          |             |
      Student   Organizer   College       Jury
        |          |          |             |
        -------------------------------------
                         |
                  REACT FRONTEND
                  React + TypeScript
                         |
                    Axios API
                         |
                  REST API (JSON)
                         |
               SPRING BOOT BACKEND
                         |
        -------------------------------------
        |          |          |             |
       Auth     Hackathon   Payment      Attendance
        |       & Teams       & QR           |
        |          |          |             |
        -------------------------------------
                         |
                  BUSINESS LOGIC
                         |
                  SPRING DATA JPA
                         |
                    POSTGRESQL
                         |
        -------------------------------------
        |             |                    |
     Razorpay      Email Service       File Storage
```

## 4. Frontend Architecture

The frontend is a single React application shared by all team members.

Responsibilities:

- Display role-based dashboards.
- Handle navigation and routing.
- Provide forms and validation.
- Communicate with backend APIs.
- Display registration, payment and attendance status.
- Display evaluation scores and results.
- Support light and dark themes.

### Frontend Folder Structure

```text
frontend/
├── public/
├── src/
│   ├── assets/
│   ├── components/
│   │   ├── common/
│   │   └── layout/
│   ├── pages/
│   │   ├── auth/
│   │   ├── student/
│   │   ├── organizer/
│   │   ├── college/
│   │   ├── jury/
│   │   └── admin/
│   ├── services/
│   ├── context/
│   ├── hooks/
│   ├── routes/
│   ├── styles/
│   ├── App.tsx
│   └── main.tsx
├── package.json
└── vite.config.ts
```

## 5. Backend Architecture

The backend follows a layered architecture.

Each functional module contains:

- Controller: Receives HTTP requests and returns responses.
- Service: Implements business logic.
- Repository: Communicates with the database.
- Entity: Represents database tables.
- DTO: Transfers validated request and response data.

### Backend Folder Structure

```text
backend/
└── src/
    └── main/
        ├── java/com/hacktrack/
        │   ├── auth/
        │   ├── users/
        │   ├── colleges/
        │   ├── hackathons/
        │   ├── teams/
        │   ├── registrations/
        │   ├── payments/
        │   ├── tickets/
        │   ├── attendance/
        │   ├── submissions/
        │   ├── jury/
        │   ├── evaluations/
        │   ├── results/
        │   ├── notifications/
        │   ├── analytics/
        │   ├── achievements/
        │   ├── leaderboard/
        │   ├── reports/
        │   ├── config/
        │   └── common/
        └── resources/
            ├── application.properties
            └── db/migration/
```

Each module should follow a consistent structure.

Example:

```text
hackathons/
├── HackathonController.java
├── HackathonService.java
├── HackathonRepository.java
├── Hackathon.java
└── dto/
```

## 6. Database Architecture

PostgreSQL is the central database.

It stores:

- User accounts and roles.
- Colleges and departments.
- Student and organizer profiles.
- Hackathons and rounds.
- Teams and registrations.
- Payments and transactions.
- Individual QR tickets.
- Attendance records.
- Project submissions.
- Jury assignments and evaluations.
- Results and achievements.
- Notifications and audit logs.

Spring Data JPA and Hibernate handle database operations.

Flyway manages database schema changes through versioned migration scripts.

## 7. Authentication and Authorization Flow

1. User registers with their details.
2. Backend validates the registration data.
3. Password is securely hashed before storage.
4. User logs in with email and password.
5. Backend verifies credentials.
6. Backend issues JWT access and refresh tokens.
7. Frontend stores and sends the access token with authorized API requests.
8. Spring Security validates the token.
9. Backend checks the user's role and resource permissions.
10. Authorized requests proceed; unauthorized requests are rejected.

Every protected backend endpoint must perform authorization checks.

## 8. Team Registration and Payment Flow

1. Student discovers a hackathon.
2. Student creates a team or joins an existing team.
3. Team leader submits the team registration.
4. Backend validates team membership and eligibility.
5. Team leader initiates payment.
6. Backend creates a Razorpay order using the registration fee.
7. User completes payment through Razorpay.
8. Backend verifies payment using the provider signature and webhook.
9. Backend updates the payment status only after successful verification.
10. The system generates a separate QR ticket for every eligible team member.

**Important:** Payment is team-level, but QR tickets and attendance are individual-level.

## 9. Individual QR Ticket and Attendance Flow

1. Backend generates a unique, secure random ticket token for each participant.
2. The token is stored securely as a hash/reference in the database.
3. The participant views their individual QR ticket.
4. Participant logs into their own HackTrack account.
5. Participant scans their QR ticket.
6. Backend validates the token, ticket status, payment and hackathon.
7. Backend compares the ticket's participant ID with the authenticated user's ID.
8. If the identities match, attendance is recorded.
9. If identities do not match or the ticket has already been used at that checkpoint, the scan is rejected.

The QR code must not contain personal information directly.

## 10. Customizable Jury Evaluation Flow

1. Organizer creates a hackathon evaluation framework.
2. Organizer configures criteria, weights, maximum marks and instructions.
3. Organizer selects the evaluation method and aggregation method.
4. Organizer assigns jury members to teams or rounds.
5. Jury member opens an assigned submission.
6. Jury member evaluates the project using the configured criteria.
7. Backend validates and stores individual criterion scores.
8. The system calculates the total score automatically.
9. Evaluations are saved with their framework version.
10. Organizer reviews and approves the results.
11. Organizer publishes qualification status and final results.

Jury members cannot modify the organizer's evaluation framework.

## 11. College Tracking Flow

1. Student registers and selects their college and department.
2. College representative registers the institution.
3. Platform administrator verifies the institution.
4. College representative verifies associated students.
5. Students participate in hackathons through HackTrack.
6. Registration, attendance, qualification and achievement records are linked to their student accounts.
7. College dashboard displays information about verified students belonging to that institution.
8. Only authorized college representatives can access their institution's data.

## 12. API Communication

The frontend communicates with Spring Boot through REST APIs.

**Base URL:**

```text
/api/v1
```

Communication standards:

- HTTP methods: GET, POST, PUT, PATCH and DELETE.
- Request and response format: JSON.
- Authentication: JWT Bearer token.
- IDs: UUID.
- Dates: ISO 8601 format.
- Consistent success and error response structures.

Detailed endpoints are documented in `API_CONTRACTS.md`.

## 13. Security Requirements

- Hash passwords securely.
- Use JWT authentication.
- Implement role-based access control.
- Validate all incoming API data.
- Enforce resource ownership checks.
- Verify Razorpay payments on the backend.
- Never trust payment success reported only by the frontend.
- Protect QR tokens from unauthorized use.
- Prevent duplicate payment webhook processing.
- Store secrets in environment variables.
- Never commit passwords, API keys or private credentials.
- Restrict college and jury access to authorized resources.
- Use HTTPS in production.

## 14. Error Handling and Validation

- Use centralized exception handling.
- Validate request data using appropriate validation rules.
- Return meaningful HTTP status codes.
- Use consistent API error responses.
- Handle invalid tokens and unauthorized access.
- Handle duplicate registrations and attendance attempts.
- Log important backend errors without exposing sensitive information.

## 15. Integration Strategy

All four members work on separate modules within the same repository.

Integration rules:

1. `main` is the stable integration branch.
2. Every member works on their assigned branch.
3. Members must follow the common API contracts.
4. Members must not independently create competing database schemas.
5. Shared frontend components must be reused.
6. Database migrations must be coordinated with the integration lead.
7. Each completed module must be tested before creating a pull request.
8. The integration lead reviews and merges pull requests into `main`.
9. After integration, all members synchronize their branches with the latest `main`.

## 16. Deployment Architecture

For the hackathon demonstration:

- Frontend: Vite development server or a deployed static frontend.
- Backend: Spring Boot application.
- Database: PostgreSQL.
- Payments: Razorpay test mode.
- Email: SMTP or Brevo.
- File storage: Local storage for demonstration.

Future production deployment can use cloud hosting, managed PostgreSQL, HTTPS and cloud file storage.

## 17. Architecture Principle

HackTrack must remain one integrated application with clearly separated modules, shared authentication, common database rules and consistent API contracts.

The architecture should prioritize security, maintainability, integration speed and a reliable working demonstration.
