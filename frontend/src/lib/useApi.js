import { useCallback, useEffect, useState } from "react";
import { api } from "./api.js";
import { useAuth } from "./AuthProvider.jsx";

/**
 * Loads data for a page, and loads it again when the address or the signed-in user changes.
 * While new data loads, "data" still holds the old data. "reload" loads it again without "loading".
 */
export function useApi(path) {
  const { user, checking } = useAuth();
  const request = `${user?.id ?? "guest"} ${path}`;
  const [result, setResult] = useState({});
  const [version, setVersion] = useState(0);
  const reload = useCallback(() => setVersion((current) => current + 1), []);

  useEffect(() => {
    if (checking) return;
    let current = true;
    api(path).then(
      (data) => current && setResult({ request, data }),
      (error) => current && setResult({ request, error }),
    );
    // Ignore a reply that arrives after the person has moved on
    return () => {
      current = false;
    };
  }, [path, request, checking, version]);

  return { data: result.data, error: result.error, loading: result.request !== request, reload };
}
