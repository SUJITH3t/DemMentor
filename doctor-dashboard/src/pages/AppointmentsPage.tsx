import { useEffect, useState } from 'react';
import { CalendarPlus } from 'lucide-react';
import { api } from '../lib/api';
import { useAuth } from '../context/AuthContext';
import { AppointmentItem, PatientSummary } from '../types';

export function AppointmentsPage() {
  const { selectedBranchId, branches } = useAuth();
  const [appointments, setAppointments] = useState<AppointmentItem[]>([]);
  const [patients, setPatients] = useState<PatientSummary[]>([]);
  const [services, setServices] = useState<any[]>([]);
  const [statusFilter, setStatusFilter] = useState('');
  const [dateFilter, setDateFilter] = useState('');
  const [showCreate, setShowCreate] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const [form, setForm] = useState({
    branchId: '',
    patientId: '',
    dentalServiceId: '',
    serviceName: 'Consultation',
    appointmentDate: new Date().toISOString().slice(0, 10),
    startTime: '10:00',
    endTime: '10:30',
    notes: '',
  });

  const loadData = async () => {
    try {
      const params: Record<string, string> = {};
      if (selectedBranchId) params.branchId = selectedBranchId;
      if (statusFilter) params.status = statusFilter;
      if (dateFilter) params.date = dateFilter;

      const [apptRes, patRes, svcRes] = await Promise.all([
        api.get('/appointments', { params }),
        api.get('/patients', { params: selectedBranchId ? { branchId: selectedBranchId } : {} }),
        api.get('/services'),
      ]);
      setAppointments(apptRes.data.data || []);
      setPatients(patRes.data.data || []);
      setServices(svcRes.data.data || []);
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Unable to load appointments');
    }
  };

  useEffect(() => {
    loadData();
  }, [selectedBranchId, statusFilter, dateFilter]);

  useEffect(() => {
    if (!form.branchId && branches.length > 0) {
      setForm((p) => ({ ...p, branchId: selectedBranchId || branches[0].id }));
    }
  }, [branches, selectedBranchId]);

  const handleBook = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setSuccess('');
    try {
      await api.post('/appointments', {
        ...form,
        branchId: form.branchId || selectedBranchId || branches[0]?.id,
        dentalServiceId: form.dentalServiceId || null,
        startTime: form.startTime.length === 5 ? `${form.startTime}:00` : form.startTime,
        endTime: form.endTime.length === 5 ? `${form.endTime}:00` : form.endTime,
      });
      setShowCreate(false);
      setSuccess('Appointment booked successfully');
      await loadData();
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Unable to book appointment');
    }
  };

  const changeStatus = async (id: string, status: string) => {
    setError('');
    try {
      await api.patch(`/appointments/${id}/status`, { status });
      await loadData();
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Unable to update status');
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Appointments</h1>
          <p className="text-sm text-slate-500">Schedule visits with automatic backend double-booking prevention.</p>
        </div>
        <button
          onClick={() => setShowCreate(true)}
          className="inline-flex items-center gap-2 rounded-xl bg-teal-600 px-4 py-2.5 text-xs font-semibold text-white hover:bg-teal-700"
        >
          <CalendarPlus className="h-4 w-4" />
          Book Appointment
        </button>
      </div>

      {error && <div className="rounded-xl border border-rose-200 bg-rose-50 p-3.5 text-sm text-rose-800">{error}</div>}
      {success && <div className="rounded-xl border border-emerald-200 bg-emerald-50 p-3.5 text-sm text-emerald-800">{success}</div>}

      <div className="flex flex-wrap gap-3">
        <input
          type="date"
          value={dateFilter}
          onChange={(e) => setDateFilter(e.target.value)}
          className="rounded-xl border border-slate-300 bg-white px-3 py-2 text-xs font-medium"
        />
        <select
          value={statusFilter}
          onChange={(e) => setStatusFilter(e.target.value)}
          className="rounded-xl border border-slate-300 bg-white px-3 py-2 text-xs font-medium"
        >
          <option value="">All Statuses</option>
          <option value="PENDING">Pending</option>
          <option value="CONFIRMED">Confirmed</option>
          <option value="COMPLETED">Completed</option>
          <option value="CANCELLED">Cancelled</option>
          <option value="NO_SHOW">No Show</option>
        </select>
        {(dateFilter || statusFilter) && (
          <button
            onClick={() => { setDateFilter(''); setStatusFilter(''); }}
            className="rounded-xl border border-slate-200 bg-white px-3 py-2 text-xs font-semibold text-slate-600"
          >
            Reset Filters
          </button>
        )}
      </div>

      <div className="overflow-x-auto rounded-2xl border border-slate-200 bg-white">
        <table className="min-w-full divide-y divide-slate-200 text-left text-sm">
          <thead className="bg-slate-50 text-xs font-semibold uppercase tracking-wider text-slate-500">
            <tr>
              <th className="px-5 py-3">Date & Slot</th>
              <th className="px-5 py-3">Patient</th>
              <th className="px-5 py-3">Branch & Service</th>
              <th className="px-5 py-3">Status</th>
              <th className="px-5 py-3 text-right">Actions</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {appointments.length === 0 ? (
              <tr>
                <td colSpan={5} className="px-5 py-10 text-center text-xs text-slate-400">
                  No appointments match the current filter.
                </td>
              </tr>
            ) : (
              appointments.map((a) => (
                <tr key={a.id} className="hover:bg-slate-50/60">
                  <td className="px-5 py-3.5 text-xs">
                    <div className="font-bold text-slate-900">{a.appointmentDate}</div>
                    <div className="text-slate-500">{a.startTime.slice(0, 5)} – {a.endTime.slice(0, 5)}</div>
                  </td>
                  <td className="px-5 py-3.5 text-xs">
                    <div className="font-bold text-slate-900">{a.patientName}</div>
                    <div className="text-slate-500">{a.patientPhone}</div>
                  </td>
                  <td className="px-5 py-3.5 text-xs">
                    <div className="font-semibold text-slate-800">{a.serviceName || 'Dental Visit'}</div>
                    <div className="text-slate-500">{a.branchName}</div>
                  </td>
                  <td className="px-5 py-3.5">
                    <span className="rounded-full bg-slate-100 px-2.5 py-1 text-[11px] font-semibold text-slate-700">
                      {a.status}
                    </span>
                  </td>
                  <td className="px-5 py-3.5 text-right">
                    <div className="inline-flex flex-wrap justify-end gap-1.5">
                      {a.status === 'PENDING' && (
                        <button
                          onClick={() => changeStatus(a.id, 'CONFIRMED')}
                          className="rounded-lg bg-sky-50 px-2.5 py-1 text-[11px] font-semibold text-sky-700 hover:bg-sky-100"
                        >
                          Confirm
                        </button>
                      )}
                      {(a.status === 'PENDING' || a.status === 'CONFIRMED') && (
                        <>
                          <button
                            onClick={() => changeStatus(a.id, 'COMPLETED')}
                            className="rounded-lg bg-emerald-50 px-2.5 py-1 text-[11px] font-semibold text-emerald-700 hover:bg-emerald-100"
                          >
                            Complete
                          </button>
                          <button
                            onClick={() => changeStatus(a.id, 'NO_SHOW')}
                            className="rounded-lg bg-amber-50 px-2.5 py-1 text-[11px] font-semibold text-amber-800 hover:bg-amber-100"
                          >
                            No Show
                          </button>
                          <button
                            onClick={() => changeStatus(a.id, 'CANCELLED')}
                            className="rounded-lg bg-rose-50 px-2.5 py-1 text-[11px] font-semibold text-rose-700 hover:bg-rose-100"
                          >
                            Cancel
                          </button>
                        </>
                      )}
                    </div>
                  </td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>

      {showCreate && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4">
          <form onSubmit={handleBook} className="w-full max-w-lg rounded-2xl bg-white p-6 shadow-xl space-y-4">
            <h2 className="text-lg font-bold text-slate-900">Book Dental Appointment</h2>
            <select
              required
              value={form.branchId}
              onChange={(e) => setForm({ ...form, branchId: e.target.value })}
              className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
            >
              {branches.map((b) => (
                <option key={b.id} value={b.id}>{b.name}</option>
              ))}
            </select>
            <select
              required
              value={form.patientId}
              onChange={(e) => setForm({ ...form, patientId: e.target.value })}
              className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
            >
              <option value="">Select Patient *</option>
              {patients.map((p) => (
                <option key={p.id} value={p.id}>{p.fullName} ({p.phone})</option>
              ))}
            </select>
            <select
              value={form.dentalServiceId}
              onChange={(e) => {
                const svc = services.find((s) => s.id === e.target.value);
                setForm({
                  ...form,
                  dentalServiceId: e.target.value,
                  serviceName: svc ? svc.name : form.serviceName,
                });
              }}
              className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
            >
              <option value="">Select Dental Service</option>
              {services.map((s) => (
                <option key={s.id} value={s.id}>{s.name} (₹{s.defaultPrice})</option>
              ))}
            </select>
            <div className="grid grid-cols-3 gap-3">
              <div>
                <label className="text-[11px] font-semibold text-slate-500">Date</label>
                <input
                  required
                  type="date"
                  value={form.appointmentDate}
                  onChange={(e) => setForm({ ...form, appointmentDate: e.target.value })}
                  className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-xs"
                />
              </div>
              <div>
                <label className="text-[11px] font-semibold text-slate-500">Start</label>
                <input
                  required
                  type="time"
                  value={form.startTime}
                  onChange={(e) => setForm({ ...form, startTime: e.target.value })}
                  className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-xs"
                />
              </div>
              <div>
                <label className="text-[11px] font-semibold text-slate-500">End</label>
                <input
                  required
                  type="time"
                  value={form.endTime}
                  onChange={(e) => setForm({ ...form, endTime: e.target.value })}
                  className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-xs"
                />
              </div>
            </div>
            <textarea
              rows={2}
              placeholder="Appointment notes"
              value={form.notes}
              onChange={(e) => setForm({ ...form, notes: e.target.value })}
              className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
            />
            <div className="flex justify-end gap-3">
              <button
                type="button"
                onClick={() => setShowCreate(false)}
                className="rounded-xl border border-slate-300 px-4 py-2 text-xs font-semibold text-slate-700"
              >
                Cancel
              </button>
              <button
                type="submit"
                className="rounded-xl bg-teal-600 px-5 py-2 text-xs font-semibold text-white hover:bg-teal-700"
              >
                Confirm Booking
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
}
