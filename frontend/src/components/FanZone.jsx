import { useEffect, useState } from "react";
import useLiveMatch from "../hooks/useLiveMatch.js";
import FanChat from "./FanChat.jsx";
import "./FanZone.css";

const API_BASE = (
  import.meta.env.VITE_API_BASE_URL ||
  (import.meta.env.DEV ? "http://localhost:8080" : "")
).replace(/\/$/, "");

const MATCH_URL = `${API_BASE}/api/matches/demo`;

const buckets = ["0-5", "6-10", "11+"];

function nextOver({ match, current, latestBall }) {
  if (!current || current.completed || match?.status !== "LIVE") {
    return null;
  }

  const started =
    latestBall?.innings === current.inningsNumber &&
    latestBall.matchCycle === match.matchCycle;

  const over = started ? latestBall.over + 1 : 1;

  return over <= match.totalOvers ? over : null;
}

function MatchPoll({ live, token, onLogin }) {
  const [prediction, setPrediction] = useState(null);
  const [sending, setSending] = useState(false);
  const [error, setError] = useState("");

  const { match, currentInnings, current, connectionStatus } = live;

  const over = nextOver(live);

  const alreadyPredicted =
    prediction?.innings === currentInnings &&
    prediction?.over === over &&
    prediction?.cycle === match?.matchCycle;

  async function submitPrediction(bucket) {
    if (!token) {
      onLogin();
      return;
    }

    if (!over || sending || alreadyPredicted) return;

    setSending(true);
    setError("");

    try {
      const response = await fetch(
        `${MATCH_URL}/predictions`,
        {
          method: "POST",

          headers: {
            "Content-Type": "application/json",
            Authorization: `Bearer ${token}`,
          },

          body: JSON.stringify({
            innings: currentInnings,
            over,
            bucket,
          }),
        }
      );

      const data = await response.json().catch(() => ({}));

      if (response.status === 401) {
        onLogin();
        return;
      }

      if (response.status === 409) {
        throw new Error(
          data.message ||
          "Prediction already submitted or over locked."
        );
      }

      if (response.status === 400) {
        throw new Error(
          data.message || "Invalid innings or over."
        );
      }

      if (!response.ok) {
        throw new Error("Unable to submit prediction.");
      }

      setPrediction({
        ...data,
        cycle: match.matchCycle,
      });
    } catch (err) {
      setError(err.message);
    } finally {
      setSending(false);
    }
  }

  return (
    <section className="fan-card fan-poll">
      <div className="fan-heading">
        <h3>Match prediction</h3>

        <span className="fan-meta">
          {over ? `OVER ${over}` : "LOCKED"}
        </span>
      </div>

      {live.loading && <p>Loading match...</p>}

      {live.error && (
        <p className="prediction-error">{live.error}</p>
      )}

      {match && current && (
        <>
          <p className="prediction-team">
            {current.battingTeam} · Innings {currentInnings}
          </p>

          <p className="prediction-score">
            {current.runs}/{current.wickets}
            <span> ({current.overs} overs)</span>
          </p>

          {over ? (
            <>
              <p className="fan-question">
                How many runs in over {over}?
              </p>

              <div className="prediction-options">
                {buckets.map((bucket) => (
                  <button
                    key={bucket}
                    type="button"
                    aria-pressed={
                      alreadyPredicted &&
                      prediction?.bucket === bucket
                    }
                    disabled={
                      sending ||
                      alreadyPredicted ||
                      connectionStatus !== "connected"
                    }
                    onClick={() => submitPrediction(bucket)}
                  >
                    {bucket}
                  </button>
                ))}
              </div>
            </>
          ) : (
            <p className="prediction-info">
              Waiting for the next innings or match.
            </p>
          )}

          {sending && (
            <p className="prediction-info">
              Submitting...
            </p>
          )}

          {prediction &&
            prediction.cycle === match.matchCycle && (
              <p className="prediction-success">
                ✓ Innings {prediction.innings}, Over{" "}
                {prediction.over} — {prediction.bucket} runs
              </p>
            )}

          {error && (
            <p className="prediction-error" role="alert">
              {error}
            </p>
          )}

          {!token && (
            <button
              className="fan-login"
              type="button"
              onClick={onLogin}
            >
              Log in to predict
            </button>
          )}

          <div className="prediction-rules">
            <span>Correct +10</span>
            <span>Adjacent +3</span>
            <span>Wrong +0</span>
          </div>
        </>
      )}
    </section>
  );
}

function Leaderboard({ live }) {
  const [leaders, setLeaders] = useState([]);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(true);

  const cycle = live.match?.matchCycle;
  const innings = live.currentInnings;

  const completedOvers = Math.floor(
    (live.current?.legalBalls ?? 0) / 6
  );

  const completed = live.current?.completed;
  const connection = live.connectionStatus;

  useEffect(() => {
    const controller = new AbortController();

    async function loadLeaderboard() {
      try {
        const response = await fetch(
          `${MATCH_URL}/leaderboard`,
          {
            signal: controller.signal,
          }
        );

        if (!response.ok) {
          throw new Error("Unable to load leaderboard.");
        }

        const data = await response.json();

        if (!controller.signal.aborted) {
          setLeaders(data);
          setError("");
        }
      } catch (err) {
        if (err.name !== "AbortError") {
          setError("Unable to load leaderboard.");
        }
      } finally {
        if (!controller.signal.aborted) {
          setLoading(false);
        }
      }
    }

    loadLeaderboard();

    return () => controller.abort();
  }, [cycle, innings, completedOvers, completed, connection]);

  return (
    <section className="fan-card fan-leaders">
      <div className="fan-heading">
        <h3>Leaderboard</h3>

        <span className="fan-meta">
          THIS MATCH
        </span>
      </div>

      {loading && <p>Loading rankings...</p>}

      {error && (
        <p className="prediction-error">{error}</p>
      )}

      {!loading && !error && leaders.length === 0 && (
        <p className="prediction-info">
          No scored predictions yet.
        </p>
      )}

      <ol className="fan-ranks">
        {leaders.map((leader) => (
          <li key={leader.userId}>
            <span>
              {String(leader.rank).padStart(2, "0")}
            </span>

            <strong>{leader.name}</strong>

            <span>
              {leader.totalPoints} PTS
            </span>
          </li>
        ))}
      </ol>

      <p className="leaderboard-note">
        Rankings update after each completed over.
      </p>
    </section>
  );
}

function FanZone({ token, onLogin }) {
  const live = useLiveMatch("demo");

  return (
    <section className="fan-zone">
      <span className="fan-meta">
        {"// THE COMMUNITY"}
      </span>

      <h2>Fan zone</h2>

      <p className="fan-description">
        Make your pick, join the chat, and see who leads.
      </p>

      <div className="fan-grid">
        <MatchPoll
          key={token || "guest"}
          live={live}
          token={token}
          onLogin={onLogin}
        />

        <FanChat
          token={token}
          onLogin={onLogin}
        />

        <Leaderboard live={live} />
      </div>
    </section>
  );
}

export default FanZone;