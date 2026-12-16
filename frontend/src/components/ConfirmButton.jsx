import { useState } from "react";
import Message from "./Message.jsx";

/** A button that asks once more before it does something that can't be undone. */
export default function ConfirmButton({ label, question, confirmLabel, onConfirm }) {
  const [asking, setAsking] = useState(false);
  const [sending, setSending] = useState(false);
  const [error, setError] = useState(null);

  async function confirm() {
    setSending(true);
    setError(null);
    try {
      await onConfirm();
    } catch (problem) {
      setError(problem.message);
      setSending(false);
    }
  }

  if (!asking) {
    return (
      <button className="button-plain" onClick={() => setAsking(true)}>
        {label}
      </button>
    );
  }
  return (
    <div role="group" aria-label={question} className="w-full space-y-3 rounded-md bg-mist p-4">
      <p className="font-semibold">{question}</p>
      {error && <Message>{error}</Message>}
      <div className="flex flex-wrap gap-3">
        <button className="button-primary" onClick={confirm} disabled={sending}>
          {sending ? "One moment…" : confirmLabel}
        </button>
        <button className="button-plain" onClick={() => setAsking(false)} disabled={sending} autoFocus>
          Go back
        </button>
      </div>
    </div>
  );
}
