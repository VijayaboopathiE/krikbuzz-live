import { API_ORIGIN } from "./matchApi.js";

const WS_URL = `${API_ORIGIN.replace(/^http/, "ws")}/ws`;

export function connectMatchSocket(
  matchId,
  {
    since = 0,
    onBall,
    onCommentary,
    onChat,
    onStatusChange,
  }
) {
  let socket;
  let reconnectTimer;
  let lastSequence = since;
  let manuallyClosed = false;

  function connect() {
    if (manuallyClosed) return;

    socket = new WebSocket(
      `${WS_URL}?matchId=${encodeURIComponent(matchId)}&since=${lastSequence}`
    );

    socket.onopen = () => {
      console.log("WebSocket connected");
      onStatusChange?.("connected");
    };

    socket.onmessage = (event) => {
      let data;

      try {
        data = JSON.parse(event.data);
      } catch {
        console.error("Invalid WebSocket message");
        return;
      }

      switch (data.type) {
        case "ball":
          if (data.seq <= lastSequence) return;

          if (data.seq !== lastSequence + 1) {
            socket.close();
            return;
          }

          lastSequence = data.seq;
          onBall?.(data);
          break;

        case "commentary":
          onCommentary?.(data);
          break;

        case "chat":
          onChat?.(data);
          break;

        default:
          break;
      }
    };

    socket.onerror = () => {
      console.error("WebSocket connection error");
      socket.close();
    };

    socket.onclose = () => {
      if (manuallyClosed) return;

      onStatusChange?.("reconnecting");

      reconnectTimer = setTimeout(() => {
        connect();
      }, 3000);
    };
  }

  connect();

  return () => {
    manuallyClosed = true;
    clearTimeout(reconnectTimer);

    if (socket) {
      socket.onmessage = null;
      socket.onopen = null;
      socket.close();
    }
  };
}