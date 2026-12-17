import { useEffect, useState } from 'react';
import { Bell, CheckCircle2 } from 'lucide-react';
import { api } from '../lib/api';
import { useAuth } from '../context/AuthContext';
import { PatientSummary } from '../types';

export function FollowUpsPage() {
  const { selectedBranchId, branches, user } = useAuth();
  const [followUps, setFollowUps] = useState<any[]>([]);
  const [patients, setPatients] = useState<PatientSummary[]>([]);
  const [statusFilter, setStatusFilter] = useState('');
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const [form, setForm] = useState({
    branchId: '',
    patientId: '',
    followUpDate: new Date(Date.now() + 7 * 86400000).toISOString().slice(0, 10),
    instructions: '',
  });

  const loadAll = async () => {
    try {
      const params: Record<string, string> = {};
      if (selectedBranchId) params.branchId = selectedBranchId;
      if (statusFilter) params.status = statusFilter;

      const [fuRes, patRes] = await Promise.all([
        api.get('/follow-ups', { params }),
        api.get('/patients', { params: selectedBranchId ? { branchId: selectedBranchId } : {} }),
      ]);
      setFollowUps(fuRes.data.data || []);
      setPatients(patRes.data.data || []);
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Unable to load follow-ups');
    }
  };

  useEffect(() => {
    loadAll();
  }, [selectedBranchId, statusFilter]);

  useEffect(() => {
    if (!form.branchId && branches.length > 0) {
      setForm((p) => ({ ...p, branchId: selectedBranchId || branches[0].id }));
    }
  }, [branches, selectedBranchId]);

  const handleCreate = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setSuccess('');
    try {
      await api.post('/follow-ups', {
        ...form,
        branchId: form.branchId || selectedBranchId || branches[0]?.id,
      });
      setSuccess('Follow-up scheduled');
      setForm((p) => ({ ...p, instructions: '' }));
      await loadAll();
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Unable to schedule follow-up');
    }
  };

  const markCompleted = async (id: string) => {
    try {
      await api.patch(`/follow-ups/${id}/status`, null, { params: { status: 'COMPLETED' } });
      await loadAll();
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Unable to update follow-up');
    }
  };

  const sendReminder = async (id: string) => {
    setError('');
    setSuccess('');
    try {
      await api.post(`/follow-ups/${id}/remind`);
      setSuccess('Reminder notification sent to patient mobile app');
      await loadAll();
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Unable to send reminder');
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Follow-Up Management</h1>
          <p className="text-sm text-slate-500">Track upcoming post-treatment reviews and send patient app reminders.</p>
        </div>
        <select
          value={statusFilter}
          onChange={(e) => setStatusFilter(e.target.value)}
          className="rounded-xl border border-slate-300 bg-white px-3 py-2 text-xs font-semibold"
        >
          <option value="">All Follow-Ups</option>
          <option value="UPCOMING">Upcoming</option>
          <option value="COMPLETED">Completed</option>
        </select>
      </div>

      {error && <div className="rounded-xl border border-rose-200 bg-rose-50 p-3 text-sm text-rose-800">{error}</div>}
      {success && <div className="rounded-xl border border-emerald-200 bg-emerald-50 p-3 text-sm text-emerald-800">{success}</div>}

      <div className="grid gap-6 lg:grid-cols-12">
        <div className="space-y-3 lg:col-span-7">
          {followUps.length === 0 ? (
            <div className="rounded-2xl border border-slate-200 bg-white p-8 text-center text-xs text-slate-400">
              No follow-ups found.
            </div>
          ) : (
            followUps.map((f) => (
              <div key={f.id} className="rounded-2xl border border-slate-200 bg-white p-5 flex items-start justify-between gap-4">
                <div>
                  <div className="flex items-center gap-2">
                    <span className="font-bold text-slate-900">{f.patientName}</span>
                    <span className="rounded-full bg-slate-100 px-2.5 py-0.5 text-[11px] font-semibold text-slate-700">
                      {f.status}
                    </span>
                  </div>
                  <div className="mt-1 text-xs text-slate-500">
                    Due: <strong>{f.followUpDate}</strong> • {f.branchName} • {f.patientPhone}
                  </div>
                  <p className="mt-2 text-xs text-slate-700">{f.instructions}</p>
                </div>
                {user?.role === 'DOCTOR' && f.status === 'UPCOMING' && (
                  <div className="flex flex-col gap-1.5 shrink-0">
                    <button
                      onClick={() => sendReminder(f.id)}
                      className="inline-flex items-center gap-1 rounded-lg bg-sky-50 px-3 py-1.5 text-[11px] font-semibold text-sky-700 hover:bg-sky-100"
                    >
                      <Bell className="h-3 w-3" /> {f.reminderSent ? 'Resend' : 'Remind'}
                    </button>
                    <button
                      onClick={() => markCompleted(f.id)}
                      className="inline-flex items-center gap-1 rounded-lg bg-emerald-50 px-3 py-1.5 text-[11px] font-semibold text-emerald-700 hover:bg-emerald-100"
                    >
                      <CheckCircle2 className="h-3 w-3" /> Complete
                    </button>
                  </div>
                )}
              </div>
            ))
          )}
        </div>

        {user?.role === 'DOCTOR' && (
          <form onSubmit={handleCreate} className="rounded-2xl border border-slate-200 bg-white p-6 space-y-4 lg:col-span-5 h-fit">
            <h2 className="text-base font-bold text-slate-900">Schedule Follow-Up</h2>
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
                <option key={p.id} value={p.id}>{p.fullName}</option>
              ))}
            </select>
            <input
              required
              type="date"
              value={form.followUpDate}
              onChange={(e) => setForm({ ...form, followUpDate: e.target.value })}
              className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
            />
            <textarea
              required
              rows={3}
              placeholder="Follow-up instructions (e.g., Check crown fit & bite alignment)"
              value={form.instructions}
              onChange={(e) => setForm({ ...form, instructions: e.target.value })}
              className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
            />
            <button type="submit" className="w-full rounded-xl bg-teal-600 py-2.5 text-xs font-semibold text-white">
              Schedule Follow-Up
            </button>
          </form>
        )}
      </div>
    </div>
  );
}
