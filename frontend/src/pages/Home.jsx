import { useRef } from "react";
import { Link, useSearchParams } from "react-router-dom";
import Filters from "../components/Filters.jsx";
import ItemCard from "../components/ItemCard.jsx";
import Message from "../components/Message.jsx";
import PostButtons from "../components/PostButtons.jsx";
import { useApi } from "../lib/useApi.js";

/** The home page: search, filters, and posts. */
export default function Home() {
  const [params, setParams] = useSearchParams();
  const { data, error, loading } = useApi(`/items?${params}`);
  const results = useRef(null);

  function pageLink(page) {
    const next = new URLSearchParams(params);
    next.set("page", page);
    return `/?${next}`;
  }

  const showResults = () => results.current.scrollIntoView();

  return (
    <>
      <section className="tag relative bg-manila py-8 pr-6 pl-16 sm:py-12 sm:pr-12 sm:pl-28">
        {/* The punched hole */}
        <span
          aria-hidden="true"
          className="absolute top-1/2 left-5 size-6 -translate-y-1/2 rounded-full bg-white ring-4 ring-ink/25 sm:left-10 sm:size-9"
        />
        <h1 className="max-w-xl text-3xl leading-[1.05] text-ink-dark sm:text-5xl">
          Lost it on campus? Let's get it back to you.
        </h1>
        <p className="mt-3 mb-6 max-w-md text-lg">
          BalikUEP is the lost and found for students and staff of the University of Eastern Philippines.
        </p>
        <PostButtons />
      </section>

      <section className="mt-10" aria-label="Search posts">
        <Filters
          params={params}
          errors={error?.fields}
          onSearch={(filters) => setParams(filters)}
          onSubmit={showResults}
        />
      </section>

      <section ref={results} className="mt-10 scroll-mt-4" aria-busy={loading}>
        <div aria-live="polite">
          {error && <Message>{error.fields?.to ?? error.message}</Message>}
          {!data && !error && <p className="text-muted">Loading posts…</p>}
          {data && <h2 className="text-2xl">{countPosts(data.totalItems)}</h2>}
        </div>
        {data && data.items.length === 0 && (
          <p className="mt-2 text-muted">
            {data.totalItems > 0 ? (
              <Link to={pageLink(1)} className="font-semibold text-ink underline">
                Go to the first page
              </Link>
            ) : (
              "Try fewer words or filters, or post the item so others can look for it."
            )}
          </p>
        )}
        {data && (
          <ul className={`mt-5 grid gap-5 sm:grid-cols-2 lg:grid-cols-3 ${loading ? "opacity-60" : ""}`}>
            {data.items.map((item) => (
              <li key={item.id}>
                <ItemCard item={item} />
              </li>
            ))}
          </ul>
        )}
        {data && data.totalPages > 1 && data.items.length > 0 && (
          <nav className="mt-8 flex items-center justify-between gap-3" aria-label="Pages">
            <span className="flex-1">
              {data.page > 1 && (
                <Link to={pageLink(data.page - 1)} onClick={showResults} className="button-plain">
                  Newer
                </Link>
              )}
            </span>
            <span className="text-muted">
              Page {data.page} of {data.totalPages}
            </span>
            <span className="flex-1 text-right">
              {data.page < data.totalPages && (
                <Link to={pageLink(data.page + 1)} onClick={showResults} className="button-plain">
                  Older
                </Link>
              )}
            </span>
          </nav>
        )}
      </section>
    </>
  );
}

function countPosts(count) {
  if (count === 0) return "No posts found";
  return count === 1 ? "1 post" : `${count} posts`;
}
