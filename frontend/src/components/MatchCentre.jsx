import { useState } from "react";
import "./MatchCentre.css";
import LiveMatchCard from "./LiveMatchCard.jsx";
import UpcomingMatches from "./UpcomingMatches.jsx";
import Scorecard from "./Scorecard.jsx";
import useLiveMatch from "../hooks/useLiveMatch.js";
import AdminDashboard from "./AdminDashboard.jsx";

function MatchCentre({ onSchedule, adminToken }) {
  const [detail, setDetail] = useState(null);

  const live = useLiveMatch("demo");

  const {
    match,
    scoreboard,
    current,
    loading,
    error,
    connectionStatus,
  } = live;

  return (
    <section
      className={
        detail
          ? "match-centre has-detail"
          : "match-centre"
      }
    >
      <div className="mobile-heading">
        <span className="section-label">
          {"// MATCH CENTRE"}
        </span>

        <h2 className="section-title">
          Live scores
        </h2>

        <p className="section-description">
          Follow the game, ball by ball.
        </p>
      </div>

      <div className="desktop-heading">
        <span className="section-label">
          {"// THE CRICKET DESK"}
        </span>

        <h2 className="section-title">
          Match Centre
        </h2>

        <p className="section-description">
          Live scores, fixtures, and the conversation around the game.
        </p>
      </div>


      {adminToken && (
        <AdminDashboard
          token={adminToken}
          live={live}
        />
      )}
      <div className="match-layout">
        <div className="match-primary">

          {loading && (
            <div className="match-loading">
              Loading live match...
            </div>
          )}

          {error && (
            <div className="match-error">
              {error}
            </div>
          )}

          {match && (
            <>
              <LiveMatchCard
                match={match}
                scoreboard={scoreboard}
                current={current}
                connectionStatus={connectionStatus}
                onScorecard={() => setDetail("scorecard")}
                onCommentary={() => setDetail("commentary")}
              />

              <Scorecard
                detail={detail}
                onChange={setDetail}
                live={live}
              />
            </>
          )}

        </div>

        <UpcomingMatches onSchedule={onSchedule} />
      </div>
    </section>
  );
}

export default MatchCentre;