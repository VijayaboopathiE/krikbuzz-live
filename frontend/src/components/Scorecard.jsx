import { useState } from "react";
import "./Scorecard.css";

function getBatters(balls) {
  const players = new Map();

  for (const b of balls) {
    for (const name of [b.batter, b.nonStriker]) {
      if (name && !players.has(name)) {
        players.set(name, {
          name,
          runs: 0,
          faced: 0,
          fours: 0,
          sixes: 0,
          out: false,
        });
      }
    }

    const p = players.get(b.batter);

    if (!p) continue;

    p.runs += b.batRuns;

    if (b.legal) p.faced++;
    if (b.batRuns === 4) p.fours++;
    if (b.batRuns === 6) p.sixes++;
    if (b.wicket) p.out = true;
  }

  return [...players.values()];
}

function getResult(ball) {
  if (ball.wicket) return "W";
  if (ball.extraType === "WIDE") return "Wd";
  if (ball.extraType === "NO_BALL") return "Nb";

  return ball.totalRuns || "·";
}

function getCommentary(ball) {
  if (ball.commentary?.trim()) return ball.commentary;

  const prefix = `${ball.bowler} to ${ball.batter}`;

  if (ball.wicket) return `${prefix}, OUT!`;
  if (ball.extraType === "WIDE") return `${prefix}, Wide.`;
  if (ball.extraType === "NO_BALL") return `${prefix}, No ball.`;
  if (ball.batRuns === 6) return `${prefix}, SIX!`;
  if (ball.batRuns === 4) return `${prefix}, FOUR!`;
  if (ball.totalRuns === 0) return `${prefix}, no run.`;

  return `${prefix}, ${ball.totalRuns} run(s).`;
}

function BattingTable({ data, balls }) {
  const players = getBatters(balls);
  const latest = balls.at(-1);

  return (
    <section className="sc-batting">
      <div className="sc-row">
        <h3>{data.battingTeam} batting</h3>

        <span className="sc-label">
          {data.completed
            ? "Innings complete"
            : data.started
              ? "Batting"
              : "Yet to bat"}
        </span>
      </div>

      <div className="sc-panel sc-scroll">
        <table>
          <thead>
            <tr>
              <th>Batter</th>
              <th>R</th>
              <th>B</th>
              <th>4s</th>
              <th>6s</th>
              <th>SR</th>
            </tr>
          </thead>

          <tbody>
            {players.map((player) => (
              <tr
                key={player.name}
                className={!player.out ? "sc-not-out" : ""}
              >
                <th scope="row">
                  {player.name}
                  {!player.out && " *"}
                </th>

                <td>{player.runs}</td>
                <td>{player.faced}</td>
                <td>{player.fours}</td>
                <td>{player.sixes}</td>

                <td>
                  {player.faced
                    ? ((player.runs / player.faced) * 100).toFixed(1)
                    : "–"}
                </td>
              </tr>
            ))}

            {!players.length && (
              <tr>
                <td colSpan={6}>Waiting for innings...</td>
              </tr>
            )}
          </tbody>

          <tfoot>
            <tr>
              <td colSpan={3}>Extras: {data.extras}</td>
              <td colSpan={3}>
                Total {data.runs}/{data.wickets}
              </td>
            </tr>
          </tfoot>
        </table>
      </div>

      <div className="sc-row sc-note">
        <span>* Not out</span>
        <span>CRR: {data.runRate}</span>
      </div>

      {latest && (
        <div className="sc-latest">
          <span className="sc-label">
            Latest ball · {latest.over - 1}.{latest.ball}
          </span>

          <p>{getCommentary(latest)}</p>
        </div>
      )}
    </section>
  );
}

