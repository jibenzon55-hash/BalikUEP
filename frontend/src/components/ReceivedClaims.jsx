import { useState } from "react";
import ClaimDetails from "./ClaimDetails.jsx";
import ConfirmButton from "./ConfirmButton.jsx";
import Field from "./Field.jsx";
import Message from "./Message.jsx";
import { api } from "../lib/api.js";
import { useApi } from "../lib/useApi.js";
import { useForm } from "../lib/useForm.js";

/** The claims on a found post, for its finder and for administrators. */
export default function ReceivedClaims({ item, onChange }) {
  const { data: claims, error, loading, reload } = useApi(`/items/${item.id}/claims`);

  async function decide(claim, action, body) {
    await api(`/claims/${claim.id}/${action}`, { method: "PATCH", body });
    // The item's status may have changed too
    reload();
    onChange();
  }

  return (
    <section className="mt-12 max-w-2xl">
      <h2 className="mb-4 text-2xl">Claims received</h2>
      {loading && <p className="text-muted">Loading the claims…</p>}
      {error && <Message>{error.message}</Message>}
      {claims?.length === 0 && <p className="text-muted">Nobody has claimed this item yet.</p>}
      <ul className="space-y-4">
        {claims?.map((claim) => (
          <li key={claim.id} className="space-y-4 rounded-md border border-line p-4">
            <ClaimDetails claim={claim} />
            {/* The status in the key gives each step fresh buttons */}
            {!claim.mine && (
              <Decisions
                key={claim.status}
                claim={claim}
                item={item}
                decide={(action, body) => decide(claim, action, body)}
              />
            )}
          </li>
        ))}
      </ul>
    </section>
  );
}

function Decisions({ claim, item, decide }) {
  if (claim.status === "APPROVED") {
    return (
      <div className="flex flex-wrap gap-3">
        <ConfirmButton
          label="Mark as returned"
          question="Did you hand the item over? Any other claims will be rejected. This can't be undone."
          confirmLabel="Yes, it was returned"
          onConfirm={() => decide("complete")}
        />
        <ConfirmButton
          label="Cancel approval"
          question="Cancel this approval? The item opens again, and contact details are hidden again."
          confirmLabel="Yes, cancel approval"
          onConfirm={() => decide("cancel")}
        />
      </div>
    );
  }
  if (claim.status !== "PENDING") return null;
  return (
    <div className="flex flex-wrap gap-3">
      {item.status === "OPEN" ? (
        <ConfirmButton
          label="Approve"
          question="Approve this claim? The item is reserved, and the finder and claimant see each other's name, email, and contact number."
          confirmLabel="Yes, approve"
          onConfirm={() => decide("approve")}
        />
      ) : (
        <p className="w-full text-muted">On hold, because another claim is approved.</p>
      )}
      <RejectButton onReject={(body) => decide("reject", body)} />
    </div>
  );
}

function RejectButton({ onReject }) {
  const [open, setOpen] = useState(false);
  const form = useForm({ reason: "" }, onReject);

  if (!open) {
    return (
      <button className="button-plain" onClick={() => setOpen(true)}>
        Reject
      </button>
    );
  }
  return (
    <form onSubmit={form.submit} className="w-full space-y-3 rounded-md bg-mist p-4">
      <Field
        label="Why are you rejecting this claim?"
        maxLength={255}
        autoFocus
        hint="The claimant will see this. Don't give away the right answer."
        {...form.field("reason")}
      />
      {form.error && !form.error.fields?.reason && <Message>{form.error.message}</Message>}
      <div className="flex flex-wrap gap-3">
        <button className="button-primary" disabled={form.sending}>
          {form.sending ? "One moment…" : "Reject claim"}
        </button>
        <button type="button" className="button-plain" onClick={() => setOpen(false)} disabled={form.sending}>
          Go back
        </button>
      </div>
    </form>
  );
}
