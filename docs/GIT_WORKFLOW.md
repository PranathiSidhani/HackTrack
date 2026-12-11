# HackTrack – Git and GitHub Collaboration Workflow

## 1. Repository Information

**GitHub Repository:** https://github.com/PranathiSidhani/HackTrack

The project uses Git and GitHub for version control and team collaboration.

All four members work on the same repository using separate branches.

## 2. Branch Structure

| Branch                      | Responsibility                                |
| --------------------------- | --------------------------------------------- |
| `main`                      | Stable, integrated project code               |
| `member-1-auth-college`     | Authentication, users and colleges            |
| `member-2-hackathons-teams` | Hackathons, teams and registrations           |
| `member-3-payment-qr`       | Payments and QR tickets                       |
| `member-4-attendance-jury`  | Attendance, submissions, jury and evaluations |

The integration lead manages the main branch and coordinates merges.

**Important:** Never work directly on `main`.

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

Each member must switch to their own branch.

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

The branch with `*` is your current branch.

If you have already created your local branch, use `git switch branch-name` instead of creating it again.

## 6. Before Starting Daily Work

Always fetch the latest remote updates:

```powershell
git fetch origin
```

Update your branch with the latest integrated code from main:

```powershell
git switch main
git pull origin main
git switch your-branch-name
git merge main
```

Replace `your-branch-name` with your assigned branch.

Resolve any merge conflicts before continuing.

## 7. Working on Your Module

Follow this process:

1. Confirm that you are on your assigned branch.
2. Pull the latest integrated changes.
3. Work only on your assigned module.
4. Test your code.
5. Save all changes.
6. Check which files have changed.

Check branch:

```powershell
git branch
```

Check modified files:

```powershell
git status
```

Review changes:

```powershell
git diff
```

## 8. Commit and Push Changes

Add your changes:

```powershell
git add .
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

Use meaningful commit messages, such as:

- `Add user registration API`
- `Implement college verification`
- `Add hackathon creation`
- `Implement team invitations`
- `Integrate Razorpay payment`
- `Generate individual QR tickets`
- `Implement attendance verification`
- `Add configurable jury evaluation`

## 9. Creating a Pull Request

After pushing your changes:

1. Open the GitHub repository.
2. Select the **Pull requests** tab.
3. Click **New pull request**.
4. Select your feature branch as the source branch.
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
- Tested the implemented endpoints.

Always verify that the target branch is `main`.

## 10. Reviewing and Merging Pull Requests

The integration lead must:

1. Review the changed files.
2. Check whether the code follows the project structure.
3. Verify that API contracts are followed.
4. Check for accidental changes to another member's module.
5. Test the integration.
6. Resolve conflicts if necessary.
7. Merge the Pull Request into `main`.

Prefer **Squash and merge** for clean, organized integration history.

Do not merge untested code.

## 11. Updating Your Branch After a Merge

Once a Pull Request is merged into `main`, other members should fetch the latest code:

```powershell
git fetch origin
git switch main
git pull origin main
git switch your-branch-name
git merge main
```

Resolve conflicts, test your module and continue working.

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

Complete the merge:

```powershell
git commit -m "Resolve merge conflicts"
```

If Git automatically creates the merge commit, a separate commit may not be necessary.

Ask the integration lead for help if the conflict affects shared files or database migrations.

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

## 14. Shared File Coordination

Some files are shared across multiple modules:

- Root `README.md`
- `pom.xml`
- Frontend `package.json`
- Database migration files
- Security configuration
- Common DTOs and response classes
- Shared frontend components
- API contract documentation

Rules:

- Coordinate changes with the integration lead.
- Avoid editing the same shared file simultaneously.
- Assign one person to coordinate database migration numbering.
- Communicate changes to shared APIs before implementation.
- Avoid committing incomplete shared configuration.

## 15. Recommended Daily Workflow

| Stage | Activity                         |
| ----- | -------------------------------- |
| 1     | Fetch latest repository updates  |
| 2     | Update your assigned branch      |
| 3     | Implement your assigned tasks    |
| 4     | Test your module                 |
| 5     | Commit changes                   |
| 6     | Push your branch                 |
| 7     | Create a Pull Request            |
| 8     | Review and merge                 |
| 9     | Update branches with latest main |

## 16. Emergency Git Commands

Check current branch:

```powershell
git branch
```

Check working-tree status:

```powershell
git status
```

Fetch updates:

```powershell
git fetch origin
```

Switch branches:

```powershell
git switch branch-name
```

Discard unstaged changes to a specific file (use carefully):

```powershell
git restore filename
```

View recent commits:

```powershell
git log --oneline -10
```

Abort an unfinished merge:

```powershell
git merge --abort
```

**Warning:** Do not use `git reset --hard`, `git clean -fd` or force-push unless you fully understand the consequences and have confirmed that no required work will be lost.

## 17. Final Collaboration Principle

Every member owns their module, but the entire team owns the quality of HackTrack.

**Separate branches. Independent development. Reviewed Pull Requests. One integrated project.**
