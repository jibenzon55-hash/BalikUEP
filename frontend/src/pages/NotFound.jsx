import { Link } from "react-router-dom";

export default function NotFound() {
  return (
    <>
      <h1 className="text-3xl">This page doesn't exist</h1>
      <p className="mt-2 mb-6 text-muted">The link may be old or mistyped.</p>
      <Link to="/" className="button-primary">
        Go to the home page
      </Link>
    </>
  );
}
