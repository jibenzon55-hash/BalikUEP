import { CLAIM_STATUS_NAMES, formatDay } from "../lib/format.js";

/** The status of a claim, its answer, and what happened to it. */
export default function ClaimDetails({ claim }) {
  return (
    <div className="space-y-3">
      <div className="flex flex-wrap items-center gap-x-3 gap-y-1">
        <span className="rounded-md border border-muted px-2.5 py-0.5 text-sm font-semibold">
          {CLAIM_STATUS_NAMES[claim.status]}
        </span>
        <span className="text-sm text-muted">Claimed {formatDay(claim.createdAt)}</span>
      </div>
      <p className="break-words whitespace-pre-line">
        <span className="block text-sm text-muted">{claim.mine ? "Your answer" : "Answer"}</span>
        {claim.answer}
      </p>
      {claim.reason && (
        <p className="break-words whitespace-pre-line">
          <span className="block text-sm text-muted">Reason</span>
          {claim.reason}
        </p>
      )}
      {claim.finder && <Contact title="Finder" person={claim.finder} />}
      {claim.claimant && <Contact title="Claimant" person={claim.claimant} />}
    </div>
  );
}

function Contact({ title, person }) {
  return (
    <div className="rounded-md bg-manila-light p-4 break-words">
      <p className="text-sm">{title}</p>
      <p className="font-semibold">{person.fullName}</p>
      <p>{person.contactNumber}</p>
      <p>
        <a href={`mailto:${person.email}`} className="text-ink underline">
          {person.email}
        </a>
      </p>
    </div>
  );
}
