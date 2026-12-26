import { useState } from "react";
import { ShieldCheck, Activity, Zap, Radio } from "lucide-react";
import { API_ORIGIN } from "../services/matchApi.js";
import "./AdminDashboard.css";

function AdminDashboard({ token, live }) {
  const { match, current, connectionStatus } = live;

  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");

  if (!match || !current) return null;

  async function simulateBall() {
    if (loading || match.status !== "LIVE") return;

    setLoading(true);
    setMessage("");
    setError("");

    try {
      const response = await fetch(
        `${API_ORIGIN}/api/matches/${match.id}/simulate`,
        {
          method: "POST",
          headers: {
            Authorization: `Bearer ${token}`,
          },
        }
      );

      if (response.status === 401) {
        throw new Error("Session expired. Login again.");
      }

      if (response.status === 403) {
        throw new Error("Admin permission required.");
      }

      if (response.status === 409) {
        throw new Error("Match is not live.");
      }

      if (!response.ok) {
        throw new Error("Unable to simulate ball.");
      }

      const data = await response.json();

      setMessage(
        `Ball #${data.seq} generated successfully.`
      );
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  }

  return (
    <section className="admin-panel">
      <div className="admin-heading">
        <div className="admin-title">
          <ShieldCheck size={24} />

          <h2>Admin Dashboard</h2>
        </div>

        <span className="admin-badge">ADMIN</span>
      </div>

      <div className="admin-grid">
        <div className="admin-stat">
          <span>Match status</span>
          <strong>{match.status}</strong>
        </div>

        <div className="admin-stat">
          <span>Current innings</span>
          <strong>{match.currentInnings}</strong>
        </div>

        <div className="admin-stat">
          <span>Live score</span>
          <strong>
            {current.runs}/{current.wickets}
          </strong>
        </div>

        <div className="admin-stat">
          <span>Overs</span>
          <strong>{current.overs}</strong>
        </div>

        <div className="admin-stat">
          <span>Match cycle</span>
          <strong>{match.matchCycle}</strong>
        </div>

        <div className="admin-stat">
          <span>Last sequence</span>
          <strong>{match.lastSequence}</strong>
        </div>
      </div>

      <div className="admin-controls">
        <div className="admin-system">
          <div className="admin-connection">
            <Radio size={18} />
            WebSocket: {connectionStatus}
          </div>

          <div className="admin-connection">
            <Activity size={18} />
            Auto simulation: Every 2 seconds
          </div>
        </div>

        <button
          type="button"
          className="simulate-btn"
          onClick={simulateBall}
          disabled={
            loading ||
            match.status !== "LIVE" ||
            connectionStatus !== "connected"
          }
        >
          <Zap size={18} />
          {loading ? "Simulating..." : "Simulate Extra Ball"}
        </button>
      </div>

      {message && (
        <p className="admin-success" role="status">
          {message}
        </p>
      )}

      {error && (
        <p className="admin-error" role="alert">
          {error}
        </p>
      )}
    </section>
  );
}

export default AdminDashboard;