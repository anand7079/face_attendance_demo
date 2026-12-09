# MASHCOD Face Attendance — React Frontend Development Reference

**Document purpose:** Master reference for the complete React frontend development phase  
**Frontend:** React + Vite + TypeScript  
**Hosting:** Vercel  
**Backend API:** Java 21 + Spring Boot (Render)  
**Face processing:** Python + FastAPI (Render)  
**Database:** Neon PostgreSQL  
**Frontend milestone range:** 11–17  
**Status:** Architecture and implementation reference; individual milestone documents remain the detailed execution plans.

---

## 1. Purpose of this document

This document explains the complete React frontend development scope for MASHCOD Face Attendance. It is the high-level reference to keep beside the separate milestone implementation documents.

Use it to understand:

- What the frontend will contain.
- How React communicates with the Java backend.
- Which responsibilities stay in Java and Python.
- How the frontend is organized.
- How authentication, admin functions, employee functions, camera and GPS workflows fit together.
- How the frontend is tested and deployed to Vercel.
- What is intentionally excluded from the initial release.

**Implementation rule:** This reference does not replace the milestone documents. Follow the relevant milestone document for exact files, commands, code, tests and completion criteria. Do not implement all phases at once.

## 2. Product objective

Build a responsive web application for MASHCOD Face Attendance that supports two primary user types:

1. **Admin:** manages employees and office-related configuration and reviews relevant attendance information, subject to the APIs and permissions implemented by the backend.
2. **Employee:** accesses their attendance experience, completes face verification and location capture when required, and views permitted attendance information.

The application should work on desktop and supported mobile browsers. It should be designed so camera and GPS workflows are usable on a mobile device.

The initial release should stay focused on employee enrollment, face-based attendance verification, GPS/geofence validation and basic administration. Avoid adding unrelated enterprise modules until the core workflow is stable.

## 3. System architecture

```text
                         Employee / Admin
                         Desktop or Mobile
                                |
                                | HTTPS
                                v
                    React + Vite + TypeScript
                         Hosted on Vercel
                                |
                                | HTTPS REST API
                                | JWT Authorization header
                                v
                    Java Spring Boot Backend
                           Hosted on Render
                         /                 \
                        /                   \
             Neon PostgreSQL          Python FastAPI
               Database              Face Service
                                      Hosted on Render
```

### 3.1 Frontend responsibility

React is responsible for:

- Rendering admin and employee screens.
- Collecting form input.
- Managing navigation and frontend view state.
- Calling Spring Boot APIs.
- Sending the authenticated user's JWT as required by the API contract.
- Requesting browser camera and location permissions at the appropriate point in a workflow.
- Capturing and submitting the media/location payloads required by the Java API contract.
- Displaying processing, success, retry and error states.
- Preventing accidental repeated user actions while a request is in progress.
- Providing responsive layouts and accessible controls.

### 3.2 Java backend responsibility

Spring Boot is the application's source of truth. It owns:

- Authentication and JWT issuance/validation.
- User identity, roles and authorization.
- Company, employee and office records.
- Employee enrollment workflow and authorization.
- Face verification orchestration.
- GPS/geofence validation.
- Attendance rules and duplicate prevention.
- Attendance persistence and history APIs.
- Communication with the Python service.
- Validation of all client-supplied data.

### 3.3 Python service responsibility

Python FastAPI owns the face-processing capabilities implemented in the Python milestones, such as:

- Image/media validation.
- Face detection and preprocessing.
- Face embeddings and matching.
- Liveness / presentation-attack checks, according to the selected model and capture protocol.
- Structured processing results and reason codes.

The Python service does not independently authenticate the employee, decide whether an employee is authorized to mark attendance, validate the office geofence, or persist the final attendance record.

### 3.4 Database responsibility

Neon PostgreSQL is accessed by the Spring Boot backend. The browser must never connect directly to Neon.

## 4. Core architectural rules

These rules apply throughout frontend development:

