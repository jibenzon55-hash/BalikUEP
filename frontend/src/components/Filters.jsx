import { useEffect, useState } from "react";
import { Search } from "lucide-react";
import Field from "./Field.jsx";
import { useApi } from "../lib/useApi.js";

const EMPTY = { q: "", type: "", category: "", location: "", from: "", to: "" };

/** The search form. The page address holds the filters, so results can be shared and Back works. */
export default function Filters({ params, errors, onSearch, onSubmit }) {
  const { data: categories } = useApi("/categories");
  const [values, setValues] = useState(EMPTY);
  const address = params.toString();

  useEffect(() => {
    const current = new URLSearchParams(address);
    setValues(Object.fromEntries(Object.keys(EMPTY).map((name) => [name, current.get(name) ?? ""])));
  }, [address]);

  function search(next) {
    setValues(next);
    onSearch(Object.entries(next).filter(([, value]) => value.trim()));
  }

  function field(name) {
    return {
      name,
      value: values[name],
      required: false,
      error: errors?.[name],
      onChange: (event) => setValues({ ...values, [name]: event.target.value }),
    };
  }

  /** Lists search at once. Text and dates wait for the Search button. */
  function list(name) {
    return { ...field(name), as: "select", onChange: (event) => search({ ...values, [name]: event.target.value }) };
  }

  const hasFilters = Object.values(values).some(Boolean);

  return (
    <form
      role="search"
      onSubmit={(event) => {
        event.preventDefault();
        search(values);
        onSubmit(); // On a phone, the results are below the form
      }}
      className="grid grid-cols-2 gap-4 sm:grid-cols-6"
    >
      <Field
        label="What are you looking for?"
        type="search"
        placeholder="Black wallet"
        maxLength={100}
        className="col-span-2 sm:col-span-6"
        {...field("q")}
      />
      <Field label="Type" className="sm:col-span-1" {...list("type")}>
        <option value="">All</option>
        <option value="LOST">Lost</option>
        <option value="FOUND">Found</option>
      </Field>
      <Field label="Category" className="sm:col-span-2" {...list("category")}>
        <option value="">All</option>
        {categories?.map((category) => (
          <option key={category.id} value={category.id}>
            {category.name}
          </option>
        ))}
      </Field>
      <Field
        label="Place"
        placeholder="Library"
        maxLength={120}
        className="col-span-2 sm:col-span-3"
        {...field("location")}
      />
      <Field label="From" type="date" className="min-w-0 sm:col-span-2" {...field("from")} />
      <Field label="To" type="date" className="min-w-0 sm:col-span-2" {...field("to")} />
      <div className="col-span-2 flex gap-3 sm:items-start sm:pt-7">
        <button className="button-primary flex-1">
          <Search size={18} aria-hidden="true" />
          Search
        </button>
        {hasFilters && (
          <button type="button" onClick={() => search(EMPTY)} className="button-plain">
            Clear
          </button>
        )}
      </div>
    </form>
  );
}
