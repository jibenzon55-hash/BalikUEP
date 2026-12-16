import { Link } from "react-router-dom";
import { CalendarDays, MapPin } from "lucide-react";
import ItemLabels from "./ItemLabels.jsx";
import ItemPhoto from "./ItemPhoto.jsx";
import { formatDate } from "../lib/format.js";

export default function ItemCard({ item }) {
  return (
    <article className="relative flex h-full flex-col overflow-hidden rounded-lg border border-line hover:border-ink">
      <ItemPhoto item={item} width={600} className="aspect-4/3 w-full" />
      <div className="flex flex-1 flex-col gap-2 p-4">
        <ItemLabels item={item} />
        <h3 className="font-display text-xl leading-tight font-bold break-words">
          {/* The link covers the whole card */}
          <Link to={`/items/${item.id}`} className="after:absolute after:inset-0 after:rounded-lg">
            {item.title}
          </Link>
        </h3>
        <p className="mt-auto flex items-start gap-2 pt-1 text-muted">
          <MapPin size={18} aria-hidden="true" className="mt-0.5 shrink-0" />
          <span className="min-w-0 break-words">{item.location}</span>
        </p>
        <p className="flex items-center gap-2 text-muted">
          <CalendarDays size={18} aria-hidden="true" className="shrink-0" />
          {formatDate(item.date)}
        </p>
      </div>
    </article>
  );
}
