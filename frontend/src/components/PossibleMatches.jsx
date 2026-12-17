import { useEffect } from "react";
import { Link } from "react-router-dom";
import ItemLabels from "./ItemLabels.jsx";
import ItemPhoto from "./ItemPhoto.jsx";
import MatchReason from "./MatchReason.jsx";
import Message from "./Message.jsx";
import { formatDate } from "../lib/format.js";
import { useApi } from "../lib/useApi.js";

/** The AI matches of an open post, for its owner. Without an answer from the AI, posts of the same category. */
export default function PossibleMatches({ item }) {
  const { data, error, loading, reload } = useApi(`/items/${item.id}/matches`);
  const checking = data?.status === "CHECKING";

  // The check runs in the background, so ask again until it is done
  useEffect(() => {
    if (!checking || error) return;
    const timer = setTimeout(reload, 3000);
    return () => clearTimeout(timer);
  }, [data, checking, error, reload]);

  const lost = item.type === "LOST";

  return (
    <section className="mt-12 max-w-2xl" aria-busy={loading || checking}>
      <h2 className="mb-2 text-2xl">Possible matches</h2>
      <div aria-live="polite" className="mb-4 text-muted">
        {loading && <p>Loading the matches…</p>}
        {error && <Message>{error.message}</Message>}
        {data && !error && <p>{describe(data, lost)}</p>}
      </div>
      <MatchItems matches={data?.matches} />
      {data?.similar.length > 0 && (
        <>
          <h3 className="mb-3 font-display text-xl font-bold">
            {lost ? "Found" : "Lost"} items in {item.category}
          </h3>
          <MatchItems matches={data.similar} />
        </>
      )}
    </section>
  );
}

function MatchItems({ matches }) {
  if (!matches?.length) return null;
  return (
    <ul className="space-y-4">
      {matches.map((match) => (
        <li
          key={match.item.id}
          className="relative flex gap-4 rounded-md border border-line p-4 hover:border-ink"
        >
          <ItemPhoto item={match.item} width={240} className="size-20 shrink-0 rounded-md sm:size-24" />
          <div className="min-w-0 space-y-1">
            <ItemLabels item={match.item} />
            <h3 className="font-display text-xl leading-tight font-bold break-words">
              <Link to={`/items/${match.item.id}`} className="after:absolute after:inset-0 after:rounded-md">
                {match.item.title}
              </Link>
            </h3>
            <p className="break-words text-muted">
              {match.item.location}, {formatDate(match.item.date)}
            </p>
            {match.score !== undefined && <MatchReason match={match} />}
          </div>
        </li>
      ))}
    </ul>
  );
}

function describe({ status, matches, similar }, lost) {
  if (matches.length > 0) {
    return lost
      ? "Suggested by AI, so check each one yourself. If one is yours, open it and claim it."
      : "Suggested by AI, so check each one yourself. The owner can see your post too, and can claim the item.";
  }
  if (status === "CHECKING") return "AI is comparing your post with others…";
  if (status === "DONE") return "No likely matches yet. New posts are compared with yours automatically.";
  return similar.length > 0
    ? "AI matching isn't available right now. These posts are in the same category."
    : "AI matching isn't available right now, and there are no similar posts yet.";
}
