# HackTrack – Database Schema

## 1. Database Overview

**Database:** PostgreSQL  
**ORM:** Spring Data JPA + Hibernate  
**Migration Tool:** Flyway  
**Primary Key Strategy:** UUID

The database is designed to support multiple colleges, students, organizers, hackathons, teams, payments, attendance, submissions, evaluations and results.

All modules share one PostgreSQL database.

## 2. Database Naming Conventions

- Use `snake_case` for table and column names.
- Use UUID for primary keys.
- Use foreign keys to maintain relationships.
- Include `created_at` and `updated_at` where appropriate.
- Use timestamps for important transactions and activity records.
- Use unique constraints to prevent duplicate records.
- Use appropriate indexes for frequently searched columns.
- Store passwords only as secure hashes.
- Never store payment card details.

## 3. Authentication and User Management

### 3.1 users

| Column        | Type      | Description      |
| ------------- | --------- | ---------------- |
| id            | UUID      | Primary key      |
| full_name     | VARCHAR   | User's full name |
| email         | VARCHAR   | Unique email     |
| password_hash | VARCHAR   | Hashed password  |
| phone         | VARCHAR   | Phone number     |
| is_active     | BOOLEAN   | Account status   |
| created_at    | TIMESTAMP | Creation time    |
| updated_at    | TIMESTAMP | Last update      |

### 3.2 roles

| Column | Type    | Description |
| ------ | ------- | ----------- |
| id     | UUID    | Primary key |
| name   | VARCHAR | Role name   |

Roles: STUDENT, ORGANIZER, COLLEGE_REP, JURY, ADMIN.

### 3.3 user_roles

| Column  | Type | Description   |
| ------- | ---- | ------------- |
| user_id | UUID | FK → users.id |
| role_id | UUID | FK → roles.id |

Composite primary key: user_id + role_id.

## 4. College and Student Management

### 4.1 colleges

| Column              | Type      | Description                |
| ------------------- | --------- | -------------------------- |
| id                  | UUID      | Primary key                |
| college_name        | VARCHAR   | Institution name           |
| college_code        | VARCHAR   | Institution code           |
| email_domain        | VARCHAR   | Institutional email domain |
| address             | TEXT      | Institution address        |
| verification_status | VARCHAR   | Verification status        |
| created_at          | TIMESTAMP | Creation time              |

### 4.2 departments

| Column          | Type    | Description      |
| --------------- | ------- | ---------------- |
| id              | UUID    | Primary key      |
| college_id      | UUID    | FK → colleges.id |
| department_name | VARCHAR | Department name  |

### 4.3 students

| Column              | Type    | Description           |
| ------------------- | ------- | --------------------- |
| id                  | UUID    | Primary key           |
| user_id             | UUID    | FK → users.id         |
| college_id          | UUID    | FK → colleges.id      |
| department_id       | UUID    | FK → departments.id   |
| student_roll_number | VARCHAR | College roll number   |
| year_of_study       | INTEGER | Current academic year |
| verification_status | VARCHAR | Verification status   |

### 4.4 college_representatives

| Column              | Type    | Description                |
| ------------------- | ------- | -------------------------- |
| id                  | UUID    | Primary key                |
| user_id             | UUID    | FK → users.id              |
| college_id          | UUID    | FK → colleges.id           |
| designation         | VARCHAR | Representative designation |
| verification_status | VARCHAR | Verification status        |

### 4.5 organizers

| Column              | Type    | Description         |
| ------------------- | ------- | ------------------- |
| id                  | UUID    | Primary key         |
| user_id             | UUID    | FK → users.id       |
| organization_name   | VARCHAR | Organization name   |
| verification_status | VARCHAR | Verification status |

## 5. Hackathon Management

### 5.1 hackathons

| Column                | Type      | Description               |
| --------------------- | --------- | ------------------------- |
| id                    | UUID      | Primary key               |
| organizer_id          | UUID      | FK → organizers.id        |
| title                 | VARCHAR   | Hackathon title           |
| description           | TEXT      | Description               |
| domain                | VARCHAR   | Hackathon domain          |
| venue                 | VARCHAR   | Event venue               |
| mode                  | VARCHAR   | ONLINE / OFFLINE / HYBRID |
| registration_start    | TIMESTAMP | Registration opening      |
| registration_deadline | TIMESTAMP | Registration closing      |
| event_start           | TIMESTAMP | Event start               |
| event_end             | TIMESTAMP | Event end                 |
| min_team_size         | INTEGER   | Minimum team size         |
| max_team_size         | INTEGER   | Maximum team size         |
| registration_fee      | DECIMAL   | Fee per team              |
| eligibility           | TEXT      | Eligibility conditions    |
| status                | VARCHAR   | Event status              |
| created_at            | TIMESTAMP | Creation time             |

