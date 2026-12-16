import { useNavigate, useSearchParams } from "react-router-dom";
import ItemForm from "../components/ItemForm.jsx";
import { api } from "../lib/api.js";

const TYPES = [
  { value: "lost", label: "I lost something" },
  { value: "found", label: "I found something" },
];

export default function CreateItem() {
  const navigate = useNavigate();
  const [params, setParams] = useSearchParams();
  const type = params.get("type") === "found" ? "found" : "lost";

  async function save(body) {
    const item = await api("/items", { method: "POST", body });
    navigate(`/items/${item.id}`, { replace: true });
  }

  return (
    <div className="mx-auto max-w-xl">
      <h1 className="mb-6 text-3xl">Post an item</h1>
      <fieldset className="mb-6 grid grid-cols-2 gap-3">
        <legend className="sr-only">Type of post</legend>
        {TYPES.map(({ value, label }) => (
          <label
            key={value}
            className="button cursor-pointer border border-ink px-3 text-center text-ink has-checked:bg-manila has-focus-visible:outline-3 has-focus-visible:outline-offset-2 has-focus-visible:outline-ink"
          >
            <input
              type="radio"
              name="type"
              className="sr-only"
              checked={type === value}
              onChange={() => setParams({ type: value }, { replace: true })}
            />
            {label}
          </label>
        ))}
      </fieldset>
      <ItemForm type={type.toUpperCase()} button="Post" onSave={save} />
    </div>
  );
}
