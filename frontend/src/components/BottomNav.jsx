import { useState } from "react";
import { Activity, CalendarDays, Users, Sparkles } from "lucide-react";
import "./BottomNav.css";

function BottomNav() {
  const [activeTab, setActiveTab] = useState("Live");

  const navItems = [
    { name: "Live", icon: Activity },
    { name: "Schedule", icon: CalendarDays },
    { name: "Fan Zone", icon: Users },
    { name: "AI Assistant", icon: Sparkles },
  ];

  return (
    <nav className="bottom-nav">
      {navItems.map((item) => {
        const IconComponent = item.icon;
        const isActive = activeTab === item.name;

        return (
          <button
            key={item.name}
            className={`nav-item ${isActive ? "active" : ""}`}
            onClick={() => setActiveTab(item.name)}
          >
            <IconComponent size={20} />
            <span className="nav-label">{item.name}</span>
          </button>
        );
      })}
    </nav>
  );
}

export default BottomNav;
