/** How sure the AI is about a match, and why. */
export default function MatchReason({ match }) {
  return (
    <p className="break-words">
      <span className="font-semibold text-ink">{match.score}% match.</span> {match.reason}
    </p>
  );
}
