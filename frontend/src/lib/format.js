export const STATUS_NAMES = {
  OPEN: "Open",
  RESERVED: "Reserved",
  RETURNED: "Returned",
  RESOLVED: "Resolved",
};

export const CLAIM_STATUS_NAMES = {
  PENDING: "Waiting for a decision",
  APPROVED: "Approved",
  REJECTED: "Rejected",
  CANCELLED: "Approval cancelled",
  COMPLETED: "Returned",
};

/** "2026-12-14" becomes "Dec 14, 2026", without moving to another day in other time zones. */
export function formatDate(date) {
  const [year, month, day] = date.split("-").map(Number);
  return new Date(year, month - 1, day).toLocaleDateString("en-US", { dateStyle: "medium" });
}

/** The day of an exact moment, in this device's time zone. */
export function formatDay(moment) {
  return new Date(moment).toLocaleDateString("en-US", { dateStyle: "medium" });
}

/** Today's date on this device, as "2026-12-14". */
export function today() {
  const now = new Date();
  const twoDigits = (number) => String(number).padStart(2, "0");
  return `${now.getFullYear()}-${twoDigits(now.getMonth() + 1)}-${twoDigits(now.getDate())}`;
}

/** Asks Cloudinary for a smaller copy, which saves mobile data. */
export function photoUrl(url, width) {
  return url.replace("/image/upload/", `/image/upload/c_limit,w_${width},q_auto,f_auto/`);
}
