# MASHCOD Face Attendance — Milestone 12
# Authentication and Authorization (React + Spring Boot)

**Milestone:** 12  
**Phase:** Frontend implementation  
**Prerequisites:** Milestone 11 is complete and verified; Java backend authentication from backend Milestone 3 is implemented and tested.  
**Frontend:** React + Vite + TypeScript  
**Backend:** Java 21 + Spring Boot + Spring Security + JWT  
**Repository layout:** React application is inside `frontend/` in the existing Java project/repository.  
**Deployment target:** Vercel (deployment work remains in Milestone 17)

---

## 1. Objective

Connect the existing React application to the existing Spring Boot authentication APIs and implement the first secure authenticated application shell.

At the end of this milestone:

- Admin and Employee users can sign in using credentials accepted by the backend.
- React understands the actual login response and authenticated-user response.
- Authenticated API calls automatically include the JWT Bearer token.
- The application can restore authentication state for the current browser session according to the selected token-storage policy.
- Protected pages require authentication.
- Admin and Employee routes/navigation are role-aware.
- Users can log out.
- Expired, invalid, or rejected tokens are handled consistently.
- Backend authorization remains the security authority; frontend route checks are only a user-experience control.
- Login and authorization flows are tested against the actual Spring Boot API, preferably using the local backend first.

This milestone does **not** implement employee CRUD, dashboards, face enrollment, camera capture, GPS, attendance, password reset, MFA, or production deployment.

---

## 2. Repository layout and working directory

The React app is located inside the existing Java project:

```text
mashcod-face-attendance/
├── src/                         # Spring Boot source
├── pom.xml
├── frontend/                    # React + Vite + TypeScript
│   ├── src/
│   ├── public/
│   ├── package.json
│   ├── package-lock.json
│   ├── vite.config.ts
│   └── ...
└── ...
```

**Important working-directory rules:**

- Run all `npm` commands from `frontend/`.
- Run Maven commands from the Java project root.
- Run Git commands from the existing repository root unless the repository has a different established workflow.
- Do not create another React project or a separate Git repository.
- Do not move or rename the existing Java source folders.
- Do not make Maven build the React application in this milestone.
- Keep the frontend independently runnable and buildable.

PowerShell:

```powershell
# Move to the existing repository root first
cd <path-to-your-existing-java-project>

# Enter the React application
cd .\frontend

# Confirm the frontend project is present
Get-ChildItem
Get-Content .\package.json
```

Do not run a Vite scaffold command in this milestone. Milestone 11 has already established the frontend project.

---

## 3. Mandatory prerequisite review — do not guess API contracts

Before writing authentication code, inspect the actual backend implementation and the existing frontend files.

### 3.1 Backend items to verify

Review the backend authentication implementation from backend Milestone 3 and confirm:

1. Exact login URL and HTTP method.
2. Exact login request property names.
3. Whether login uses `loginId`, email, username, employee code, or another identifier.
4. Exact successful login response DTO.
5. Exact `/api/v1/auth/me` URL and response DTO, if implemented.
6. Exact role values and casing. The planned values are `ADMIN` and `EMPLOYEE`, but verify the backend.
7. Exact error response format for `400`, `401`, and `403`.
8. Whether the backend returns `expiresIn` and its unit (the expected contract is seconds).
9. Whether the backend has a refresh-token endpoint. Backend Milestone 3 originally excludes refresh-token rotation, so **assume there is no refresh endpoint unless the implemented API proves otherwise**.
10. Whether CORS allows the local frontend origin, such as `http://localhost:5173`.

The backend Milestone 3 example contract is:

Login request:

```json
{
  "loginId": "admin@example.com",
  "password": "provided-through-the-login-form"
}
```

Successful response example:

```json
{
  "accessToken": "<signed-jwt>",
  "tokenType": "Bearer",
  "expiresIn": 900,
  "user": {
    "id": "account-id",
    "loginId": "admin@example.com",
    "role": "ADMIN"
  }
}
```

Current-user endpoint example:

