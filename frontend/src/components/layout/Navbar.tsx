import { useState } from "react";
import {
  Bell,
  Menu,
  ChevronDown,
  UserRound,
  LogOut,
  Settings,
} from "lucide-react";

import ThemeToggle from "../common/ThemeToggle";
import "./Navbar.css";

interface NavbarProps {
  title: string;
  onMenuClick: () => void;
}

function Navbar({ title, onMenuClick }: NavbarProps) {
  const [profileOpen, setProfileOpen] = useState(false);

  return (
    <header className="dashboard-navbar">
      <div className="navbar-left">
        <button
          className="navbar-icon-button mobile-menu-button"
          onClick={onMenuClick}
          aria-label="Toggle sidebar"
        >
          <Menu size={21} />
        </button>

        <h1 className="navbar-page-title">{title}</h1>
      </div>

      <div className="navbar-actions">
        <ThemeToggle />

        <button
          className="navbar-icon-button notification-button"
          aria-label="Notifications"
          title="Notifications"
        >
          <Bell size={20} />
          <span className="notification-dot" />
        </button>

        <div className="navbar-profile-container">
          <button
            className="navbar-profile-button"
            onClick={() => setProfileOpen(!profileOpen)}
            aria-expanded={profileOpen}
          >
            <div className="navbar-avatar">U</div>

            <div className="navbar-user-info">
              <span className="navbar-user-name">User Name</span>
              <span className="navbar-user-role">Account</span>
            </div>

            <ChevronDown size={16} />
          </button>

          {profileOpen && (
            <div className="navbar-profile-menu">
              <button onClick={() => setProfileOpen(false)}>
                <UserRound size={16} />
                My Profile
              </button>

              <button onClick={() => setProfileOpen(false)}>
                <Settings size={16} />
                Settings
              </button>

              <button
                className="logout-menu-item"
                onClick={() => setProfileOpen(false)}
              >
                <LogOut size={16} />
                Sign Out
              </button>
            </div>
          )}
        </div>
      </div>
    </header>
  );
}

export default Navbar;
