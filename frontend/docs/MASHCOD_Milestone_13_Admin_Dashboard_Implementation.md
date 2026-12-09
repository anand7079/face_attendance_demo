# MASHCOD Face Attendance
# Milestone 13 – Admin Dashboard Implementation Plan

## 1. Milestone objective

Build the first usable Admin Dashboard in the existing React application.

The dashboard will provide an authenticated Admin with a central place to:
- View a useful overview of the attendance system.
- Navigate to employee management.
- View and manage employee records where supported by the backend.
- Initiate or monitor face-enrollment workflows where the required backend APIs are available.
- View office and geofence configuration where the required backend APIs are available.

This milestone is a frontend implementation milestone. The Java Spring Boot backend remains the source of truth for business rules, authorization, validation, persistence, employee status, office configuration, and enrollment state.

## 2. Project structure and assumptions

The React application is inside the existing Java project repository:

```text
mashcod-face-attendance/
├── src/                         # Spring Boot backend
├── frontend/                    # React + Vite + TypeScript
│   ├── src/
│   ├── public/
│   ├── package.json
│   └── ...
├── pom.xml
└── ...
```

Run frontend commands from the `frontend` directory:

```powershell
cd frontend
npm run dev
```

Do not create a second React project or a separate Git repository for the frontend.

This milestone assumes:
- Milestone 11 (React foundation) is complete.
- Milestone 12 (authentication and authorization) is complete.
- Admin login works against the real Java backend.
- The application can identify the authenticated user's role.
- Protected routes prevent Employee users from accessing Admin pages.
- The centralized API client and token handling created in Milestone 12 are available.

If any of these assumptions is not true, resolve the relevant Milestone 12 issue before implementing Admin features.

## 3. Important implementation rule: inspect the real backend contract first

Do not invent API paths, HTTP methods, request fields, response fields, enum values, or status names.

Before implementing each dashboard feature:
1. Inspect the Java controller, service, DTO, entity and security configuration related to that feature.
2. Record the exact endpoint, HTTP method, request parameters/body, response JSON, and required role.
3. Confirm the endpoint with Postman.
4. Implement the frontend API function using the verified contract.
5. Test success, empty, validation-error, unauthorized and forbidden responses as applicable.

If a required backend endpoint does not exist, mark the feature as **blocked by backend API**. Do not simulate a successful save or display hardcoded production data. A temporary visual placeholder may be used only when clearly labelled as sample data and kept out of real operational workflows.

Create or update a small API contract note in the frontend project, for example:

```text
frontend/
└── docs/
    └── admin-api-contract.md
```

For every endpoint, document:
- Feature name
- HTTP method and exact path
- Authentication/role requirement
- Request shape
- Response shape
- Error response shape
- Postman verification result

## 4. Admin dashboard scope

### 4.1 Admin application shell

Create a consistent authenticated Admin layout containing:
- Sidebar navigation.
- Top header.
- Main content area.
- Current Admin identity, if returned by the backend.
- Logout action.
- Responsive navigation for smaller screens.

Suggested navigation (show an item only when its screen/API is implemented):
- Dashboard
- Employees
- Face Enrollment
- Offices / Geofence
- Attendance (later milestone, if not yet supported)
- Logout

Do not expose Employee-only screens in the Admin navigation.

### 4.2 Dashboard overview

Create an Admin landing page with summary cards only for metrics that can be obtained from verified backend APIs.

Potential metrics, depending on backend support:
- Total employees
- Active employees
- Employees pending face enrollment
- Employees with completed face enrollment
- Today's attendance summary

Rules:
- Use real API values.
- Do not derive authoritative attendance or enrollment counts from incomplete browser-side lists.
- Do not hardcode numbers to make the dashboard look populated.
- If an overview endpoint does not exist, either show a simple welcome/quick-links page or identify the missing endpoint as a backend dependency.
- Provide loading, empty, and error states.

### 4.3 Employee management

Implement an Employees page based on the existing backend capabilities.

Potential functionality:
- List employees.
- Search by supported fields.
- Filter by supported status/office fields.
- View employee details.
- Create employee, if a verified create API exists.
- Edit employee, if a verified update API exists.
- Activate/deactivate employee, only if explicitly supported by backend APIs and business rules.

The employee list should:
- Display fields actually returned by the backend.
- Support pagination if the API supports it.
- Show a useful empty state.
- Show loading and retry states.
- Avoid requesting the entire employee database if server-side pagination is available.

Employee create/edit forms must:
- Match backend validation rules and required fields.
- Display field-level validation errors where the backend provides them.
- Prevent accidental duplicate submissions.
- Refresh the relevant list/detail data after a successful operation.

Do not allow the frontend to assign privileged roles unless the backend's intended Admin workflow explicitly permits it. The backend must enforce all role and permission rules.

### 4.4 Face enrollment administration

Create an enrollment overview or employee enrollment status section only if the Java backend exposes the required data.

Possible statuses must come from the actual backend contract. Do not invent status strings.

