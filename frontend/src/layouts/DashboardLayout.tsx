import { useState, type ReactNode } from "react";
import Sidebar from "../components/layout/Sidebar";
import Navbar from "../components/layout/Navbar";
import type { UserRole } from "../types/auth";
import "./DashboardLayout.css";

interface DashboardLayoutProps {
  role: UserRole;
  title: string;
  children: ReactNode;
}

function DashboardLayout({ role, title, children }: DashboardLayoutProps) {
  const [sidebarOpen, setSidebarOpen] = useState(false);

  return (
    <div className="dashboard-layout">
      {sidebarOpen && (
        <button
          className="sidebar-overlay"
          aria-label="Close navigation"
          onClick={() => setSidebarOpen(false)}
        />
      )}

      <div className={`dashboard-sidebar ${sidebarOpen ? "open" : ""}`}>
        <Sidebar role={role} />
      </div>

      <div className="dashboard-main">
        <Navbar
          title={title}
          onMenuClick={() => setSidebarOpen(!sidebarOpen)}
        />

        <main className="dashboard-content">{children}</main>
      </div>
    </div>
  );
}

export default DashboardLayout;
