# HackTrack – UI/UX Design System

## 1. Brand Identity

**Product Name:** HackTrack

**Tagline:** One Platform. Every Hackathon. Verified Participation. Transparent Performance.

**Theme:** Dark Navy & Electric Blue

**Display Modes:** Light Mode and Dark Mode

**Typography:** Inter

**Icons:** Lucide React

**Frontend:** React + TypeScript + Tailwind CSS

## 2. Design Philosophy

HackTrack should have a modern, professional, clean and technology-focused interface.

The design should:

- Maintain visual consistency across all user roles.
- Make dashboards easy to understand.
- Use clear visual hierarchy.
- Provide accessible color contrast.
- Support desktop, tablet and mobile screens.
- Avoid unnecessary visual clutter.
- Use consistent spacing, typography and components.

## 3. Color Palette

### 3.1 Dark Mode

| Token          | Color   | Usage                  |
| -------------- | ------- | ---------------------- |
| Background     | #0B1224 | Main page background   |
| Sidebar        | #080F1F | Navigation sidebar     |
| Surface        | #111C33 | Cards and panels       |
| Primary Blue   | #2563EB | Primary actions        |
| Accent Cyan    | #38BDF8 | Highlights and accents |
| Primary Text   | #E2E8F0 | Main text              |
| Secondary Text | #94A3B8 | Supporting text        |
| Border         | #26344D | Dividers and borders   |
| Success        | #22C55E | Successful status      |
| Warning        | #F59E0B | Warning status         |
| Error          | #EF4444 | Error status           |

### 3.2 Light Mode

| Token          | Color   | Usage                  |
| -------------- | ------- | ---------------------- |
| Background     | #F8FAFC | Main page background   |
| Sidebar        | #FFFFFF | Navigation sidebar     |
| Surface        | #FFFFFF | Cards and panels       |
| Primary Blue   | #2563EB | Primary actions        |
| Accent Cyan    | #0284C7 | Highlights and accents |
| Primary Text   | #0F172A | Main text              |
| Secondary Text | #64748B | Supporting text        |
| Border         | #E2E8F0 | Dividers and borders   |
| Success        | #16A34A | Successful status      |
| Warning        | #D97706 | Warning status         |
| Error          | #DC2626 | Error status           |

## 4. Typography

Use Inter throughout the application.

| Element         | Font Size |
| --------------- | --------- |
| Page Heading    | 24–30px   |
| Section Heading | 18–20px   |
| Card Heading    | 15–16px   |
| Body Text       | 14–16px   |
| Labels          | 12–13px   |

Use consistent font weights:

- Regular: 400
- Medium: 500
- Semibold: 600
- Bold: 700

## 5. Layout Standards

| Element       | Standard            |
| ------------- | ------------------- |
| Sidebar Width | Approximately 250px |
| Navbar Height | Approximately 68px  |
| Page Padding  | 24–32px             |
| Card Radius   | 12px                |
| Button Radius | 8px                 |
| Input Radius  | 8px                 |
| Modal Radius  | 16px                |

Use consistent spacing and alignment throughout the application.

## 6. Shared Components

All members must reuse shared components instead of creating separate versions.

### Layout Components

- Sidebar
- Navbar
- DashboardLayout
- PageHeader

### Common UI Components

- StatCard
- DataTable
- SearchBar
- FilterDropdown
- StatusBadge
- PrimaryButton
- SecondaryButton
- Modal
- LoadingSpinner
- EmptyState
- NotificationPanel

### Shared Behavior

- Consistent hover and focus states.
- Consistent loading and error states.
- Consistent form validation.
- Responsive navigation.
- Reusable table and card layouts.

## 7. Role-Based Dashboard Design

All dashboards must use the same design language and shared components.

### Student Dashboard

- Upcoming hackathons.
- Team registrations.
- Individual QR tickets.
- Attendance history.
- Project submissions.
- Qualification and results.
- Achievement passport.

### Organizer Dashboard

- Created hackathons.
- Registration statistics.
- Team and participant management.
- QR ticket management.
- Attendance monitoring.
- Round management.
- Jury and evaluation management.
- Results and reports.

### College Dashboard

- Total verified students.
- Student registrations.
- Verified attendance.
- Shortlisted students.
- Finalists and winners.
- Department-wise performance.

### Jury Dashboard

- Assigned hackathons.
- Assigned rounds and teams.
- Project submissions.
- Evaluation criteria.
- Scoring and feedback.

### Admin Dashboard

- Platform statistics.
- User management.
- College verification.
- Organizer verification.
- Platform monitoring.

## 8. Light and Dark Mode

Both themes must be supported across the entire application.

Requirements:

- Add a theme toggle in the navbar.
- Use system preference on the first visit.
- Remember the user's manual theme preference.
- Apply theme changes consistently across all pages.
- Avoid hardcoded page-specific colors.
- Use shared theme variables or Tailwind theme tokens.

## 9. Frontend Folder Structure

```text
frontend/src/
├── assets/
├── components/
│   ├── common/
│   └── layout/
├── pages/
│   ├── auth/
│   ├── student/
│   ├── organizer/
│   ├── college/
│   ├── jury/
│   └── admin/
├── services/
├── context/
├── hooks/
├── routes/
├── styles/
│   ├── themes.css
│   └── global.css
├── App.tsx
└── main.tsx
```

## 10. Frontend Development Rules

1. Use React and TypeScript.
2. Use Tailwind CSS for styling.
3. Use React Router for navigation.
4. Use Axios for API communication.
5. Use TanStack Query for server state.
6. Use React Hook Form and Zod for forms and validation.
7. Use Lucide React for icons.
8. Reuse shared layout and UI components.
9. Do not create separate frontend applications for individual members.
10. Do not introduce new global colors or typography without team agreement.
11. Keep responsive behavior consistent.
12. Test both light and dark modes before submitting a pull request.

## 11. Design Consistency Rule

Every module must look like part of the same HackTrack platform.

Members may design their assigned pages independently, but shared navigation, buttons, cards, tables, colors, typography and spacing must remain consistent.

Any change to the shared design system must be discussed with the integration lead before implementation.
