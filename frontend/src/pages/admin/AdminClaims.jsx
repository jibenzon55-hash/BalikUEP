import { Link, useSearchParams } from "react-router-dom";
import ClaimDetails from "../../components/ClaimDetails.jsx";
import Field from "../../components/Field.jsx";
import Message from "../../components/Message.jsx";
import Pages from "../../components/Pages.jsx";
import { CLAIM_STATUS_NAMES } from "../../lib/format.js";
import { useApi } from "../../lib/useApi.js";

/** Every claim (FR-6.1). Decisions happen on the item's page, next to the photo and the question. */
export default function AdminClaims() {
  const [params, setParams] = useSearchParams();
  const { data, error, loading } = useApi(`/admin/claims?${params}`);

  return (
    <section aria-busy={loading}>
      <Field
        label="Status"
        as="select"
        required={false}
        className="max-w-xs"
        value={params.get("status") ?? ""}
        onChange={(event) => setParams(event.target.value ? { status: event.target.value } : {})}
      >
        <option value="">All</option>
        {Object.entries(CLAIM_STATUS_NAMES).map(([status, name]) => (
          <option key={status} value={status}>
            {name}
          </option>
        ))}
      </Field>
      <div aria-live="polite" className="mt-6">
        {error && <Message>{error.message}</Message>}
        {!data && !error && <p className="text-muted">Loading the claims…</p>}
        {data && <h2 className="text-xl">{data.totalItems === 1 ? "1 claim" : `${data.totalItems} claims`}</h2>}
      </div>
      {data && (
        <>
          <ul className={`mt-4 grid items-start gap-4 md:grid-cols-2 ${loading ? "opacity-60" : ""}`}>
            {data.items.map((claim) => (
              <li key={claim.id} className="space-y-3 rounded-md border border-line p-4">
                <h3 className="font-display text-xl leading-tight font-bold break-words">
                  <Link to={`/items/${claim.item.id}`} className="hover:underline">
                    {claim.item.title}
                  </Link>
                </h3>
                {claim.item.hidden && <p className="text-danger">This post is hidden.</p>}
                <ClaimDetails claim={claim} />
                {!claim.mine && (claim.status === "PENDING" || claim.status === "APPROVED") && (
                  <Link to={`/items/${claim.item.id}`} className="button-plain">
                    Review on the item's page
                  </Link>
                )}
              </li>
            ))}
          </ul>
          <Pages data={data} onMove={() => window.scrollTo(0, 0)} />
        </>
      )}
    </section>
  );
}
