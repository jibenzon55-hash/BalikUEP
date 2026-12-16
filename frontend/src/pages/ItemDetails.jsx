import { useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import ConfirmButton from "../components/ConfirmButton.jsx";
import ItemLabels from "../components/ItemLabels.jsx";
import Message from "../components/Message.jsx";
import NotFound from "./NotFound.jsx";
import { api } from "../lib/api.js";
import { formatDate, photoUrl } from "../lib/format.js";
import { useApi } from "../lib/useApi.js";

export default function ItemDetails() {
  const { id } = useParams();
  // Anything else can't be a post
  return /^\d+$/.test(id) ? <Details key={id} id={id} /> : <NotFound />;
}

function Details({ id }) {
  const { data, error, loading } = useApi(`/items/${id}`);
  // The post as the server returned it after "Mark as resolved"
  const [changed, setChanged] = useState(null);

  if (loading) return <p className="text-muted">Loading the post…</p>;
  if (error?.status === 404) return <NotFound />;
  if (error) return <Message>{error.message}</Message>;

  const item = changed ?? data;
  const lost = item.type === "LOST";

  return (
    <article className={item.photoUrl ? "grid gap-8 md:grid-cols-2" : "max-w-2xl"}>
      {item.photoUrl && (
        <img
          src={photoUrl(item.photoUrl, 1000)}
          alt={`Photo of ${item.title}`}
          className="max-h-[32rem] w-full rounded-lg bg-mist object-contain"
        />
      )}
      <div className="min-w-0">
        <ItemLabels item={item} showOpen />
        <h1 className="mt-3 text-3xl break-words sm:text-4xl">{item.title}</h1>
        {item.hidden && (
          <p className="mt-3 text-danger">An administrator hid this post, so it isn't in the search results.</p>
        )}
        <p className="mt-4 break-words whitespace-pre-line">{item.description}</p>
        <dl className="mt-6 grid grid-cols-[auto_1fr] gap-x-6 gap-y-2 border-t border-line pt-6">
          <Detail name={lost ? "Last seen" : "Found at"}>{item.location}</Detail>
          <Detail name={lost ? "Lost on" : "Found on"}>{formatDate(item.date)}</Detail>
          <Detail name="Category">{item.category}</Detail>
          <Detail name="Posted">{new Date(item.createdAt).toLocaleDateString("en-US", { dateStyle: "medium" })}</Detail>
          {item.verificationQuestion && (
            <Detail name="Your question">
              {item.verificationQuestion}
              <span className="block text-sm text-muted">Not shown on this page to anyone else.</span>
            </Detail>
          )}
        </dl>
        {item.mine && <OwnerActions item={item} onChange={setChanged} />}
        {!item.mine && lost && item.status === "OPEN" && (
          <p className="mt-6 rounded-md bg-mist p-4">
            Did you find this?{" "}
            <Link to="/items/new?type=found" className="font-semibold text-ink underline">
              Post it as a found item
            </Link>{" "}
            so its owner can claim it.
          </p>
        )}
      </div>
    </article>
  );
}

function Detail({ name, children }) {
  return (
    <>
      <dt className="text-muted">{name}</dt>
      <dd className="min-w-0 break-words">{children}</dd>
    </>
  );
}

function OwnerActions({ item, onChange }) {
  const navigate = useNavigate();
  const hasApprovedClaim = item.status === "RESERVED" || item.status === "RETURNED";

  return (
    <div className="mt-8 flex flex-wrap gap-3">
      <Link to={`/items/${item.id}/edit`} className="button-primary">
        Edit
      </Link>
      {item.type === "LOST" && item.status === "OPEN" && (
        <ConfirmButton
          label="Mark as resolved"
          question="Did you get it back? The post will leave the search results."
          confirmLabel="Yes, mark as resolved"
          onConfirm={async () => onChange(await api(`/items/${item.id}/resolve`, { method: "PATCH" }))}
        />
      )}
      {!hasApprovedClaim && (
        <ConfirmButton
          label="Delete"
          question="Delete this post and its photo? This can't be undone."
          confirmLabel="Delete post"
          onConfirm={async () => {
            await api(`/items/${item.id}`, { method: "DELETE" });
            navigate("/my-posts", { replace: true });
          }}
        />
      )}
    </div>
  );
}
