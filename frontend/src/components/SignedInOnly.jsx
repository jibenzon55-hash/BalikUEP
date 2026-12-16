import { Navigate, Outlet, useLocation } from "react-router-dom";
import { useAuth } from "../lib/AuthProvider.jsx";

/** Sends guests to Login, and remembers the page they wanted. */
export default function SignedInOnly() {
  const { user, checking } = useAuth();
  const location = useLocation();
  if (checking) return null;
  return user ? <Outlet /> : <Navigate to="/login" replace state={{ from: location }} />;
}
