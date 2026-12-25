import "./Header.css";
function Header() {
  return (
    <header className="header-container">
      <h1 className="logo">Krikbuzz <span className="live-badge">LIVE</span></h1>
      <div className="header-actions">
        <button className="btn-signup">Sign Up</button>
      <button className="btn-login">Log in</button>
      </div>
    </header>
  );
}

export default Header;