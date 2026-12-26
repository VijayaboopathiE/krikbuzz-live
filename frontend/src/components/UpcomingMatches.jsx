import { fixtures } from "../fixtures.js";
import "./Schedule.css";
import "./UpcomingMatches.css";

const featured = fixtures.flatMap(({ date, matches }) =>
  matches
    .filter((match) => match.featured)
    .map((match) => ({
      ...match,
      date: date.replace(/^([A-Za-z]{3})[a-z]+ · /, "$1 "),
    }))
);

function UpcomingMatches({ onSchedule }) {
  return (
    <aside
      className="upcoming-matches schedule-page"
      aria-label="Coming up"
    >
      <div className="upcoming-head">
        <h3>Coming up</h3>

        <button type="button" onClick={onSchedule}>
          Schedule →
        </button>
      </div>

      <div className="schedule-list">
        {featured.map((match) => (
          <article
            className="schedule-card"
            key={match.date + match.teams}
          >
            <div>
              <span className="schedule-label">
                {match.date} · {match.format}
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

     
    </aside>
  );
}

export default UpcomingMatches;