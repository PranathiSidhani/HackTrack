# HackTrack – Git and GitHub Collaboration Workflow

## 1. Repository Information

**GitHub Repository:** https://github.com/PranathiSidhani/HackTrack

HackTrack uses Git and GitHub for version control, collaboration and integration.

All four members work on the same repository using separate development branches. The integration lead coordinates the main branch and ensures that all modules work together.

## 2. Branch Structure and Module Ownership

The project uses one main branch and four dedicated development branches.

| Branch                      | Responsibility                                                                                                              |
| --------------------------- | --------------------------------------------------------------------------------------------------------------------------- |
| `main`                      | Stable, integrated project code                                                                                             |
| `member-1-auth-college`     | Authentication, users, roles, colleges and students                                                                         |
| `member-2-hackathons-teams` | Hackathons, rounds, teams, invitations, registrations and project submissions                                               |
| `member-3-payment-qr`       | Payment orders, Razorpay verification, webhooks, payment transactions and individual QR tickets                             |
| `member-4-attendance-jury`  | Attendance verification, check-in/check-out, jury assignments, evaluation frameworks, evaluation scores, results and awards |

### Member 1 – Authentication and College Management

Responsible for:

- User registration and login.
- Authentication and authorization.
- User profiles and role management.
- Role-based access control.
- College registration and management.
- College verification.
- Student profiles.
- Student-college association and verification.

**Branch:** `member-1-auth-college`

### Member 2 – Hackathons, Teams and Submissions

Responsible for:

- Hackathon creation and management.
- Hackathon discovery and filtering.
- Hackathon rounds.
- Team creation and management.
- Team member management.
- Team invitations and acceptance.
- Team registration for hackathons.
- Project submission management.
- Submission descriptions, documents, GitHub links and demo links.
- Submission updates and retrieval.

**Branch:** `member-2-hackathons-teams`

### Member 3 – Payments and QR Tickets

Responsible for:

- Payment order creation.
- Razorpay integration.
- Payment verification.
- Payment webhook handling.
- Payment transaction records.
- Payment status management.
- Individual QR ticket generation for every registered team member.
- QR ticket verification support.
- Ticket regeneration and security.

**Branch:** `member-3-payment-qr`

### Member 4 – Attendance, Jury and Results

Responsible for:

- QR-based attendance verification.
- Student check-in and check-out.
- Attendance records.
- Attendance checkpoints.
- Jury member assignments.
- Custom evaluation framework implementation.
- Evaluation criteria and weightage.
- Jury evaluation and scoring.
- Evaluation result aggregation.
- Hackathon results and awards.
- Result publication.

**Branch:** `member-4-attendance-jury`

### Integration Lead – Project Coordinator

The integration lead is responsible for:

- Managing the main branch.
- Reviewing and merging Pull Requests.
- Coordinating database migration numbering.
- Maintaining API contract consistency.
- Resolving integration conflicts.
- Testing integrated modules.
- Coordinating shared backend and frontend components.
- Maintaining project-wide consistency.

Shared modules coordinated by the integration lead:

- Notifications.
- Analytics.
- Achievements and student achievement passport.
- Inter-college leaderboard.
- Reports.
- Audit logs.

**Important:** Every member owns their assigned module, but shared components and integration decisions must be coordinated with the integration lead.

## 3. Initial Setup

Each member must:

1. Install Git.
2. Install Visual Studio Code.
3. Accept the GitHub repository collaboration invitation.
4. Clone the repository.
5. Open the project folder in VS Code.

Clone command:

```powershell
git clone https://github.com/PranathiSidhani/HackTrack.git
```

Open the project:

```powershell
cd HackTrack
code .
```

## 4. Fetch All Remote Branches

Before starting work, run:

```powershell
git fetch origin
```

This downloads the latest remote branch information.

Check available branches:

```powershell
git branch -a
```

## 5. Switch to Your Assigned Branch

Each member must switch to their own development branch.

**Member 1:**

```powershell
git switch -c member-1-auth-college origin/member-1-auth-college
```

**Member 2:**

```powershell
git switch -c member-2-hackathons-teams origin/member-2-hackathons-teams
```

**Member 3:**

```powershell
git switch -c member-3-payment-qr origin/member-3-payment-qr
```

**Member 4:**

```powershell
git switch -c member-4-attendance-jury origin/member-4-attendance-jury
```

Run this to confirm your current branch:

```powershell
git branch
```

The branch marked with `*` is your current branch.

If you have already created your local branch, use:

```powershell
git switch branch-name
```

Do not create the same local branch again.

## 6. Before Starting Daily Work

Always fetch the latest remote updates:

```powershell
git fetch origin
```

Update your local main branch:

```powershell
git switch main
git pull --ff-only origin main
```

Switch back to your assigned branch:

```powershell
git switch your-branch-name
```

Merge the latest integrated code from main:

```powershell
git merge main
```

Resolve any merge conflicts before continuing.

**Important:** Never merge your unfinished work directly into main. Only bring changes from main into your development branch.

## 7. Working on Your Module

Follow this process:

1. Confirm that you are on your assigned branch.
2. Fetch and integrate the latest changes from main.
3. Work only on your assigned module.
4. Follow the project folder structure.
5. Follow the agreed API contracts.
6. Coordinate shared entity or DTO changes.
7. Test your implementation.
8. Save all changes.
9. Review the modified files.

Check your current branch:

```powershell
git branch
```

Check modified files:

```powershell
git status
```

Review code changes:

```powershell
git diff
```

## 8. Commit and Push Changes

Add your changes:

```powershell
git add .
```

Before committing, verify the staged files:

```powershell
git status
```

Create a meaningful commit:

```powershell
git commit -m "Add authentication module"
```

Push your branch:

