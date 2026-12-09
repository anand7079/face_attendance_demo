import { Navigate } from "react-router-dom";
import { useAuth } from "./authState";
import type { Role } from "../types/auth";

interface RoleRouteProps {
  roles: Role[];
  children: React.ReactNode;
}

export function RoleRoute({ roles, children }: RoleRouteProps) {
  const { status, user } = useAuth();

  if (status === "loading") {
    return <div className="panel">Loading...</div>;
  }

  if (status === "unauthenticated" || !user || !roles.includes(user.role)) {
    return <Navigate to="/unauthorized" replace />;
  }

  return <>{children}</>;
}
