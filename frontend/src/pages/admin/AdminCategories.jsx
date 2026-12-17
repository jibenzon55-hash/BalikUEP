import { useState } from "react";
import ConfirmButton from "../../components/ConfirmButton.jsx";
import Field from "../../components/Field.jsx";
import Message from "../../components/Message.jsx";
import { api } from "../../lib/api.js";
import { useApi } from "../../lib/useApi.js";
import { useForm } from "../../lib/useForm.js";

/** Adds, renames, and deletes categories (FR-6.3). */
export default function AdminCategories() {
  const { data: categories, error, loading, reload } = useApi("/categories");
  const [renaming, setRenaming] = useState(null);
  const [added, setAdded] = useState(0);

  return (
    <section className="max-w-2xl" aria-busy={loading}>
      <NameForm
        // A new key empties the form after a category is added
        key={added}
        label="New category"
        button="Add"
        onSave={async (body) => {
          await api("/admin/categories", { method: "POST", body });
          setAdded(added + 1);
          reload();
        }}
      />
      {loading && <p className="mt-6 text-muted">Loading the categories…</p>}
      {error && <Message>{error.message}</Message>}
      <ul className="mt-6 divide-y divide-line border-y border-line">
        {categories?.map((category) => (
          <li key={category.id} className="py-3">
            {renaming === category.id ? (
              <NameForm
                label={`New name for ${category.name}`}
                name={category.name}
                button="Save"
                autoFocus
                onClose={() => setRenaming(null)}
                onSave={async (body) => {
                  await api(`/admin/categories/${category.id}`, { method: "PUT", body });
                  setRenaming(null);
                  reload();
                }}
              />
            ) : (
              <div className="flex flex-wrap items-center gap-3">
                <span className="w-full min-w-0 font-semibold sm:w-auto sm:flex-1 break-words">{category.name}</span>
                <button className="button-plain" onClick={() => setRenaming(category.id)}>
                  Rename<span className="sr-only"> {category.name}</span>
                </button>
                <ConfirmButton
                  label={
                    <>
                      Delete<span className="sr-only"> {category.name}</span>
                    </>
                  }
                  question={`Delete "${category.name}"? This can't be undone.`}
                  confirmLabel="Delete category"
                  onConfirm={async () => {
                    await api(`/admin/categories/${category.id}`, { method: "DELETE" });
                    reload();
                  }}
                />
              </div>
            )}
          </li>
        ))}
      </ul>
    </section>
  );
}

function NameForm({ label, name = "", button, autoFocus, onSave, onClose }) {
  const form = useForm({ name }, onSave);
  return (
    <form onSubmit={form.submit} className="space-y-3">
      <Field label={label} maxLength={60} autoFocus={autoFocus} {...form.field("name")} />
      {form.error && !form.error.fields?.name && <Message>{form.error.message}</Message>}
      <div className="flex flex-wrap gap-3">
        <button className="button-primary" disabled={form.sending}>
          {form.sending ? "Saving…" : button}
        </button>
        {onClose && (
          <button type="button" className="button-plain" onClick={onClose} disabled={form.sending}>
            Go back
          </button>
        )}
      </div>
    </form>
  );
}