### 5.2 hackathon_rounds

| Column       | Type      | Description        |
| ------------ | --------- | ------------------ |
| id           | UUID      | Primary key        |
| hackathon_id | UUID      | FK → hackathons.id |
| round_name   | VARCHAR   | Round name         |
| round_number | INTEGER   | Round sequence     |
| description  | TEXT      | Round description  |
| start_date   | TIMESTAMP | Start time         |
| end_date     | TIMESTAMP | End time           |
| status       | VARCHAR   | Round status       |

## 6. Team and Registration Management

### 6.1 teams

| Column         | Type      | Description        |
| -------------- | --------- | ------------------ |
| id             | UUID      | Primary key        |
| hackathon_id   | UUID      | FK → hackathons.id |
| team_name      | VARCHAR   | Team name          |
| team_leader_id | UUID      | FK → students.id   |
| created_at     | TIMESTAMP | Creation time      |

### 6.2 team_members

| Column            | Type    | Description       |
| ----------------- | ------- | ----------------- |
| id                | UUID    | Primary key       |
| team_id           | UUID    | FK → teams.id     |
| student_id        | UUID    | FK → students.id  |
| member_role       | VARCHAR | LEADER / MEMBER   |
| membership_status | VARCHAR | Membership status |

### 6.3 team_invitations

| Column     | Type      | Description                   |
| ---------- | --------- | ----------------------------- |
| id         | UUID      | Primary key                   |
| team_id    | UUID      | FK → teams.id                 |
| student_id | UUID      | FK → students.id              |
| invited_by | UUID      | FK → users.id                 |
| status     | VARCHAR   | PENDING / ACCEPTED / REJECTED |
| created_at | TIMESTAMP | Invitation time               |

### 6.4 registrations

| Column              | Type      | Description         |
| ------------------- | --------- | ------------------- |
| id                  | UUID      | Primary key         |
| team_id             | UUID      | FK → teams.id       |
| registration_status | VARCHAR   | Registration status |
| approval_status     | VARCHAR   | Approval status     |
| registered_at       | TIMESTAMP | Registration time   |

A team must not have duplicate registrations for the same hackathon.

## 7. Payment Management

### 7.1 payments

| Column              | Type      | Description           |
| ------------------- | --------- | --------------------- |
| id                  | UUID      | Primary key           |
| registration_id     | UUID      | FK → registrations.id |
| amount              | DECIMAL   | Payment amount        |
| currency            | VARCHAR   | Currency              |
| payment_provider    | VARCHAR   | Payment gateway       |
| provider_order_id   | VARCHAR   | Gateway order ID      |
| provider_payment_id | VARCHAR   | Gateway payment ID    |
| payment_status      | VARCHAR   | Payment status        |
| verified_at         | TIMESTAMP | Verification time     |

### 7.2 payment_transactions

| Column              | Type      | Description             |
| ------------------- | --------- | ----------------------- |
| id                  | UUID      | Primary key             |
| payment_id          | UUID      | FK → payments.id        |
| provider_event_id   | VARCHAR   | Unique webhook event ID |
| transaction_type    | VARCHAR   | Transaction type        |
| verification_status | VARCHAR   | Verification status     |
| created_at          | TIMESTAMP | Transaction time        |

Payment amounts must be calculated and verified by the backend.

Webhook event IDs must be unique to prevent duplicate processing.

## 8. Individual QR Tickets and Attendance

### 8.1 tickets

| Column          | Type      | Description           |
| --------------- | --------- | --------------------- |
| id              | UUID      | Primary key           |
| registration_id | UUID      | FK → registrations.id |
| student_id      | UUID      | FK → students.id      |
| qr_token_hash   | VARCHAR   | Secure token hash     |
| ticket_status   | VARCHAR   | Ticket status         |
| issued_at       | TIMESTAMP | Issue time            |
| used_at         | TIMESTAMP | Usage time            |

Every team member must receive a separate ticket.

### 8.2 attendance_checkpoints

| Column          | Type      | Description        |
| --------------- | --------- | ------------------ |
| id              | UUID      | Primary key        |
| hackathon_id    | UUID      | FK → hackathons.id |
| checkpoint_name | VARCHAR   | Checkpoint name    |
| checkpoint_type | VARCHAR   | Checkpoint type    |
| active_from     | TIMESTAMP | Activation time    |
| active_until    | TIMESTAMP | Expiration time    |
| status          | VARCHAR   | Checkpoint status  |

### 8.3 attendance_records

