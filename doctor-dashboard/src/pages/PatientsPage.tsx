import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Search, Smartphone, UserPlus } from 'lucide-react';
import { api } from '../lib/api';
import { useAuth } from '../context/AuthContext';
import { PatientSummary } from '../types';

export function PatientsPage() {
  const { selectedBranchId, branches } = useAuth();
  const [patients, setPatients] = useState<PatientSummary[]>([]);
  const [search, setSearch] = useState('');
  const [showModal, setShowModal] = useState(false);
  const [error, setError] = useState('');
  const [form, setForm] = useState({
    primaryBranchId: '',
    fullName: '',
    phone: '',
    email: '',
    dateOfBirth: '',
    age: '',
    gender: 'MALE',
    bloodGroup: '',
    address: '',
  });

  const loadPatients = async () => {
    try {
      const params: Record<string, string> = {};
      if (selectedBranchId) params.branchId = selectedBranchId;
      if (search.trim()) params.search = search.trim();
      const res = await api.get('/patients', { params });
      setPatients(res.data.data || []);
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Unable to load patients');
    }
  };

  useEffect(() => {
    loadPatients();
  }, [selectedBranchId]);

  useEffect(() => {
    if (!form.primaryBranchId && branches.length > 0) {
      setForm((prev) => ({ ...prev, primaryBranchId: selectedBranchId || branches[0].id }));
    }
  }, [branches, selectedBranchId]);

  const handleCreate = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    try {
      await api.post('/patients', {
        ...form,
        primaryBranchId: form.primaryBranchId || selectedBranchId || branches[0]?.id,
        age: form.age ? Number(form.age) : null,
        dateOfBirth: form.dateOfBirth || null,
      });
      setShowModal(false);
      setForm({
        primaryBranchId: selectedBranchId || branches[0]?.id || '',
        fullName: '', phone: '', email: '', dateOfBirth: '', age: '', gender: 'MALE', bloodGroup: '', address: '',
      });
      await loadPatients();
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Unable to register patient');
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Patients Directory</h1>
          <p className="text-sm text-slate-500">Search patient records, dental history, prescriptions, and X-rays.</p>
        </div>
        <button
          onClick={() => setShowModal(true)}
          className="inline-flex items-center gap-2 rounded-xl bg-teal-600 px-4 py-2.5 text-xs font-semibold text-white hover:bg-teal-700"
        >
          <UserPlus className="h-4 w-4" />
          Add Patient
        </button>
      </div>

      {error && <div className="rounded-xl border border-rose-200 bg-rose-50 p-3 text-sm text-rose-800">{error}</div>}

      <div className="flex gap-2">
        <div className="relative flex-1 max-w-md">
          <Search className="absolute left-3.5 top-2.5 h-4 w-4 text-slate-400" />
          <input
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            onKeyDown={(e) => e.key === 'Enter' && loadPatients()}
            placeholder="Search by name, phone, or PT code..."
            className="w-full rounded-xl border border-slate-300 bg-white pl-10 pr-4 py-2 text-sm focus:border-teal-600 focus:outline-none"
          />
        </div>
        <button
          onClick={loadPatients}
          className="rounded-xl border border-slate-300 bg-white px-4 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-50"
        >
          Search
        </button>
      </div>

      <div className="overflow-hidden rounded-2xl border border-slate-200 bg-white">
        <table className="min-w-full divide-y divide-slate-200 text-left text-sm">
          <thead className="bg-slate-50 text-xs font-semibold uppercase tracking-wider text-slate-500">
            <tr>
              <th className="px-5 py-3">Patient</th>
              <th className="px-5 py-3">Contact</th>
              <th className="px-5 py-3">Branch</th>
              <th className="px-5 py-3">Demographics</th>
              <th className="px-5 py-3">App Link</th>
              <th className="px-5 py-3 text-right">Profile</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {patients.length === 0 ? (
              <tr>
                <td colSpan={6} className="px-5 py-10 text-center text-xs text-slate-400">
                  No patients found for this selection.
                </td>
              </tr>
            ) : (
              patients.map((p) => (
                <tr key={p.id} className="hover:bg-slate-50/70">
                  <td className="px-5 py-3.5">
                    <div className="font-bold text-slate-900">{p.fullName}</div>
                    <div className="text-xs text-slate-500">{p.patientCode}</div>
                  </td>
                  <td className="px-5 py-3.5 text-xs text-slate-700">
                    <div>{p.phone}</div>
                    <div className="text-slate-400">{p.email || '-'}</div>
                  </td>
                  <td className="px-5 py-3.5 text-xs text-slate-600">{p.primaryBranchName || 'Main'}</td>
                  <td className="px-5 py-3.5 text-xs text-slate-600">
                    {p.age ? `${p.age} yrs` : '-'} • {p.gender || '-'}
                  </td>
                  <td className="px-5 py-3.5">
                    {p.linkedToMobileApp ? (
                      <span className="inline-flex items-center gap-1 rounded-full bg-emerald-50 px-2.5 py-0.5 text-[11px] font-semibold text-emerald-700">
                        <Smartphone className="h-3 w-3" /> Connected
                      </span>
                    ) : (
                      <span className="text-[11px] text-slate-400">Not linked</span>
                    )}
                  </td>
                  <td className="px-5 py-3.5 text-right">
                    <Link
                      to={`/dashboard/patients/${p.id}`}
                      className="rounded-lg bg-teal-50 px-3 py-1.5 text-xs font-semibold text-teal-700 hover:bg-teal-100"
                    >
                      Open Profile →
                    </Link>
                  </td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>

      {showModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4">
          <form onSubmit={handleCreate} className="w-full max-w-lg rounded-2xl bg-white p-6 shadow-xl space-y-4">
            <h2 className="text-lg font-bold text-slate-900">Register New Patient</h2>
            <select
              value={form.primaryBranchId}
              onChange={(e) => setForm({ ...form, primaryBranchId: e.target.value })}
              className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
            >
              {branches.map((b) => (
                <option key={b.id} value={b.id}>{b.name}</option>
              ))}
            </select>
            <div className="grid grid-cols-2 gap-3">
              <input
                required
                type="text"
                placeholder="Patient Full Name"
                value={form.fullName}
                onChange={(e) => setForm({ ...form, fullName: e.target.value })}
                className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
              />
              <input
                required
                type="text"
                placeholder="Mobile Number"
                value={form.phone}
                onChange={(e) => setForm({ ...form, phone: e.target.value })}
                className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
              />
            </div>
            <div className="grid grid-cols-3 gap-3">
              <input
                type="number"
                placeholder="Age"
                value={form.age}
                onChange={(e) => setForm({ ...form, age: e.target.value })}
                className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
              />
              <select
                value={form.gender}
                onChange={(e) => setForm({ ...form, gender: e.target.value })}
                className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
              >
                <option value="MALE">Male</option>
                <option value="FEMALE">Female</option>
                <option value="OTHER">Other</option>
              </select>
              <input
                type="text"
                placeholder="Blood Group"
                value={form.bloodGroup}
                onChange={(e) => setForm({ ...form, bloodGroup: e.target.value })}
                className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
              />
            </div>
            <input
              type="email"
              placeholder="Email (optional)"
              value={form.email}
              onChange={(e) => setForm({ ...form, email: e.target.value })}
              className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
            />
            <input
              type="text"
              placeholder="Address"
              value={form.address}
              onChange={(e) => setForm({ ...form, address: e.target.value })}
              className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
            />
            <div className="flex justify-end gap-3 pt-2">
              <button
                type="button"
                onClick={() => setShowModal(false)}
                className="rounded-xl border border-slate-300 px-4 py-2 text-xs font-semibold text-slate-700"
              >
                Cancel
              </button>
              <button
                type="submit"
                className="rounded-xl bg-teal-600 px-5 py-2 text-xs font-semibold text-white hover:bg-teal-700"
              >
                Register Patient
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
}