1. **React calls Spring Boot only.** Do not call privileged Python endpoints directly from the browser.
2. **Backend authorization is mandatory.** Hiding a button or route in React is not security.
3. **Backend makes attendance decisions.** React must not decide that attendance is successful based on a local calculation.
4. **Backend validates GPS.** The browser may collect coordinates, but Java validates the permitted radius and applies office policy.
5. **Do not trust browser identity fields.** The backend derives the authenticated identity from the validated token.
6. **Do not expose secrets.** Vite `VITE_` variables are public browser configuration, not secret storage.
7. **Do not log biometric data.** Never log raw images, video, face embeddings, passwords or JWTs.
8. **Do not retry sensitive POST operations blindly.** Use backend idempotency/duplicate-protection behavior where available.
9. **Use actual API contracts.** Request paths, payloads, response DTOs, error codes and media formats must come from the implemented Spring Boot APIs and Python integration contract.
10. **Keep a manual fallback.** Camera, GPS, network or model failures should have a defined support/manual attendance process.

## 5. Technology stack

| Area | Selected technology | Purpose |
|---|---|---|
| UI framework | React | Component-based frontend |
| Build tool | Vite | Local development and production build |
| Language | TypeScript | Typed components and API contracts |
| Routing | React Router | Page navigation and route protection |
| HTTP | Axios | Centralized API communication |
| Styling | CSS initially; add a UI system only if justified | Responsive layout and shared styling |
| Quality | ESLint and TypeScript checks | Catch code and type errors |
| Source control | GitHub | Version control and Vercel integration |
| Hosting | Vercel | Frontend build and hosting |
| Authentication | Backend-issued JWT | Authenticated API requests |
| Camera | Browser MediaDevices APIs, as required | Camera access and capture |
| GPS | Browser Geolocation API | Coordinate capture |
| Backend | Spring Boot | API and business logic |
| Face service | Python FastAPI | Face-processing operations |
| Database | Neon PostgreSQL | Persistent data |

Do not install every possible UI, state-management, camera or PWA package at the beginning. Add dependencies when the relevant milestone needs them and the requirement is clear.

## 6. Frontend milestone roadmap

The frontend implementation follows Milestones 11–17. Backend and Python milestones are separate and remain authoritative for their own services.

<details>
<summary>Milestone 11 — React project foundation</summary>

**Goal:** Create the frontend project and its technical foundation.

Scope:
- Create or inspect the React + Vite project.
- Configure TypeScript.
- Establish the source folder structure.
- Configure environment variables.
- Create a centralized Axios API client.
- Add the initial React Router setup.
- Add a basic diagnostic page and, where available, a Spring Boot health check.
- Verify local development, lint and production build.
- Prepare the GitHub repository.

**Completion:** App runs locally, uses an environment-driven API base URL, has a centralized HTTP client, and passes build/lint checks.

</details>

<details>
<summary>Milestone 12 — Authentication and authorization</summary>

**Goal:** Connect the frontend to the existing Spring Boot login and authentication APIs.

Scope:
- Login form and validation.
- Integrate the actual login response DTO.
- Manage access-token lifecycle according to the approved security design.
- Add Axios authorization handling.
- Handle unauthorized and expired-token responses.
- Implement logout.
- Add protected routes.
- Add role-aware navigation for Admin and Employee.
- Verify that backend authorization remains authoritative.

**Important:** Do not assume a refresh-token API exists. Implement refresh only if the backend actually supports it.

**Completion:** Login, protected API calls, role-based navigation and logout work against the Java backend.

</details>

<details>
<summary>Milestone 13 — Admin dashboard</summary>

**Goal:** Implement the initial admin experience.

Potential screens, subject to actual backend APIs:
- Admin dashboard shell and navigation.
- Employee list and employee details.
- Create/update/deactivate employee workflows if supported.
- Employee face-enrollment initiation and status.
- Office configuration and geofence information if supported.
- Relevant attendance overview.

Use backend DTOs and permissions. Do not create UI actions for APIs or business rules that do not exist.

**Completion:** Admin can complete the supported employee and office workflows through the Java API.

</details>

<details>
<summary>Milestone 14 — Employee dashboard and attendance UI</summary>

**Goal:** Implement the employee-facing experience.

Scope:
- Employee dashboard.
- Attendance status and permitted history.
- Check-in/check-out entry points, based on backend workflow.
- Clear status indicators for pending, processing, success, failure and retry.
- API validation and error display.
- Responsive desktop/mobile layout.

