
import { Navigate, Route, Routes } from "react-router-dom";

import OrganizerApplication from "../pages/organizer/OrganizerApplication";
import OrganizerApplicationStatus from "../pages/organizer/OrganizerApplicationStatus";

import CollegeOrganizerApplications from "../pages/organizer/CollegeOrganizerApplications";
import AdminOrganizerApplications from "../pages/organizer/AdminOrganizerApplications";

import AdminCollege from "../pages/AdminCollege";
import AdminDirectory from "../pages/AdminDirectory";
import CollegeRequest from "../pages/auth/CollegeRequest";
import StudentProfile from "../pages/StudentProfile";
import CollegeProfile from "../pages/CollegeProfile";
import RecoveryPage from "../pages/auth/RecoveryPage";
import LoginRoute from "./LoginRoute";
import RoleRedirect from "./RoleRedirect";
import LandingPage from "../pages/auth/LandingPage";
import CollegeDashboard, { CollegeDirectory } from "../pages/CollegeDashboard";
import DashboardHome from "../pages/DashboardHome";
import DashboardLayout from "../layouts/DashboardLayout";
import ProtectedRoute from "./ProtectedRoute";
import AuthPage from "../pages/auth/AuthPage";

import HackathonDiscovery from "../pages/hackathons/HackathonDiscovery";
import HackathonDetails from "../pages/hackathons/HackathonDetails";
import MyHackathons from "../pages/organizer/MyHackathons";
import OrganizerModulePlaceholder from "../pages/organizer/OrganizerModulePlaceholder";

import RegisterForHackathon from "../pages/registrations/RegisterForHackathon";
import MyRegistrations from "../pages/registrations/MyRegistrations";

import MyTeams from "../pages/teams/MyTeams";
import MyInvitations from "../pages/invitations/MyInvitations";
import SubmitProject from "../pages/submissions/SubmitProject";

import { TeamPaymentPage } from "../pages/TeamPaymentPage";
import { StudentTicketPage } from "../pages/StudentTicketPage";
import { PaymentHistoryPage } from "../pages/PaymentHistoryPage";

// Member 4 pages
import AttendanceManagement from "../pages/attendance/AttendanceManagement";
import JuryManagement from "../pages/jury/JuryManagement";
import EvaluationFrameworkManagement from "../pages/evaluation/EvaluationFrameworkManagement";
import JuryEvaluation from "../pages/evaluation/JuryEvaluation";
import ResultsManagement from "../pages/results/ResultsManagement";
import JuryResults from "../pages/results/JuryResults";