```http
GET /api/v1/auth/me
Authorization: Bearer <access-token>
```

These are **reference examples from the backend plan**, not permission to assume the running backend has exactly these DTOs. Use the actual controller, DTOs, Postman response, and API documentation as the source of truth. If the actual API differs, adapt the frontend types and service to it. Do not change the backend merely to match this document unless a contract correction is agreed.

### 3.2 Frontend items to verify

Inspect:

- `frontend/package.json`
- `frontend/src/services/apiClient.ts`
- `frontend/src/config/env.ts`
- `frontend/src/app/App.tsx`
- `frontend/src/app/router.tsx`
- `frontend/src/main.tsx`
- `frontend/src/types/`

Keep existing conventions and avoid replacing working files wholesale. Confirm `axios` and `react-router-dom` are already installed before adding dependencies.

### Exit check

Do not start implementation until the actual API paths, request/response shapes, role values, and frontend file structure are known.

---

## 4. Scope

### Included

1. Typed login request and response models.
2. Authentication API service.
3. Authentication state/context provider.
4. Access-token handling according to the policy in Section 5.
5. Axios request interceptor for the Authorization header.
6. Axios response handling for authentication failures.
7. Login page and form validation.
8. Protected route component.
9. Role-based route guard.
10. Admin/Employee-aware navigation placeholder.
11. Logout.
12. Loading, invalid-credentials, expired-session, and network-error states.
13. Unit/component/integration tests appropriate to the existing project.
14. Manual Postman and browser verification against Spring Boot.

### Excluded

- Refresh-token implementation unless the backend already has a verified refresh contract.
- Password reset or change password.
- OTP, email verification, or MFA.
- User registration.
- Employee creation or management screens.
- Admin or Employee dashboard functionality.
- Face enrollment, camera permissions, GPS, or attendance.
- Direct calls from React to Python FastAPI or Neon PostgreSQL.
- Production deployment and custom domain configuration.

---

## 5. Access-token handling and security decision

JWT access tokens are bearer credentials. Anyone who obtains a valid token may be able to act as that user until the token expires or is otherwise rejected.

### Recommended initial policy: in-memory token

For this milestone, prefer keeping the access token in React authentication state (memory) rather than writing it to `localStorage`.

Benefits:
- The token is not left persistently stored in browser storage.
- Closing or refreshing the tab clears the token.
- It reduces the exposure window from persistent browser storage.

Trade-off:
- A page refresh clears the in-memory token and the user must sign in again.
- This is acceptable for the initial demo if there is no backend refresh-token mechanism.

Do not silently switch to `localStorage` or `sessionStorage` just to preserve login after refresh. If persistent login becomes a requirement, first agree on a reviewed design, preferably a backend-managed `HttpOnly`, `Secure`, `SameSite` cookie session or a carefully designed refresh-token flow. Cookie authentication changes CSRF and CORS requirements and must be designed end-to-end.

### Rules

- Never put a JWT signing secret in React or a `VITE_` variable.
- Never log the token or include it in error messages.
- Do not put the token in a URL, query string, or route parameter.
- Do not store passwords after login.
- Do not persist raw login responses containing the token.
- Do not add a refresh flow unless the backend actually supports it.
- Do not claim that client-side logout revokes a copied JWT. With stateless JWTs and no revocation mechanism, logout clears the token from this browser; the token may remain valid until expiry.
- Keep access-token lifetime controlled by the backend.

If the current project already has an explicitly approved token-storage decision, follow that decision and document its security trade-off rather than silently replacing it.

---

## 6. Suggested frontend structure

Adapt this to the actual Milestone 11 structure. Do not create duplicate versions of existing files.

