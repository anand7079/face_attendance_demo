import { createContext, useContext, useCallback, useState, type ReactNode } from "react";
import { login as loginService } from "../services/authService";
import { setAccessToken } from "./tokenStore";
import type { AuthContextValue, LoginRequest, LoginResponse, AuthStatus, AuthUser } from "../types/auth";

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

interface AuthProviderProps {
  children: ReactNode;
}

export function AuthProvider({ children }: AuthProviderProps) {
  const [status, setStatus] = useState<AuthStatus>("loading");
  const [user, setUser] = useState<AuthUser | null>(null);

  const loginWithCredentials = useCallback(
    async (request: LoginRequest): Promise<void> => {
      setStatus("loading");
      try {
        const response: LoginResponse = await loginService(request);

        if (!response.accessToken || !response.user) {
          throw new Error("Invalid response from server");
        }

        setAccessToken(response.accessToken);
        setUser(response.user);
        setStatus("authenticated");
      } catch {
        setAccessToken(null);
        setUser(null);
        setStatus("unauthenticated");
        throw new Error("Invalid login credentials. Please check your details and try again.");
      }
    },
    []
  );

  const logout = useCallback((): void => {
    setAccessToken(null);
    setUser(null);
    setStatus("unauthenticated");
  }, []);

  const value: AuthContextValue = {
    status,
    user,
    loginWithCredentials,
    logout,
  };

  return (
    <AuthContext.Provider value={value}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth(): AuthContextValue {
  const context = useContext(AuthContext);
  if (context === undefined) {
    throw new Error("useAuth must be used within an AuthProvider");
  }
  return context;
}

export { AuthContext };
