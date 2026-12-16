import { Link } from "react-router-dom";
import ItemLabels from "../components/ItemLabels.jsx";
import ItemPhoto from "../components/ItemPhoto.jsx";
import Message from "../components/Message.jsx";
import PostButtons from "../components/PostButtons.jsx";
import { formatDate } from "../lib/format.js";
import { useApi } from "../lib/useApi.js";

export default function MyPosts() {
  const { data: items, error, loading } = useApi("/items/mine");

  return (
    <>
      <div className="mb-8 flex flex-wrap items-center justify-between gap-4">
        <h1 className="text-3xl">My posts</h1>
        <PostButtons />
      </div>
      {loading && <p className="text-muted">Loading your posts…</p>}
      {error && <Message>{error.message}</Message>}
      {items?.length === 0 && <p className="text-muted">You haven't posted anything yet.</p>}
      <ul className="divide-y divide-line">
        {items?.map((item) => (
          <li key={item.id} className="relative flex gap-4 py-4 hover:bg-mist">
            <ItemPhoto item={item} width={240} className="size-20 shrink-0 rounded-md sm:size-24" />
            <div className="min-w-0 space-y-1">
              <ItemLabels item={item} showOpen />
              <h2 className="text-xl break-words">
                <Link to={`/items/${item.id}`} className="after:absolute after:inset-0">
                  {item.title}
                </Link>
              </h2>
              <p className="break-words text-muted">
                {item.location}, {formatDate(item.date)}
              </p>
              {item.pendingClaims > 0 && (
                <p className="font-semibold text-ink">{describeClaims(item)}</p>
              )}
            </div>
          </li>
        ))}
      </ul>
    </>
  );
}

function describeClaims({ pendingClaims, status }) {
  const count = pendingClaims === 1 ? "1 claim" : `${pendingClaims} claims`;
  return status === "OPEN" ? `${count} to review` : `${count} on hold`;
}
