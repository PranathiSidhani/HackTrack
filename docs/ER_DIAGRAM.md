# HackTrack – Entity Relationship Diagram (ER Diagram)

## 1. Overview

This ER diagram represents the logical relationships between the main entities in the HackTrack PostgreSQL database.

It covers:

- Authentication and user management.
- Colleges and students.
- Hackathons and teams.
- Registration and payments.
- Individual QR tickets and attendance.
- Project submissions.
- Jury assignments and evaluations.
- Results and achievements.

## 2. Complete ER Diagram

The following Mermaid ER diagram represents the database structure.

```mermaid
erDiagram
    USERS ||--o{ USER_ROLES : assigned
    ROLES ||--o{ USER_ROLES : contains

    USERS ||--o| STUDENTS : has
    USERS ||--o| ORGANIZERS : has
    USERS ||--o| COLLEGE_REPRESENTATIVES : has

    COLLEGES ||--o{ DEPARTMENTS : contains
    COLLEGES ||--o{ STUDENTS : enrolls
    COLLEGES ||--o{ COLLEGE_REPRESENTATIVES : managed_by
    DEPARTMENTS ||--o{ STUDENTS : belongs_to

    ORGANIZERS ||--o{ HACKATHONS : creates
    HACKATHONS ||--o{ HACKATHON_ROUNDS : contains
    HACKATHONS ||--o{ TEAMS : receives

    TEAMS ||--o{ TEAM_MEMBERS : contains
    STUDENTS ||--o{ TEAM_MEMBERS : joins
    TEAMS ||--o{ TEAM_INVITATIONS : sends
    STUDENTS ||--o{ TEAM_INVITATIONS : receives

    TEAMS ||--o| REGISTRATIONS : registers
    REGISTRATIONS ||--o{ PAYMENTS : has
    PAYMENTS ||--o{ PAYMENT_TRANSACTIONS : records

    REGISTRATIONS ||--o{ TICKETS : generates
    STUDENTS ||--o{ TICKETS : owns
    TICKETS ||--o{ ATTENDANCE_RECORDS : records
    ATTENDANCE_CHECKPOINTS ||--o{ ATTENDANCE_RECORDS : tracks

    TEAMS ||--o{ SUBMISSIONS : submits
    HACKATHON_ROUNDS ||--o{ SUBMISSIONS : receives
    SUBMISSIONS ||--o{ SUBMISSION_FILES : contains

    HACKATHONS ||--o{ JURY_ASSIGNMENTS : has
    USERS ||--o{ JURY_ASSIGNMENTS : assigned
    HACKATHON_ROUNDS ||--o{ JURY_ASSIGNMENTS : covers
    TEAMS o|--o{ JURY_ASSIGNMENTS : assigned_to

    HACKATHONS ||--o{ EVALUATION_FRAMEWORKS : defines
    HACKATHON_ROUNDS o|--o{ EVALUATION_FRAMEWORKS : configures
    EVALUATION_FRAMEWORKS ||--o{ EVALUATION_CRITERIA : defines

    JURY_ASSIGNMENTS ||--o{ EVALUATIONS : produces
    SUBMISSIONS ||--o{ EVALUATIONS : receives
    EVALUATION_FRAMEWORKS ||--o{ EVALUATIONS : governs
    EVALUATIONS ||--o{ EVALUATION_SCORES : contains
    EVALUATION_CRITERIA ||--o{ EVALUATION_SCORES : scored_on

    TEAMS ||--o{ RESULTS : receives
    HACKATHONS ||--o{ RESULTS : publishes
    HACKATHON_ROUNDS o|--o{ RESULTS : records

    HACKATHONS ||--o{ AWARDS : provides
    TEAMS ||--o{ AWARDS : receives

    USERS ||--o{ NOTIFICATIONS : receives
    USERS ||--o{ AUDIT_LOGS : performs

    STUDENTS ||--o{ STUDENT_ACHIEVEMENTS : earns
    ACHIEVEMENTS ||--o{ STUDENT_ACHIEVEMENTS : awarded
    HACKATHONS o|--o{ STUDENT_ACHIEVEMENTS : associated_with
```

## 3. Relationship Explanation

### Authentication

- A user can have multiple roles.
- A user can have a student, organizer or college representative profile.

### College Management

- One college can contain multiple departments.
- One college can have multiple students and representatives.
- Each student belongs to a college and department.

### Hackathon Management

- One organizer can create multiple hackathons.
- One hackathon can contain multiple rounds.
- One hackathon can receive multiple teams.

### Team Management

- A team can contain multiple students.
- Students can participate in multiple teams across different hackathons.
- Teams can send invitations to students.
- Each team has a registration record for its hackathon.

### Payment and Tickets

- A registration can have multiple payment records or attempts.
- A payment can have multiple transaction records.
- A registration generates individual tickets for its team members.
- Each ticket belongs to one student.

### Attendance

- A ticket can have attendance records.
- Each attendance record references a checkpoint.
- Attendance is maintained individually for each participant.

### Project Submission

- A team can submit projects for multiple rounds.
- Each submission can contain multiple files.

### Jury and Evaluation

- A hackathon can have multiple jury assignments.
- Jury members can receive multiple assignments.
- Organizers configure evaluation frameworks.
- Frameworks define multiple criteria.
- Jury evaluations contain individual criterion scores.

### Results and Achievements

- Teams receive round-wise results.
- Teams can receive multiple awards.
- Students earn achievements through hackathon participation and performance.

## 4. Database Design Rules

1. All relationships must use valid foreign keys.
2. Primary keys should use UUID.
3. Avoid duplicate team memberships and registrations.
4. Every participant must have an individual ticket.
5. Attendance must reference the individual ticket.
6. Evaluation scores must reference valid framework criteria.
7. Preserve evaluation framework versions.
8. Enforce resource ownership and role permissions in the backend.
9. Coordinate changes to relationships with the integration lead.

## 5. Reference

Refer to `DATABASE_SCHEMA.md` for the complete table definitions, columns, data types, constraints and indexes.

This ER diagram represents the logical design. Physical database implementation may refine optional relationships and cardinalities while preserving the agreed business rules.
