import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Building2,
  Calendar,
  CheckCircle2,
  Clock,
  Repeat,
  Users,
} from 'lucide-react';
import { api } from '../lib/api';
import { useAuth } from '../context/AuthContext';
import { DashboardSummary } from '../types';

export function DashboardHomePage() {
  const { selectedBranchId, branches } = useAuth();
  const [summary, setSummary] = useState<DashboardSummary | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    setLoading(true);
    const params = selectedBranchId ? { branchId: selectedBranchId } : {};
    api
      .get('/dashboard/summary', { params })
      .then((res) => {
        setSummary(res.data.data);
        setError('');
      })
      .catch((err) => setError(err?.response?.data?.message || 'Unable to load dashboard'))
      .finally(() => setLoading(false));
  }, [selectedBranchId]);

  const activeBranchName = selectedBranchId
    ? branches.find((b) => b.id === selectedBranchId)?.name || 'Selected Branch'
    : 'All Clinic Branches';

  if (loading) {
    return <div className="p-6 text-sm text-slate-500">Loading clinic dashboard...</div>;
  }

  if (error || !summary) {
    return (
      <div className="rounded-xl border border-rose-200 bg-rose-50 p-4 text-sm text-rose-800">
        {error || 'Dashboard unavailable'}
      </div>
    );
  }

  const cards = [
    { label: "Today's Appointments", value: summary.todaysAppointmentsCount, icon: Calendar, color: 'text-teal-700 bg-teal-50' },
    { label: 'Total Patients', value: summary.totalPatientsCount, icon: Users, color: 'text-sky-700 bg-sky-50' },
    { label: 'Pending Appointments', value: summary.pendingAppointmentsCount, icon: Clock, color: 'text-amber-700 bg-amber-50' },
    { label: 'Completed Appointments', value: summary.completedAppointmentsCount, icon: CheckCircle2, color: 'text-emerald-700 bg-emerald-50' },
    { label: 'Upcoming Follow-Ups', value: summary.upcomingFollowUpsCount, icon: Repeat, color: 'text-indigo-700 bg-indigo-50' },
    { label: 'Active Clinic Branches', value: summary.activeBranchesCount, icon: Building2, color: 'text-slate-700 bg-slate-100' },
  ];

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Clinic Dashboard</h1>
          <p className="text-sm text-slate-500">Showing operational overview for: <strong>{activeBranchName}</strong></p>
        </div>
        <div className="flex gap-2.5">
          <Link
            to="/dashboard/patients"
            className="rounded-xl border border-slate-300 bg-white px-4 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-50"
          >
            + Add Patient
          </Link>
          <Link
            to="/dashboard/appointments"
            className="rounded-xl bg-teal-600 px-4 py-2 text-xs font-semibold text-white hover:bg-teal-700"
          >
            + Book Appointment
          </Link>
        </div>
      </div>

      {/* 6 Simple Information Cards (No charts) */}
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-6">
        {cards.map((c) => (
          <div key={c.label} className="rounded-2xl border border-slate-200 bg-white p-4 shadow-xs">
            <div className={`inline-flex h-9 w-9 items-center justify-center rounded-xl ${c.color}`}>
              <c.icon className="h-4 w-4" />
            </div>
            <div className="mt-3 text-2xl font-extrabold text-slate-900">{c.value}</div>
            <div className="mt-0.5 text-xs font-medium text-slate-500">{c.label}</div>
          </div>
        ))}
      </div>

      {/* Tables & Lists */}
      <div className="grid gap-6 lg:grid-cols-2">
        {/* Today's Appointments */}
        <div className="rounded-2xl border border-slate-200 bg-white p-5">
          <div className="flex items-center justify-between border-b border-slate-100 pb-3">
            <h2 className="text-sm font-bold text-slate-900">Today's Appointment List</h2>
            <Link to="/dashboard/appointments" className="text-xs font-semibold text-teal-700 hover:underline">
              View All
            </Link>
          </div>
          {summary.todaysAppointments.length === 0 ? (
            <p className="py-8 text-center text-xs text-slate-400">No appointments scheduled for today.</p>
          ) : (
            <div className="mt-3 divide-y divide-slate-100">
              {summary.todaysAppointments.map((a) => (
                <div key={a.id} className="flex items-center justify-between py-3 text-xs">
                  <div>
                    <div className="font-bold text-slate-900">
                      {a.startTime.slice(0, 5)} • {a.patientName}
                    </div>
                    <div className="text-slate-500">
                      {a.serviceName || 'Dental Visit'} • {a.branchName}
                    </div>
                  </div>
                  <span className="rounded-full bg-slate-100 px-2.5 py-1 font-semibold text-slate-700">
                    {a.status}
                  </span>
                </div>
              ))}
            </div>
          )}
        </div>

        {/* Upcoming Appointments */}
        <div className="rounded-2xl border border-slate-200 bg-white p-5">
          <div className="flex items-center justify-between border-b border-slate-100 pb-3">
            <h2 className="text-sm font-bold text-slate-900">Upcoming Appointments</h2>
            <Link to="/dashboard/appointments" className="text-xs font-semibold text-teal-700 hover:underline">
              Manage
            </Link>
          </div>
          {summary.upcomingAppointments.length === 0 ? (
            <p className="py-8 text-center text-xs text-slate-400">No upcoming appointments.</p>
          ) : (
            <div className="mt-3 divide-y divide-slate-100">
              {summary.upcomingAppointments.map((a) => (
                <div key={a.id} className="flex items-center justify-between py-3 text-xs">
                  <div>
                    <div className="font-bold text-slate-900">
                      {a.appointmentDate} ({a.startTime.slice(0, 5)}) • {a.patientName}
                    </div>
                    <div className="text-slate-500">
                      {a.serviceName || 'Consultation'} • {a.branchName}
                    </div>
                  </div>
                  <span className="rounded-full bg-teal-50 px-2.5 py-1 font-semibold text-teal-700">
                    {a.status}
                  </span>
                </div>
              ))}
            </div>
          )}
        </div>

        {/* Recent Patient Registrations */}
        <div className="rounded-2xl border border-slate-200 bg-white p-5">
          <div className="flex items-center justify-between border-b border-slate-100 pb-3">
            <h2 className="text-sm font-bold text-slate-900">Recent Patient Registrations</h2>
            <Link to="/dashboard/patients" className="text-xs font-semibold text-teal-700 hover:underline">
              Directory
            </Link>
          </div>
          {summary.recentPatients.length === 0 ? (
            <p className="py-8 text-center text-xs text-slate-400">No patients registered yet.</p>
          ) : (
            <div className="mt-3 divide-y divide-slate-100">
              {summary.recentPatients.map((p) => (
                <Link
                  key={p.id}
                  to={`/dashboard/patients/${p.id}`}
                  className="flex items-center justify-between py-3 text-xs hover:bg-slate-50 rounded-lg px-2"
                >
                  <div>
                    <div className="font-bold text-slate-900">{p.fullName}</div>
                    <div className="text-slate-500">
                      {p.patientCode} • {p.phone}
                    </div>
                  </div>
                  <span className="text-slate-400">{p.branchName || 'Main'}</span>
                </Link>
              ))}
            </div>
          )}
        </div>

        {/* Recent Patient Activities */}
        <div className="rounded-2xl border border-slate-200 bg-white p-5">
          <div className="border-b border-slate-100 pb-3">
            <h2 className="text-sm font-bold text-slate-900">Recent Clinic & Patient Activities</h2>
          </div>
          {summary.recentActivities.length === 0 ? (
            <p className="py-8 text-center text-xs text-slate-400">No recent activities recorded.</p>
          ) : (
            <div className="mt-3 divide-y divide-slate-100">
              {summary.recentActivities.map((act) => (
                <div key={act.id} className="py-2.5 text-xs">
                  <div className="flex items-center justify-between">
                    <span className="font-semibold text-slate-800">{act.action.replace(/_/g, ' ')}</span>
                    <span className="text-[11px] text-slate-400">
                      {new Date(act.createdAt).toLocaleString()}
                    </span>
                  </div>
                  <div className="mt-0.5 text-slate-500">{act.details}</div>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
