import { Navigate, Route, Routes } from "react-router-dom";

import AdminCollege from "../pages/AdminCollege";
import AdminDirectory from "../pages/AdminDirectory";
import CollegeRequest from "../pages/auth/CollegeRequest";
import StudentProfile from "../pages/StudentProfile";
import CollegeProfile from "../pages/CollegeProfile";
import RecoveryPage from "../pages/auth/RecoveryPage";
import AuthPage from "../pages/auth/AuthPage";
import RoleRedirect from "./RoleRedirect";
import LandingPage from "../pages/auth/LandingPage";
import CollegeDashboard, { CollegeDirectory } from "../pages/CollegeDashboard";
import DashboardHome from "../pages/DashboardHome";
import DashboardLayout from "../layouts/DashboardLayout";
import ProtectedRoute from "./ProtectedRoute";

import { TeamPaymentPage } from "../pages/TeamPaymentPage";
import { StudentTicketPage } from "../pages/StudentTicketPage";
import { PaymentHistoryPage } from "../pages/PaymentHistoryPage";

function AppRoutes() {
  return (
    <Routes>
      {/* Public pages */}
      <Route path="/" element={<LandingPage />} />

      <Route path="/login" element={<AuthPage key="login" />} />
      <Route path="/register" element={<AuthPage key="register" signup />} />
      <Route path="/forgot-password" element={<RecoveryPage key="forgot" />} />
      <Route path="/reset-password" element={<RecoveryPage key="reset" reset />} />
      <Route path="/dashboard" element={<RoleRedirect />} />

      <Route path="/college/register" element={<CollegeRequest key="college" mode="college" />} />
      <Route path="/college/request" element={<CollegeRequest key="representative" mode="representative" />} />
      <Route path="/college/status" element={<CollegeRequest key="status" mode="status" />} />

      {/* Student dashboard */}
      <Route element={<ProtectedRoute allowedRoles={["student"]} />}>
        <Route path="/student/profile" element={
          <DashboardLayout role="student" title="My Profile"><StudentProfile key="profile" /></DashboardLayout>
        } />
        <Route path="/student/profile/edit" element={
          <DashboardLayout role="student" title="Edit Profile"><StudentProfile edit key="profile/edit" /></DashboardLayout>
        } />
        <Route
          path="/student/dashboard"
          element={
            <DashboardLayout role="student" title="Student Dashboard">
              <DashboardHome role="student" />
            </DashboardLayout>
          }
        />
      </Route>

      {/* Organizer dashboard */}
      <Route element={<ProtectedRoute allowedRoles={["organizer"]} />}>
        <Route
          path="/organizer/dashboard"
          element={
            <DashboardLayout role="organizer" title="Organizer Dashboard">
              <DashboardHome role="organizer" />
            </DashboardLayout>
          }
        />
      </Route>

      {/* College representative dashboard */}
      <Route element={<ProtectedRoute allowedRoles={["college"]} />}>
        <Route path="/college/students" element={
          <DashboardLayout key="college-students" role="college" title="Student Directory"><CollegeDirectory /></DashboardLayout>
        } />
        <Route path="/college/participation" element={
          <DashboardLayout key="college-events" role="college" title="Participation"><CollegeDirectory events /></DashboardLayout>
        } />
        <Route path="/college/profile" element={
          <DashboardLayout role="college" title="College Profile"><CollegeProfile key="profile" /></DashboardLayout>
        } />
        <Route path="/college/departments" element={
          <DashboardLayout role="college" title="Departments"><CollegeProfile departments key="departments" /></DashboardLayout>
        } />
        <Route
          path="/college/dashboard"
          element={
            <DashboardLayout role="college" title="College Dashboard">
              <CollegeDashboard />
            </DashboardLayout>
          }
        />
      </Route>

      {/* Jury dashboard */}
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

      {/* Admin dashboard */}
      <Route element={<ProtectedRoute allowedRoles={["admin"]} />}>
        <Route path="/admin/users" element={
          <DashboardLayout key="admin-0" role="admin" title="User management"><AdminDirectory key="users" mode="users" /></DashboardLayout>
        } />
        <Route path="/admin/colleges" element={
          <DashboardLayout key="admin-1" role="admin" title="College records"><AdminDirectory key="colleges" mode="colleges" /></DashboardLayout>
        } />
        <Route path="/admin/colleges/verification" element={
          <DashboardLayout key="admin-2" role="admin" title="Verification"><AdminDirectory key="verification" mode="verification" /></DashboardLayout>
        } />
        <Route path="/admin/colleges/:id" element={
          <DashboardLayout key="admin-3" role="admin" title="College details"><AdminCollege /></DashboardLayout>
        } />
        <Route
          path="/admin/dashboard"
          element={
            <DashboardLayout role="admin" title="Admin Dashboard">
              <DashboardHome role="admin" />
            </DashboardLayout>
          }
        />
      </Route>

      {/* Unknown routes */}
      <Route path="*" element={<Navigate to="/" replace />} />
      
      <Route path="/payments/registration/:registrationId" element={<TeamPaymentPage />} />
      <Route path="/payments/history" element={<PaymentHistoryPage />} />
      <Route path="/tickets/registration/:registrationId" element={<StudentTicketPage />} />

    </Routes>
  );
}

export default AppRoutes;
