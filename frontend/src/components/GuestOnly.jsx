import { Navigate, Outlet } from "react-router-dom";
import { useAuth } from "../lib/AuthProvider.jsx";

/** Sends people who are already signed in away from Login and Register. */
export default function GuestOnly() {
  const { user, checking } = useAuth();
  if (checking) return null;
  return user ? <Navigate to="/" replace /> : <Outlet />;
}
