# HackTrack – API Contracts

## 1. API Overview

- Base URL: `/api/v1`
- Communication format: JSON
- Authentication: JWT Bearer Token
- Date format: ISO 8601
- Primary identifier: UUID
- API documentation: Swagger / OpenAPI

All protected endpoints require:

```http
Authorization: Bearer <access_token>
```

### HTTP Methods

| Method | Purpose |
|---|---|
| GET | Retrieve data |
| POST | Create data or perform an action |
| PUT | Replace/update a resource |
| PATCH | Partially update a resource |
| DELETE | Delete a resource |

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

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/auth/register` | Register a user |
| POST | `/auth/login` | Login |
| POST | `/auth/refresh` | Refresh access token |
| POST | `/auth/logout` | Logout |
| GET | `/users/me` | Get logged-in user |
| PUT | `/users/me` | Update user profile |

### Authentication Rules

- Passwords must be securely hashed before storage.
- Access tokens must have an appropriate expiry.
- Refresh tokens must be securely managed.
- Role-based authorization must be enforced on the backend.
- Users must not be able to assign themselves privileged roles.
- Authentication failures must not expose sensitive account information.

## 4. College Management APIs

**Responsible member: Member 1**

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/colleges` | List colleges |
| POST | `/colleges` | Register a college |
| GET | `/colleges/me` | Get representative's college |
| PATCH | `/colleges/{id}/verify` | Verify a college (Admin) |
| GET | `/colleges/me/students` | List college students |
| PATCH | `/students/{id}/verify` | Verify a student |

### College Management Rules

- College representatives can access only their own institution's data.
- College verification must be performed by authorized administrators.
- Student-college association must be validated.
- Student verification must be performed by an authorized college representative or administrator according to the verification workflow.

## 5. Hackathon Management APIs

**Responsible member: Member 2**

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/hackathons` | List and discover hackathons |
| GET | `/hackathons/{id}` | Get hackathon details |
| POST | `/hackathons` | Create hackathon |
| PUT | `/hackathons/{id}` | Update hackathon |
| PATCH | `/hackathons/{id}/publish` | Publish hackathon |

### Hackathon Management Rules

- Organizers can manage only hackathons they are authorized to manage.
- Published hackathons should be available for discovery.
- Validate registration deadlines and team size limits.
- Hackathons can contain multiple rounds.
- Hackathon details should support filters such as domain, date, location and eligibility.

## 6. Team, Registration and Round APIs

**Responsible member: Member 2**

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/teams` | Create a team |
| GET | `/teams/{id}` | Get team details |
| POST | `/teams/{id}/invite` | Invite a student |
| PATCH | `/teams/invitations/{id}` | Accept/reject invitation |
| GET | `/teams/my` | Get user's teams |
| POST | `/registrations` | Register a team |
| GET | `/registrations/my` | Get user's registrations |
| PATCH | `/registrations/{id}/status` | Update registration status |
| POST | `/hackathons/{id}/rounds` | Create a hackathon round |
| PATCH | `/rounds/{id}/qualification` | Update qualification status |

### Team and Registration Rules

- Each team must have one designated team leader.
- Team members must be valid registered users.
- Team size must follow the hackathon's configured limits.
- A student cannot be added to conflicting teams for the same hackathon if the rules prohibit it.
- Only the team leader can initiate team registration and payment.
- Registration status must be controlled by backend business logic.
- Qualification updates must be restricted to authorized organizers.

## 7. Project Submission APIs

**Responsible member: Member 2**

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/submissions` | Submit a project |
| PUT | `/submissions/{id}` | Update a submission |
| GET | `/submissions/team/{id}` | View team submission |

Submissions may include:

- Project title.
- Project description.
- GitHub repository link.
- Demo link.
- Video link.
- Supporting documents and files.

### Submission Rules

- Only authorized team members can submit or update their team's project.
- Submissions must belong to a valid team and hackathon.
- Submission deadlines must be enforced by the backend.
- File types and file sizes must be validated.
- Submission history should be maintained where required.
- Only authorized jury members and organizers can access relevant submissions.

## 8. Payment APIs

**Responsible member: Member 3**

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/payments/orders` | Create payment order |
| POST | `/payments/verify` | Verify payment |
| POST | `/payments/webhook` | Receive payment provider webhook |
| GET | `/payments/{id}` | Get payment details |
| GET | `/payments/registration/{id}` | Get registration payment |

### Payment Rules

- The team leader pays the registration fee for the entire team.
- The backend calculates the amount using registration and hackathon details.
- Never trust an amount supplied by the frontend.
- Verify payment signatures on the backend.
- Process webhooks idempotently to prevent duplicate payment processing.
- Validate payment status before marking registration as paid.
- Generate individual member tickets only after successful payment verification.
- Never expose payment secrets in frontend code.

## 9. QR Ticket APIs