**Completion:** Employee can view permitted information and initiate the supported attendance workflow.

</details>

<details>
<summary>Milestone 15 — Camera and GPS integration</summary>

**Goal:** Connect browser capabilities to the Java attendance and enrollment workflows.

Scope:
- Request camera permission only when needed.
- Handle unavailable, denied and busy camera states.
- Capture the exact image/video format and frame sequence required by the implemented service contract.
- Show capture guidance and quality feedback.
- Request location permission at the relevant step.
- Handle denied, unavailable and timeout GPS states.
- Submit capture and coordinates to Spring Boot.
- Display liveness, face-quality and identity results as defined by backend responses.
- Prevent duplicate submissions and show clear processing states.

**Important:** Do not assume a single still image is sufficient if the selected liveness protocol requires multiple frames or video. The Python milestone and Java API contract determine the required media format.

**Completion:** Enrollment and attendance capture workflows work through Spring Boot and its Python integration, on supported browsers.

</details>

<details>
<summary>Milestone 16 — Frontend integration, responsive testing and security review</summary>

**Goal:** Verify the complete frontend experience before deployment.

Scope:
- Complete Admin and Employee end-to-end journeys.
- API integration and error-state testing.
- Responsive desktop and mobile layouts.
- Camera/GPS tests on actual devices.
- Accessibility and keyboard checks for key workflows.
- Token, browser storage, cache and logging review.
- Network timeout and duplicate-submit tests.
- Regression testing against backend changes.

**Completion:** Core user journeys pass the agreed test cases and known limitations are documented.

</details>

<details>
<summary>Milestone 17 — Vercel deployment</summary>

**Goal:** Deploy the completed frontend using the existing Vercel hosting approach.

Scope:
- Confirm GitHub repository and production branch.
- Verify production build.
- Import project into Vercel.
- Configure project root and build/output settings.
- Configure production environment variables.
- Deploy over HTTPS.
- Configure Spring Boot CORS for the exact Vercel origin.
- Test authentication, APIs, camera and GPS on the deployed URL.
- Verify optional custom domain.
- Document rollback.

**Completion:** Production frontend is live on Vercel and the deployed app passes the agreed smoke tests.

</details>

## 7. Suggested source-code organization

The following is the intended logical organization. The exact files will be created and refined in the relevant milestone; do not create all future modules as empty placeholders.

```text
src/
├── app/
│   ├── App.tsx
│   └── router.tsx
│
├── config/
│   └── env.ts
│
├── components/
│   ├── common/
│   ├── forms/
│   └── feedback/
│
├── layouts/
│   ├── AuthLayout/
│   ├── AdminLayout/
│   └── EmployeeLayout/
│
├── features/
│   ├── auth/
│   ├── admin/
│   ├── employees/
│   ├── offices/
│   ├── enrollment/
│   ├── attendance/
│   └── face-capture/
│
├── pages/
│
├── routes/
│   ├── ProtectedRoute.tsx
│   └── RoleRoute.tsx
│
├── services/
│   ├── apiClient.ts
│   ├── authService.ts
│   ├── employeeService.ts
│   ├── officeService.ts
│   ├── enrollmentService.ts
│   └── attendanceService.ts
│
├── hooks/
├── types/
├── utils/
├── styles/
└── main.tsx
```

### Organization principles

- Keep code for a business feature close together.
- Keep HTTP requests in service modules, not scattered across page components.
- Keep shared UI components reusable and small.
- Keep API DTO types separate from presentation-only types where useful.
- Keep authentication and role checks centralized.
- Avoid building a generic framework before the application needs it.
- Do not put business rules only in React.

## 8. API integration approach

### 8.1 One API base URL

The frontend should use a single configured Spring Boot API base URL.

Example development setting:

```env
VITE_API_BASE_URL=http://localhost:8080
```

Example production setting:

```env
VITE_API_BASE_URL=https://<actual-spring-boot-service>.onrender.com
```

These are examples. Use the actual backend URL and port from the deployment/configuration.

### 8.2 Centralized HTTP client

The Axios client should centralize:
- Base URL.
- Request timeout.
- Common headers.
- Authorization header behavior after authentication is implemented.
- Consistent error normalization.
- Safe handling of unauthorized responses.

