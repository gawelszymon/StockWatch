import { useState } from "react";
import { login, register } from "../api";

export default function AuthPage({ onAuth }) {
  const [isRegister, setIsRegister] = useState(false);
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");

  const submit = async (event) => {
    event.preventDefault();
    setError("");
    try {
      const data = isRegister
        ? await register({ email, password })
        : await login({ email, password });
      onAuth(data.user);
    } catch (requestError) {
      setError(requestError.response?.data?.detail || "Authentication failed");
    }
  };

  return (
    <main className="auth-page">
      <form className="card form" onSubmit={submit}>
        <h1>Stock Watcher</h1>
        <p>{isRegister ? "Create account" : "Sign in"} to manage your watchlist.</p>
        <label>
          Email
          <input
            type="email"
            value={email}
            onChange={(event) => setEmail(event.target.value)}
            required
          />
        </label>
        <label>
          Password
          <input
            type="password"
            value={password}
            onChange={(event) => setPassword(event.target.value)}
            minLength={8}
            required
          />
        </label>
        {error && <p className="error">{error}</p>}
        <button type="submit">{isRegister ? "Register" : "Login"}</button>
        <button
          type="button"
          className="text-button"
          onClick={() => setIsRegister((value) => !value)}
        >
          {isRegister ? "Already have account? Login" : "Need account? Register"}
        </button>
      </form>
    </main>
  );
}
