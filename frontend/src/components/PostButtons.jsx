import { Link } from "react-router-dom";

/** The two ways to start a post. */
export default function PostButtons() {
  return (
    <div className="flex flex-wrap gap-3">
      <Link to="/items/new?type=lost" className="button-primary">
        I lost something
      </Link>
      <Link to="/items/new?type=found" className="button-plain bg-white">
        I found something
      </Link>
    </div>
  );
}
