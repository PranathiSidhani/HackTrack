# HackTrack – API Contracts

## 1. API Overview

- Base URL: `/api/v1`
- Communication format: JSON
- Authentication: JWT Bearer Token
- Date format: ISO 8601
- Primary identifier: UUID
- API documentation: Swagger / OpenAPI

### HTTP Methods

| Method | Purpose                          |
| ------ | -------------------------------- |
| GET    | Retrieve data                    |
| POST   | Create data or perform an action |
| PUT    | Replace/update a resource        |
| PATCH  | Partially update a resource      |
| DELETE | Delete a resource                |

## 2. Standard Response Formats

### Success Response

```json
{
  "success": true,
  "message": "Request successful",
  "data": {}
}
```

### Error Response

```json
{
  "success": false,
  "message": "Validation failed",
  "errors": {
    "email": "Invalid email address"
  }
}
```

### Paginated Response

```json
{
  "success": true,
  "message": "Hackathons retrieved",
  "data": {
    "content": [],
    "page": 0,
    "size": 10,
    "totalElements": 25,
    "totalPages": 3
  }
}
```

## 3. Authentication and User APIs

**Responsible member: Member 1**

| Method | Endpoint         | Purpose              |
| ------ | ---------------- | -------------------- |
| POST   | `/auth/register` | Register a user      |
| POST   | `/auth/login`    | Login                |
| POST   | `/auth/refresh`  | Refresh access token |
| POST   | `/auth/logout`   | Logout               |
| GET    | `/users/me`      | Get logged-in user   |
| PUT    | `/users/me`      | Update user profile  |

## 4. College Management APIs

**Responsible member: Member 1**

| Method | Endpoint                | Purpose                      |
| ------ | ----------------------- | ---------------------------- |
| GET    | `/colleges`             | List colleges                |
| POST   | `/colleges`             | Register a college           |
| GET    | `/colleges/me`          | Get representative's college |
| PATCH  | `/colleges/{id}/verify` | Verify a college (Admin)     |
| GET    | `/colleges/me/students` | List college students        |
| PATCH  | `/students/{id}/verify` | Verify a student             |

## 5. Hackathon Management APIs

**Responsible member: Member 2**

| Method | Endpoint                   | Purpose               |
| ------ | -------------------------- | --------------------- |
| GET    | `/hackathons`              | List hackathons       |
| GET    | `/hackathons/{id}`         | Get hackathon details |
| POST   | `/hackathons`              | Create hackathon      |
| PUT    | `/hackathons/{id}`         | Update hackathon      |
| PATCH  | `/hackathons/{id}/publish` | Publish hackathon     |

## 6. Team and Registration APIs

**Responsible member: Member 2**

| Method | Endpoint                     | Purpose                     |
| ------ | ---------------------------- | --------------------------- |
| POST   | `/teams`                     | Create a team               |
| GET    | `/teams/{id}`                | Get team details            |
| POST   | `/teams/{id}/invite`         | Invite a student            |
| PATCH  | `/teams/invitations/{id}`    | Accept/reject invitation    |
| GET    | `/teams/my`                  | Get user's teams            |
| POST   | `/registrations`             | Register a team             |
| GET    | `/registrations/my`          | Get user's registrations    |
| PATCH  | `/registrations/{id}/status` | Update registration status  |
| POST   | `/hackathons/{id}/rounds`    | Create a hackathon round    |
| PATCH  | `/rounds/{id}/qualification` | Update qualification status |

## 7. Payment APIs

**Responsible member: Member 3**

| Method | Endpoint                      | Purpose                          |
| ------ | ----------------------------- | -------------------------------- |
| POST   | `/payments/orders`            | Create payment order             |
| POST   | `/payments/verify`            | Verify payment                   |
| POST   | `/payments/webhook`           | Receive payment provider webhook |
| GET    | `/payments/{id}`              | Get payment details              |
| GET    | `/payments/registration/{id}` | Get registration payment         |