| Column              | Type      | Description                    |
| ------------------- | --------- | ------------------------------ |
| id                  | UUID      | Primary key                    |
| ticket_id           | UUID      | FK → tickets.id                |
| checkpoint_id       | UUID      | FK → attendance_checkpoints.id |
| attendance_type     | VARCHAR   | CHECK_IN / CHECK_OUT           |
| scanned_at          | TIMESTAMP | Scan time                      |
| verification_status | VARCHAR   | Verification status            |
| verified_by         | UUID      | FK → users.id                  |

Attendance must be associated with an individual participant, not just a team.

## 9. Project Submission

### 9.1 submissions

| Column            | Type      | Description              |
| ----------------- | --------- | ------------------------ |
| id                | UUID      | Primary key              |
| team_id           | UUID      | FK → teams.id            |
| round_id          | UUID      | FK → hackathon_rounds.id |
| project_title     | VARCHAR   | Project title            |
| description       | TEXT      | Project description      |
| github_url        | VARCHAR   | GitHub repository        |
| demo_url          | VARCHAR   | Demo link                |
| submitted_at      | TIMESTAMP | Submission time          |
| submission_status | VARCHAR   | Submission status        |

### 9.2 submission_files

| Column        | Type    | Description          |
| ------------- | ------- | -------------------- |
| id            | UUID    | Primary key          |
| submission_id | UUID    | FK → submissions.id  |
| file_name     | VARCHAR | File name            |
| file_url      | VARCHAR | Stored file location |
| file_type     | VARCHAR | File type            |

## 10. Jury and Evaluation Management

### 10.1 jury_assignments

| Column            | Type    | Description              |
| ----------------- | ------- | ------------------------ |
| id                | UUID    | Primary key              |
| hackathon_id      | UUID    | FK → hackathons.id       |
| round_id          | UUID    | FK → hackathon_rounds.id |
| jury_user_id      | UUID    | FK → users.id            |
| team_id           | UUID    | FK → teams.id, nullable  |
| assignment_status | VARCHAR | Assignment status        |

A nullable team_id can represent an assignment covering all teams in a round, subject to authorization rules.

### 10.2 evaluation_frameworks

| Column             | Type    | Description              |
| ------------------ | ------- | ------------------------ |
| id                 | UUID    | Primary key              |
| hackathon_id       | UUID    | FK → hackathons.id       |
| round_id           | UUID    | FK → hackathon_rounds.id |
| framework_name     | VARCHAR | Framework name           |
| evaluation_method  | VARCHAR | Evaluation method        |
| aggregation_method | VARCHAR | AVERAGE / MEDIAN         |
| status             | VARCHAR | Framework status         |
| version            | INTEGER | Framework version        |

### 10.3 evaluation_criteria

| Column            | Type    | Description                   |
| ----------------- | ------- | ----------------------------- |
| id                | UUID    | Primary key                   |
| framework_id      | UUID    | FK → evaluation_frameworks.id |
| criterion_name    | VARCHAR | Criterion name                |
| description       | TEXT    | Instructions                  |
| max_marks         | DECIMAL | Maximum marks                 |
| weight_percentage | DECIMAL | Criterion weight              |
| display_order     | INTEGER | Display sequence              |

### 10.4 evaluations

| Column             | Type      | Description                   |
| ------------------ | --------- | ----------------------------- |
| id                 | UUID      | Primary key                   |
| jury_assignment_id | UUID      | FK → jury_assignments.id      |
| submission_id      | UUID      | FK → submissions.id           |
| framework_id       | UUID      | FK → evaluation_frameworks.id |
| total_score        | DECIMAL   | Calculated score              |
| feedback           | TEXT      | Jury feedback                 |
| evaluation_status  | VARCHAR   | Evaluation status             |
| submitted_at       | TIMESTAMP | Submission time               |

### 10.5 evaluation_scores

| Column        | Type    | Description                 |
| ------------- | ------- | --------------------------- |
| id            | UUID    | Primary key                 |
| evaluation_id | UUID    | FK → evaluations.id         |
| criterion_id  | UUID    | FK → evaluation_criteria.id |
| score         | DECIMAL | Awarded marks               |
| comments      | TEXT    | Criterion feedback          |

Evaluation framework versions must be preserved so existing evaluations are not silently changed when an organizer updates a framework.

## 11. Results and Awards

### 11.1 results

| Column               | Type      | Description              |
| -------------------- | --------- | ------------------------ |
| id                   | UUID      | Primary key              |
| hackathon_id         | UUID      | FK → hackathons.id       |
| team_id              | UUID      | FK → teams.id            |
| round_id             | UUID      | FK → hackathon_rounds.id |
| final_rank           | INTEGER   | Team rank                |
| final_score          | DECIMAL   | Final score              |
| qualification_status | VARCHAR   | Qualification status     |
| published_at         | TIMESTAMP | Publication time         |