**Responsible member: Member 3**

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/tickets/my` | Get logged-in student's tickets |
| GET | `/tickets/registration/{id}` | Get tickets for a team registration |
| POST | `/tickets/{id}/regenerate` | Regenerate a ticket when authorized |

### QR Ticket Rules

- Every registered team member receives a separate QR ticket.
- QR codes contain secure, opaque tokens rather than personal information.
- The backend stores and validates a hash/reference of the token.
- Ticket validation must check the hackathon, registration, payment and ticket status.
- The authenticated student's ID must match the ticket's student ID.
- A student cannot use another member's QR ticket.
- Duplicate scans must be rejected or handled according to checkpoint rules.
- Ticket regeneration must invalidate the previous ticket where appropriate.

## 10. Attendance APIs

**Responsible member: Member 4**

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/attendance/verify` | Verify a QR ticket |
| POST | `/attendance/check-in` | Record check-in |
| POST | `/attendance/check-out` | Record check-out |
| GET | `/attendance/hackathon/{id}` | View event attendance |
| GET | `/attendance/my` | View personal attendance |

### Attendance Rules

- Only authorized organizers can manage event attendance.
- The backend validates the logged-in user's identity against the ticket.
- Record the checkpoint, timestamp and verification status.
- Maintain an audit trail of attendance actions.
- Prevent duplicate attendance records for the same ticket and checkpoint.
- Check-in and check-out must be validated against the event schedule and attendance rules.

## 11. Jury and Evaluation APIs

**Responsible member: Member 4**

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/jury/assignments` | Assign jury members |
| GET | `/jury/assignments/my` | View assigned evaluations |
| POST | `/evaluations/frameworks` | Create an evaluation framework |
| PUT | `/evaluations/frameworks/{id}` | Update a framework |
| POST | `/evaluations` | Submit evaluation scores |
| GET | `/evaluations/team/{id}` | View team evaluations |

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
- Validate that evaluation weights and maximum marks follow the selected evaluation method.

## 12. Results APIs

**Responsible member: Member 4**

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/results` | Create results |
| PATCH | `/results/{id}/publish` | Publish results |

Results may include:

- Team rank.
- Final score.
- Qualification status.
- Winner status.
- Awards and recognitions.

### Result Rules

- Results must be based on authorized evaluations and qualification decisions.
- Only authorized organizers can publish results.
- Published results must not be silently modified.
- Any correction must be recorded in the audit trail.

## 13. Shared APIs

**Coordinated by the Integration Lead**

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/notifications` | Get notifications |
| PATCH | `/notifications/{id}/read` | Mark notification as read |
| GET | `/colleges/me/analytics` | College analytics |
| GET | `/organizers/me/analytics` | Organizer analytics |
| GET | `/leaderboard` | Inter-college leaderboard |
| GET | `/achievements/my` | Student achievements |
| GET | `/students/{id}/passport` | Student achievement passport |
| GET | `/reports/attendance` | Attendance report |
| GET | `/reports/performance` | Performance report |
| GET | `/audit-logs` | View authorized audit logs |

### Shared Module Ownership

The integration lead coordinates:

- Notifications.
- Analytics.
- Achievements and student achievement passport.
- Inter-college leaderboard.
- Reports.
- Audit logs.

Each shared module must be integrated with the relevant domain modules and follow their authorization rules.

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

The backend validates the team, hackathon eligibility, team size and registration deadline.

### Create a Project Submission

**POST** `/api/v1/submissions`

```json
{
  "teamId": "uuid",
  "hackathonId": "uuid",
  "projectTitle": "Smart Campus",
  "description": "An intelligent campus management solution",
  "githubUrl": "https://github.com/example/project",
  "demoUrl": "https://example.com/demo"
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
- Team leaders can perform team-level actions according to their permissions.
- Organizers can manage only hackathons they are authorized to manage.
- College representatives can access only verified students belonging to their own institution.
- Jury members can access only their assigned teams, submissions and evaluations.
- Admins can manage platform-wide verification and administration.
- Every protected endpoint must enforce role-based access and resource ownership on the backend.
- Never rely only on frontend route protection for authorization.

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
10. Use database transactions for operations involving multiple related records.
11. Use UUIDs consistently for resource identifiers.
12. Implement pagination for list endpoints where appropriate.
13. Maintain audit logs for important administrative, payment and attendance operations.
14. Ensure payment webhooks and other retryable operations are idempotent.

## 17. Integration Sequence

1. Member 1 implements authentication, user and college APIs.
2. Member 2 implements hackathon, team, registration and project submission APIs.
3. Member 3 implements payment verification and individual QR ticket APIs.
4. Member 4 implements attendance, jury evaluation and results APIs.
5. The integration lead coordinates shared notifications, analytics, achievements, reports and audit logs.
6. The integration lead verifies cross-module integration and tests the complete application.

### Important Integration Dependencies

- Member 2 depends on Member 1 for user identity and college information.
- Member 3 depends on Member 2 for team registrations and hackathon fee details.
- Member 4 depends on Member 3 for secure QR tickets and payment verification.
- Member 4 depends on Member 2 for team and project submission information.
- Shared analytics and reports depend on data from multiple modules.

**Important:** If an endpoint, authorization rule or request/response structure changes, update this document and inform the integration lead before merging.

**One API contract. Four independent modules. Coordinated integration. One HackTrack platform.**