```text
frontend/
└── src/
    ├── app/
    │   ├── App.tsx
    │   └── router.tsx
    ├── auth/
    │   ├── AuthContext.tsx
    │   ├── AuthProvider.tsx
    │   ├── useAuth.ts
    │   ├── ProtectedRoute.tsx
    │   ├── RoleRoute.tsx
    │   └── authTypes.ts
    ├── components/
    │   └── auth/
    │       ├── LoginForm.tsx
    │       └── AuthStatus.tsx
    ├── layouts/
    │   └── AuthenticatedLayout.tsx
    ├── pages/
    │   ├── LoginPage.tsx
    │   └── UnauthorizedPage.tsx
    ├── services/
    │   ├── apiClient.ts
    │   └── authService.ts
    ├── types/
    │   └── auth.ts
    └── ...
```

The exact division between `authTypes.ts` and `types/auth.ts` is optional. Prefer one clear location for authentication types rather than duplicating interfaces.

---

## 7. Define authentication types from the real DTOs

Create or update a file such as `src/types/auth.ts`.

Illustrative types for the backend Milestone 3 example:

```typescript
export interface LoginRequest {
  loginId: string;
  password: string;
}

export interface AuthUser {
  id: string;
  loginId: string;
  role: "ADMIN" | "EMPLOYEE";
}

export interface LoginResponse {
  accessToken: string;
  tokenType: "Bearer";
  expiresIn: number;
  user: AuthUser;
}
```

Important:
- Replace `loginId` if the actual backend uses a different property.
- Add/remove fields to match the actual response.
- If the backend returns additional roles, model only the verified role values.
- Do not use `any` to avoid defining the contract.
- Do not put password hashes, biometric fields, GPS details, or unnecessary account fields in the frontend user model.

If `/api/v1/auth/me` returns a different DTO from the login response, define a separate response type and map it deliberately.

---

## 8. Authentication API service

Create `src/services/authService.ts` using the centralized `apiClient` from Milestone 11.

Illustrative example only — use the verified endpoint and DTO:

```typescript
import { apiClient } from "./apiClient";
import type { LoginRequest, LoginResponse, AuthUser } from "../types/auth";

export async function login(
  request: LoginRequest
): Promise<LoginResponse> {
  const response = await apiClient.post<LoginResponse>(
    "/api/v1/auth/login",
    request
  );

  return response.data;
}

export async function getCurrentUser(): Promise<AuthUser> {
  const response = await apiClient.get<AuthUser>("/api/v1/auth/me");
  return response.data;
}
```

If the backend wraps responses in a common envelope, unwrap that envelope in this service. Keep pages and components independent of transport-specific response wrappers.

Do not duplicate the backend URL in this service. `apiClient` must continue to use the environment-driven base URL from Milestone 11.

---

## 9. Authentication state and provider

Create a central authentication state so pages do not independently manage tokens or user roles.

Suggested state:

```typescript
type AuthStatus = "loading" | "authenticated" | "unauthenticated";

interface AuthContextValue {
  status: AuthStatus;
  user: AuthUser | null;
  accessToken: string | null;
  loginWithCredentials: (request: LoginRequest) => Promise<void>;
  logout: () => void;
}
```

Adapt names to project conventions.

### Provider responsibilities

- Hold the current user and access token in memory under the recommended policy.
- Call the login service.
- Validate that the response contains the required token and user fields.
- Set the authenticated state only after a valid response.
- Expose a logout function that clears token and user state.
- Avoid placing password values in context or global state.
- Avoid logging credentials, tokens, or full authentication responses.

### Initial loading behavior

With in-memory-only token storage, a full page reload starts unauthenticated because the token is gone. Do not call `/auth/me` expecting to recover a token that is no longer present.

If the project has an approved persistent-token mechanism, then the provider may initialize from that mechanism and call `/auth/me` to validate the session. Implement that only after the storage design and backend behavior are confirmed.

### Login behavior

1. Submit credentials to Spring Boot.
2. On success, validate the response.
3. Keep the access token in memory.
4. Set the authenticated user.
5. Navigate to the correct landing route based on the verified role.
6. On failure, show a safe user-facing message.
7. Clear the password field after success and preferably after a failed attempt.

Do not infer role from the login ID, email address, or a client-supplied field. Use the role returned by the authenticated backend response.

---