Avoid duplicating token/header logic in each page.

### 8.3 API contract source

For each feature, obtain the actual:
- HTTP method.
- URL/path.
- Request fields.
- Response fields.
- Validation constraints.
- Error response shape and reason codes.
- Media content type and size/frame constraints.
- Authentication/authorization requirements.

Use the deployed or local Spring Boot OpenAPI documentation, controller DTOs, or tested Postman requests as the source. Do not invent endpoints or DTO properties.

### 8.4 Error handling

The UI should distinguish where possible:
- Validation error.
- Unauthorized/forbidden.
- Not found.
- Conflict or duplicate operation.
- Face-quality failure.
- Liveness failure or inconclusive result.
- Identity mismatch.
- GPS permission or geofence failure.
- Network unavailable.
- Server unavailable/timeout.

Use backend reason codes where supplied. Do not expose stack traces or internal service details to employees.

## 9. Authentication and browser security

The final token-storage approach must be decided with the backend security design. Do not automatically assume localStorage is the preferred production location.

Consider:
- Whether the backend supports secure HttpOnly cookies or only Authorization-header JWTs.
- Whether a refresh-token mechanism exists.
- Token expiry and logout behavior.
- XSS risk and the impact of storing tokens in JavaScript-accessible storage.
- Whether session persistence across browser refresh is required.

The chosen approach must be documented in Milestone 12 and implemented consistently. Never store passwords or signing secrets in the frontend.

Frontend route guards are a user-experience feature. Every protected backend endpoint must independently validate the JWT and authorization rules.

## 10. Face enrollment and attendance experience

### 10.1 Enrollment flow — conceptual

```text
Admin/authorized user opens employee enrollment
                 |
                 v
Frontend requests camera permission
                 |
                 v
Capture guidance and media collection
                 |
                 v
Frontend submits capture to Spring Boot
                 |
                 v
Spring Boot validates user and enrollment rules
                 |
                 v
Spring Boot invokes Python face service
                 |
                 v
Python returns structured processing result
                 |
                 v
Spring Boot applies enrollment/storage rules
                 |
                 v
Frontend displays success or actionable failure
```

The exact capture protocol, template count, re-enrollment policy and response format are defined by the backend/Python implementation.

### 10.2 Attendance flow — conceptual

```text
Employee starts attendance action
                 |
                 v
Frontend obtains required camera media
and browser location permission
                 |
                 v
Frontend submits media + location to Spring Boot
                 |
                 v
Spring Boot authenticates employee
and validates office/geofence policy
                 |
                 v
Spring Boot calls Python face service
                 |
                 v
Python returns quality/liveness/identity evidence
                 |
                 v
Spring Boot applies final attendance rules
and persists the result
                 |
                 v
Frontend displays the backend-confirmed result
```

A successful Python face result alone is not an attendance success. The UI displays success only after the Java backend confirms the attendance operation.

## 11. Camera and GPS browser requirements

### Camera

- Use browser media APIs only when the workflow needs a camera.
- Ask for permission with a clear explanation.
- Provide a manual retry if permission is denied.
- Handle no camera, camera busy, device switch and capture errors.
- Release media tracks when capture is finished or the component is unmounted.
- Match capture resolution, format, frame count and duration to the actual backend/Python contract.
- Avoid retaining media in memory longer than necessary.
- Do not put raw images or videos into analytics, logs or general-purpose caches.

### GPS

- Use the browser Geolocation API to obtain coordinates when required.
- Explain why location permission is needed.
- Handle denied, unavailable and timeout states.
- Send coordinates and relevant accuracy/timestamp metadata only if required by the API.
- Never calculate the final attendance eligibility solely in the browser.
- The Java backend validates the coordinates against office configuration.

GPS can be spoofed on some devices. A geofence is a location signal, not proof of identity or physical presence.

### Secure context

Camera and geolocation generally require a secure browser context. Production Vercel hosting provides HTTPS. Localhost is treated as a secure context by modern browsers for development.

## 12. Responsive and usability requirements

