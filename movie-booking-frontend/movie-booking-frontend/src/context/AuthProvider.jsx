import { useEffect, useState } from "react";
import { AuthContext } from "./AuthContext";
import { loginUser, registerUser, getMe } from "../api/authApi";

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(Boolean(localStorage.getItem("token")));

  // on page load, if a token is stored, ask the backend who it belongs to
  useEffect(() => {
    if (!localStorage.getItem("token")) return;

    getMe()
      .then((res) => setUser(res.data))
      .catch(() => localStorage.removeItem("token"))
      .finally(() => setLoading(false));
  }, []);

  const saveSession = (data) => {
    localStorage.setItem("token", data.token);
    setUser(data.user);
    return data.user;
  };

  const login = async (email, password) => {
    const res = await loginUser({ email, password });
    return saveSession(res.data);
  };

  const register = async (fullName, email, password) => {
    const res = await registerUser({ fullName, email, password });
    return saveSession(res.data);
  };

  const logout = () => {
    localStorage.removeItem("token");
    setUser(null);
  };

  const value = {
    user,
    loading,
    isAdmin: user?.role === "ADMIN",
    login,
    register,
    logout,
  };

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}