## 10. Add the Axios Authorization interceptor

Update the existing `src/services/apiClient.ts`; do not create a second Axios client.

The API client needs access to the current in-memory token. Use a small token accessor or an interceptor registration mechanism that avoids circular imports between the Axios client and React context.

One maintainable approach is a tiny token holder:

```typescript
// src/auth/tokenStore.ts
let accessToken: string | null = null;

export function setAccessToken(token: string | null): void {
  accessToken = token;
}

export function getAccessToken(): string | null {
  return accessToken;
}
```

The AuthProvider updates this token holder when login succeeds and clears it on logout.

Then add a request interceptor to the existing Axios instance:

```typescript
import { getAccessToken } from "../auth/tokenStore";

apiClient.interceptors.request.use((config) => {
  const token = getAccessToken();

  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  } else {
    delete config.headers.Authorization;
  }

  return config;
});
```

Adapt imports and Axios header typing to the installed Axios version. Do not add the `Bearer` prefix twice. The backend response's `tokenType` should be checked against the supported scheme; for this API it is expected to be `Bearer`.

### Response interceptor

Handle `401 Unauthorized` centrally, but avoid recursive or duplicate logout behavior:

- If a protected API request returns 401, clear the current in-memory authentication state and send the user to the login page or let the route guard redirect.
- Do not automatically retry the failed request.
- Do not treat every `403 Forbidden` as an expired token. A 403 normally means the user is authenticated but lacks permission.
- Avoid intercepting the login request in a way that causes a redirect loop or hides the login error.
- Do not show raw server stack traces or token details.

If coordinating a global 401 handler with React state requires an event callback, implement one cleanly and unregister it when appropriate. Avoid circular dependencies between `apiClient`, `AuthProvider`, and `authService`.

---

## 11. Login page and form

Create a simple responsive login page. Keep styling consistent with the existing foundation; a full brand redesign is not required in this milestone.

Required fields:
- Login identifier matching the backend contract.
- Password.

Required behaviors:
- Required-field validation.
- Submit button disabled while the request is in progress.
- Clear loading indicator.
- Safe generic message for invalid credentials.
- Separate network/server-unavailable message where it can be identified reliably.
- Password input uses `type="password"`.
- No password or token in console logs.
- No account-existence details are exposed by the frontend.
- Prevent accidental duplicate form submission.

The login page should not let the user choose `ADMIN` or `EMPLOYEE`. The server determines the role.

Illustrative messages:
- Invalid credentials: `Invalid login credentials. Please check your details and try again.`
- Service/network problem: `Unable to connect to the server. Please try again.`
- Unexpected problem: `Sign-in could not be completed. Please try again later.`

Use the backend's public error response where useful, but do not display internal exception messages.

---

## 12. Protected routes

Create a reusable `ProtectedRoute` component.

Expected behavior:

| Authentication state | Requested route | Result |
|---|---|---|
| Loading | Protected route | Show loading state |
| Unauthenticated | Protected route | Redirect to `/login` |
| Authenticated | Protected route | Render requested page |
| Unauthenticated | Login page | Render login page |

Preserve the requested destination when redirecting to login, but validate it as an internal application path before navigating back. Do not accept arbitrary external redirect URLs from query parameters.

After successful login:
- ADMIN should navigate to the admin landing placeholder.
- EMPLOYEE should navigate to the employee landing placeholder.
- If a verified `from` route exists and the user is authorized for it, it may be used instead.

Create temporary placeholder pages if the dashboard milestones have not started. Do not implement dashboard functionality in this milestone.

---

## 13. Role-based route protection

Create a `RoleRoute` component or extend the route guard cleanly.

Expected role mapping:

| Role | Allowed frontend area |
|---|---|
| `ADMIN` | Admin route group |
| `EMPLOYEE` | Employee route group |

Illustrative routes:

```text
/login
/unauthorized
/admin
/employee
```

These are frontend routes, not claims about backend endpoint paths.

