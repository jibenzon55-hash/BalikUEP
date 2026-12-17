import ConfirmButton from "./ConfirmButton.jsx";
import { api } from "../lib/api.js";

/** Lets an administrator hide or restore a post. */
export default function VisibilityButton({ item, onChange }) {
  async function setHidden(hidden) {
    await api(`/admin/items/${item.id}/visibility`, { method: "PATCH", body: { hidden } });
    onChange();
  }

  // The key gives the new state a fresh button
  return item.hidden ? (
    <ConfirmButton
      key="restore"
      label="Restore"
      question="Restore this post? Everyone can find it again."
      confirmLabel="Yes, restore it"
      onConfirm={() => setHidden(false)}
    />
  ) : (
    <ConfirmButton
      key="hide"
      label="Hide"
      question="Hide this post? Only its owner and administrators will see it. You can restore it later."
      confirmLabel="Yes, hide it"
      onConfirm={() => setHidden(true)}
    />
  );
}
