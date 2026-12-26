import { useEffect, useState } from "react";
import Header from "./components/Header.jsx";
import MatchCentre from "./components/MatchCentre.jsx";
import Schedule from "./components/Schedule.jsx";
import FanZone from "./components/FanZone.jsx";
import AiAssistant from "./components/AiAssistant.jsx";
import Login from "./components/Login.jsx";

// Expiry controls the UI only. Spring Security verifies JWTs on protected requests.
function readClaims(token) {
  if (!token) return null;

  try {
    const payload = token
      .split(".")[1]
      .replace(/-/g, "+")
      .replace(/_/g, "/");

    return JSON.parse(atob(payload));
  } catch {
    return null;
  }
}

function expiresAt(token) {
  const exp = readClaims(token)?.exp;

  return Number.isFinite(exp) ? exp * 1000 : 0;
}

function readSession() {
  try {
    const token = sessionStorage.getItem("token");
    return token && expiresAt(token) > Date.now() ? token : null;
  } catch {
    return null;
  }
}

function App() {
  const [activeTab, setActiveTab] = useState("live");
  const [authMode, setAuthMode] = useState(null);
  const [token, setToken] = useState(readSession);

  useEffect(() => {
    try {
      if (token) sessionStorage.setItem("token", token);
      else sessionStorage.removeItem("token");
    } catch {
      // State still works for the current page if storage is blocked.
    }
    if (!token) return;
    const timer = setTimeout(() => setToken(null), Math.max(0, expiresAt(token) - Date.now()));
    return () => clearTimeout(timer);
  }, [token]);

  function openLogin() {
    setAuthMode("login");
  }

  function handleSuccess(newToken) {
    if (expiresAt(newToken) <= Date.now()) {
      throw new Error("The session has expired. Please log in again.");
    }
    setToken(newToken);
    setAuthMode(null);
  }

  function backToMatch() {
    setAuthMode(null);
    setActiveTab("live");
  }

  function logout() {
    setToken(null);
    backToMatch();
  }

  if (authMode) {
    return (
      <Login
        key={authMode}
        mode={authMode}
        onSwitch={setAuthMode}
        onBack={backToMatch}
        onSuccess={handleSuccess}
      />
    );
  }

  return (
    <>
      <Header
        activeTab={activeTab}
        setActiveTab={setActiveTab}
        onLogin={openLogin}
        onSignup={() => setAuthMode("signup")}
        loggedIn={Boolean(token)}
        onLogout={logout}
      />
      <main>
        {activeTab === "live" && (
          <MatchCentre
            adminToken={
              readClaims(token)?.role === "ADMIN"
                ? token
                : null
            }
            onSchedule={() => setActiveTab("schedule")}
          />
        )}
        {activeTab === "schedule" && (
          <Schedule onLive={() => setActiveTab("live")} />
        )}
        {activeTab === "fanzone" && (
          <FanZone onLogin={openLogin} token={token} />
        )}
        {activeTab === "ai" && (
          <AiAssistant key={token ? "member" : "guest"} token={token} onLogin={openLogin} />
        )}
      </main>
    </>
  );
}

export default App;
