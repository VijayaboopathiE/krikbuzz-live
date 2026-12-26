import { useEffect, useState } from "react";
import { getMatch } from "../services/matchApi.js";
import { connectMatchSocket } from "../services/matchSocket.js";
import "./FanChat.css";

const API_BASE = (
  import.meta.env.VITE_API_BASE_URL ||
  (import.meta.env.DEV ? "http://localhost:8080" : "")
).replace(/\/$/, "");

const CHAT_URL = `${API_BASE}/api/matches/demo/chat`;

function mergeMessages(oldMessages, incoming) {
  const byId = new Map(
    oldMessages.map((message) => [message.id, message])
  );

  for (const message of incoming) {
    if (message.matchId === "demo") {
      byId.set(message.id, message);
    }
  }

  return [...byId.values()]
    .sort((a, b) => b.id - a.id)
    .slice(0, 50);
}

function FanChat({ token, onLogin }) {
  const [messages, setMessages] = useState([]);
  const [text, setText] = useState("");
  const [sending, setSending] = useState(false);
  const [error, setError] = useState("");
  const [historyError, setHistoryError] = useState("");
  const [status, setStatus] = useState("connecting");
  const [expired, setExpired] = useState(false);

  useEffect(() => {
    let disposed = false;
    let disconnect;
    let retryTimer;

    async function loadMessages() {
      try {
        const response = await fetch(CHAT_URL);

        if (!response.ok) {
          throw new Error();
        }

        const data = await response.json();

        if (disposed) return;

        setMessages((previous) =>
          mergeMessages(previous, data)
        );

        setHistoryError("");
      } catch {
        if (!disposed) {
          setHistoryError("Unable to load chat history.");
        }
      }
    }

    async function startChat() {
      try {
        const match = await getMatch("demo");

        if (disposed) return;

        disconnect = connectMatchSocket("demo", {
          since: match.lastSequence,

          onBall() {},

          onCommentary() {},

          onChat(message) {
            if (disposed) return;

            setMessages((previous) =>
              mergeMessages(previous, [message])
            );
          },

          onStatusChange(value) {
            if (disposed) return;

            setStatus(value);

            if (value === "connected") {
              loadMessages();
            }
          },
        });
      } catch {
        if (!disposed) {
          setStatus("reconnecting");
          retryTimer = setTimeout(startChat, 5000);
        }
      }
    }

    loadMessages();
    startChat();

    return () => {
      disposed = true;
      clearTimeout(retryTimer);
      disconnect?.();
    };
  }, []);

  async function sendMessage(event) {
    event.preventDefault();

    const message = text.trim();

    if (!message || sending || !token) return;

    setSending(true);
    setError("");

    try {
      const response = await fetch(CHAT_URL, {
        method: "POST",

        headers: {
          "Content-Type": "application/json",
          Authorization: `Bearer ${token}`,
        },

        body: JSON.stringify({
          text: message,
        }),
      });

      if (response.status === 401) {
        setExpired(true);
        throw new Error("Session expired. Please log in again.");
      }

      if (response.status === 422) {
        throw new Error(
          "Message violates community guidelines."
        );
      }

      if (response.status === 429) {
        throw new Error(
          "Maximum 5 messages per 10 seconds."
        );
      }

      if (response.status === 503) {
        throw new Error(
          "Chat moderation is temporarily unavailable."
        );
      }

      if (!response.ok) {
        throw new Error("Unable to send message.");
      }

      const data = await response.json();

      setMessages((previous) =>
        mergeMessages(previous, [data])
      );

      setText("");
    } catch (err) {
      setError(err.message);
    } finally {
      setSending(false);
    }
  }

  return (
    <section className="fan-card fan-chat">
      <div className="fan-heading">
        <h3>Fan chat</h3>

        <span
          className={
            status === "connected"
              ? "fan-meta fan-online"
              : "fan-meta"
          }
        >
          {status === "connected" ? "Live" : status}
        </span>
      </div>

      {historyError && (
        <p className="chat-error">{historyError}</p>
      )}

      <ul className="fan-messages chat-history">
        {messages.length === 0 && !historyError && (
          <li className="chat-empty">
            No messages yet. Start the conversation!
          </li>
        )}

        {messages.map((message) => (
          <li key={message.id}>
            <div className="chat-user">
              <strong>{message.name}</strong>

              <span>
                {new Date(message.createdAt).toLocaleTimeString(
                  "en-IN",
                  {
                    hour: "2-digit",
                    minute: "2-digit",
                  }
                )}
              </span>
            </div>

            <p>{message.text}</p>
          </li>
        ))}
      </ul>

      {error && (
        <p className="chat-error" role="alert">
          {error}
        </p>
      )}

      {token && !expired ? (
        <form className="chat-form" onSubmit={sendMessage}>
          <input
            type="text"
            placeholder="Say something..."
            aria-label="Chat message"
            value={text}
            maxLength={500}
            disabled={sending}
            onChange={(event) => setText(event.target.value)}
          />

          <button
            type="submit"
            disabled={sending || !text.trim()}
          >
            {sending ? "..." : "Send"}
          </button>
        </form>
      ) : (
        <button
          className="fan-login"
          type="button"
          onClick={onLogin}
        >
          Log in to join the chat
        </button>
      )}
    </section>
  );
}

export default FanChat;