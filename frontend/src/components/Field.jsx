import { useId } from "react";

/** A label with an input, or with a "textarea" or "select". */
export default function Field({ label, hint, error, as: Control = "input", className = "", ...input }) {
  const id = useId();
  const note = error ?? hint;

  return (
    <div className={className}>
      <label htmlFor={id} className="mb-1 block font-semibold">
        {label}
      </label>
      <Control
        id={id}
        required
        aria-invalid={Boolean(error)}
        aria-describedby={note ? `${id}-note` : undefined}
        className={`min-h-11 w-full rounded-md border bg-white px-3 ${Control === "textarea" ? "py-2" : ""} ${
          error ? "border-danger" : "border-muted"
        }`}
        {...input}
      />
      {note && (
        <p id={`${id}-note`} className={`mt-1 text-sm ${error ? "text-danger" : "text-muted"}`}>
          {note}
        </p>
      )}
    </div>
  );
}
