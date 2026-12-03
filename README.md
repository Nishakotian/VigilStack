# VigilStack Access Governance Portal

A small access-request workflow for the VigilStack Associate Engineer assignment.

## Deliverables

- Task A: [SOC 2 employee joining and leaving guide](./Task-A-SOC2-Employee-Journey.pdf)
- Task B: React frontend and Spring Boot backend

## Features

- Employee role submits a named access request for GitHub, AWS, Slack or Google Workspace.
- Employees and managers can register and sign in with name, email and password; registration also collects a mobile number.
- Passwords are stored as BCrypt hashes and authenticated sessions use HTTP-only cookies.
- Request creation is linked to the signed-in employee; only managers can approve or reject.
- Every request has a Pending, Approved or Rejected status.
- Manager role approves or rejects pending requests.
- Rejections require a reason.
- Requests and decision history persist in an H2 file database.
- Creation, approval and rejection actions are recorded with performer and timestamp.

## Run the application

Requirements: Java 21 and Node.js 18 or newer.

### 1. Start the backend

```powershell
cd C:\Users\NISHA\Desktop\VigilStack-Access-Portal\backend
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
.\mvnw.cmd spring-boot:run
```

The API runs at `http://localhost:8080`. The H2 console is available at `http://localhost:8080/h2-console`.

### 2. Start the frontend

```powershell
cd C:\Users\NISHA\Desktop\VigilStack-Access-Portal\frontend
npm install
cmd /c npm run dev
```

Open `http://localhost:5173`.

## API

| Method | URL | Purpose |
|---|---|---|
| POST | `/api/auth/register` | Register an employee or manager account |
| POST | `/api/auth/login` | Sign in and create a session |
| GET | `/api/auth/me` | Get the signed-in account |
| POST | `/api/auth/logout` | Sign out |
| POST | `/api/requests` | Create a request (employee session required) |
| GET | `/api/requests` | List the signed-in employee's requests or all requests for a manager |
| GET | `/api/requests/{id}` | Get one authorized request |
| POST | `/api/requests/{id}/approve` | Approve a pending request (manager session required) |
| POST | `/api/requests/{id}/reject` | Reject a pending request (manager session and reason required) |
| GET | `/api/requests/{id}/history` | Get authorized audit history |

The browser keeps the server session in an HTTP-only cookie. Create request body:

```json
{
  "systemName": "AWS",
  "reason": "Deploy the production website"
}
```

For rejection, send `{"rejectionReason":"Reason for rejecting this request"}`. Approval takes an empty JSON object. Manager identity comes from the authenticated account.

## Accounts and roles

Use **Create account** on the sign-in screen. Choose Employee or Manager, enter a full name, email, mobile number and password (at least 8 characters). Signing in asks for the account type as well as name, email and password. Email addresses and mobile numbers must be unique.

This assignment prototype permits a user to self-register as a manager so both workflows can be demonstrated. For a real deployment, manager access should be granted by an administrator or through a controlled invitation, not chosen freely during public sign-up. The app is intended for local demonstration and does not include email verification, password reset or production CSRF/TLS deployment configuration.

Employees only see their own requests; managers can see and review all requests.

## Automated tests

Run the backend tests:

```powershell
cd backend
.\mvnw.cmd test
```

The tests cover registration and login, password hashing, session roles, request ownership, approval and rejection history.

## Persistence

The database is stored locally in `backend/data/vigilstackdb.mv.db`. JPA creates or updates the user, request and history tables. Database files and generated build outputs are excluded from Git; each local run keeps its own data across restarts.

## AI usage

GitHub Copilot SDK in VS Code was used to:

- inspect and complete the Spring Boot API structure;
- improve frontend state and status presentation;
- add JPA-backed automated tests;
- prepare this README and the Task A compliance document.

I reviewed and validated the application behavior, persistence model and test cases rather than treating generated code as trusted without review.
