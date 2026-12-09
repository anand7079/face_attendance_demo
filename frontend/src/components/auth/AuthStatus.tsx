import { useAuth } from "../../auth/authState";

export default function AuthStatus() {
  const { status, user } = useAuth();

  if (status === "loading") {
    return <span className="badge badge-loading">Loading...</span>;
  }

  if (status === "unauthenticated") {
    return <span className="badge badge-signed-out">Signed out</span>;
  }

  return (
    <span className="badge badge-signed-in">
      {user?.email} ({user?.role})
    </span>
  );
}
