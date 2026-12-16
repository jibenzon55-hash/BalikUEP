const TOKEN_KEY = "balikuep-token";

export function getToken() {
  return localStorage.getItem(TOKEN_KEY);
}

export function saveToken(token) {
  if (token) localStorage.setItem(TOKEN_KEY, token);
  else localStorage.removeItem(TOKEN_KEY);
}

export class ApiError extends Error {
  constructor(message, status, fields = {}) {
    super(message);
    this.status = status;
    this.fields = fields;
  }
}

/**
 * Calls the backend and returns its JSON.
 * Throws an ApiError with a message that can be shown on the page.
 */
export async function api(path, { method = "GET", body, signedIn = true } = {}) {
  const headers = {};
  const token = signedIn ? getToken() : null;
  if (token) headers.Authorization = `Bearer ${token}`;
  // For a form with a photo, the browser sets the content type itself
  const isForm = body instanceof FormData;
  if (body && !isForm) headers["Content-Type"] = "application/json";

  let response;
  try {
    response = await fetch(`/api${path}`, {
      method,
      headers,
      body: body && !isForm ? JSON.stringify(body) : body,
    });
  } catch {
    throw new ApiError("Can't reach the server. Check your connection and try again.", 0);
  }

  const data = await response.json().catch(() => null);
  if (response.ok) return data;

  // The token expired or is no longer valid
  if (response.status === 401 && token) {
    window.dispatchEvent(new Event("balikuep:signed-out"));
  }
  throw new ApiError(
    data?.message ?? "The server is not responding properly. Try again in a minute.",
    response.status,
    data?.fields,
  );
}