Rules:
- An unauthenticated user must be redirected to login.
- An authenticated user with the wrong role must see an Unauthorized page or be redirected to their own landing page.
- Do not show Admin navigation to Employee users.
- Do not show Employee-only navigation to Admin users unless explicitly required.
- Never rely on frontend route guards to secure backend data.
- Every protected backend API must independently enforce authentication, role, and record-ownership rules.

If the backend role is represented as `ROLE_ADMIN` or another format, normalize it in one deliberate mapping layer only after confirming the actual authority representation. Do not scatter string comparisons throughout the UI.

---

## 14. Authenticated layout and navigation placeholder

Add a minimal authenticated layout that displays:
- Application name/brand.
- Current user's safe display identifier.
- Role.
- Logout action.
- Navigation appropriate to the role.

For now, the Admin and Employee landing pages may simply display:
- `Admin area — dashboard will be implemented in Milestone 13.`
- `Employee area — attendance experience will be implemented in Milestone 14.`

Do not display internal account identifiers unless needed. Do not add employee or attendance data before those APIs and milestones are implemented.

---

## 15. Logout behavior

For the selected in-memory token policy:

1. Clear the token holder.
2. Clear the authenticated user in React state.
3. Change auth status to unauthenticated.
4. Navigate to `/login`.
5. Ensure subsequent API calls no longer include the Authorization header.

No backend logout endpoint is required for this stateless JWT approach unless one is actually implemented.

**Important:** Client logout removes this browser's copy of the token. It does not revoke a token copied elsewhere. The token remains usable until expiry unless the backend implements revocation/denylisting.

---

## 16. Error handling rules

Handle these cases distinctly:

| Situation | Expected frontend behavior |
|---|---|
| Invalid credentials | Stay on login page; show safe generic message |
| Missing/invalid/expired token (401) | Clear auth state; redirect to login |
| Valid user, insufficient permission (403) | Show Unauthorized page; do not automatically log out |
| Validation error (400) | Show field/form validation message without raw server details |
| Network unavailable / timeout | Show connection error and allow user to retry manually |
| Backend 5xx | Show generic server error |
| Unknown role in response | Do not grant access; show safe error and fail closed |

Do not:
- Retry login automatically.
- Retry authenticated POST requests automatically.
- Log credentials, JWTs, Authorization headers, or full Axios config.
- Treat a 403 as a 401.
- trust a role sent by the browser or editable by the user.

---

## 17. CORS and local development

The browser frontend and Spring Boot backend may use different local origins, for example:
- Frontend: `http://localhost:5173`
- Backend: `http://localhost:8080`

Use the actual URLs from the running applications.

If CORS blocks the request:
1. Confirm the browser's exact frontend origin.
2. Configure that exact origin in Spring Boot.
3. Allow the required methods and headers, including `Authorization` and `Content-Type`.
4. Ensure preflight `OPTIONS` requests are handled.
5. Keep the configuration restricted to known development/production origins.
6. Do not use wildcard origins as a shortcut.
7. Do not disable browser security or install a CORS-disabling extension.

If Spring Security is enabled, ensure CORS configuration is integrated with the security filter chain. A controller-only CORS annotation may not be sufficient for all preflight requests.

Production Vercel origins and deployment-specific CORS configuration are finalized in Milestone 17.

---

## 18. Testing plan

Test against the actual Spring Boot backend. First verify the API independently in Postman, then verify the browser application.

### 18.1 API/Postman checks

- [ ] Valid Admin login returns the expected response.
- [ ] Valid Employee login returns the expected response.
- [ ] Incorrect password returns the expected generic failure.
- [ ] Unknown login ID returns the same public failure shape as incorrect password.
- [ ] `/auth/me` with a valid token returns the authenticated user.
- [ ] `/auth/me` without a token returns 401.
- [ ] `/auth/me` with a malformed/expired token returns 401.
- [ ] Admin-only backend test resource rejects Employee with 403.
- [ ] Admin-only backend test resource accepts Admin.
- [ ] Token expiry matches backend configuration.

Use the existing Postman collection/environment. Do not put populated credentials or tokens in a shared/exported collection.