### Payment Rules

- The team leader pays the registration fee for the entire team.
- The backend calculates the amount using the registration and hackathon details.
- Never trust an amount supplied by the frontend.
- Verify payment signatures on the backend.
- Process webhooks idempotently to prevent duplicate payment processing.
- Generate individual member tickets only after successful payment verification.

## 8. QR Ticket APIs

**Responsible member: Member 3**

| Method | Endpoint                     | Purpose                             |
| ------ | ---------------------------- | ----------------------------------- |
| GET    | `/tickets/my`                | Get logged-in student's tickets     |
| GET    | `/tickets/registration/{id}` | Get tickets for a team registration |
| POST   | `/tickets/{id}/regenerate`   | Regenerate a ticket when authorized |

### QR Ticket Rules

- Every registered team member receives a separate QR ticket.
- QR codes contain secure, opaque tokens rather than personal information.
- The backend stores and validates a hash/reference of the token.
- Ticket validation must check the hackathon, registration, payment and ticket status.
- The authenticated student's ID must match the ticket's student ID.
- A student cannot use another member's QR ticket.
- Duplicate scans must be rejected or handled according to the checkpoint rules.

## 9. Attendance APIs

**Responsible member: Member 4**

| Method | Endpoint                     | Purpose                  |
| ------ | ---------------------------- | ------------------------ |
| POST   | `/attendance/verify`         | Verify a QR ticket       |
| POST   | `/attendance/check-in`       | Record check-in          |
| POST   | `/attendance/check-out`      | Record check-out         |
| GET    | `/attendance/hackathon/{id}` | View event attendance    |
| GET    | `/attendance/my`             | View personal attendance |

### Attendance Rules

- Only authorized organizers can manage event attendance.
- The backend validates the logged-in user's identity against the ticket.
- Record the checkpoint, timestamp and verification status.
- Maintain an audit trail of attendance actions.

## 10. Project Submission APIs

**Responsible member: Member 4**

| Method | Endpoint                 | Purpose              |
| ------ | ------------------------ | -------------------- |
| POST   | `/submissions`           | Submit a project     |
| PUT    | `/submissions/{id}`      | Update a submission  |
| GET    | `/submissions/team/{id}` | View team submission |

Submissions may include project title, description, GitHub link, demo link and supporting files.

## 11. Jury and Evaluation APIs

**Responsible member: Member 4**

| Method | Endpoint                       | Purpose                        |
| ------ | ------------------------------ | ------------------------------ |
| POST   | `/jury/assignments`            | Assign jury members            |
| GET    | `/jury/assignments/my`         | View assigned evaluations      |
| POST   | `/evaluations/frameworks`      | Create an evaluation framework |
| PUT    | `/evaluations/frameworks/{id}` | Update a framework             |
| POST   | `/evaluations`                 | Submit evaluation scores       |
| GET    | `/evaluations/team/{id}`       | View team evaluations          |

### Customizable Evaluation Rules

- Organizers define evaluation criteria, descriptions, weights and maximum marks.
- Support weighted, equal-weight and rubric-based evaluation.
- Different rounds may use different frameworks.
- Jury members can view assigned criteria but cannot modify the framework.
- Calculate scores automatically using the configured framework.
- Support configurable aggregation such as average or median.
- Store framework versions so existing evaluations remain associated with the framework version used.
- Lock submitted evaluations and maintain score-change audit records.
- Only authorized organizers can publish final results.

## 12. Results APIs

**Responsible member: Member 4**

| Method | Endpoint                | Purpose         |
| ------ | ----------------------- | --------------- |
| POST   | `/results`              | Create results  |
| PATCH  | `/results/{id}/publish` | Publish results |

Results include rank, score, qualification status and awards.

## 13. Shared APIs

These APIs require coordination between the relevant module owners.