Potential actions, only if supported:
- Open an employee's enrollment details.
- Start or resume enrollment.
- View enrollment state and last updated information.
- Retry a failed enrollment through the backend workflow.

Important:
- The browser must call the Java backend, not the Python face service directly.
- Java must orchestrate the Python service and make the final enrollment decision.
- Do not store biometric images or embeddings in browser storage.
- Do not display raw face embeddings or internal biometric processing data.
- Do not report enrollment as successful until the Java backend confirms success.

The camera capture and detailed face-enrollment user experience will be implemented in the later camera/GPS milestone. In this milestone, build only the Admin navigation, list/status view, and backend-supported initiation or detail actions.

### 4.5 Office and geofence administration

Show office/geofence information only if the Java backend provides verified APIs.

Potential fields, depending on the actual DTO:
- Office name
- Address or location description
- Latitude and longitude
- Permitted radius
- Active/inactive state

If create/update APIs exist, build forms that follow the backend's validation and authorization rules.

Important:
- Do not calculate or enforce attendance eligibility in React.
- Do not trust browser-side geofence calculations.
- Java remains responsible for validating submitted coordinates against the configured office radius.
- Avoid exposing unnecessary precise location information to users who do not need it.

If office configuration is already complete in an earlier backend milestone but the UI is not yet in scope, it is acceptable to show a read-only page first.

## 5. Suggested frontend structure

Adapt this structure to the actual files created in Milestones 11 and 12. Do not overwrite or duplicate existing working files merely to match this example.

```text
frontend/
└── src/
    ├── app/
    │   ├── router/
    │   └── layouts/
    │       └── AdminLayout.tsx
    ├── components/
    │   ├── common/
    │   ├── navigation/
    │   └── feedback/
    ├── features/
    │   ├── dashboard/
    │   │   ├── pages/
    │   │   ├── components/
    │   │   └── services/
    │   ├── employees/
    │   │   ├── pages/
    │   │   ├── components/
    │   │   ├── services/
    │   │   └── types/
    │   ├── enrollment/
    │   │   ├── pages/
    │   │   └── services/
    │   └── offices/
    │       ├── pages/
    │       └── services/
    ├── services/
    │   └── api/
    ├── types/
    └── ...
```

Architecture guidance:
- Keep feature-specific API calls close to their feature.
- Reuse the authenticated Axios/API client from Milestone 12.
- Keep shared UI components in a common location.
- Keep TypeScript types aligned with verified backend DTOs.
- Avoid putting all dashboard logic in one large component.
- Avoid duplicating token handling or authorization logic.

## 6. Routing and authorization

Add Admin routes using the routing and authentication approach already established in Milestone 12.

Example route concepts (adapt to the existing router):
- `/admin/dashboard`
- `/admin/employees`
- `/admin/employees/:employeeId`
- `/admin/enrollments`
- `/admin/offices`

These are frontend route suggestions, not backend API paths.

Requirements:
- Admin routes require an authenticated Admin.
- Unauthenticated users are redirected to the existing login route.
- Authenticated Employee users are denied access to Admin routes and redirected to the appropriate Employee page or an access-denied page.
- A user must not gain Admin access by manually changing a URL or browser state.
- The backend must independently enforce authorization on every protected API.

Frontend route guards improve navigation and user experience; they are not a replacement for Spring Security.

## 7. UI behaviour and reusable states

Create consistent reusable UI states:
- Loading indicator or skeleton.
- Empty state.
- Error state with retry where appropriate.
- Success feedback after a confirmed backend operation.
- Confirmation before destructive or status-changing actions.
- Disabled submit button while a request is in progress.

For API errors:
- Handle expired/invalid authentication using the Milestone 12 interceptor/flow.
- Handle HTTP 403 with an access-denied message.
- Handle HTTP 400 validation errors in the relevant form.
- Handle network/server errors without displaying raw stack traces.
- Do not silently swallow errors.

Use accessible labels, keyboard-operable controls, and clear form validation messages.

## 8. Security and privacy requirements

- Never put access tokens in source code or commit secrets.
- Reuse the Milestone 12 token strategy; do not create a second token store.
- Do not store biometric images, face embeddings, or sensitive enrollment payloads in localStorage/sessionStorage.
- Do not log tokens, passwords, face images, embeddings, or sensitive personal data to the browser console.
- Do not treat hidden buttons or frontend route guards as security controls.
- Enforce authorization and input validation in Spring Boot.
- Display only the employee and location information necessary for the Admin task.
- Follow the project's consent, retention, deletion, and biometric-data handling decisions before production use.

## 9. Implementation sequence

Complete the work in this order.

### Step 1 – Review existing frontend and backend
- Run the frontend application.
- Review Milestones 11 and 12 implementation.
- Confirm the Admin login and protected route work.
- Inspect Java controllers and DTOs for dashboard, employee, enrollment and office features.
- Verify available endpoints with Postman.
- Create/update `frontend/docs/admin-api-contract.md`.

**Checkpoint:** Do not start API-connected screens until their contracts are verified.

### Step 2 – Build Admin layout
- Create the Admin layout.
- Add responsive sidebar and header.
- Add navigation based on implemented features.
- Add logout using the existing Milestone 12 authentication flow.

