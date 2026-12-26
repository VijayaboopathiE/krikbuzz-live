import "./LiveMatchCard.css";

function LiveMatchCard({
  match,
  scoreboard,
  current,
  connectionStatus,
  onScorecard,
  onCommentary,
}) {
  if (!match || !current) return null;

  const teamFlags = {
    India: "🇮🇳",
    Australia: "🇦🇺",
  };

  const remainingBalls = Math.max(
    0,
    match.totalOvers * 6 - current.legalBalls
  );

  const requiredRuns =
    current.target != null
      ? Math.max(0, current.target - current.runs)
      : 0;

  const requiredRate =
    remainingBalls > 0
      ? ((requiredRuns * 6) / remainingBalls).toFixed(2)
      : "0.00";

  function getMatchStatus() {
    if (current.target != null) {
      if (current.runs >= current.target) {
        return `${current.battingTeam} won the match`;
      }

      if (current.completed) {
        if (current.runs === current.target - 1) {
          return "Match tied";
        }

        return `${current.bowlingTeam} won the match`;
      }

      return `${current.battingTeam} need ${requiredRuns} runs off ${remainingBalls} balls`;
    }

    return `${current.battingTeam} batting · ${remainingBalls} balls remaining`;
  }

  return (
    <article className="live-match-card">

      <div className="match-card-header">
        <span
          className={
            connectionStatus === "connected"
              ? "match-live-badge"
              : "match-live-badge reconnecting"
          }
        >
          <span className="live-dot"></span>

          {connectionStatus === "connected"
            ? "LIVE"
            : connectionStatus === "connecting"
              ? "CONNECTING"
              : "RECONNECTING"}
        </span>

        <span className="match-format">
          MEN’S {match.matchType} / {match.totalOvers} OVERS
        </span>
      </div>

      <div className="match-info">
        <h2>
          {match.teamA} vs {match.teamB}
        </h2>

        <p>{match.venue}</p>
      </div>

      <div className="team-scores">
        {scoreboard.map((team) => (
          <div
            className="team-score"
            key={team.inningsNumber}
          >
            <div className="team-name">
              <span className="team-flag">
                {teamFlags[team.battingTeam]}
              </span>

              <span>
                {team.battingTeam
                  .slice(0, 3)
                  .toUpperCase()}
              </span>
            </div>

            <h3>
              {team.started ||
              team.inningsNumber === current.inningsNumber
                ? `${team.runs}/${team.wickets}`
                : "—"}
            </h3>

            <p>
              {team.started ||
              team.inningsNumber === current.inningsNumber
                ? `${team.overs} overs`
                : "Yet to bat"}
            </p>
          </div>
        ))}
      </div>

      <div className="match-status">
        <span>{getMatchStatus()}</span>

        {!current.completed && (
          <span className="run-rate">
            {current.target != null
              ? `REQ. RATE ${requiredRate}`
              : `CRR ${current.runRate.toFixed(2)}`}
          </span>
        )}
      </div>

      <div className="match-actions">
        <button
          type="button"
          className="scorecard-btn"
          onClick={onScorecard}
        >
          Scorecard
        </button>

        <button
          type="button"
          className="commentary-btn"
          onClick={onCommentary}
        >
          Commentary
        </button>
      </div>

    </article>
  );
}

export default LiveMatchCard;