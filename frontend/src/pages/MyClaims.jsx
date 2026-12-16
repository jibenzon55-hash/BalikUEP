import { Link } from "react-router-dom";
import ClaimDetails from "../components/ClaimDetails.jsx";
import ItemPhoto from "../components/ItemPhoto.jsx";
import Message from "../components/Message.jsx";
import { useApi } from "../lib/useApi.js";

export default function MyClaims() {
  const { data: claims, error, loading } = useApi("/claims/mine");

  return (
    <>
      <h1 className="mb-8 text-3xl">My claims</h1>
      {loading && <p className="text-muted">Loading your claims…</p>}
      {error && <Message>{error.message}</Message>}
      {claims?.length === 0 && (
        <p className="text-muted">
          You haven't claimed anything yet.{" "}
          <Link to="/?type=FOUND" className="font-semibold text-ink underline">
            Look through the found items
          </Link>
        </p>
      )}
      <ul className="divide-y divide-line">
        {claims?.map((claim) => (
          <li key={claim.id} className="flex gap-4 py-6">
            <ItemPhoto item={claim.item} width={240} className="size-20 shrink-0 rounded-md sm:size-24" />
            <div className="min-w-0 flex-1 space-y-3">
              <h2 className="text-xl break-words">
                {claim.item.hidden ? (
                  claim.item.title
                ) : (
                  <Link to={`/items/${claim.item.id}`} className="hover:underline">
                    {claim.item.title}
                  </Link>
                )}
              </h2>
              {claim.item.hidden && <p className="text-muted">An administrator hid this post.</p>}
              <ClaimDetails claim={claim} />
            </div>
          </li>
        ))}
      </ul>
    </>
  );
}
