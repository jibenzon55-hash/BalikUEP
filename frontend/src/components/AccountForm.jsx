/** The shared layout of the Login and Register pages. */
export default function AccountForm({ title, form, button, footer, children }) {
  return (
    <div className="mx-auto max-w-md">
      <h1 className="mb-6 text-3xl">{title}</h1>
      <form onSubmit={form.submit} className="space-y-5">
        {children}
        {form.error && (
          <p role="alert" className="rounded-md border border-danger px-3 py-2 text-danger">
            {form.error.message}
          </p>
        )}
        <button className="button-primary w-full" disabled={form.sending}>
          {form.sending ? "One moment…" : button}
        </button>
      </form>
      <p className="mt-6 text-muted">{footer}</p>
    </div>
  );
}
