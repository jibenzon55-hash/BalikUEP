import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { useAuth } from "../lib/AuthProvider.jsx";
import { api } from "../lib/api.js";

export default function Home() {
  const { user, checking } = useAuth();
  const [categories, setCategories] = useState(null);
  const [error, setError] = useState(null);

  useEffect(() => {
    api("/categories", { signedIn: false })
      .then(setCategories)
      .catch((problem) => setError(problem.message));
  }, []);

  return (
    <>
      <section className="tag relative bg-manila py-10 pr-6 pl-16 sm:py-16 sm:pr-12 sm:pl-28">
        {/* The punched hole */}
        <span
          aria-hidden="true"
          className="absolute top-1/2 left-5 size-6 -translate-y-1/2 rounded-full bg-white ring-4 ring-ink/25 sm:left-10 sm:size-9"
        />
        <h1 className="max-w-xl text-4xl leading-[1.05] text-ink-dark sm:text-6xl">
          Lost it on campus? Let's get it back to you.
        </h1>
        <p className="mt-4 max-w-md text-lg">
          BalikUEP is the lost and found for students and staff of the University of Eastern Philippines.
        </p>
        {!checking && !user && (
          <div className="mt-7 flex flex-wrap gap-3">
            <Link to="/register" className="button-primary">
              Create an account
            </Link>
            <Link to="/login" className="button-plain hover:bg-manila-light">
              Log in
            </Link>
          </div>
        )}
        {user && <p className="mt-7 font-semibold text-ink-dark">You're signed in as {user.fullName}.</p>}
      </section>

      <section className="mt-12">
        <h2 className="text-2xl">What people lose and find</h2>
        {error && (
          <p role="alert" className="mt-3 text-danger">
            {error}
          </p>
        )}
        <ul className="mt-4 flex flex-wrap gap-2">
          {categories?.map((category) => (
            <li key={category.id} className="rounded-md bg-mist px-4 py-2 text-ink-dark">
              {category.name}
            </li>
          ))}
        </ul>
      </section>
    </>
  );
}