**Checkpoint:** Admin can navigate the shell; Employee cannot access Admin routes.

### Step 3 – Build dashboard landing page
- Integrate available summary endpoints.
- Add cards only for returned metrics.
- Add loading, empty and error states.
- If no summary endpoint exists, provide a welcome page and quick links rather than fake metrics.

**Checkpoint:** Dashboard renders correctly with real backend data or a clearly identified API dependency.

### Step 4 – Build employee list and details
- Add employee list API integration.
- Add search/filter/pagination only where supported.
- Add employee detail view.
- Verify each operation in Postman and browser.

**Checkpoint:** Employee data shown in the UI matches the backend response.

### Step 5 – Add supported employee operations
- Add create/edit/status actions only when matching backend APIs exist.
- Match DTO validation.
- Prevent duplicate submissions.
- Refresh data after successful operations.

**Checkpoint:** Successful changes persist in the backend and are visible after refresh.

### Step 6 – Add enrollment and office views
- Add enrollment status/overview using the actual Java API.
- Add office/geofence read-only or editable screens according to available endpoints.
- Keep all browser requests directed to Java.

**Checkpoint:** No browser-to-Python direct calls; all displayed statuses are backend-confirmed.

### Step 7 – Responsive and regression testing
- Test desktop and mobile widths.
- Test Admin and Employee accounts.
- Test expired token, 401, 403, validation errors, server errors and network failure.
- Confirm existing login/logout behaviour still works.

## 10. Testing checklist

### Authentication and routes
- [ ] Admin can log in.
- [ ] Admin can open Admin dashboard.
- [ ] Employee cannot access Admin routes.
- [ ] Unauthenticated user cannot open Admin routes.
- [ ] Logout clears the session using the established Milestone 12 flow.
- [ ] Expired token is handled correctly.

### Dashboard
- [ ] Only real backend metrics are displayed.
- [ ] Loading state works.
- [ ] Empty state works.
- [ ] API error and retry work.
- [ ] No sample metrics appear as real production data.

### Employees
- [ ] List data matches backend.
- [ ] Search/filter/pagination match API behaviour, if available.
- [ ] Employee details load correctly.
- [ ] Create/edit/status actions work only where APIs exist.
- [ ] Backend validation errors are displayed clearly.
- [ ] Duplicate submissions are prevented.

### Enrollment and offices
- [ ] Enrollment statuses match backend values.
- [ ] Enrollment success is shown only after backend confirmation.
- [ ] Browser does not call Python service directly.
- [ ] Office/geofence values match backend.
- [ ] React does not make final attendance/geofence decisions.

### Quality and security
- [ ] No tokens or biometric data in console logs.
- [ ] No secrets committed.
- [ ] No sensitive biometric data persisted in browser storage.
- [ ] Layout works on desktop and mobile.
- [ ] Existing Milestone 12 login and authorization regression tests pass.
- [ ] ESLint reports no new errors.
- [ ] Production build succeeds.

## 11. Commands to verify the frontend

Run from the existing frontend directory:

```powershell
cd frontend
npm run lint
npm run build
npm run dev
```

Use the actual scripts listed in `frontend/package.json`. If a script name differs, inspect the package file and use the available equivalent rather than changing scripts blindly.

The Vite development URL is printed in the terminal. Use that URL to test the dashboard in a browser.

## 12. Definition of done

Milestone 13 is complete when:
1. The authenticated Admin can access a responsive Admin dashboard.
2. Admin navigation and route protection work with the Milestone 12 authentication implementation.
3. Dashboard and employee screens use verified Spring Boot APIs.
4. Employee operations are implemented only when supported by real backend endpoints.
5. Enrollment and office information, where available, is read from Java APIs.
6. Loading, empty, success and error states are handled.
7. Employee users cannot access Admin screens or Admin APIs.
8. No browser code calls the Python face service directly.
9. Lint and production build complete successfully.
10. The implementation has been tested with real Admin and Employee accounts.

## 13. Out of scope

Do not implement these in Milestone 13 unless the project scope is explicitly changed:
- Employee self-service dashboard and attendance actions (Milestone 14).
- Browser camera capture, face image/video capture, GPS acquisition and complete enrollment/attendance capture workflow (Milestone 15).
- Full end-to-end integration and responsive regression across all roles (Milestone 16).
- Vercel production deployment (Milestone 17).
- Payroll, billing, subscriptions, shifts, leave management or multi-tenancy.
- New backend business functionality solely to make a dashboard card appear.

## 14. Information to retain for the next milestone

At the end of Milestone 13, record:
- Actual Admin frontend routes.
- Actual backend endpoint contracts used.
- Features completed and features blocked by missing backend APIs.
- Employee list/detail/create/update capabilities available.
- Enrollment and office API capabilities available.
- Any known bugs or follow-up work.
- Lint/build/test results.

The next milestone is:

**Milestone 14 – Employee Dashboard and Attendance UI**

It will build the Employee-facing dashboard and attendance interface using the real Java backend APIs.