function Commentary({ balls, connectionStatus }) {
  const [expanded, setExpanded] = useState(false);

  const deliveries = [...balls].reverse();

  const visible = expanded
    ? deliveries
    : deliveries.slice(0, 6);

  return (
    <section className="sc-commentary">
      <div className="sc-row">
        <h3>Ball-by-ball</h3>

        <span className="sc-green">
          ● {connectionStatus}
        </span>
      </div>

      <div className="sc-panel">
        <div className="sc-recent">
          <span className="sc-label">Recent balls</span>

          {balls.slice(-6).map((ball) => (
            <span
              key={ball.seq}
              className="sc-ball"
              data-run={getResult(ball)}
            >
              {getResult(ball)}
            </span>
          ))}
        </div>

        {!balls.length && (
          <p className="sc-empty">Waiting for delivery...</p>
        )}

        {visible.map((ball) => (
          <article key={ball.seq} className="sc-delivery">
            <span>
              {ball.over - 1}.{ball.ball}
            </span>

            <span
              className="sc-ball"
              data-run={getResult(ball)}
            >
              {getResult(ball)}
            </span>

            <div>
              <h4>
                {ball.bowler} to {ball.batter}
              </h4>

              <p>{getCommentary(ball)}</p>
            </div>
          </article>
        ))}

        {balls.length > 6 && (
          <button
            type="button"
            className="sc-link"
            onClick={() => setExpanded(!expanded)}
          >
            {expanded
              ? "Show less ↑"
              : "View full commentary →"}
          </button>
        )}
      </div>
    </section>
  );
}

function ScorecardContent({ detail, onChange, live }) {
  const [selected, setSelected] = useState(null);

  const {
    match,
    balls,
    scoreboard,
    currentInnings,
    connectionStatus,
  } = live;

  const innings = selected ?? currentInnings;

  const data = scoreboard[innings - 1];

  const inningsBalls = balls.filter(
    (ball) => ball.innings === innings
  );

  const liveBalls = balls.filter(
    (ball) => ball.innings === currentInnings
  );

  return (
    <div className="scorecard" data-view={detail || "summary"}>
      <div className="sc-mobile">
        <div className="sc-row">
          <span className="sc-green sc-label">
            ● {match.status} / {match.matchType}
          </span>

          <button
            className="sc-link"
            onClick={() => onChange(null)}
          >
            ← Back to live
          </button>
        </div>

        <h2>
          {match.teamA} vs {match.teamB}
        </h2>

        <p>{match.venue}</p>

        <div className="sc-summary">
          {scoreboard.map((item) => (
            <div key={item.inningsNumber}>
              <span>
                {item.battingTeam.slice(0, 3).toUpperCase()}
              </span>

              <strong>
                {item.started
                  ? `${item.runs}/${item.wickets}`
                  : "Yet to bat"}
              </strong>

              <span>{item.overs} ov</span>
            </div>
          ))}

          {scoreboard[1]?.target != null && (
            <strong className="sc-green">
              Target: {scoreboard[1].target}
            </strong>
          )}
        </div>

        <div className="sc-buttons">
          <button
            aria-pressed={detail === "scorecard"}
            onClick={() => onChange("scorecard")}
          >
            Scorecard
          </button>

          <button
            aria-pressed={detail === "commentary"}
            onClick={() => onChange("commentary")}
          >
            Commentary
          </button>
        </div>
      </div>

      <div className="sc-innings">
        <div className="sc-buttons">
          {scoreboard.map((item) => (
            <button
              key={item.inningsNumber}
              aria-pressed={innings === item.inningsNumber}
              onClick={() =>
                setSelected(
                  item.inningsNumber === currentInnings
                    ? null
                    : item.inningsNumber
                )
              }
            >
              {item.battingTeam} innings
            </button>
          ))}
        </div>

        <BattingTable data={data} balls={inningsBalls} />
      </div>

      <Commentary
        balls={liveBalls}
        connectionStatus={connectionStatus}
      />
    </div>
  );
}

function Scorecard({ detail, onChange, live }) {
  if (!live?.match || !live.scoreboard?.length) {
    return null;
  }

  return (
    <ScorecardContent
      key={`${live.match.id}-${live.match.matchCycle}`}
      detail={detail}
      onChange={onChange}
      live={live}
    />
  );
}

export default Scorecard;