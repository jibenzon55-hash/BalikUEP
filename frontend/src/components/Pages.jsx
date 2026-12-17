import { Link, useLocation } from "react-router-dom";

/** The links to newer and older results. "data" is one page from the server. */
export default function Pages({ data, onMove }) {
  const { pathname, search } = useLocation();

  function pageLink(page) {
    const params = new URLSearchParams(search);
    params.set("page", page);
    return `${pathname}?${params}`;
  }

  // For example, after the last post of the last page is gone
  if (data.items.length === 0 && data.totalItems > 0) {
    return (
      <Link to={pageLink(1)} className="mt-2 inline-block font-semibold text-ink underline">
        Go to the first page
      </Link>
    );
  }
  if (data.totalPages < 2) return null;
  return (
    <nav className="mt-8 flex items-center justify-between gap-3" aria-label="Pages">
      <span className="flex-1">
        {data.page > 1 && (
          <Link to={pageLink(data.page - 1)} onClick={onMove} className="button-plain">
            Newer
          </Link>
        )}
      </span>
      <span className="text-muted">
        Page {data.page} of {data.totalPages}
      </span>
      <span className="flex-1 text-right">
        {data.page < data.totalPages && (
          <Link to={pageLink(data.page + 1)} onClick={onMove} className="button-plain">
            Older
          </Link>
        )}
      </span>
    </nav>
  );
}