The application should support:
- Desktop/laptop admin workflows.
- Mobile employee workflows.
- Common mobile browser viewport sizes.
- Touch-friendly controls.
- Clear loading and disabled states.
- Readable error messages.
- Accessible form labels and keyboard navigation for key controls.

Do not assume that a desktop browser test proves camera and GPS work on mobile. Test actual supported devices and browsers.

## 13. Environment and deployment configuration

### Development

Example `.env.development`:

```env
VITE_API_BASE_URL=http://localhost:8080
```

Use the actual local Spring Boot port and API base path convention.

### Vercel production

Configure the production variable in Vercel:

```env
VITE_API_BASE_URL=https://<actual-spring-boot-service>.onrender.com
```

The variable must point to Spring Boot, not Python or Neon.

### Vercel build defaults

Typical Vite settings:

| Setting | Value |
|---|---|
| Framework preset | Vite |
| Build command | `npm run build` |
| Output directory | `dist` |
| Root directory | Actual frontend project directory |
| Repository | GitHub frontend repository |
| Production branch | Existing agreed production branch |

Confirm these against the actual project structure and `package.json`.

### CORS

Spring Boot must allow the exact Vercel production origin and any approved custom domain. Configure only required methods and headers. Handle `OPTIONS` preflight requests. Avoid wildcard origins for an authenticated production application.

Changing Vercel environment variables requires a new build/deployment because Vite exposes them at build time.

## 14. Testing strategy

### 14.1 Milestone-level tests

Each milestone has its own completion criteria. Do not defer all testing until the end.

### 14.2 End-to-end test matrix

| Area | Test |
|---|---|
| Startup | Frontend loads without runtime errors |
| Routing | Direct navigation and browser refresh work |
| Login | Valid and invalid login behavior |
| Authorization | Admin and employee access are appropriate |
| Token | Protected calls send the expected auth header |
| Logout | Session state is cleared as designed |
| Employee | Supported employee workflows work |
| Enrollment | Capture and backend enrollment result work |
| Camera | Allow, deny, unavailable and busy cases |
| GPS | Allow, deny, unavailable and timeout cases |
| Face result | Quality, liveness and identity outcomes display correctly |
| Attendance | Only backend-confirmed result is shown as success |
| Duplicate action | Repeated submit does not create duplicate attendance |
| Network | Timeout and offline behavior is clear |
| Responsive | Desktop and mobile layouts are usable |
| Security | No secrets or biometric data in logs/assets |
| Deployment | Vercel HTTPS app calls the correct Render API |

### 14.3 Test environments

Use local development first, then deployed staging/production URLs as appropriate. Avoid using real employee biometric data during initial technical testing unless consent, access controls and retention rules are in place. Use controlled test accounts and synthetic/test images where possible.

## 15. Privacy and security requirements

Face images, face embeddings and identity-verification data are sensitive biometric information.

Before real employee rollout, confirm:
- Appropriate notice and consent/legal basis.
- Purpose limitation.
- Who can enroll, view and delete templates.
- Encryption and key-management design on the server side.
- Retention and deletion schedule.
- Re-enrollment and employee-exit handling.
- Access logging without logging biometric payloads.
- Secure transport between services.
- Incident and manual fallback process.
- Whether a non-biometric attendance alternative is required.

The frontend should:
- Avoid persisting face images or video.
- Avoid caching biometric API responses.
- Avoid storing face embeddings.
- Avoid writing tokens or personal data into browser logs.
- Clear transient capture state after the workflow.
- Avoid third-party analytics on capture screens unless explicitly reviewed.

## 16. Performance and reliability

Consider:
- Lazy loading nonessential admin pages.
- Keeping the initial JavaScript bundle reasonable.
- Showing progress for longer face-processing requests.
- Handling Render cold starts and service timeouts.
- Avoiding unbounded repeated polling.
- Avoiding automatic retries of non-idempotent operations.
- Preventing double clicks and duplicate submissions.
- Providing a clear retry path when the backend reports a retryable outcome.

The frontend cannot eliminate backend/Python cold starts. Measure the deployed workflow and tune timeouts based on real observations rather than choosing arbitrarily.

## 17. PWA decision

A PWA can be considered if installability or app-like access is useful, but it should not be allowed to cache sensitive attendance or biometric data.

