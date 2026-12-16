import { useId } from "react";

export default function Field({ label, hint, error, ...input }) {
  const id = useId();
  const note = error ?? hint;

  return (
    <div>
      <label htmlFor={id} className="mb-1 block font-semibold">
        {label}
      </label>
      <input
        id={id}
        required
        aria-invalid={Boolean(error)}
        aria-describedby={note ? `${id}-note` : undefined}
        className={`min-h-11 w-full rounded-md border bg-white px-3 ${error ? "border-danger" : "border-muted"}`}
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
