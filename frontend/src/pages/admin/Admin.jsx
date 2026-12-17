import { Link, NavLink, Outlet, useLocation } from "react-router-dom";
import Message from "../../components/Message.jsx";
import { useApi } from "../../lib/useApi.js";

const COUNTS = [
  { name: "openPosts", label: "Open posts", to: "/admin/posts?status=OPEN&hidden=false" },
  { name: "pendingClaims", label: "Pending claims", to: "/admin/claims?status=PENDING" },
  { name: "returnedItems", label: "Returned items", to: "/admin/posts?status=RETURNED" },
];

const TABS = [
  { label: "Posts", to: "/admin/posts" },
  { label: "Claims", to: "/admin/claims" },
  { label: "Categories", to: "/admin/categories" },
];

/** The dashboard. The counts stay on top, and the chosen list is below them. */
export default function Admin() {
  const { data: stats, error, reload } = useApi("/admin/stats");
  const { pathname, search } = useLocation();

  return (
    <>
      <h1 className="mb-6 text-3xl">Administration</h1>
      {error && <Message>{error.message}</Message>}
      <ul className="grid grid-cols-3 gap-2 sm:gap-4">
        {COUNTS.map(({ name, label, to }) => (
          <li key={name}>
            <Link
              to={to}
              aria-current={to === pathname + search ? "true" : undefined}
              className="flex h-full flex-col rounded-lg border border-line p-3 hover:border-ink aria-[current=true]:border-ink aria-[current=true]:bg-mist sm:p-5"
            >
              <span className="font-display text-3xl font-bold text-ink sm:text-4xl">{stats?.[name] ?? "–"}</span>
              <span className="text-sm text-muted sm:text-base">{label}</span>
            </Link>
          </li>
        ))}
      </ul>
      <nav className="mt-8 mb-6 flex border-b border-line" aria-label="Administration">
        {TABS.map(({ label, to }) => (
          <NavLink
            key={to}
            to={to}
            className="-mb-px inline-flex min-h-11 items-center border-b-4 border-transparent px-3 font-semibold text-ink hover:bg-mist aria-[current=page]:border-manila sm:px-5"
          >
            {label}
          </NavLink>
        ))}
      </nav>
      {/* The lists call this after a change, so the counts stay right */}
      <Outlet context={{ reloadCounts: reload }} />
    </>
  );
}
