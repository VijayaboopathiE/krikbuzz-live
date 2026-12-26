import {
  Activity,
  CalendarDays,
  MessageCircleMore,
  Sparkles,
} from "lucide-react";

import "./Navigation.css";

const navItems = [
  { id: "live", name: "Live", icon: Activity },
  { id: "schedule", name: "Schedule", icon: CalendarDays },
  { id: "fanzone", name: "Fan zone", icon: MessageCircleMore },
  { id: "ai", name: "AI assistant", icon: Sparkles },
];

function Navigation({ activeTab, setActiveTab }) {
  return (
    <nav className="navigation" aria-label="Main navigation">
      {navItems.map((item) => {
        const Icon = item.icon;
        const isActive = activeTab === item.id;

        return (
          <button
            key={item.id}
            type="button"
            className={`nav-item ${isActive ? "active" : ""}`}
            onClick={() => setActiveTab(item.id)}
            aria-current={isActive ? "page" : undefined}
          >
            <Icon size={20} />
            <span className="nav-label">{item.name}</span>
          </button>
        );
      })}
    </nav>
  );
}

export default Navigation;