import { createContext, useCallback, useContext, useEffect, useState } from "react";
import { api, getToken, saveToken } from "./api.js";

const AuthContext = createContext(null);

export function useAuth() {
  return useContext(AuthContext);
}

/** Keeps track of who is signed in, for the whole app. */
export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  // True while we check a token saved from an earlier visit
  const [checking, setChecking] = useState(() => Boolean(getToken()));

  const logOut = useCallback(() => {
    saveToken(null);
    setUser(null);
  }, []);

  useEffect(() => {
    window.addEventListener("balikuep:signed-out", logOut);
    return () => window.removeEventListener("balikuep:signed-out", logOut);
  }, [logOut]);

  useEffect(() => {
    if (!getToken()) return;
    api("/auth/me")
      .then(setUser)
      .catch(() => {}) // An invalid token is removed by the event above
      .finally(() => setChecking(false));
  }, []);

  async function signIn(path, body) {
    const result = await api(path, { method: "POST", body, signedIn: false });
    saveToken(result.token);
    setUser(result.user);
  }

  const value = {
    user,
    checking,
    logIn: (body) => signIn("/auth/login", body),
    register: (body) => signIn("/auth/register", body),
    logOut,
  };
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
