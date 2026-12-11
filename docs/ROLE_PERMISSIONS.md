# HackTrack – Role-Based Access and Permissions

## 1. Overview

HackTrack uses Role-Based Access Control (RBAC) to ensure that users can access only the features and data relevant to their responsibilities.

The platform supports six roles:

1. Student
2. Team Leader
3. Hackathon Organizer
4. College Representative
5. Jury Member
6. Platform Admin

A Team Leader is a student with additional team-management permissions, not a separate account role.

## 2. Student Permissions

Students can:

- Register and log in.
- Create and update their profiles.
- Select their college and department.
- View available hackathons.
- Search and filter hackathons.
- Create teams and invite other students.
- Accept or reject team invitations.
- Join eligible hackathons through a team.
- View registration and payment status.
- View their individual QR tickets.
- Scan their own QR ticket for attendance.
- Submit and update projects before deadlines.
- Track round-wise qualification and results.
- View notifications.
- Access their achievement passport.
- View their attendance and participation history.

Students cannot:

- Modify another student's profile.
- Access another student's private tickets.
- Mark their own attendance manually.
- Change payment verification status.
- Modify jury scores or published results.
- Access another college's private dashboard.

## 3. Team Leader Permissions

Team Leaders have all student permissions, plus:

- Create and manage their team.
- Invite eligible students.
- Remove team members when permitted by registration rules.
- Manage team registration.
- Initiate payment for the entire team.
- View team-level payment status.
- View individual member ticket status.
- Coordinate project submissions.
- View team progress and qualification status.

Team Leaders cannot:

- Use another member's QR ticket.
- Mark attendance for another member.
- Change payment verification results.
- Modify jury evaluations.
- Change published results.

**Important:** Payment is managed at the team level, but QR tickets and attendance are managed individually.

## 4. Hackathon Organizer Permissions

Organizers can:

- Create and update hackathon events.
- Configure event descriptions and problem statements.
- Set registration fees, deadlines and eligibility.
- Configure minimum and maximum team sizes.
- Publish and manage hackathons.
- View team registrations.
- Approve or reject registrations when applicable.
- View registered team members.
- Access individual QR tickets for event check-in operations.
- Create attendance checkpoints.
- Verify participant attendance through authorized scanning.
- Manage hackathon rounds.
- Update qualification statuses.
- View project submissions.
- Assign jury members.
- Create and customize evaluation frameworks.
- Configure criteria, weights and maximum marks.
- View evaluation progress.
- Review scores and feedback.
- Approve and publish results.
- View event analytics and reports.
- Send event-related notifications.

Organizers cannot:

- Access another organizer's private events without authorization.
- Modify student authentication credentials.
- Change verified payment records without an authorized correction process.
- Modify submitted jury evaluations without an audited administrative process.
- Access unrelated colleges' private data.

## 5. College Representative Permissions

College Representatives can:

- Register their institution for verification.
- Manage their authorized college profile.
- View students associated with their institution.
- Verify student-college associations.
- View registrations of their verified students.
- Track hackathon participation.
- View verified attendance.
- Track student progress and qualification.
- View finalist and winner information.
- Access college-level analytics.
- View department-wise performance.
- Download authorized participation and performance reports.

College Representatives cannot:

- Access students belonging to other colleges.
- Modify hackathon organizer settings.
- Change payment records.
- Generate or modify student attendance records.
- Modify jury scores or results.
- Access private student information beyond their authorized permissions.

## 6. Jury Member Permissions

Jury Members can:

- Log in to their jury dashboard.
- View assigned hackathons and rounds.
- View assigned teams and project submissions.
- Access organizer-configured evaluation frameworks.
- Score submissions using the configured criteria.
- Provide criterion-wise comments and feedback.
- Submit evaluations.
- View their own submitted evaluation history.

Jury Members cannot:

- Modify evaluation frameworks.
- Change evaluation criteria or weights.
- Evaluate unassigned teams.
- View or modify another jury member's private evaluation.
- Change registration or payment information.
- Publish final results unless separately authorized.

