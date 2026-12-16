import { useState } from "react";
import { Link, useLocation } from "react-router-dom";
import ClaimDetails from "./ClaimDetails.jsx";
import Field from "./Field.jsx";
import Message from "./Message.jsx";
import { api } from "../lib/api.js";
import { useAuth } from "../lib/AuthProvider.jsx";
import { useApi } from "../lib/useApi.js";
import { useForm } from "../lib/useForm.js";

/** On someone else's found post: the claim button and form, or the claim this person already made. */
export default function ClaimItem({ item }) {
  const { user, checking } = useAuth();
  const location = useLocation();

  if (checking) return null;
  if (user) return <MyClaim item={item} />;
  if (item.status !== "OPEN") return <Unavailable status={item.status} />;
  return (
    <Link to="/login" state={{ from: location }} className="button-primary mt-8">
      Log in to claim this item
    </Link>
  );
}

function MyClaim({ item }) {
  const { data: claims, error, loading, reload } = useApi("/claims/mine");
  const [claiming, setClaiming] = useState(false);

  if (loading) return null;
  if (error) return <Message>{error.message}</Message>;

  // The newest claim comes first
  const claim = claims.find((one) => one.item.id === item.id);
  const active = claim?.status === "PENDING" || claim?.status === "APPROVED";
  const open = item.status === "OPEN";

  return (
    <section className="mt-8 space-y-4">
      {claim && (
        <div className="rounded-md border border-line p-4">
          <h2 className="mb-3 text-xl">Your claim</h2>
          <ClaimDetails claim={claim} />
        </div>
      )}
      {!active && claim?.status !== "COMPLETED" && !open && <Unavailable status={item.status} />}
      {!active && open && !claiming && (
        <button className="button-primary" onClick={() => setClaiming(true)}>
          {claim ? "Claim again" : "This is mine"}
        </button>
      )}
      {!active && open && claiming && (
        <ClaimForm
          item={item}
          onSent={() => {
            setClaiming(false);
            reload();
          }}
          onClose={() => setClaiming(false)}
        />
      )}
    </section>
  );
}

function ClaimForm({ item, onSent, onClose }) {
  const { data, error, loading } = useApi(`/items/${item.id}/question`);
  const form = useForm({ answer: "" }, async (body) => {
    await api(`/items/${item.id}/claims`, { method: "POST", body });
    onSent();
  });

  if (loading) return <p className="text-muted">Loading the question…</p>;
  if (error) return <Message>{error.message}</Message>;

  return (
    <form onSubmit={form.submit} className="space-y-4 rounded-md bg-mist p-4">
      <p>Answer the finder's question to show that the item is yours.</p>
      <Field
        label={<span className="break-words">{data.question}</span>}
        as="textarea"
        rows={3}
        maxLength={500}
        autoFocus
        hint="Only the finder and administrators can read your answer."
        {...form.field("answer")}
      />
      {form.error && !form.error.fields?.answer && <Message>{form.error.message}</Message>}
      <div className="flex flex-wrap gap-3">
        <button className="button-primary" disabled={form.sending}>
          {form.sending ? "Sending…" : "Send claim"}
        </button>
        <button type="button" className="button-plain" onClick={onClose} disabled={form.sending}>
          Go back
        </button>
      </div>
    </form>
  );
}

function Unavailable({ status }) {
  return (
    <p className="mt-8 rounded-md bg-mist p-4">
      {status === "RETURNED"
        ? "This item is back with its owner."
        : "This item is reserved for someone whose claim was approved. It opens again if the handover doesn't happen."}
    </p>
  );
}