### 11.2 awards

| Column            | Type    | Description        |
| ----------------- | ------- | ------------------ |
| id                | UUID    | Primary key        |
| hackathon_id      | UUID    | FK → hackathons.id |
| team_id           | UUID    | FK → teams.id      |
| award_name        | VARCHAR | Award title        |
| award_description | TEXT    | Award details      |

## 12. Notifications and Achievements

### 12.1 notifications

| Column            | Type      | Description          |
| ----------------- | --------- | -------------------- |
| id                | UUID      | Primary key          |
| user_id           | UUID      | FK → users.id        |
| title             | VARCHAR   | Notification title   |
| message           | TEXT      | Notification message |
| notification_type | VARCHAR   | Notification type    |
| is_read           | BOOLEAN   | Read status          |
| created_at        | TIMESTAMP | Creation time        |

### 12.2 achievements

| Column           | Type    | Description             |
| ---------------- | ------- | ----------------------- |
| id               | UUID    | Primary key             |
| achievement_name | VARCHAR | Achievement name        |
| description      | TEXT    | Achievement description |
| achievement_type | VARCHAR | Achievement type        |

### 12.3 student_achievements

| Column              | Type      | Description          |
| ------------------- | --------- | -------------------- |
| id                  | UUID      | Primary key          |
| student_id          | UUID      | FK → students.id     |
| achievement_id      | UUID      | FK → achievements.id |
| hackathon_id        | UUID      | FK → hackathons.id   |
| verification_status | VARCHAR   | Verification status  |
| issued_at           | TIMESTAMP | Issue time           |

## 13. Audit Logs

### 13.1 audit_logs

| Column      | Type      | Description      |
| ----------- | --------- | ---------------- |
| id          | UUID      | Primary key      |
| user_id     | UUID      | FK → users.id    |
| action      | VARCHAR   | Action performed |
| entity_type | VARCHAR   | Affected entity  |
| entity_id   | UUID      | Affected record  |
| old_value   | JSONB     | Previous data    |
| new_value   | JSONB     | Updated data     |
| created_at  | TIMESTAMP | Action time      |

## 14. Important Relationships

- One user can have one or more assigned roles.
- A college contains multiple departments.
- A college can have multiple students and representatives.
- An organizer can create multiple hackathons.
- A hackathon can contain multiple rounds and teams.
- A team contains multiple students.
- A team registers for a hackathon.
- A registration can have payment records and individual tickets.
- Each individual ticket belongs to one student.
- Attendance records reference individual tickets and checkpoints.
- Teams can submit projects for different rounds.
- Jury members receive assignments.
- Evaluation frameworks define multiple criteria.
- Evaluations contain individual criterion scores.
- Teams receive results and awards.
- Students can earn multiple achievements.

## 15. Database Constraints and Indexes

Implement the following constraints:

1. Unique email address in users.
2. Unique role names.
3. Unique college and student roll number combination.
4. Unique team and student membership.
5. Unique invitation where appropriate for a team and student.
6. One registration per team per hackathon.
7. Unique provider payment reference.
8. Unique webhook event ID.
9. Unique QR token hash.
10. Unique ticket, checkpoint and attendance type combination.
11. Unique evaluation for an assigned jury member and submission.
12. Unique criterion score per evaluation and criterion.
13. Foreign keys for all defined relationships.

Recommended indexes:

- users.email
- students.college_id
- hackathons.status
- hackathons.registration_deadline
- teams.hackathon_id
- registrations.registration_status
- payments.payment_status
- tickets.student_id
- attendance_records.scanned_at
- submissions.round_id
- evaluations.evaluation_status

## 16. Database Migration Rules

Use Flyway for all database schema changes.

Suggested migration files:

```text
db/migration/
├── V1__create_users_and_roles.sql
├── V2__create_colleges_and_students.sql
├── V3__create_hackathons_and_teams.sql
├── V4__create_payments_and_tickets.sql
├── V5__create_attendance_and_submissions.sql
└── V6__create_jury_and_evaluations.sql
```

Only the integration lead coordinates migration numbering and merging.

Members must not create conflicting migration version numbers.

All migrations must be tested before merging into the main branch.

## 17. Database Development Rules

1. Use UUID primary keys.
2. Use foreign keys wherever relationships exist.
3. Use appropriate database constraints.
4. Avoid unnecessary duplication of data.
5. Use transactions for multi-step payment and attendance operations.
6. Make webhook processing idempotent.
7. Never trust frontend-provided payment amounts.
8. Preserve historical evaluation framework versions.
9. Restrict database access through backend authorization.
10. Coordinate shared database changes with the integration lead.
