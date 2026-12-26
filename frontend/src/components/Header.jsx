import Navigation from "./Navigation.jsx";
import "./Header.css";

function Header({ activeTab, setActiveTab, onLogin, onSignup, loggedIn, onLogout }) {
  return (
    <header className="header">
      <div className="header-container">
        <div className="logo">
          <div className="logo-icon">
            <svg width="22" height="22" viewBox="0 0 24 24"
              fill="none" stroke="currentColor" strokeWidth="2"
              strokeLinecap="round" aria-hidden="true">
              <path d="M4 5H16M6 5V19M11 5V19M16 5V19M4 19H18" />
              <circle cx="20" cy="12" r="2" fill="currentColor" />
            </svg>
          </div>
          <h1 className="logo-text">Krikbuzz</h1>
          <span className="live-badge">LIVE</span>
        </div>

        <Navigation activeTab={activeTab} setActiveTab={setActiveTab} />

        <div className="header-actions">
          {loggedIn ? (
            <button type="button" className="btn-login" onClick={onLogout}>Log out</button>
          ) : (
            <>
              <button type="button" className="btn-login" onClick={onLogin}>Log in</button>
              <button type="button" className="btn-signup" onClick={onSignup}>Sign up</button>
            </>
          )}
        </div>
      </div>
    </header>
  );
}

export default Header;
