import { Outlet, NavLink } from "react-router-dom";
import { useAuth } from "../auth/authState";
import AuthStatus from "../components/auth/AuthStatus";

export default function AuthenticatedLayout() {
  const { logout } = useAuth();

  return (
    <div className="layout">
      <nav className="navbar">
        <div className="brand">MASHCOD Face Attendance</div>
        <div className="user-info">
          <AuthStatus />
        </div>
        <div className="nav-links">
          <NavLink
            to="/admin"
            end
            className={({ isActive }) => `nav-link ${isActive ? "active" : ""}`}
          >
            Admin
          </NavLink>
          <NavLink
            to="/employee"
            className={({ isActive }) => `nav-link ${isActive ? "active" : ""}`}
          >
            Employee
          </NavLink>
          <button type="button" className="logout-btn" onClick={logout}>
            Logout
          </button>
        </div>
      </nav>
      <main className="layout-main">
        <Outlet />
      </main>
    </div>
  );
}
