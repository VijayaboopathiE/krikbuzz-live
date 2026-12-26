import { useEffect, useMemo, useState } from "react";
import { getMatch, getBalls } from "../services/matchApi.js";
import { connectMatchSocket } from "../services/matchSocket.js";

const initialState = {
  match: null,
  balls: [],
  connectionStatus: "connecting",
  error: null,
};

function buildScoreboard(match, balls) {
  if (!match) return [];

  const rows = [match.teamA, match.teamB].map(
    (team, index) => ({
      inningsNumber: index + 1,
      battingTeam: team,
      bowlingTeam: index === 0 ? match.teamB : match.teamA,
      runs: 0,
      wickets: 0,
      legalBalls: 0,
      extras: 0,
      overs: "0.0",
      runRate: 0,
      target: null,
      completed: false,
      started: false,
    })
  );

  for (const ball of balls) {
    const row = rows[ball.innings - 1];

    row.started = true;
    row.runs = ball.scoreAfter;
    row.wickets = ball.wicketsAfter;
    row.legalBalls = ball.legalBallsAfter;
    row.extras += ball.extraRuns ?? 0;
  }

  for (const row of rows) {
    const count = row.legalBalls;

    row.overs = Math.floor(count / 6) + "." + (count % 6);

    row.runRate = count
      ? Number(((row.runs * 6) / count).toFixed(2))
      : 0;

    row.completed =
      row.wickets >= 10 ||
      count >= match.totalOvers * 6;
  }

  if (
    rows[0].completed ||
    match.currentInnings === 2 ||
    rows[1].started
  ) {
    rows[0].completed = true;
    rows[1].target = rows[0].runs + 1;

    rows[1].completed ||=
      rows[1].runs >= rows[1].target;
  }

  return rows;
}

async function loadSnapshot(matchId) {
  const match = await getMatch(matchId);

  let windowSize = 320;

  while (true) {
    const since = Math.max(
      0,
      match.lastSequence - windowSize
    );

    const { balls } = await getBalls(matchId, since);

    if (!Array.isArray(balls)) {
      throw new Error("Invalid ball history");
    }

    const latest = balls.at(-1);

    const cycle = Math.max(
      match.matchCycle,
      latest?.matchCycle ?? 0
    );

    if (
      since === 0 ||
      !balls.length ||
      balls[0].matchCycle < cycle
    ) {
      const current = balls.filter(
        (ball) => ball.matchCycle === cycle
      );

      return {
        match: {
          ...match,
          matchCycle: cycle,

          currentInnings:
            current.at(-1)?.innings ??
            match.currentInnings,

          lastSequence:
            latest?.seq ?? match.lastSequence,
        },

        balls: current,
      };
    }

    windowSize *= 2;
  }
}

function addBall(state, ball) {
  const { match, balls } = state;

  if (
    !match ||
    ball.seq <= match.lastSequence ||
    ball.matchCycle < match.matchCycle
  ) {
    return state;
  }

  return {
    ...state,

    match: {
      ...match,
      lastSequence: ball.seq,
      matchCycle: ball.matchCycle,
      currentInnings: ball.innings,
    },

    balls:
      ball.matchCycle === match.matchCycle
        ? [...balls, ball]
        : [ball],
  };
}

function addCommentary(state, event) {
  const index = state.balls.findIndex(
    (ball) => ball.seq === event.seq
  );

  if (index === -1) return state;

  const balls = [...state.balls];

  balls[index] = {
    ...balls[index],
    commentary: event.commentary,
  };

  return {
    ...state,
    balls,
  };
}

export default function useLiveMatch(matchId = "demo") {
  const [state, setState] = useState(initialState);
  const [attempt, setAttempt] = useState(0);

  useEffect(() => {
    let disposed = false;
    let disconnect;
    let retryTimer;
    let watchdog;

    function retry() {
      if (!disposed) {
        setAttempt((value) => value + 1);
      }
    }

    function watchFeed() {
      clearTimeout(watchdog);

      watchdog = setTimeout(retry, 30000);
    }

    async function start() {
      try {
        const snapshot = await loadSnapshot(matchId);

        if (disposed) return;

        setState({
          ...initialState,
          ...snapshot,
        });

        disconnect = connectMatchSocket(matchId, {
          since: snapshot.match.lastSequence,

          onBall(ball) {
            if (
              disposed ||
              ball.matchId !== matchId
            ) {
              return;
            }

            watchFeed();

            setState((previous) =>
              addBall(previous, ball)
            );
          },

          onCommentary(event) {
            if (
              disposed ||
              event.matchId !== matchId
            ) {
              return;
            }

            setState((previous) =>
              addCommentary(previous, event)
            );
          },

          onStatusChange(connectionStatus) {
            if (disposed) return;

            setState((previous) => ({
              ...previous,
              connectionStatus,
            }));
          },
        });

        watchFeed();
      } catch {
        if (disposed) return;

        setState((previous) => ({
          ...previous,
          connectionStatus: "reconnecting",
          error: "Unable to load the match. Retrying…",
        }));

        retryTimer = setTimeout(retry, 5000);
      }
    }

    start();

    return () => {
      disposed = true;

      clearTimeout(retryTimer);
      clearTimeout(watchdog);

      disconnect?.();
    };
  }, [matchId, attempt]);

  const match =
    state.match?.id === matchId
      ? state.match
      : null;

  const balls = match
    ? state.balls
    : initialState.balls;

  const scoreboard = useMemo(
    () => buildScoreboard(match, balls),
    [match, balls]
  );

  const currentInnings = !match
    ? null
    : scoreboard[1]?.target != null
      ? 2
      : 1;

  const current = currentInnings
    ? scoreboard[currentInnings - 1]
    : null;

  return {
    match:
      match && match.currentInnings !== currentInnings
        ? { ...match, currentInnings }
        : match,

    balls,
    scoreboard,
    currentInnings,
    current,
    latestBall: balls.at(-1) ?? null,
    connectionStatus: state.connectionStatus,
    loading: !match && !state.error,
    error: state.error,
  };
}