function AppRoutes() {
  return (
    <Routes>
      <Route path="/" element={<LandingPage />} />

      {/* Authentication routes */}
      <Route path="/login" element={<LoginRoute />} />
      <Route path="/register" element={<AuthPage key="register" signup />} />
      <Route path="/forgot-password" element={<RecoveryPage key="forgot" />} />
      <Route
        path="/reset-password"
        element={<RecoveryPage key="reset" reset />}
      />
      <Route path="/dashboard" element={<RoleRedirect />} />

      {/* College registration routes */}
      <Route
        path="/college/register"
        element={<CollegeRequest key="college" mode="college" />}
      />
      <Route
        path="/college/request"
        element={<CollegeRequest key="representative" mode="representative" />}
      />
      <Route
        path="/college/status"
        element={<CollegeRequest key="status" mode="status" />}
      />

      {/* Public organizer application routes */}
      <Route path="/organizer/apply" element={<OrganizerApplication />} />
      <Route
        path="/organizer/application-status"
        element={<OrganizerApplicationStatus />}
      />

      {/* Student routes */}
      <Route element={<ProtectedRoute allowedRoles={["student"]} />}>
        <Route
          path="/student/profile"
          element={
            <DashboardLayout role="student" title="My Profile">
              <StudentProfile key="profile" />
            </DashboardLayout>
          }
        />
        <Route
          path="/student/profile/edit"
          element={
            <DashboardLayout role="student" title="Edit Profile">
              <StudentProfile edit key="profile/edit" />
            </DashboardLayout>
          }
        />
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
          path="/payments/registration/:registrationId"
          element={
            <DashboardLayout role="student" title="Team Registration Payment">
              <TeamPaymentPage />
            </DashboardLayout>
          }
        />
        <Route
          path="/payments/history"
          element={
            <DashboardLayout role="student" title="Payment History">
              <PaymentHistoryPage />
            </DashboardLayout>
          }
        />
        <Route
          path="/tickets/registration/:registrationId"
          element={
            <DashboardLayout role="student" title="My QR Ticket">
              <StudentTicketPage />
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
      <Route element={<ProtectedRoute allowedRoles={["student"]} />}>
        <Route
          path="/hackathons/:id/register"
          element={<RegisterForHackathon />}
        />
      </Route>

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

        {/* Member 4: Attendance Management */}
        <Route
          path="/organizer/attendance"
          element={
            <DashboardLayout role="organizer" title="Attendance">
              <AttendanceManagement />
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

        {/* Member 4: Jury Management */}
        <Route
          path="/organizer/jury"
          element={
            <DashboardLayout role="organizer" title="Jury Management">
              <JuryManagement />
            </DashboardLayout>
          }
        />

        {/* Member 4: Evaluation Framework */}
        <Route
          path="/organizer/evaluation"
          element={
            <DashboardLayout role="organizer" title="Evaluation">
              <EvaluationFrameworkManagement />
            </DashboardLayout>
          }
        />

        {/* Member 4: Results Management */}
        <Route
          path="/organizer/results"
          element={
            <DashboardLayout role="organizer" title="Results">
              <ResultsManagement />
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

      {/* College routes */}
      <Route element={<ProtectedRoute allowedRoles={["college"]} />}>
        <Route
          path="/college/students"
          element={
            <DashboardLayout
              key="college-students"
              role="college"
              title="Student Directory"
            >
              <CollegeDirectory />
            </DashboardLayout>
          }
        />
        <Route
          path="/college/participation"
          element={
            <DashboardLayout
              key="college-events"
              role="college"
              title="Participation"
            >
              <CollegeDirectory events />
            </DashboardLayout>
          }
        />
        <Route
          path="/college/profile"
          element={
            <DashboardLayout role="college" title="College Profile">
              <CollegeProfile key="profile" />
            </DashboardLayout>
          }
        />
        <Route
          path="/college/departments"
          element={
            <DashboardLayout role="college" title="Departments">
              <CollegeProfile departments key="departments" />
            </DashboardLayout>
          }
        />
        <Route
          path="/college/dashboard"
          element={
            <DashboardLayout role="college" title="College Dashboard">
              <CollegeDashboard />
            </DashboardLayout>
          }
        />
        <Route
          path="/college/organizer-applications"
          element={
            <DashboardLayout role="college" title="Organizer Applications">
              <CollegeOrganizerApplications />
            </DashboardLayout>
          }
        />
      </Route>

      {/* Jury routes */}
      <Route element={<ProtectedRoute allowedRoles={["jury"]} />}>
        <Route
          path="/jury/dashboard"
          element={
            <DashboardLayout role="jury" title="Jury Dashboard">
              <DashboardHome role="jury" />
            </DashboardLayout>
          }
        />

        {/* Member 4: Jury Evaluation */}
        <Route
          path="/jury/evaluations"
          element={
            <DashboardLayout role="jury" title="Jury Evaluation">
              <JuryEvaluation />
            </DashboardLayout>
          }
        />

        {/* Member 4: Jury Results */}
        <Route
          path="/jury/results"
          element={
            <DashboardLayout role="jury" title="Jury Results">
              <JuryResults />
            </DashboardLayout>
          }
        />
      </Route>

      {/* Admin routes */}
      <Route element={<ProtectedRoute allowedRoles={["admin"]} />}>
        <Route
          path="/admin/users"
          element={
            <DashboardLayout key="admin-0" role="admin" title="User management">
              <AdminDirectory key="users" mode="users" />
            </DashboardLayout>
          }
        />
        <Route
          path="/admin/colleges"
          element={
            <DashboardLayout key="admin-1" role="admin" title="College records">
              <AdminDirectory key="colleges" mode="colleges" />
            </DashboardLayout>
          }
        />
        <Route
          path="/admin/colleges/verification"
          element={
            <DashboardLayout key="admin-2" role="admin" title="Verification">
              <AdminDirectory key="verification" mode="verification" />
            </DashboardLayout>
          }
        />
        <Route
          path="/admin/colleges/:id"
          element={
            <DashboardLayout key="admin-3" role="admin" title="College details">
              <AdminCollege />
            </DashboardLayout>
          }
        />
        <Route
          path="/admin/dashboard"
          element={
            <DashboardLayout role="admin" title="Admin Dashboard">
              <DashboardHome role="admin" />
            </DashboardLayout>
          }
        />
        <Route
          path="/admin/organizer-applications"
          element={
            <DashboardLayout role="admin" title="Organizer Approvals">
              <AdminOrganizerApplications />
            </DashboardLayout>
          }
        />
      </Route>

      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}

export default AppRoutes;
