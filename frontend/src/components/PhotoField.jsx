import { useEffect, useId, useRef, useState } from "react";

const TYPES = ["image/jpeg", "image/png", "image/webp"];
const MAX_BYTES = 5 * 1024 * 1024;

/**
 * Chooses one photo and shows it. "currentUrl" is the photo that a post already has.
 * The server checks the file again.
 */
export default function PhotoField({ file, currentUrl, required, error, onChange, onRemove }) {
  const id = useId();
  const input = useRef(null);
  const [preview, setPreview] = useState(null);
  const [problem, setProblem] = useState(null);

  useEffect(() => {
    if (!file) {
      setPreview(null);
      return;
    }
    const url = URL.createObjectURL(file);
    setPreview(url);
    return () => URL.revokeObjectURL(url);
  }, [file]);

  function choose(event) {
    const chosen = event.target.files[0];
    if (!chosen) return onChange(null);

    let found = null;
    if (!TYPES.includes(chosen.type)) found = "Use a JPG, PNG, or WebP photo.";
    else if (chosen.size > MAX_BYTES) found = "This photo is larger than 5 MB.";
    setProblem(found);
    if (found) event.target.value = "";
    onChange(found ? null : chosen);
  }

  function remove() {
    input.current.value = "";
    setProblem(null);
    if (file) onChange(null);
    else onRemove();
  }

  const shown = preview ?? currentUrl;
  const note = problem ?? error;
  // A found post can swap its current photo, but not go without one
  const canRemove = file || (currentUrl && !required);

  return (
    <div>
      <label htmlFor={id} className="mb-1 block font-semibold">
        Photo{required ? "" : " (optional)"}
      </label>
      {shown && <img src={shown} alt="Your chosen photo" className="mb-3 max-h-72 max-w-full rounded-md bg-mist" />}
      <div className="flex flex-wrap items-center gap-3">
        <input
          ref={input}
          id={id}
          type="file"
          accept={TYPES.join(",")}
          required={required && !currentUrl}
          aria-invalid={Boolean(note)}
          aria-describedby={`${id}-note`}
          onChange={choose}
          className="max-w-full min-w-0 text-muted file:mr-3 file:min-h-11 file:cursor-pointer file:rounded-md file:border file:border-solid file:border-ink file:bg-white file:px-4 file:font-semibold file:text-ink"
        />
        {canRemove && (
          <button type="button" onClick={remove} className="min-h-11 font-semibold text-ink underline">
            {file && currentUrl ? "Keep the old photo" : "Remove photo"}
          </button>
        )}
      </div>
      <p id={`${id}-note`} className={`mt-1 text-sm ${note ? "text-danger" : "text-muted"}`}>
        {note ?? "JPG, PNG, or WebP, up to 5 MB."}
      </p>
    </div>
  );
}
