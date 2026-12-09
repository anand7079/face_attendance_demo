import { createBrowserRouter } from "react-router-dom";
import HomePage from "../pages/HomePage";
import LoginPage from "../pages/LoginPage";
import UnauthorizedPage from "../pages/UnauthorizedPage";
import AdminPage from "../pages/AdminPage";
import EmployeePage from "../pages/EmployeePage";
import { ProtectedRoute } from "../auth/ProtectedRoute";
import { RoleRoute } from "../auth/RoleRoute";
import AuthenticatedLayout from "../layouts/AuthenticatedLayout";

export const router = createBrowserRouter([
  {
    path: "/",
    element: <HomePage />,
  },
  {
    path: "/login",
    element: <LoginPage />,
  },
  {
    path: "/unauthorized",
    element: <UnauthorizedPage />,
  },
  {
    path: "/",
    element: <AuthenticatedLayout />,
    children: [
      {
        path: "admin",
        element: (
          <ProtectedRoute>
            <RoleRoute roles={["ADMIN"]}>
              <AdminPage />
            </RoleRoute>
          </ProtectedRoute>
        ),
      },
      {
        path: "employee",
        element: (
          <ProtectedRoute>
            <RoleRoute roles={["EMPLOYEE"]}>
              <EmployeePage />
            </RoleRoute>
          </ProtectedRoute>
        ),
      },
    ],
  },
]);
