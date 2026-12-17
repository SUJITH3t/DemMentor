import { useState } from 'react';
import { Link, NavLink, Outlet, useNavigate } from 'react-router-dom';
import {
  Activity,
  Bell,
  Building2,
  CalendarDays,
  CreditCard,
  FileText,
  FolderLock,
  LayoutDashboard,
  LogOut,
  Menu,
  MessageSquare,
  Repeat,
  Settings,
  ShieldCheck,
  Stethoscope,
  Users,
  X,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';

export function DashboardLayout() {
  const { user, branches, selectedBranchId, setSelectedBranchId, logout } = useAuth();
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const navigate = useNavigate();

  if (!user) return null;

  const isAdmin = user.role === 'SUPER_ADMIN';
  const isDoctor = user.role === 'DOCTOR';

  const doctorNav = [
    { to: '/dashboard', label: 'Dashboard Home', icon: LayoutDashboard, end: true },
    { to: '/dashboard/branches', label: 'Branches & Staff', icon: Building2, doctorOnly: true },
    { to: '/dashboard/patients', label: 'Patients', icon: Users },
    { to: '/dashboard/appointments', label: 'Appointments', icon: CalendarDays },
    { to: '/dashboard/treatments', label: 'Treatments', icon: Stethoscope, doctorOnly: true },
    { to: '/dashboard/prescriptions', label: 'Prescriptions', icon: FileText },
    { to: '/dashboard/documents', label: 'X-Rays & Vault', icon: FolderLock, doctorOnly: true },
    { to: '/dashboard/follow-ups', label: 'Follow-Ups', icon: Repeat },
    { to: '/dashboard/chat', label: 'Patient Chat', icon: MessageSquare, doctorOnly: true },
    { to: '/dashboard/services', label: 'Clinic Services', icon: Activity },
    { to: '/dashboard/subscription', label: 'Subscription & Billing', icon: CreditCard, doctorOnly: true },
  ];

  const adminNav = [
    { to: '/admin', label: 'Platform Overview', icon: LayoutDashboard, end: true },
    { to: '/admin/organizations', label: 'Doctors & Clinics', icon: Building2 },
    { to: '/admin/plans', label: 'Subscription Plans', icon: CreditCard },
    { to: '/admin/payments', label: 'Payment Transactions', icon: FileText },
    { to: '/admin/inquiries', label: 'Sales Inquiries', icon: Bell },
    { to: '/admin/settings', label: 'Platform Settings', icon: Settings },
  ];

  const navItems = isAdmin
    ? adminNav
    : doctorNav.filter((item) => !item.doctorOnly || isDoctor);

  const handleLogout = async () => {
    await logout();
    navigate('/login');
  };

  return (
    <div className="flex min-h-screen bg-slate-50">
      {/* Sidebar */}
      <aside
        className={`fixed inset-y-0 left-0 z-40 w-64 transform border-r border-slate-200 bg-white transition-transform lg:static lg:translate-x-0 ${
          sidebarOpen ? 'translate-x-0' : '-translate-x-full'
        }`}
      >
        <div className="flex h-16 items-center justify-between border-b border-slate-200 px-5">
          <Link to={isAdmin ? '/admin' : '/dashboard'} className="flex items-center gap-2.5">
            <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-teal-600 text-white">
              <ShieldCheck className="h-4 w-4" />
            </div>
            <div>
              <div className="text-sm font-bold text-slate-900">Den Mentor</div>
              <div className="text-[10px] font-semibold uppercase tracking-wider text-teal-700">
                {isAdmin ? 'Super Admin' : user.organizationName || 'Dental Clinic'}
              </div>
            </div>
          </Link>
          <button
            onClick={() => setSidebarOpen(false)}
            className="rounded-lg p-1 text-slate-500 hover:bg-slate-100 lg:hidden"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <nav className="space-y-1 p-3">
          {navItems.map((item) => (
            <NavLink
              key={item.to}
              to={item.to}
              end={item.end}
              onClick={() => setSidebarOpen(false)}
              className={({ isActive }) =>
                `flex items-center gap-3 rounded-xl px-3.5 py-2.5 text-sm font-medium transition ${
                  isActive
                    ? 'bg-teal-50 text-teal-800 font-semibold'
                    : 'text-slate-600 hover:bg-slate-100 hover:text-slate-900'
                }`
              }
            >
              <item.icon className="h-4 w-4 shrink-0" />
              <span>{item.label}</span>
            </NavLink>
          ))}
        </nav>

        {!isAdmin && user.clinicCode && (
          <div className="mx-3 mt-4 rounded-xl border border-teal-200 bg-teal-50/70 p-3.5">
            <div className="text-[10px] font-bold uppercase tracking-wider text-teal-700">
              Patient App Clinic Code
            </div>
            <div className="mt-1 text-base font-extrabold tracking-wide text-slate-900">
              {user.clinicCode}
            </div>
            <div className="mt-0.5 text-[11px] text-slate-600">
              Share with patients to link their mobile app.
            </div>
          </div>
        )}
      </aside>

      {/* Main Content */}
      <div className="flex flex-1 flex-col min-w-0">
        <header className="sticky top-0 z-30 flex h-16 items-center justify-between border-b border-slate-200 bg-white px-4 sm:px-6">
          <div className="flex items-center gap-3">
            <button
              onClick={() => setSidebarOpen(true)}
              className="rounded-lg p-2 text-slate-600 hover:bg-slate-100 lg:hidden"
            >
              <Menu className="h-5 w-5" />
            </button>

            {!isAdmin && (
              <div className="flex items-center gap-2">
                <span className="hidden text-xs font-semibold text-slate-500 sm:inline">Active Branch:</span>
                <select
                  value={selectedBranchId || 'ALL'}
                  onChange={(e) => setSelectedBranchId(e.target.value === 'ALL' ? null : e.target.value)}
                  className="rounded-xl border border-slate-300 bg-slate-50 px-3 py-1.5 text-sm font-semibold text-slate-800 focus:border-teal-600 focus:outline-none"
                >
                  {isDoctor && <option value="ALL">All Branches ({branches.length})</option>}
                  {branches.map((b) => (
                    <option key={b.id} value={b.id}>
                      {b.name} {b.active ? '' : '(Inactive)'}
                    </option>
                  ))}
                </select>
              </div>
            )}
          </div>

          <div className="flex items-center gap-4">
            {!isAdmin && user.subscriptionStatus && (
              <Link
                to="/dashboard/subscription"
                className={`hidden rounded-full px-3 py-1 text-xs font-semibold sm:inline-block ${
                  user.subscriptionStatus === 'ACTIVE'
                    ? 'bg-emerald-50 text-emerald-700'
                    : 'bg-amber-50 text-amber-800 border border-amber-200'
                }`}
              >
                {user.subscriptionStatus === 'ACTIVE'
                  ? `${user.activePlanName} • Active`
                  : `Subscription: ${user.subscriptionStatus}`}
              </Link>
            )}

            <div className="text-right">
              <div className="text-xs font-bold text-slate-900">{user.fullName}</div>
              <div className="text-[11px] text-slate-500">{user.role.replace('_', ' ')}</div>
            </div>

            <button
              onClick={handleLogout}
              title="Logout"
              className="rounded-lg border border-slate-200 p-2 text-slate-600 hover:bg-slate-100 hover:text-rose-700"
            >
              <LogOut className="h-4 w-4" />
            </button>
          </div>
        </header>

        {!isAdmin && user.subscriptionStatus && user.subscriptionStatus !== 'ACTIVE' && (
          <div className="border-b border-amber-200 bg-amber-50 px-6 py-2.5 text-xs font-medium text-amber-900 flex items-center justify-between">
            <span>
              Your clinic subscription is currently <strong>{user.subscriptionStatus}</strong>. Existing patient
              records remain preserved in read-only mode.
            </span>
            {isDoctor && (
              <Link
                to="/dashboard/subscription"
                className="rounded-lg bg-amber-600 px-3 py-1 text-xs font-semibold text-white hover:bg-amber-700"
              >
                Activate / Renew Plan
              </Link>
            )}
          </div>
        )}

        <main className="flex-1 p-4 sm:p-6">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