## 7. Platform Admin Permissions

Platform Admins can:

- Manage user accounts.
- Activate or deactivate accounts.
- Manage platform roles and permissions.
- Verify colleges and organizers.
- Review institution verification requests.
- Monitor hackathon activity.
- Handle reported platform issues.
- Review audit logs.
- Monitor suspicious activity.
- Manage platform-wide configuration.
- Access authorized administrative reports.

Administrative access must be audited. Admin permissions should not be used to silently alter payment, attendance or evaluation records.

## 8. Role Permission Matrix

| Feature                     | Student | Team Leader | Organizer  | College Rep | Jury     | Admin      |
| --------------------------- | ------- | ----------- | ---------- | ----------- | -------- | ---------- |
| Manage own profile          | Yes     | Yes         | Yes        | Yes         | Yes      | Yes        |
| View hackathons             | Yes     | Yes         | Yes        | Yes         | Assigned | Yes        |
| Create teams                | Yes     | Yes         | No         | No          | No       | Yes        |
| Manage team                 | No      | Yes         | No         | No          | No       | Yes        |
| Register team               | No      | Yes         | No         | No          | No       | Yes        |
| Initiate team payment       | No      | Yes         | No         | No          | No       | Yes        |
| View own QR ticket          | Yes     | Yes         | No         | No          | No       | Authorized |
| Manage event attendance     | No      | No          | Yes        | View only   | No       | Authorized |
| Create hackathons           | No      | No          | Yes        | No          | No       | Yes        |
| Manage rounds               | No      | No          | Yes        | No          | No       | Yes        |
| Submit projects             | Yes     | Yes         | No         | No          | No       | Authorized |
| Create evaluation framework | No      | No          | Yes        | No          | No       | Authorized |
| Submit jury scores          | No      | No          | No         | No          | Yes      | Authorized |
| Publish results             | No      | No          | Yes        | No          | No       | Authorized |
| View college analytics      | No      | No          | No         | Own college | No       | Yes        |
| View audit logs             | No      | No          | Authorized | No          | No       | Yes        |

## 9. Important Access Control Rules

### Authentication

- All protected APIs require a valid JWT access token.
- Unauthenticated requests must be rejected.
- Tokens must be validated by the backend.
- Passwords must be securely hashed.

### Resource Ownership

- Students can access only their own private records and authorized team resources.
- Team Leaders can manage only teams they lead.
- Organizers can manage only events they own or are assigned to manage.
- College Representatives can access only their verified institution's data.
- Jury Members can access only their assigned evaluations.

### Payment Security

- Only the backend can verify payment success.
- Payment status cannot be changed by frontend requests.
- Payment provider signatures and webhooks must be validated.

### QR and Attendance Security

- Each student receives an individual QR ticket.
- The backend compares the authenticated student ID with the ticket owner.
- Another student's QR ticket must be rejected.
- Duplicate scans must be handled safely.
- Attendance actions must be recorded in audit logs.

### Evaluation Security

- Organizers configure evaluation frameworks.
- Jury Members can submit scores only for assigned teams.
- Submitted evaluations must be locked or version-controlled.
- Changes to scores must be traceable.
- Only authorized users can publish results.

### College Data Security

- College Representatives must be associated with a verified institution.
- Every college dashboard query must be restricted to that representative's college.
- Students' private data must not be exposed to unrelated institutions.

## 10. Backend Implementation Guidelines

- Use Spring Security for authentication and authorization.
- Use JWT for stateless authentication.
- Define roles as authorities.
- Apply role checks at API endpoints and service methods.
- Validate resource ownership in the backend.
- Never rely only on hiding frontend buttons.
- Return HTTP 401 for unauthenticated requests.
- Return HTTP 403 for authenticated users without permission.
- Maintain audit logs for sensitive operations.
- Test every role against both allowed and denied operations.

## 11. Access Control Principle

**Every user should access only the data and operations necessary for their role.**

HackTrack must enforce permissions on the backend, even if a user manually changes a URL, API request or frontend interface.