Do not add offline attendance marking in the initial release unless the backend has a specifically designed secure offline synchronization protocol.

If a PWA is added:
- Cache only safe static assets.
- Do not cache authenticated API responses by default.
- Do not cache face images, video, embeddings or attendance-sensitive data.
- Test service-worker update behavior.
- Ensure old cached frontend versions do not break API compatibility.

The PWA implementation should be added only when its requirements are agreed; it is not a prerequisite for Vercel hosting.

## 18. Explicitly out of scope for the initial frontend

Unless the product scope is deliberately expanded, do not include:
- Payroll or salary processing.
- Leave management.
- Shift/roster management.
- Billing/subscription management.
- Multi-tenant administration beyond the existing company model.
- Offline attendance marking.
- Direct browser-to-database access.
- Direct browser-to-Python privileged service calls.
- Complex analytics/reporting not supported by the current APIs.

Keep the first version focused on the agreed attendance workflow.

## 19. Deployment order and dependencies

Recommended overall sequence:

1. Complete and verify the Java backend milestones.
2. Complete Python face-service milestones.
3. Complete Java–Python integration.
4. Verify the deployed backend and face service through Postman.
5. Implement frontend Milestone 11.
6. Implement frontend Milestone 12.
7. Implement frontend Milestones 13 and 14.
8. Implement frontend Milestone 15.
9. Complete frontend Milestone 16.
10. Deploy through Vercel in Milestone 17.
11. Run a controlled pilot before wider employee rollout.

The frontend may be developed locally while backend integration is being finalized, but real workflows must use the actual API contracts before they are considered complete.

## 20. Project conventions for implementation sessions

When continuing implementation in a later conversation:

- State the current milestone number.
- Treat the separate milestone document as the detailed implementation source.
- Inspect the actual current files before editing.
- Do not assume the user's local workstation files are visible to the assistant.
- Ask for the relevant files or folder tree when needed.
- Give exact PowerShell commands for Windows where applicable.
- Explain where each file should be created and why.
- Provide complete file contents when replacing a file; otherwise show precise changes.
- Implement one logical step at a time.
- Include how to run and verify each step.
- Wait for the user's result before moving to the next dependent step.
- Do not skip ahead to later milestones.
- Preserve existing repository conventions and working code.
- Do not invent API paths, DTOs, environment URLs or credentials.

## 21. Master completion checklist

The frontend phase is complete when all applicable items are verified:

- [ ] React + Vite + TypeScript foundation is stable.
- [ ] API base URL is environment-driven.
- [ ] Centralized API client is in place.
- [ ] Login, logout and token behavior match backend security design.
- [ ] Protected routes and role-aware navigation work.
- [ ] Admin workflows use actual backend APIs.
- [ ] Employee workflows use actual backend APIs.
- [ ] Camera capture matches the face-service protocol.
- [ ] GPS is collected with permission and validated by Java.
- [ ] Enrollment is completed through Java and Python integration.
- [ ] Attendance success is shown only after Java confirms it.
- [ ] Error, timeout, retry and duplicate-submit cases are handled.
- [ ] Responsive desktop and mobile workflows are tested.
- [ ] No secrets or biometric payloads are exposed in frontend assets/logs.
- [ ] Production build and lint checks pass.
- [ ] Vercel deployment uses the correct production API URL.
- [ ] Spring Boot CORS allows only approved origins.
- [ ] HTTPS, camera and GPS are verified on the deployed site.
- [ ] Rollback procedure is documented.
- [ ] Privacy, retention, deletion and manual fallback are addressed before real rollout.

---

## 22. Related implementation documents

Use these documents for the actual step-by-step work:

| Milestone | Document |
|---|---|
| 11 — React project foundation | `MASHCOD_Milestone_11_React_Frontend_Foundation.md` |
| 12 — Authentication and authorization | To be created |
| 13 — Admin dashboard | To be created |
| 14 — Employee dashboard and attendance UI | To be created |
| 15 — Camera and GPS integration | To be created |
| 16 — Frontend integration and testing | To be created |
| 17 — Vercel deployment | To be created |

**Master reference:** This document explains the complete frontend architecture and development journey. The individual milestone documents control the detailed implementation sequence and acceptance tests.
