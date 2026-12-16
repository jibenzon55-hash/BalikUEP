import { Navigate, Outlet, useLocation } from "react-router-dom";
import { useAuth } from "../lib/AuthProvider.jsx";

/** Sends signed-in people away from Login and Register, to the page they wanted or the home page. */
export default function GuestOnly() {
  const { user, checking } = useAuth();
  const { state } = useLocation();
  if (checking) return null;
  return user ? <Navigate to={state?.from ?? "/"} replace /> : <Outlet />;
}
