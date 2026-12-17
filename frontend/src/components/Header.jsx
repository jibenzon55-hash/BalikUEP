import { Link, NavLink } from "react-router-dom";
import { LogOut } from "lucide-react";
import { useAuth } from "../lib/AuthProvider.jsx";

export default function Header() {
  const { user, checking, logOut } = useAuth();

  return (
    <header className="border-b border-line">
      <div className="mx-auto flex max-w-5xl flex-wrap items-center justify-between gap-x-4 px-4 py-3 sm:px-6">
        <Link to="/" className="flex shrink-0 items-center gap-2 font-display text-xl font-bold text-ink">
          <img src="/tag.svg" alt="" className="size-8" />
          BalikUEP
        </Link>

        {!checking && (
          <nav className="ml-auto flex min-w-0 items-center gap-1 sm:gap-3" aria-label="Account">
            {user ? (
              <>
                {user.role === "ADMIN" && (
                  <NavLink to="/admin" className="button px-2 text-ink hover:bg-mist aria-[current=page]:underline sm:px-3">
                    Admin
                  </NavLink>
                )}
                <NavLink to="/my-posts" className="button px-2 text-ink hover:bg-mist aria-[current=page]:underline sm:px-3">
                  My posts
                </NavLink>
                <NavLink to="/my-claims" className="button px-2 text-ink hover:bg-mist aria-[current=page]:underline sm:px-3">
                  My claims
                </NavLink>
                <button
                  onClick={logOut}
                  title={`Signed in as ${user.fullName}`}
                  className="button px-2 text-ink hover:bg-mist sm:px-3"
                >
                  <LogOut size={18} aria-hidden="true" />
                  <span className="sr-only sm:not-sr-only">Log out</span>
                </button>
              </>
            ) : (
              <>
                <NavLink to="/login" className="button px-2 text-ink hover:bg-mist sm:px-3">
                  Log in
                </NavLink>
                <NavLink to="/register" className="button-primary px-4">
                  Register
                </NavLink>
              </>
            )}
          </nav>
        )}
      </div>
    </header>
  );
}
