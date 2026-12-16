import { STATUS_NAMES } from "../lib/format.js";

const LABEL = "rounded-md px-2.5 py-0.5 text-sm font-semibold";

/** "Lost" or "Found", and the status once the post is no longer open. */
export default function ItemLabels({ item, showOpen = false }) {
  const lost = item.type === "LOST";
  return (
    <div className="flex flex-wrap gap-2">
      <span className={`${LABEL} ${lost ? "bg-manila text-ink-dark" : "bg-ink text-white"}`}>
        {lost ? "Lost" : "Found"}
      </span>
      {(showOpen || item.status !== "OPEN") && (
        <span className={`${LABEL} border border-muted text-text`}>{STATUS_NAMES[item.status]}</span>
      )}
      {item.hidden && <span className={`${LABEL} border border-danger text-danger`}>Hidden</span>}
    </div>
  );
}
