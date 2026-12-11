# HackTrack – Project Requirements

## 1. Project Overview

**Project Name:** HackTrack

**Tagline:** One Platform. Every Hackathon. Verified Participation. Transparent Performance.

**Description:**

HackTrack is a centralized inter-college hackathon management, verification and performance-tracking platform. It connects students, hackathon organizers, jury members and educational institutions through a common platform.

It enables students to discover and participate in hackathons, organizers to manage events and evaluate teams, and colleges to track their students' verified participation, progress and achievements.

## 2. Problem Statement

Colleges often lack a centralized system to monitor students participating in external hackathons.

Information about registrations, attendance, project submissions, qualifications, results and achievements is scattered across different platforms.

This makes it difficult for institutions to verify actual participation and measure student performance.

HackTrack addresses this problem through centralized management, identity-verified attendance and institution-specific dashboards.

## 3. User Roles

### 3.1 Student

- Create and manage a personal profile.
- Select college and department.
- Discover and register for hackathons.
- Create teams and invite members.
- Complete team registration and payment.
- Access an individual QR ticket.
- Scan their own QR ticket for attendance.
- Submit projects and track qualification.
- View evaluations, results and achievements.

### 3.2 Hackathon Organizer

- Create, update and publish hackathons.
- Configure eligibility, deadlines, fees and team size.
- Manage registrations and teams.
- View individual participant QR tickets.
- Monitor attendance.
- Create rounds and update qualification status.
- Manage project submissions and jury assignments.
- Configure evaluation criteria and scoring frameworks.
- Publish results and generate reports.

### 3.3 College Representative

- Register and manage the institution's profile.
- Verify associated students.
- Access the institution dashboard.
- Track verified student registrations and attendance.
- Monitor qualifications, finalists and winners.
- View department-wise and hackathon-wise performance.

### 3.4 Jury Member

- View assigned hackathons, rounds and teams.
- Access assigned project submissions.
- Evaluate projects using organizer-defined criteria.
- Provide marks and feedback.
- Submit evaluations.

### 3.5 Platform Administrator

- Manage users and roles.
- Verify colleges and organizers.
- Monitor platform activity.
- Manage platform-level issues and access.

## 4. Functional Requirements

### 4.1 Authentication and User Management

- User registration and login.
- Role-based access control.
- Secure authentication using JWT.
- Profile management.

### 4.2 Hackathon Management

- Create, edit and publish hackathons.
- Display upcoming, ongoing and completed events.
- Search and filter hackathons.
- Configure eligibility, dates, fees and team limits.

### 4.3 College Management

- College registration and verification.
- College representative accounts.
- Department management.
- Student-college association and verification.
- Institution-specific dashboards.

### 4.4 Team and Registration Management

- Create and manage teams.
- Invite and remove team members.
- Accept or reject invitations.
- Validate team-size requirements.
- Register teams for hackathons.
- Track registration status.

### 4.5 Payment Management

- Team leader initiates payment for the entire team.
- Integrate Razorpay payment gateway.
- Verify payment on the backend.
- Maintain payment transaction records.
- Generate tickets only after successful payment verification.

### 4.6 Individual QR Ticket System

- Generate a unique QR ticket for every registered team member.
- Display individual tickets through the organizer dashboard.
- Allow participants to scan only their own tickets using their authenticated accounts.
- Reject identity mismatches and duplicate check-ins.
- Maintain attendance records.

### 4.7 Attendance Management

- QR-based check-in and check-out.
- Organizer attendance dashboard.
- Individual attendance history.
- Checkpoint-based attendance records.

### 4.8 Project Submission

- Submit project title and description.
- Add GitHub and demonstration links.
- Upload supporting documents.
- Track submission deadlines and status.

### 4.9 Round and Qualification Tracking

- Create multiple hackathon rounds.
- Update team qualification status.
- Track shortlisted teams, finalists and winners.
- Display progress to participants.

### 4.10 Jury and Evaluation

- Assign jury members to rounds or teams.
- Allow organizers to create customizable evaluation frameworks.
- Configure criteria, weights, maximum marks and descriptions.
- Support weighted, equal-weight and rubric-based evaluation.
- Allow jury members to score projects and provide feedback.
- Calculate evaluation totals automatically.
- Maintain evaluation records and framework versions.
- Require organizer approval before publishing results.

### 4.11 Notifications

- Registration updates.
- Payment and ticket notifications.
- Attendance confirmation.
- Submission deadlines.
- Qualification and result updates.
- Jury assignment notifications.
- College-level student activity notifications.

### 4.12 College Dashboard

- Total registered students.
- Verified hackathon attendance.
- Participating teams.
- Shortlisted and finalist students.
- Winning students and awards.
- Department-wise and event-wise performance.

### 4.13 Student Achievement Passport

- Record hackathon participation.
- Display verified attendance.
- Store projects, qualifications and awards.
- Maintain student achievements.
- Support student-controlled sharing.

### 4.14 Reports and Analytics

- Attendance reports.
- Registration reports.
- Performance reports.
- Jury evaluation reports.
- Student achievement reports.

### 4.15 Audit Trail

- Maintain important platform activity.
- Record attendance verification actions.
- Track evaluation changes.
- Record important organizer and administrator actions.

## 5. Non-Functional Requirements

- Security: Protect user data and restrict unauthorized access.
- Performance: Provide responsive dashboards and efficient API operations.
- Reliability: Prevent duplicate payments, tickets and attendance records.
- Scalability: Support multiple institutions and hackathons.
- Maintainability: Use modular frontend and backend structures.
- Usability: Provide a consistent and responsive interface.
- Data integrity: Maintain valid relationships between users, teams, registrations and events.

## 6. MVP Scope

The first working version will prioritize:

1. Authentication and role-based access.
2. Student and college profiles.
3. Hackathon creation and discovery.
4. Team creation and registration.
5. Team-level payment flow.
6. Individual QR ticket generation.
7. Identity-verified attendance.
8. Organizer dashboard.
9. College dashboard.
10. Customizable jury evaluation.
11. Round-wise qualification and results.

## 7. Future Enhancements

- Inter-college innovation leaderboard.
- Advanced analytics.
- Public student achievement portfolios.
- Advanced fraud detection.
- Real-time dashboard updates.
- Advanced reporting and audit tools.
- Mobile application.

## 8. Core Platform Principle

HackTrack must maintain a clear distinction between team-level and individual-level operations:

- Payment is completed once by the team leader for the team.
- Every participant receives a separate QR ticket.
- Every participant must authenticate and scan their own ticket.
- Attendance must be recorded against the individual participant.
- Colleges must only access authorized data belonging to their own institution.
