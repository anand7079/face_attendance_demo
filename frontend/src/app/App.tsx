import { useEffect } from "react";
import { RouterProvider, useNavigate } from "react-router-dom";
import { useAuth } from "../auth/authState";
import { setAuthFailureHandler } from "../services/apiClient";
import { router } from "./router";

function App() {
  const { logout } = useAuth();
  const navigate = useNavigate();

  useEffect(() => {
    setAuthFailureHandler(() => {
      logout();
      navigate("/login", { replace: true });
    });
  }, [logout, navigate]);

  return <RouterProvider router={router} />;
}

export default App;
