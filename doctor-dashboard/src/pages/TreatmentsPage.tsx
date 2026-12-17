import { useEffect, useState } from 'react';
import { api } from '../lib/api';
import { useAuth } from '../context/AuthContext';
import { PatientSummary } from '../types';

export function TreatmentsPage() {
  const { selectedBranchId, branches } = useAuth();
  const [catalog, setCatalog] = useState<any[]>([]);
  const [records, setRecords] = useState<any[]>([]);
  const [patients, setPatients] = useState<PatientSummary[]>([]);
  const [tab, setTab] = useState<'records' | 'catalog'>('records');
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const [recForm, setRecForm] = useState({
    branchId: '',
    patientId: '',
    treatmentId: '',
    treatmentName: '',
    treatmentCategory: 'General',
    toothNumbers: '',
    treatmentCost: '1500',
    treatmentDate: new Date().toISOString().slice(0, 10),
    status: 'PLANNED',
    doctorNotes: '',
    sharedWithPatient: true,
  });

  const [catForm, setCatForm] = useState({
    name: '',
    category: 'Restorative',
    description: '',
    defaultCost: '2000',
  });

  const loadAll = async () => {
    try {
      const params = selectedBranchId ? { branchId: selectedBranchId } : {};
      const [catRes, recRes, patRes] = await Promise.all([
        api.get('/treatments/catalog'),
        api.get('/treatments/records', { params }),
        api.get('/patients', { params }),
      ]);
      const catList = catRes.data.data || [];
      setCatalog(catList);
      setRecords(recRes.data.data || []);
      setPatients(patRes.data.data || []);
      if (catList.length > 0 && !recForm.treatmentName) {
        setRecForm((p) => ({
          ...p,
          treatmentId: catList[0].id,
          treatmentName: catList[0].name,
          treatmentCategory: catList[0].category,
          treatmentCost: String(catList[0].defaultCost),
        }));
      }
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Unable to load treatments');
    }
  };

  useEffect(() => {
    loadAll();
  }, [selectedBranchId]);

  useEffect(() => {
    if (!recForm.branchId && branches.length > 0) {
      setRecForm((p) => ({ ...p, branchId: selectedBranchId || branches[0].id }));
    }
  }, [branches, selectedBranchId]);

  const addRecord = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setSuccess('');
    try {
      await api.post('/treatments/records', {
        ...recForm,
        branchId: recForm.branchId || selectedBranchId || branches[0]?.id,
        treatmentId: recForm.treatmentId || null,
        treatmentCost: Number(recForm.treatmentCost),
      });
      setSuccess('Treatment record added');
      await loadAll();
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Failed saving treatment record');
    }
  };

  const addCustomCatalog = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setSuccess('');
    try {
      await api.post('/treatments/catalog', {
        ...catForm,
        defaultCost: Number(catForm.defaultCost),
      });
      setSuccess('Custom treatment added to catalog');
      setCatForm({ name: '', category: 'Restorative', description: '', defaultCost: '2000' });
      await loadAll();
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Failed adding custom treatment');
    }
  };

  const updateStatus = async (id: string, status: string) => {
    try {
      await api.patch(`/treatments/records/${id}/status`, null, { params: { status } });
      await loadAll();
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Failed updating status');
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Dental Treatments</h1>
          <p className="text-sm text-slate-500">Manage patient procedures and custom clinic treatment templates.</p>
        </div>
        <div className="inline-flex rounded-xl border border-slate-200 bg-white p-1">
          <button
            onClick={() => setTab('records')}
            className={`rounded-lg px-4 py-1.5 text-xs font-semibold ${tab === 'records' ? 'bg-teal-600 text-white' : 'text-slate-600'}`}
          >
            Patient Treatments ({records.length})
          </button>
          <button
            onClick={() => setTab('catalog')}
            className={`rounded-lg px-4 py-1.5 text-xs font-semibold ${tab === 'catalog' ? 'bg-teal-600 text-white' : 'text-slate-600'}`}
          >
            Treatment Catalog ({catalog.length})
          </button>
        </div>
      </div>

      {error && <div className="rounded-xl border border-rose-200 bg-rose-50 p-3 text-sm text-rose-800">{error}</div>}
      {success && <div className="rounded-xl border border-emerald-200 bg-emerald-50 p-3 text-sm text-emerald-800">{success}</div>}

      {tab === 'records' ? (
        <div className="grid gap-6 lg:grid-cols-12">
          <div className="space-y-3 lg:col-span-7">
            {records.length === 0 ? (
              <div className="rounded-2xl border border-slate-200 bg-white p-8 text-center text-xs text-slate-400">
                No treatment records yet.
              </div>
            ) : (
              records.map((r) => (
                <div key={r.id} className="rounded-2xl border border-slate-200 bg-white p-5">
                  <div className="flex items-start justify-between">
                    <div>
                      <h3 className="font-bold text-slate-900">{r.treatmentName}</h3>
                      <p className="text-xs text-slate-500">
                        {r.patientName} • {r.branchName} • {r.treatmentDate} {r.toothNumbers ? `• Teeth: ${r.toothNumbers}` : ''}
                      </p>
                      {r.doctorNotes && <p className="mt-2 text-xs text-slate-600">{r.doctorNotes}</p>}
                    </div>
                    <div className="text-right">
                      <div className="text-sm font-bold text-slate-900">₹{r.treatmentCost}</div>
                      <select
                        value={r.status}
                        onChange={(e) => updateStatus(r.id, e.target.value)}
                        className="mt-1 rounded-lg border border-slate-200 bg-slate-50 px-2 py-1 text-[11px] font-semibold"
                      >
                        <option value="PLANNED">Planned</option>
                        <option value="IN_PROGRESS">In Progress</option>
                        <option value="COMPLETED">Completed</option>
                        <option value="CANCELLED">Cancelled</option>
                      </select>
                    </div>
                  </div>
                </div>
              ))
            )}
          </div>

          <form onSubmit={addRecord} className="rounded-2xl border border-slate-200 bg-white p-5 space-y-3 lg:col-span-5 h-fit">
            <h2 className="text-base font-bold text-slate-900">Record Patient Treatment</h2>
            <select
              required
              value={recForm.branchId}
              onChange={(e) => setRecForm({ ...recForm, branchId: e.target.value })}
              className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
            >
              {branches.map((b) => (
                <option key={b.id} value={b.id}>{b.name}</option>
              ))}
            </select>
            <select
              required
              value={recForm.patientId}
              onChange={(e) => setRecForm({ ...recForm, patientId: e.target.value })}
              className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
            >
              <option value="">Select Patient *</option>
              {patients.map((p) => (
                <option key={p.id} value={p.id}>{p.fullName} ({p.phone})</option>
              ))}
            </select>
            <select
              value={recForm.treatmentId}
              onChange={(e) => {
                const item = catalog.find((c) => c.id === e.target.value);
                if (item) {
                  setRecForm({
                    ...recForm,
                    treatmentId: item.id,
                    treatmentName: item.name,
                    treatmentCategory: item.category,
                    treatmentCost: String(item.defaultCost),
                  });
                }
              }}
              className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
            >
              {catalog.map((c) => (
                <option key={c.id} value={c.id}>{c.name} ({c.category})</option>
              ))}
            </select>
            <div className="grid grid-cols-2 gap-3">
              <input
                type="text"
                placeholder="Tooth Numbers (#16)"
                value={recForm.toothNumbers}
                onChange={(e) => setRecForm({ ...recForm, toothNumbers: e.target.value })}
                className="rounded-xl border border-slate-300 px-3 py-2 text-sm"
              />
              <input
                required
                type="number"
                placeholder="Cost (INR)"
                value={recForm.treatmentCost}
                onChange={(e) => setRecForm({ ...recForm, treatmentCost: e.target.value })}
                className="rounded-xl border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <input
              type="date"
              value={recForm.treatmentDate}
              onChange={(e) => setRecForm({ ...recForm, treatmentDate: e.target.value })}
              className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
            />
            <textarea
              rows={2}
              placeholder="Doctor Notes"
              value={recForm.doctorNotes}
              onChange={(e) => setRecForm({ ...recForm, doctorNotes: e.target.value })}
              className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
            />
            <label className="flex items-center gap-2 text-xs text-slate-700">
              <input
                type="checkbox"
                checked={recForm.sharedWithPatient}
                onChange={(e) => setRecForm({ ...recForm, sharedWithPatient: e.target.checked })}
              />
              Share summary with patient in mobile app
            </label>
            <button type="submit" className="w-full rounded-xl bg-teal-600 py-2.5 text-xs font-semibold text-white">
              Save Treatment Record
            </button>
          </form>
        </div>
      ) : (
        <div className="grid gap-6 lg:grid-cols-12">
          <div className="grid gap-3 sm:grid-cols-2 lg:col-span-7 h-fit">
            {catalog.map((c) => (
              <div key={c.id} className="rounded-2xl border border-slate-200 bg-white p-4">
                <div className="flex items-center justify-between">
                  <div className="font-bold text-slate-900">{c.name}</div>
                  {c.custom && <span className="rounded bg-teal-50 px-2 py-0.5 text-[10px] font-bold text-teal-700">Custom</span>}
                </div>
                <div className="mt-1 text-xs text-slate-500">{c.category} • Default ₹{c.defaultCost}</div>
              </div>
            ))}
          </div>

          <form onSubmit={addCustomCatalog} className="rounded-2xl border border-slate-200 bg-white p-5 space-y-3 lg:col-span-5 h-fit">
            <h2 className="text-base font-bold text-slate-900">Add Custom Treatment</h2>
            <input
              required
              type="text"
              placeholder="Treatment Name (e.g., Zirconia Crown)"
              value={catForm.name}
              onChange={(e) => setCatForm({ ...catForm, name: e.target.value })}
              className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
            />
            <input
              required
              type="text"
              placeholder="Category (e.g., Prosthodontics)"
              value={catForm.category}
              onChange={(e) => setCatForm({ ...catForm, category: e.target.value })}
              className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
            />
            <input
              required
              type="number"
              placeholder="Default Cost (INR)"
              value={catForm.defaultCost}
              onChange={(e) => setCatForm({ ...catForm, defaultCost: e.target.value })}
              className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
            />
            <button type="submit" className="w-full rounded-xl bg-teal-600 py-2.5 text-xs font-semibold text-white">
              Add Custom Treatment
            </button>
          </form>
        </div>
      )}
    </div>
  );
}
