import Message from "./Message.jsx";

/** The shared layout of the Login and Register pages. */
export default function AccountForm({ title, form, button, footer, children }) {
  return (
    <div className="mx-auto max-w-md">
      <h1 className="mb-6 text-3xl">{title}</h1>
      <form onSubmit={form.submit} className="space-y-5">
        {children}
        {form.error && <Message>{form.error.message}</Message>}
        <button className="button-primary w-full" disabled={form.sending}>
          {form.sending ? "One moment…" : button}
        </button>
      </form>
      <p className="mt-6 text-muted">{footer}</p>
    </div>
  );
}
