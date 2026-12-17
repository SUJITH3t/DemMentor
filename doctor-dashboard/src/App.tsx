import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider, useAuth } from './context/AuthContext';
import { DashboardLayout } from './components/Layout';
import { LoginPage } from './pages/LoginPage';
import { AuthHandoffPage } from './pages/AuthHandoffPage';
import { DashboardHomePage } from './pages/DashboardHomePage';
import { BranchesStaffPage } from './pages/BranchesStaffPage';
import { PatientsPage } from './pages/PatientsPage';
import { PatientProfilePage } from './pages/PatientProfilePage';
import { AppointmentsPage } from './pages/AppointmentsPage';
import { TreatmentsPage } from './pages/TreatmentsPage';
import { PrescriptionsPage } from './pages/PrescriptionsPage';
import { DocumentsXraysPage } from './pages/DocumentsXraysPage';
import { FollowUpsPage } from './pages/FollowUpsPage';
import { ChatPage } from './pages/ChatPage';
import { ServicesPage } from './pages/ServicesPage';
import { SubscriptionBillingPage } from './pages/SubscriptionBillingPage';
import {
  AdminInquiriesPage,
  AdminOrganizationsPage,
  AdminOverviewPage,
  AdminPaymentsPage,
  AdminPlansPage,
  AdminSettingsPage,
} from './pages/SuperAdminPages';

function ProtectedRoute({ allowedRoles }: { allowedRoles: string[] }) {
  const { user, loading } = useAuth();
  if (loading) {
    return <div className="flex min-h-screen items-center justify-center text-sm text-slate-500">Loading...</div>;
  }
  if (!user) {
    return <Navigate to="/login" replace />;
  }
  if (!allowedRoles.includes(user.role)) {
    return <Navigate to={user.role === 'SUPER_ADMIN' ? '/admin' : '/dashboard'} replace />;
  }
  return <DashboardLayout />;
}

function RootRedirect() {
  const { user, loading } = useAuth();
  if (loading) return null;
  if (!user) return <Navigate to="/login" replace />;
  return <Navigate to={user.role === 'SUPER_ADMIN' ? '/admin' : '/dashboard'} replace />;
}

export function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/" element={<RootRedirect />} />
          <Route path="/login" element={<LoginPage />} />
          <Route path="/auth-handoff" element={<AuthHandoffPage />} />

          <Route path="/dashboard" element={<ProtectedRoute allowedRoles={['DOCTOR', 'BRANCH_STAFF']} />}>
            <Route index element={<DashboardHomePage />} />
            <Route path="branches" element={<BranchesStaffPage />} />
            <Route path="patients" element={<PatientsPage />} />
            <Route path="patients/:patientId" element={<PatientProfilePage />} />
            <Route path="appointments" element={<AppointmentsPage />} />
            <Route path="treatments" element={<TreatmentsPage />} />
            <Route path="prescriptions" element={<PrescriptionsPage />} />
            <Route path="documents" element={<DocumentsXraysPage />} />
            <Route path="follow-ups" element={<FollowUpsPage />} />
            <Route path="chat" element={<ChatPage />} />
            <Route path="services" element={<ServicesPage />} />
            <Route path="subscription" element={<SubscriptionBillingPage />} />
          </Route>

          <Route path="/admin" element={<ProtectedRoute allowedRoles={['SUPER_ADMIN']} />}>
            <Route index element={<AdminOverviewPage />} />
            <Route path="organizations" element={<AdminOrganizationsPage />} />
            <Route path="plans" element={<AdminPlansPage />} />
            <Route path="payments" element={<AdminPaymentsPage />} />
            <Route path="inquiries" element={<AdminInquiriesPage />} />
            <Route path="settings" element={<AdminSettingsPage />} />
          </Route>
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  );
}

export default App;
