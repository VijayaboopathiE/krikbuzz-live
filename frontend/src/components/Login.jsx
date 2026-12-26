import { useState } from "react";
import "./Login.css";

const apiBase = (
  import.meta.env.VITE_API_BASE_URL ||
  (import.meta.env.DEV ? "http://localhost:8080" : "")
).replace(/\/$/, "");

async function authenticate(signup, fields) {
  const email = fields.get("email").trim();
  const password = fields.get("password");
  const name = signup ? fields.get("name").trim() : "";
  if (signup && !name) throw new Error("Enter your display name.");
  if (!email || !password.trim()) throw new Error("Enter your email and password.");

  const path = signup ? "/api/auth/signup" : "/api/auth/login";
  const payload = signup ? { name, email, password } : { email, password };
  const response = await fetch(apiBase + path, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(payload),
    signal: AbortSignal.timeout(15000),
  });
  const data = await response.json().catch(() => null);

  if (response.status === 401) throw new Error("Invalid email or password.");
  if (response.status === 409) throw new Error("This email is already registered. Try logging in.");
  if (response.status === 400) {
    const issue = Object.values(data?.errors || {})[0];
    throw new Error(issue || "Check your details and try again.");
  }
  if (response.status === 429) throw new Error("Please wait a moment and try again.");
  if (!response.ok) throw new Error("The server couldn’t complete your request. Try again.");
  if (!data?.user?.id || typeof data.token !== "string" || !data.token.trim()) {
    throw new Error("The server returned an incomplete login response.");
  }
  return data.token;
}

function Login({ mode = "login", onSuccess, onSwitch, onBack }) {
  const signup = mode === "signup";
  const [visible, setVisible] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  async function handleSubmit(event) {
    event.preventDefault();
    if (busy) return;
    const fields = new FormData(event.currentTarget);
    setBusy(true);
    setError("");
    try {
      const token = await authenticate(signup, fields);
      onSuccess(token);
    } catch (err) {
      if (err.name === "TimeoutError") {
        setError("The request timed out. Please try again.");
      } else if (err instanceof TypeError) {
        setError("Couldn’t reach the server. Check your connection and try again.");
      } else {
        setError(err.message);
      }
    } finally {
      setBusy(false);
    }
  }

  return (
    <main className="auth-page">
      <section className="auth-card" aria-labelledby="auth-title">
        <div className="auth-brand">
          <svg viewBox="0 0 24 24" width="34" height="34" aria-hidden="true">
            <path d="M5 6h11M7 6v12m4-12v12m4-12v12M5 18h12"
              fill="none" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round" />
            <circle cx="19" cy="12" r="1.7" fill="currentColor" />
          </svg>
          Krikbuzz <span>LIVE</span>
        </div>
        <p className="auth-caption">{signup ? "//  CREATE ACCOUNT" : "//  MEMBER ACCESS"}</p>
        <h1 id="auth-title">{signup ? "Join the game." : "Welcome back."}</h1>
        <p className="auth-description">
          {signup ? "Make match predictions, chat with fans, and climb the leaderboard."
            : "Log in to join the chat and pick up where you left off."}
        </p>

        <form onSubmit={handleSubmit} aria-busy={busy}>
          {signup && (
            <div className="auth-field">
              <label htmlFor="auth-name">Display name</label>
              <input id="auth-name" name="name" autoComplete="nickname"
                placeholder="e.g. CoverDrive" maxLength={100} required disabled={busy} />
            </div>
          )}
          <div className="auth-field">
            <label htmlFor="auth-email">Email address</label>
            <input id="auth-email" name="email" type="email" autoComplete="username"
              maxLength={255} placeholder="you@example.com" required disabled={busy} />
          </div>
          <div className="auth-field">
            <label htmlFor="auth-password">Password</label>
            <div className="auth-password">
              <input id="auth-password" name="password" type={visible ? "text" : "password"}
                autoComplete={signup ? "new-password" : "current-password"}
                placeholder={signup ? "At least 8 characters" : "Enter your password"}
                minLength={signup ? 8 : undefined} required disabled={busy} />
              <button type="button" aria-controls="auth-password"
                onClick={() => setVisible(!visible)}>
                {visible ? "Hide" : "Show"}
              </button>
            </div>
          </div>
          {error && <p role="alert" className="auth-error">{error}</p>}
          <button className="auth-submit" type="submit" disabled={busy}>
            {busy ? "Please wait…" : signup ? "Create account" : "Log in"}
          </button>
        </form>
        <p className="auth-switch">
          {signup ? "Already have an account?" : "New to Krikbuzz Live?"}{" "}
          <button type="button" disabled={busy} onClick={() => onSwitch(signup ? "login" : "signup")}>
            {signup ? "Log in" : "Sign up"}
          </button>
        </p>
      </section>
      <button className="auth-back" type="button" onClick={onBack} disabled={busy}>
        ← Back to match centre
      </button>
    </main>
  );
}

export default Login;