```powershell
git push -u origin your-branch-name
```

For subsequent pushes:

```powershell
git push
```

### Recommended Commit Messages

Examples:

- `Add user registration API`
- `Implement JWT authentication`
- `Add college verification`
- `Implement hackathon creation`
- `Add team invitation functionality`
- `Implement project submission APIs`
- `Integrate Razorpay payment`
- `Generate individual QR tickets`
- `Implement attendance verification`
- `Add configurable jury evaluation`
- `Implement result publication`

Use clear commit messages that describe the changes.

## 9. Creating a Pull Request

After pushing your changes:

1. Open the GitHub repository.
2. Select the **Pull requests** tab.
3. Click **New pull request**.
4. Select your development branch as the source branch.
5. Select `main` as the target branch.
6. Review the changed files.
7. Add a meaningful title and description.
8. Create the Pull Request.
9. Inform the integration lead.

Example:

**Title:** Implement authentication and college management

**Description:**

- Added user registration and login.
- Implemented role-based access.
- Added college management APIs.
- Added student verification.
- Tested implemented endpoints.

Always verify that the target branch is `main`.

## 10. Reviewing and Merging Pull Requests

The integration lead must:

1. Review the changed files.
2. Check whether the code follows the project structure.
3. Verify that API contracts are followed.
4. Check for accidental changes to another member's module.
5. Verify database migration compatibility.
6. Test the integrated functionality.
7. Resolve conflicts if necessary.
8. Merge the Pull Request into `main`.

Prefer **Squash and merge** for clean and organized integration history.

Do not merge untested code.

After merging, communicate the changes to all members.

## 11. Updating Your Branch After a Merge

Once a Pull Request is merged into `main`, other members should fetch the latest code.

```powershell
git fetch origin
git switch main
git pull --ff-only origin main
git switch your-branch-name
git merge main
```

Resolve conflicts, test your module and continue working.

Push your branch if the merge created a new merge commit:

```powershell
git push
```

## 12. Handling Merge Conflicts

If Git reports a merge conflict:

1. Do not panic or delete files.
2. Open the conflicted files in VS Code.
3. Review both versions.
4. Decide which changes should be retained.
5. Remove conflict markers.
6. Save the resolved files.
7. Stage the resolved files.

```powershell
git add .
```

Complete the merge if Git has not already created the merge commit:

```powershell
git commit -m "Resolve merge conflicts"
```

If Git automatically creates the merge commit, a separate commit may not be necessary.

Ask the integration lead for help if the conflict affects:

- Shared entities.
- API contracts.
- Security configuration.
- Database migrations.
- Common DTOs.
- Shared frontend components.

If you need to cancel an unfinished merge:

```powershell
git merge --abort
```

## 13. Important Collaboration Rules

1. Never push directly to `main`.
2. Never force-push to shared branches.
3. Work only on your assigned branch.
4. Fetch and integrate the latest main before starting new work.
5. Do not modify another member's module without coordination.
6. Do not commit passwords, API keys or secret credentials.
7. Do not commit unnecessary generated files.
8. Use meaningful commit messages.
9. Test code before creating a Pull Request.
10. Communicate before changing shared files.
11. Keep API contracts and database changes synchronized.
12. Merge only after review and successful testing.
13. Do not independently change shared database structures.
14. Do not create conflicting Flyway migration version numbers.
15. Coordinate changes to common entities and relationships before implementation.

## 14. Shared File Coordination

Some files and components are shared across multiple modules:

- Root `README.md`.
- Backend `pom.xml`.
- Frontend `package.json`.
- Database migration files.
- Security configuration.
- Common DTOs and response classes.
- Shared frontend components.
- API contract documentation.
- Application configuration files.

### Coordination Rules

- Coordinate changes with the integration lead.
- Avoid editing the same shared file simultaneously.
- Assign one person to coordinate database migration numbering.
- Communicate changes to shared APIs before implementation.
- Avoid committing incomplete shared configuration.
- Inform other members when a shared entity or API changes.

### Database Migration Coordination

Flyway migrations must have unique, sequential version numbers.

The integration lead coordinates the migration sequence and approves new migration numbers before members create migration files.

Never allow two members to independently create migrations using the same version number.

## 15. Recommended Daily Workflow

| Stage | Activity                            |
| ----- | ----------------------------------- |
| 1     | Fetch latest repository updates     |
| 2     | Update your assigned branch         |
| 3     | Implement assigned tasks            |
| 4     | Test your module                    |
| 5     | Review modified files               |
| 6     | Commit changes                      |
| 7     | Push your branch                    |
| 8     | Create a Pull Request               |
| 9     | Integration lead reviews and merges |
| 10    | Update branches with latest main    |

## 16. Emergency Git Commands

### Check current branch

```powershell
git branch
```

### Check working-tree status

```powershell
git status
```

### Fetch updates

```powershell
git fetch origin
```

### Switch branches

```powershell
git switch branch-name
```

### View recent commits

```powershell
git log --oneline -10
```

### View changed files

```powershell
git diff --name-only
```

### Discard unstaged changes to a specific file

```powershell
git restore filename
```

Use this carefully because discarded changes cannot easily be recovered.

### Abort an unfinished merge

```powershell
git merge --abort
```

**Warning:** Do not use `git reset --hard`, `git clean -fd` or force-push unless you fully understand the consequences and have confirmed that no required work will be lost.

## 17. Final Collaboration Principle

Every member owns their module, but the entire team owns the quality of HackTrack.

- Separate branches.
- Independent development.
- Clear module ownership.
- Coordinated database changes.
- Consistent API contracts.
- Reviewed Pull Requests.
- Proper testing.
- One integrated project.

**Separate branches. Independent development. Reviewed Pull Requests. One integrated project.**
