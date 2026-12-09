import { Navigate, useLocation } from "react-router-dom";
import { useAuth } from "./authState";

interface ProtectedRouteProps {
  children: React.ReactNode;
}

export function ProtectedRoute({ children }: ProtectedRouteProps) {
  const { status } = useAuth();
  const location = useLocation();

  if (status === "loading") {
    return <div className="panel">Loading...</div>;
  }

  if (status === "unauthenticated") {
    const from = location.pathname === "/" || location.pathname.startsWith("/") ? location.pathname : "/";
    return <Navigate to="/login" replace state={{ from }} />;
  }

  return <>{children}</>;
}
