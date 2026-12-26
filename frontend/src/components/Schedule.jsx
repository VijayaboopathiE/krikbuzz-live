import { useEffect, useState } from "react";
import "./Schedule.css";
import { fixtures } from "../fixtures.js";

const API_BASE = (
  import.meta.env.VITE_API_BASE_URL ||
  (import.meta.env.DEV ? "http://localhost:8080" : "")
).replace(/\/$/, "");

const formats = ["All formats", "T20", "ODI"];



function Schedule({ onLive }) {
  const [format, setFormat] = useState("All formats");
  const [matches, setMatches] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    const controller = new AbortController();

    async function loadMatches() {
      try {
        const response = await fetch(
          `${API_BASE}/api/matches`,
          {
            signal: controller.signal,
          }
        );

        if (!response.ok) {
          throw new Error("Unable to load matches.");
        }

        const data = await response.json();

        if (!controller.signal.aborted) {
          setMatches(data);
          setError("");
        }
      } catch (err) {
        if (err.name !== "AbortError") {
          setError("Unable to connect to match server.");
        }
      } finally {
        if (!controller.signal.aborted) {
          setLoading(false);
        }
      }
    }

    loadMatches();

    const interval = setInterval(loadMatches, 30000);

    return () => {
      controller.abort();
      clearInterval(interval);
    };
  }, []);

  function matchesFormat(type) {
    if (format === "All formats") return true;

    if (format === "T20") {
      return type === "T20" || type === "T20I";
    }

    return type === format;
  }

  const liveMatches = matches.filter(
    (match) =>
      match.status === "LIVE" &&
      matchesFormat(match.matchType)
  );

  const visibleDays = fixtures
    .map((day) => ({
      ...day,
      matches: day.matches.filter((match) =>
        matchesFormat(match.format)
      ),
    }))
    .filter((day) => day.matches.length > 0);

  return (
    <section
      className="schedule-page"
      aria-labelledby="schedule-title"
    >
      <span className="schedule-label">
        {"// FIXTURES"}
      </span>

      <h2 id="schedule-title">Match schedule</h2>

      <p className="schedule-description">
        Live matches and upcoming fixtures.
      </p>

      <div
        className="schedule-filters"
        role="group"
        aria-label="Match format"
      >
        {formats.map((option) => (
          <button
            key={option}
            type="button"
            aria-pressed={format === option}
            onClick={() => setFormat(option)}
          >
            {option}
          </button>
        ))}
      </div>

      {loading && (
        <p className="schedule-demo">
          Loading matches...
        </p>
      )}

      {error && (
        <p className="schedule-error">
          {error}
        </p>
      )}

      {liveMatches.length > 0 && (
        <section className="schedule-day">
          <h3 className="schedule-label">
            ● LIVE NOW
          </h3>

          <div className="schedule-list">
            {liveMatches.map((match) => (
              <article
                className="schedule-card schedule-live-card"
                key={match.id}
              >
                <div>
                  <span className="schedule-label">
                    {match.matchType} · Innings{" "}
                    {match.currentInnings}
                  </span>

                  <h4>
                    {match.teamA} vs {match.teamB}
                  </h4>

                  <p>{match.venue}</p>
                </div>

                <div className="schedule-time">
                  {match.id === "demo" && (
                    <button
                      className="schedule-watch"
                      type="button"
                      onClick={onLive}
                    >
                      View live →
                    </button>
                  )}
                </div>
              </article>
            ))}
          </div>
        </section>
      )}

      {!loading && !error && liveMatches.length === 0 && (
        <p className="schedule-demo">
          No live matches for this format.
        </p>
      )}

      <p className="schedule-demo">
        Demo fixtures · Local venue times
      </p>

      {visibleDays.map(({ date, matches }) => (
        <section className="schedule-day" key={date}>
          <h3 className="schedule-label">{date}</h3>

          <div className="schedule-list">
            {matches.map((match) => (
              <article
                className="schedule-card"
                key={match.teams}
              >
                <div>
                  <span className="schedule-label">
                    Men's {match.format}
                  </span>

                  <h4>{match.teams}</h4>

                  <p>{match.venue}</p>
                </div>

                <div className="schedule-time">
                  <time dateTime={match.time}>
                    {match.time}
                  </time>

                  <span>Local</span>
                </div>
              </article>
            ))}
          </div>
        </section>
      ))}
    </section>
  );
}

export default Schedule;