| Method | Endpoint                   | Purpose                      |
| ------ | -------------------------- | ---------------------------- |
| GET    | `/notifications`           | Get notifications            |
| PATCH  | `/notifications/{id}/read` | Mark notification as read    |
| GET    | `/colleges/me/analytics`   | College analytics            |
| GET    | `/organizers/me/analytics` | Organizer analytics          |
| GET    | `/leaderboard`             | Inter-college leaderboard    |
| GET    | `/achievements/my`         | Student achievements         |
| GET    | `/students/{id}/passport`  | Student achievement passport |
| GET    | `/reports/attendance`      | Attendance report            |
| GET    | `/reports/performance`     | Performance report           |
| GET    | `/audit-logs`              | View authorized audit logs   |

## 14. Sample API Requests

### Login

**POST** `/api/v1/auth/login`

```json
{
  "email": "student@example.com",
  "password": "password"
}
```

The response should include the access token, refresh token and basic user details, including the assigned role.

### Create a Team

**POST** `/api/v1/teams`

```json
{
  "hackathonId": "uuid",
  "teamName": "CodeStorm"
}
```

### Register a Team

**POST** `/api/v1/registrations`

```json
{
  "teamId": "uuid"
}
```

### Create a Payment Order

**POST** `/api/v1/payments/orders`

```json
{
  "registrationId": "uuid"
}
```

The backend calculates the payable amount and returns the payment order details required by the payment provider.

### Verify QR Ticket

**POST** `/api/v1/attendance/verify`

```json
{
  "qrToken": "secure-random-token",
  "checkpointId": "uuid"
}
```

The backend obtains the student's identity from the authenticated JWT. It must not trust a student ID supplied by the frontend.

### Create an Evaluation Framework

**POST** `/api/v1/evaluations/frameworks`

```json
{
  "hackathonId": "uuid",
  "roundId": "uuid",
  "frameworkName": "Round 1 Evaluation",
  "evaluationMethod": "WEIGHTED",
  "aggregationMethod": "AVERAGE",
  "criteria": [
    {
      "criterionName": "Innovation",
      "maxMarks": 10,
      "weightPercentage": 25
    },
    {
      "criterionName": "Technical Implementation",
      "maxMarks": 10,
      "weightPercentage": 25
    },
    {
      "criterionName": "Problem Solving",
      "maxMarks": 10,
      "weightPercentage": 20
    },
    {
      "criterionName": "Practical Impact",
      "maxMarks": 10,
      "weightPercentage": 20
    },
    {
      "criterionName": "Presentation",
      "maxMarks": 10,
      "weightPercentage": 10
    }
  ]
}
```

These criteria and weights are examples. Organizers can configure them for each hackathon and round.

## 15. Authorization Rules

- Students can access and update only their permitted profiles, teams, registrations, tickets and submissions.
- Organizers can manage only hackathons they are authorized to manage.
- College representatives can access only verified students belonging to their own institution.
- Jury members can access only their assigned teams and evaluations.
- Admins can manage platform-wide verification and administration.
- Every protected endpoint must enforce role-based access and resource ownership on the backend.

## 16. API Integration Rules

1. All members must follow the same endpoint naming conventions.
2. Use DTOs for request and response data.
3. Validate incoming data in the backend.
4. Keep controllers thin and business logic in service classes.
5. Use consistent response and error formats.
6. Document endpoints using Swagger/OpenAPI.
7. Test endpoints using Postman.
8. Never commit passwords, API keys, JWT secrets or payment credentials.
9. Coordinate shared endpoint changes with the integration lead.

## 17. Integration Sequence

1. Member 1 completes authentication and user/college APIs.
2. Member 2 integrates hackathon, team and registration APIs.
3. Member 3 integrates payment verification and individual QR tickets.
4. Member 4 integrates attendance, submissions, jury evaluation and results.
5. All members coordinate shared analytics, notifications and reports.

**Important:** If an endpoint or request/response structure changes, update this document and inform the integration lead before merging.
