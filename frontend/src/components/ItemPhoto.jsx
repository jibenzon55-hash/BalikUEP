import { ImageOff } from "lucide-react";
import { photoUrl } from "../lib/format.js";

/** A post's photo cut to fill its box, or an icon when there is no photo. */
export default function ItemPhoto({ item, width, className = "" }) {
  if (!item.photoUrl) {
    return (
      <div className={`flex items-center justify-center bg-mist text-muted ${className}`}>
        <ImageOff aria-hidden="true" />
        <span className="sr-only">No photo</span>
      </div>
    );
  }
  return (
    <img
      src={photoUrl(item.photoUrl, width)}
      alt={`Photo of ${item.title}`}
      loading="lazy"
      className={`bg-mist object-cover ${className}`}
    />
  );
}
