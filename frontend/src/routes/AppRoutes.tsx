import { Navigate, Route, Routes } from "react-router-dom";

import LandingPage from "../pages/auth/LandingPage";
import DashboardHome from "../pages/DashboardHome";
import DashboardLayout from "../layouts/DashboardLayout";
import ProtectedRoute from "./ProtectedRoute";

import HackathonDiscovery from "../pages/hackathons/HackathonDiscovery";
import HackathonDetails from "../pages/hackathons/HackathonDetails";
import MyHackathons from "../pages/organizer/MyHackathons";
import OrganizerModulePlaceholder from "../pages/organizer/OrganizerModulePlaceholder";

import RegisterForHackathon from "../pages/registrations/RegisterForHackathon";
import MyRegistrations from "../pages/registrations/MyRegistrations";

import MyTeams from "../pages/teams/MyTeams";
import MyInvitations from "../pages/invitations/MyInvitations";
import SubmitProject from "../pages/submissions/SubmitProject";

function AppRoutes() {
  return (
    <Routes>
      <Route path="/" element={<LandingPage />} />

      {/* Student routes */}
      <Route element={<ProtectedRoute allowedRoles={["student"]} />}>
        <Route
          path="/student/dashboard"
          element={
            <DashboardLayout role="student" title="Student Dashboard">
              <DashboardHome role="student" />
            </DashboardLayout>
          }
        />

        <Route
          path="/student/registrations"
          element={
            <DashboardLayout role="student" title="My Registrations">
              <MyRegistrations />
            </DashboardLayout>
          }
        />

        <Route
          path="/student/teams"
          element={
            <DashboardLayout role="student" title="My Teams">
              <MyTeams />
            </DashboardLayout>
          }
        />

        <Route
          path="/student/invitations"
          element={
            <DashboardLayout role="student" title="My Invitations">
              <MyInvitations />
            </DashboardLayout>
          }
        />

        <Route
          path="/student/submissions"
          element={
            <DashboardLayout role="student" title="Submissions">
              <SubmitProject />
            </DashboardLayout>
          }
        />

        <Route
          path="/student/*"
          element={<Navigate to="/student/dashboard" replace />}
        />
      </Route>

      {/* Public hackathon discovery */}
      <Route path="/hackathons" element={<HackathonDiscovery />} />
      <Route path="/hackathons/:id" element={<HackathonDetails />} />
      <Route
        path="/hackathons/:id/register"
        element={<RegisterForHackathon />}
      />

      {/* Organizer routes */}
      <Route element={<ProtectedRoute allowedRoles={["organizer"]} />}>
        <Route
          path="/organizer/dashboard"
          element={
            <DashboardLayout role="organizer" title="Organizer Dashboard">
              <DashboardHome role="organizer" />
            </DashboardLayout>
          }
        />

        <Route
          path="/organizer/hackathons"
          element={
            <DashboardLayout role="organizer" title="My Hackathons">
              <MyHackathons />
            </DashboardLayout>
          }
        />

        <Route
          path="/organizer/hackathons/teams"
          element={
            <DashboardLayout role="organizer" title="Registered Teams">
              <OrganizerModulePlaceholder title="Registered Teams" />
            </DashboardLayout>
          }
        />

        <Route
          path="/organizer/payments"
          element={
            <DashboardLayout role="organizer" title="Payments">
              <OrganizerModulePlaceholder title="Payments" />
            </DashboardLayout>
          }
        />

        <Route
          path="/organizer/attendance"
          element={
            <DashboardLayout role="organizer" title="Attendance">
              <OrganizerModulePlaceholder title="Attendance" />
            </DashboardLayout>
          }
        />

        <Route
          path="/organizer/submissions"
          element={
            <DashboardLayout role="organizer" title="Submissions">
              <OrganizerModulePlaceholder title="Submissions" />
            </DashboardLayout>
          }
        />

        <Route
          path="/organizer/jury"
          element={
            <DashboardLayout role="organizer" title="Jury Management">
              <OrganizerModulePlaceholder title="Jury Management" />
            </DashboardLayout>
          }
        />

        <Route
          path="/organizer/evaluation"
          element={
            <DashboardLayout role="organizer" title="Evaluation">
              <OrganizerModulePlaceholder title="Evaluation" />
            </DashboardLayout>
          }
        />

        <Route
          path="/organizer/results"
          element={
            <DashboardLayout role="organizer" title="Results">
              <OrganizerModulePlaceholder title="Results" />
            </DashboardLayout>
          }
        />

        <Route
          path="/organizer/reports"
          element={
            <DashboardLayout role="organizer" title="Reports">
              <OrganizerModulePlaceholder title="Reports" />
            </DashboardLayout>
          }
        />
      </Route>

      {/* Other role dashboards */}
      <Route element={<ProtectedRoute allowedRoles={["college"]} />}>
        <Route
          path="/college/dashboard"
          element={
            <DashboardLayout role="college" title="College Dashboard">
              <DashboardHome role="college" />
            </DashboardLayout>
          }
        />
      </Route>

      <Route element={<ProtectedRoute allowedRoles={["jury"]} />}>
        <Route
          path="/jury/dashboard"
          element={
            <DashboardLayout role="jury" title="Jury Dashboard">
              <DashboardHome role="jury" />
            </DashboardLayout>
          }
        />
      </Route>

      <Route element={<ProtectedRoute allowedRoles={["admin"]} />}>
        <Route
          path="/admin/dashboard"
          element={
            <DashboardLayout role="admin" title="Admin Dashboard">
              <DashboardHome role="admin" />
            </DashboardLayout>
          }
        />
      </Route>

      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}

export default AppRoutes;
