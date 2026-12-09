import { useState, useEffect } from "react";
import { useNavigate, useLocation } from "react-router-dom";
import { useAuth } from "../auth/authState";
import LoginForm from "../components/auth/LoginForm";
import type { Role } from "../types/auth";

const ROLE_LANDING: Record<Role, string> = {
  ADMIN: "/admin",
  EMPLOYEE: "/employee",
};

function isInternalPath(path: string | undefined): boolean {
  if (!path) return false;
  if (!path.startsWith("/")) return false;
  if (path.startsWith("//")) return false;
  return true;
}

export default function LoginPage() {
  const { status, user, loginWithCredentials } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();

  const from = isInternalPath(location.state?.from as string | undefined)
    ? (location.state.from as string)
    : "/";

  const loading = status === "loading";
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (status === "authenticated" && user) {
      const landing = ROLE_LANDING[user.role as Role];
      navigate(landing, { replace: true });
    }
  }, [status, user, navigate]);

  async function handleLogin(email: string, password: string) {
    setError(null);
    try {
      await loginWithCredentials({ email, password });
      navigate(from, { replace: true });
    } catch {
      setError("Invalid login credentials. Please check your details and try again.");
    }
  }

  return (
    <main className="page">
      <section className="panel">
        <p className="eyebrow">MASHCOD</p>
        <h1>Sign in</h1>
        <LoginForm
          onLogin={handleLogin}
          loading={loading}
          error={error}
        />
      </section>
    </main>
  );
}
