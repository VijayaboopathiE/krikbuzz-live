export const API_ORIGIN = (
  import.meta.env.VITE_API_BASE_URL ||
  (import.meta.env.DEV
    ? "http://localhost:8080"
    : window.location.origin)
).replace(/\/+$/, "");

const BASE_URL = `${API_ORIGIN}/api`;
export async function getMatch(matchId) {
  const response = await fetch(
    `${BASE_URL}/matches/${matchId}`
  );

  if (!response.ok) {
    throw new Error("Failed to fetch match details");
  }

  return response.json();
}

export async function getScoreboard(matchId) {
  const response = await fetch(
    `${BASE_URL}/matches/${matchId}/scoreboard`
  );

  if (!response.ok) {
    throw new Error("Failed to fetch scoreboard");
  }

  return response.json();
}

export async function getBalls(matchId, since = 0) {
  const response = await fetch(
    `${BASE_URL}/matches/${matchId}/balls?since=${since}`
  );

  if (!response.ok) {
    throw new Error("Failed to fetch balls");
  }

  return response.json();
}