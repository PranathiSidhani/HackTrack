# HackTrack

### One Platform. Every Hackathon. Verified Participation. Transparent Performance.

HackTrack is a centralized inter-college hackathon management and tracking platform designed to connect students, hackathon organizers, educational institutions and jury members.

It simplifies hackathon discovery, team registration, payments, individual QR-based attendance verification, project submissions, customizable jury evaluations and performance tracking.

## Problem Statement

Hackathon participation information is often scattered across different platforms. Colleges struggle to track whether their students have registered, attended, participated, qualified or won.

Organizers also face difficulties managing registrations, payments, attendance, evaluations and results efficiently.

HackTrack addresses these challenges through one integrated platform.

## Key Features

- **Role-Based Authentication:** Separate access for students, team leaders, organizers, college representatives, jury members and administrators.
- **Hackathon Discovery:** Explore, publish and manage hackathons.
- **Team Management:** Create teams, invite members and manage registrations.
- **Team-Based Payments:** Allow the team leader to pay the registration fee for the entire team.
- **Individual QR Tickets:** Generate a unique QR ticket for every registered participant.
- **Identity-Verified Attendance:** Validate each ticket against the authenticated student's identity.
- **Project Submissions:** Submit project details, GitHub links, demos and supporting files.
- **Customizable Evaluation:** Allow organizers to configure evaluation criteria, weights and scoring methods for each round.
- **Round-Wise Tracking:** Track registrations, qualifications, finalists and winners.
- **College Dashboard:** Enable institutions to monitor their verified students' hackathon participation and performance.
- **Achievement Passport:** Maintain a verified record of student participation and achievements.
- **Analytics and Reports:** Provide participation, attendance and performance insights.

## User Roles

| Role                   | Responsibility                                          |
| ---------------------- | ------------------------------------------------------- |
| Student                | Explore hackathons, join teams and track achievements   |
| Team Leader            | Manage team registration and team-level payment         |
| Organizer              | Manage events, attendance, jury and results             |
| College Representative | Monitor verified students and institutional performance |
| Jury Member            | Evaluate assigned project submissions                   |
| Platform Admin         | Manage platform-wide administration and verification    |

## Technology Stack

| Layer             | Technologies               |
| ----------------- | -------------------------- |
| Frontend          | React, TypeScript, Vite    |
| Styling           | Tailwind CSS               |
| Routing           | React Router               |
| API Requests      | Axios                      |
| Server State      | TanStack Query             |
| Backend           | Java 21, Spring Boot 3.x   |
| Security          | Spring Security, JWT       |
| Database          | PostgreSQL                 |
| ORM               | Spring Data JPA, Hibernate |
| Payments          | Razorpay                   |
| QR Generation     | ZXing                      |
| QR Scanning       | html5-qrcode               |
| Charts            | Recharts                   |
| API Documentation | Swagger / OpenAPI          |
| Testing           | Postman, JUnit 5           |
| Version Control   | Git, GitHub                |

## Project Structure

```text
HackTrack/
│
├── frontend/                 # React + TypeScript application
│
├── backend/                  # Spring Boot REST API
│
├── database/
│   ├── migrations/           # Database migration scripts
│   └── seeds/                # Demo and initial data
│
├── docs/
│   ├── REQUIREMENTS.md
│   ├── FEATURE_PRIORITIES.md
│   ├── DESIGN_SYSTEM.md
│   ├── SYSTEM_ARCHITECTURE.md
│   ├── DATABASE_SCHEMA.md
│   ├── ER_DIAGRAM.md
│   ├── API_CONTRACTS.md
│   ├── ROLE_PERMISSIONS.md
│   └── GIT_WORKFLOW.md
│
├── .gitignore
└── README.md
```

## Design System

HackTrack follows a Dark Navy and Electric Blue visual identity.

- Supports both light and dark modes.
- Uses Inter typography.
- Uses Lucide icons.
- Provides shared and reusable UI components.
- Supports responsive, role-based dashboards.

## Security and Verification

- JWT-based authentication.
- Backend-enforced role-based authorization.
- College-specific data access restrictions.
- Server-side payment verification.
- Individual QR ticket identity validation.
- Duplicate attendance prevention.
- Versioned evaluation frameworks.
- Audit logs for sensitive operations.

## Team Collaboration

The project uses GitHub branches to support parallel development.

| Branch                      | Module                                |
| --------------------------- | ------------------------------------- |
| `main`                      | Integrated project                    |
| `member-1-auth-college`     | Authentication and college management |
| `member-2-hackathons-teams` | Hackathons, teams and registrations   |
| `member-3-payment-qr`       | Payments and QR tickets               |
| `member-4-attendance-jury`  | Attendance, submissions and jury      |

All changes must be submitted through Pull Requests and reviewed before merging into `main`.

Refer to [Git Workflow](docs/GIT_WORKFLOW.md) for collaboration instructions.

## Project Status

**Development setup and documentation phase.**

The repository structure, requirements, design system, architecture, database design, API contracts, permissions and Git workflow are being prepared before parallel module development.

## Future Scope

- Inter-college innovation leaderboard.
- Advanced fraud detection.
- Real-time notifications.
- Advanced analytics.
- Public student achievement portfolios.
- Cloud-based file storage.
- Mobile application integration.

## License

This project is currently under development. License details can be added when the project is ready for public release.
