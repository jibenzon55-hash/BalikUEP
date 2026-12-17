import { Outlet } from "react-router-dom";
import NotFound from "../pages/NotFound.jsx";
import { useAuth } from "../lib/AuthProvider.jsx";

/** Hides the admin pages from everyone else. The server checks the role again on every request. */
export default function AdminOnly() {
  const { user } = useAuth();
  return user.role === "ADMIN" ? <Outlet /> : <NotFound />;
}
