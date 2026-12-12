import { Navigate, Route, Routes } from "react-router-dom";

import LandingPage from "../pages/auth/LandingPage";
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

      {/* Temporary login redirect until Member 1 implements authentication */}
      <Route path="/login" element={<Navigate to="/" replace />} />

      {/* Student dashboard */}
      <Route element={<ProtectedRoute allowedRoles={["student"]} />}>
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
        <Route
          path="/college/dashboard"
          element={
            <DashboardLayout role="college" title="College Dashboard">
              <DashboardHome role="college" />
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