### 18.2 Browser checks

- [ ] Login page loads.
- [ ] Empty fields are rejected before sending a request.
- [ ] Valid Admin can log in and sees Admin placeholder/navigation.
- [ ] Valid Employee can log in and sees Employee placeholder/navigation.
- [ ] Wrong credentials show a safe message.
- [ ] Submit button prevents duplicate submissions while loading.
- [ ] Protected route redirects unauthenticated user to login.
- [ ] Employee cannot open Admin-only frontend routes.
- [ ] Admin cannot open Employee-only routes unless explicitly allowed.
- [ ] Logout clears authentication state.
- [ ] After logout, protected routes redirect to login.
- [ ] After logout, API requests do not include the old token.
- [ ] A 401 from a protected API clears auth state.
- [ ] A 403 displays an authorization error without incorrectly logging the user out.
- [ ] Refreshing the page follows the selected token-storage policy. With in-memory storage, the user must sign in again.
- [ ] Browser console and network logs do not expose passwords or tokens in application logs.

### 18.3 Build and lint

From `frontend/`:

```powershell
npm run lint
npm run build
```

Use the scripts actually defined in `package.json`. Fix errors introduced by this milestone; do not suppress them just to pass the build.

---

## 19. Implementation sequence

Complete one step at a time and test before moving on.

### Step 1 — Inspect the actual backend and frontend contracts
- Review backend login controller, DTOs, security configuration, role mapping, `/auth/me`, and error responses.
- Review the frontend's existing API client, router and package scripts.
- Record exact endpoint paths, DTO fields, role values, token lifetime and token scheme.

**Exit check:** No guessed API contract remains.

### Step 2 — Add typed authentication DTOs and service
- Define request/response types from the actual backend.
- Implement `authService`.
- Test login and `/auth/me` calls through the centralized Axios client.

**Exit check:** Service methods match the real API.

### Step 3 — Add token holder and Authorization interceptor
- Add the in-memory token holder.
- Update the existing Axios instance.
- Confirm exactly one `Bearer` prefix is sent.
- Confirm unauthenticated requests have no Authorization header.

**Exit check:** Inspect browser Network tools and verify the request headers without copying or sharing token values.

### Step 4 — Implement AuthProvider and `useAuth`
- Centralize user, token and status.
- Implement login and logout.
- Keep passwords out of persistent/global state.
- Handle invalid login responses safely.

**Exit check:** Login and logout work without route guards.

### Step 5 — Implement login page
- Add login form, validation, loading and error states.
- Test Admin and Employee credentials.

**Exit check:** Both account types can sign in and the returned role is read correctly.

### Step 6 — Implement protected routes
- Add unauthenticated redirect.
- Add loading state.
- Preserve safe internal destination if needed.

**Exit check:** Direct access to protected routes is blocked when signed out.

### Step 7 — Implement role-based routes and layout
- Add Admin and Employee placeholder route groups.
- Add role-aware navigation and logout.
- Add Unauthorized page.

**Exit check:** Each role can access only its intended frontend area.

### Step 8 — Handle 401 and 403
- Implement a safe global 401 strategy.
- Keep 403 distinct from expired authentication.
- Avoid retry loops and duplicate redirects.

**Exit check:** Simulated or real 401 and 403 responses produce the correct UI behavior.

### Step 9 — Run full tests and build
- Complete Postman checks.
- Complete browser checks.
- Run lint and production build.
- Review logs and source for accidentally exposed credentials.

**Exit check:** All applicable tests pass.

### Step 10 — Commit and hand over
- Review `git status` from the existing repository root.
- Ensure no `.env` files, passwords, tokens, or secrets are staged.
- Commit the frontend changes in the existing repository using the established branch/workflow.
- Record the actual API contract and known limitations.

---

## 20. Useful commands

### Frontend

```powershell
# From the existing Java project root
cd .\frontend

node --version
npm --version
npm install
npm run dev
npm run lint
npm run build
```

### Backend

