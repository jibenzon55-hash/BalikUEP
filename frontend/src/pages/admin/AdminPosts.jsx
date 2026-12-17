import { useEffect, useState } from "react";
import { Link, useOutletContext, useSearchParams } from "react-router-dom";
import Field from "../../components/Field.jsx";
import ItemLabels from "../../components/ItemLabels.jsx";
import ItemPhoto from "../../components/ItemPhoto.jsx";
import Message from "../../components/Message.jsx";
import Pages from "../../components/Pages.jsx";
import VisibilityButton from "../../components/VisibilityButton.jsx";
import { STATUS_NAMES, formatDay } from "../../lib/format.js";
import { useApi } from "../../lib/useApi.js";

/** Every post, including hidden and finished ones (FR-6.1 and FR-6.2). */
export default function AdminPosts() {
  const { reloadCounts } = useOutletContext();
  const [params, setParams] = useSearchParams();
  const { data, error, loading, reload } = useApi(`/admin/items?${params}`);

  return (
    <section aria-busy={loading}>
      <PostFilters params={params} errors={error?.fields} onSearch={setParams} />
      <div aria-live="polite" className="mt-6">
        {error && <Message>{error.message}</Message>}
        {!data && !error && <p className="text-muted">Loading the posts…</p>}
        {data && <h2 className="text-xl">{data.totalItems === 1 ? "1 post" : `${data.totalItems} posts`}</h2>}
      </div>
      {data && (
        <>
          <ul className={`divide-y divide-line ${loading ? "opacity-60" : ""}`}>
            {data.items.map(({ item, ownerName, ownerEmail }) => (
              <li key={item.id} className="flex gap-4 py-5">
                <ItemPhoto item={item} width={240} className="size-16 shrink-0 rounded-md sm:size-24" />
                <div className="min-w-0 flex-1 space-y-1">
                  <ItemLabels item={item} showOpen />
                  <h3 className="font-display text-xl leading-tight font-bold break-words">
                    <Link to={`/items/${item.id}`} className="hover:underline">
                      {item.title}
                    </Link>
                  </h3>
                  <p className="break-words text-muted">
                    Posted {formatDay(item.createdAt)} by {ownerName} ({ownerEmail})
                  </p>
                  <div className="pt-2">
                    <VisibilityButton
                      item={item}
                      onChange={() => {
                        reload();
                        reloadCounts();
                      }}
                    />
                  </div>
                </div>
              </li>
            ))}
          </ul>
          <Pages data={data} onMove={() => window.scrollTo(0, 0)} />
        </>
      )}
    </section>
  );
}

/** The page address holds the filters. Lists search at once, and the text waits for Enter or the button. */
function PostFilters({ params, errors, onSearch }) {
  const current = params.get("q") ?? "";
  const [words, setWords] = useState(current);
  useEffect(() => setWords(current), [current]);

  function change(name, value) {
    const next = new URLSearchParams(params);
    next.delete("page");
    if (value.trim()) next.set(name, value);
    else next.delete(name);
    onSearch(next);
  }

  function list(name) {
    return {
      as: "select",
      required: false,
      value: params.get(name) ?? "",
      onChange: (event) => change(name, event.target.value),
    };
  }

  return (
    <form
      role="search"
      onSubmit={(event) => {
        event.preventDefault();
        change("q", words);
      }}
      className="grid grid-cols-2 gap-4 sm:grid-cols-3"
    >
      <div className="col-span-2 flex items-end gap-3 sm:col-span-3">
        <Field
          label="Words in the post"
          type="search"
          maxLength={100}
          required={false}
          className="min-w-0 flex-1"
          error={errors?.q}
          value={words}
          onChange={(event) => setWords(event.target.value)}
        />
        <button className="button-primary">Search</button>
      </div>
      <Field label="Type" {...list("type")}>
        <option value="">All</option>
        <option value="LOST">Lost</option>
        <option value="FOUND">Found</option>
      </Field>
      <Field label="Status" {...list("status")}>
        <option value="">All</option>
        {Object.entries(STATUS_NAMES).map(([status, name]) => (
          <option key={status} value={status}>
            {name}
          </option>
        ))}
      </Field>
      <Field label="Visibility" className="col-span-2 sm:col-span-1" {...list("hidden")}>
        <option value="">All</option>
        <option value="false">Visible</option>
        <option value="true">Hidden</option>
      </Field>
    </form>
  );
}
