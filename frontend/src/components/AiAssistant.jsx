import { useEffect, useRef, useState } from "react";
import { ArrowUp, Sparkles } from "lucide-react";
import "./AiAssistant.css";

const apiBase = (
  import.meta.env.VITE_API_BASE_URL ||
  (import.meta.env.DEV ? "http://localhost:8080" : "")
).replace(/\/$/, "");

const matchQuestions = [
  "What is the current score?",
  "Who is the top scorer?",
  "What is the current run rate?",
  "How many wickets have fallen?",
  "Which team is batting?",
  "What is the target?",
];
const rules = [
  {
    question: "What is a yorker?",
    answer: "A yorker pitches at or near the batter’s feet. It can be hard to hit because the batter has little room to get the bat underneath the ball.",
  },
  {
    question: "How is run rate set?",
    answer: "Run rate is runs scored divided by overs faced. Convert legal balls to overs first. For example, 18.2 overs means 110 balls, so 176 runs gives a run rate of 9.60.",
  },
];

function findRule(question) {
  const normalize = (value) => value.trim().toLowerCase().replace(/[?.!]+$/, "");
  return rules.find((rule) => normalize(rule.question) === normalize(question));
}

async function askMatch(matchId, question, token, signal) {
  const response = await fetch(
    apiBase + "/api/matches/" + encodeURIComponent(matchId) + "/ask",
    {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        Authorization: "Bearer " + token,
      },
      body: JSON.stringify({ question }),
      signal,
    }
  );

  if (response.status === 401) {
    return { error: "Your session has expired. Log in again.", needsLogin: true };
  }
  if (response.status === 403) {
    return { error: "This account cannot access the assistant." };
  }
  if (response.status === 429) {
    return { error: "Too many questions. Please try again in a moment." };
  }
  if (!response.ok) {
    return { error: "The assistant is unavailable. Please try again." };
  }

  const data = await response.json();
  if (typeof data.answer !== "string" || !data.answer.trim()) {
    return { error: "No answer was returned. Please try again." };
  }
  return { answer: data.answer, source: "Match data" };
}

function AiAssistant({ token, onLogin, matchId = "demo" }) {
  const [draft, setDraft] = useState("");
  const [reply, setReply] = useState(null);
  const [loading, setLoading] = useState(false);
  const request = useRef(null);

  useEffect(() => {
    return () => request.current?.abort();
  }, []);

  async function ask(text) {
    const question = text.trim();
    if (!question || question.length > 500 || request.current) return;

    const rule = findRule(question);
    if (rule) {
      setReply({ ...rule, source: "Cricket guide" });
      setDraft("");
      return;
    }

    if (!token) {
      setReply({ question, needsLogin: true, error: "Log in to ask about this match." });
      return;
    }

    const controller = new AbortController();
    request.current = controller;
    setLoading(true);
    setReply({ question });
    const timeout = setTimeout(() => controller.abort(), 20000);

    try {
      const result = await askMatch(matchId, question, token, controller.signal);
      setReply({ question, ...result });
      if (result.answer) setDraft("");
    } catch (error) {
      setReply({
        question,
        error: error.name === "AbortError"
          ? "The request timed out. Please try again."
          : "Couldn’t reach the match server. Please try again.",
      });
    } finally {
      clearTimeout(timeout);
      request.current = null;
      setLoading(false);
    }
  }

  function handleSubmit(event) {
    event.preventDefault();
    ask(draft);
  }

  return (
    <section className="ai-page" aria-labelledby="ai-title">
      <div className="ai-intro">
        <span className="ai-label">{"//  MATCH INTELLIGENCE"}</span>
        <h2 id="ai-title">Cricket Assistant</h2>
        <p>Ask about the score, top scorer, or run rate.</p>
        <div className="ai-match">
          <span className="ai-label">● {token ? "Match" : "Demo match"}</span>
          <strong>India vs Australia</strong>
        </div>
      </div>

      <div className="ai-exchange" aria-live="polite">
        {reply && (
          <div className="ai-question">
            <span className="ai-label">You</span>
            <p>{reply.question}</p>
          </div>
        )}
        <div className="ai-response">
          <h3><Sparkles size={19} aria-hidden="true" /> Krikbuzz AI</h3>
          {loading ? (
            <p>Checking the match data…</p>
          ) : (
            <>
              <p>{reply?.error || reply?.answer || "What would you like to know about the match?"}</p>
              {reply?.detail && <p className="ai-detail">{reply.detail}</p>}
              {reply?.source && <span className="ai-label">{reply.source}</span>}
              {reply?.needsLogin && (
                <button type="button" className="ai-login" onClick={onLogin}>
                  Log in
                </button>
              )}
            </>
          )}
        </div>
      </div>

      <div className="ai-controls">
        <h3 className="ai-label">Follow-up questions</h3>
        <div className="ai-suggestions">
          {matchQuestions.map((question) => (
            <button
              key={question}
              type="button"
              disabled={loading}
              onClick={() => ask(question)}
            >
              {question}
            </button>
          ))}

          {rules.map(({ question }) => (
            <button
              key={question}
              type="button"
              disabled={loading}
              onClick={() => ask(question)}
            >
              {question}
            </button>
          ))}
        </div>
        <form className="ai-form" onSubmit={handleSubmit}>
          <input
            aria-label="Ask a cricket question"
            placeholder="Ask a cricket question…"
            value={draft}
            onChange={(event) => setDraft(event.target.value)}
            maxLength={500}
            disabled={loading}
            required
          />
          <button type="submit" aria-label="Send question" disabled={loading || !draft.trim()}>
            <ArrowUp size={21} aria-hidden="true" />
          </button>
        </form>
        <p className="ai-note">
          AI responses may be inaccurate. Check the scorecard for match figures.
        </p>
      </div>
    </section>
  );
}

export default AiAssistant;