Run Maven from the existing Java project root, not from `frontend/`:

```powershell
# Return to the Java project root
cd ..

.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

If the project uses installed Maven rather than Maven Wrapper, use `mvn` commands according to the repository setup.

---

## 21. Common problems and troubleshooting

### Login request returns 404
- Verify the actual login route in the Spring Boot controller.
- Check the API base URL and version prefix.
- Confirm whether the controller has a class-level `@RequestMapping`.
- Do not change the frontend path based on guesses.

### Login request returns 400
- Compare the JSON request property names with the backend DTO.
- Check required fields and validation constraints.
- Confirm whether the backend expects email, username, or another login identifier.

### Login request returns 401
- Verify credentials through Postman.
- Confirm account is enabled and provisioned.
- Check whether the backend uses the expected password encoder.
- Do not reveal whether the account exists in the UI.

### Login works but protected API returns 401
- Inspect the outgoing Authorization header.
- Confirm the value is exactly `Bearer <token>`.
- Confirm the token has not expired.
- Check backend JWT issuer, signing key and accepted algorithm configuration.
- Ensure the interceptor is attached to the same Axios instance used by services.

### Protected API returns 403
- The user may be authenticated but lack the required role/permission.
- Verify backend role mapping and endpoint authorization.
- Do not automatically clear the token for every 403.

### Browser shows a CORS error
- Configure the exact frontend origin in Spring Boot.
- Ensure `Authorization` and `Content-Type` are allowed.
- Ensure preflight requests are handled by Spring Security.

### User is logged out after refresh
- This is expected with the recommended in-memory token policy.
- Do not add persistent storage without reviewing and agreeing on the security design.

### Login works but navigation loops
- Check `AuthProvider` placement above the router.
- Check loading/unauthenticated state transitions.
- Check role string casing and route guard logic.
- Ensure the login route is not wrapped in `ProtectedRoute`.

---

## 22. Definition of done

Milestone 12 is complete only when:

- [ ] React uses the existing `frontend/` project inside the Java repository.
- [ ] Actual backend login and current-user contracts are verified.
- [ ] Login request and response types match the backend.
- [ ] Admin and Employee can sign in with valid test accounts.
- [ ] Passwords and tokens are never logged.
- [ ] Token handling follows the approved storage policy.
- [ ] Axios attaches one correct Bearer token to authenticated requests.
- [ ] Unauthenticated requests do not send a stale token.
- [ ] Protected routes block signed-out users.
- [ ] Admin and Employee route guards work.
- [ ] Role is sourced from the backend response, not user input.
- [ ] Logout clears the browser's in-memory authentication state.
- [ ] 401 and 403 are handled differently.
- [ ] Backend authorization is verified independently through Postman.
- [ ] No direct browser call to Python FastAPI or Neon exists.
- [ ] Lint and production build succeed.
- [ ] Changes are committed to the existing repository.
- [ ] Actual API details and token-storage decision are recorded.

---

## 23. Handover notes to record

Record these values in the project notes (never record secrets or real tokens):

- Login endpoint and HTTP method.
- Login request property names.
- Login response field names.
- Current-user endpoint and response fields.
- Role values and mapping.
- Access-token lifetime and token type.
- Token storage policy and its refresh/reload behavior.
- Whether refresh/revocation is supported (expected: not in the initial backend design).
- Axios interceptor behavior.
- CORS development origin.
- Tests executed and results.
- Known limitations.

---

## 24. Next milestone — Milestone 13: Admin Dashboard

After Milestone 12 is verified, Milestone 13 will implement the Admin dashboard shell and the supported admin workflows, based strictly on the backend APIs that exist at that time.

Expected areas, subject to actual APIs:
- Admin dashboard layout and navigation.
- Employee list and employee details.
- Create/update/deactivate employee workflows.
- Employee enrollment initiation/status.
- Office configuration and geofence information.
- Attendance overview where supported.

Do not begin Milestone 13 until login, route protection, role separation, and logout have passed the Milestone 12 checks.
