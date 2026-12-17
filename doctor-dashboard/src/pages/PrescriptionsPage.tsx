import { useEffect, useState } from 'react';
import { Download, Plus, Trash2 } from 'lucide-react';
import { api, downloadAuthenticatedFile } from '../lib/api';
import { useAuth } from '../context/AuthContext';
import { PatientSummary } from '../types';

export function PrescriptionsPage() {
  const { selectedBranchId, branches, user } = useAuth();
  const [prescriptions, setPrescriptions] = useState<any[]>([]);
  const [patients, setPatients] = useState<PatientSummary[]>([]);
  const [medicines, setMedicines] = useState<any[]>([]);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const [form, setForm] = useState({
    branchId: '',
    patientId: '',
    diagnosis: '',
    additionalNotes: '',
    items: [
      { medicineName: 'Amoxicillin 500mg', dosage: '500 mg', frequency: '1-0-1 (Twice daily)', duration: '5 days', instructions: 'After meals' },
    ],
  });

  const loadAll = async () => {
    try {
      const params = selectedBranchId ? { branchId: selectedBranchId } : {};
      const [rxRes, patRes, medRes] = await Promise.all([
        api.get('/prescriptions', { params }),
        api.get('/patients', { params }),
        api.get('/medicines'),
      ]);
      setPrescriptions(rxRes.data.data || []);
      setPatients(patRes.data.data || []);
      setMedicines(medRes.data.data || []);
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Unable to load prescriptions');
    }
  };

  useEffect(() => {
    loadAll();
  }, [selectedBranchId]);

  useEffect(() => {
    if (!form.branchId && branches.length > 0) {
      setForm((p) => ({ ...p, branchId: selectedBranchId || branches[0].id }));
    }
  }, [branches, selectedBranchId]);

  const addItem = () => {
    setForm((p) => ({
      ...p,
      items: [...p.items, { medicineName: '', dosage: '', frequency: '1-0-1', duration: '5 days', instructions: 'After food' }],
    }));
  };

  const updateItem = (idx: number, field: string, value: string) => {
    setForm((p) => ({
      ...p,
      items: p.items.map((it, i) => (i === idx ? { ...it, [field]: value } : it)),
    }));
  };

  const applyMedicinePreset = (idx: number, medId: string) => {
    const med = medicines.find((m) => m.id === medId);
    if (!med) return;
    setForm((p) => ({
      ...p,
      items: p.items.map((it, i) =>
        i === idx
          ? {
              medicineName: med.name,
              dosage: med.defaultDosage || '',
              frequency: med.defaultFrequency || '',
              duration: med.defaultDuration || '',
              instructions: med.instructions || '',
            }
          : it
      ),
    }));
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setSuccess('');
    try {
      await api.post('/prescriptions', {
        ...form,
        branchId: form.branchId || selectedBranchId || branches[0]?.id,
      });
      setSuccess('Digital prescription created and shared with patient');
      setForm((p) => ({ ...p, diagnosis: '', additionalNotes: '' }));
      await loadAll();
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Failed creating prescription');
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">Digital Prescriptions</h1>
        <p className="text-sm text-slate-500">Write digital dental prescriptions and download print-ready PDFs.</p>
      </div>

      {error && <div className="rounded-xl border border-rose-200 bg-rose-50 p-3 text-sm text-rose-800">{error}</div>}
      {success && <div className="rounded-xl border border-emerald-200 bg-emerald-50 p-3 text-sm text-emerald-800">{success}</div>}

      <div className="grid gap-6 lg:grid-cols-12">
        <div className="space-y-3 lg:col-span-6">
          {prescriptions.length === 0 ? (
            <div className="rounded-2xl border border-slate-200 bg-white p-8 text-center text-xs text-slate-400">
              No prescriptions issued yet.
            </div>
          ) : (
            prescriptions.map((rx) => (
              <div key={rx.id} className="rounded-2xl border border-slate-200 bg-white p-5">
                <div className="flex items-start justify-between">
                  <div>
                    <div className="font-bold text-slate-900">{rx.prescriptionNumber} • {rx.patientName}</div>
                    <div className="text-xs text-slate-500">{rx.prescriptionDate} • {rx.branchName} • Dr. {rx.doctorName}</div>
                    {rx.diagnosis && <div className="mt-1 text-xs font-medium text-teal-800">Dx: {rx.diagnosis}</div>}
                  </div>
                  <button
                    onClick={() => downloadAuthenticatedFile(`/prescriptions/${rx.id}/pdf`, `${rx.prescriptionNumber}.pdf`)}
                    className="inline-flex items-center gap-1.5 rounded-xl border border-slate-300 px-3 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-50"
                  >
                    <Download className="h-3.5 w-3.5" /> PDF
                  </button>
                </div>
                <ul className="mt-3 space-y-1 border-t border-slate-100 pt-2.5 text-xs text-slate-700">
                  {rx.items.map((it: any) => (
                    <li key={it.id}>
                      <strong>{it.medicineName}</strong> ({it.dosage}) — {it.frequency} for {it.duration}
                    </li>
                  ))}
                </ul>
              </div>
            ))
          )}
        </div>

        {user?.role === 'DOCTOR' && (
          <form onSubmit={handleSubmit} className="rounded-2xl border border-slate-200 bg-white p-6 space-y-4 lg:col-span-6 h-fit">
            <h2 className="text-base font-bold text-slate-900">Create Digital Prescription</h2>
            <div className="grid grid-cols-2 gap-3">
              <select
                required
                value={form.branchId}
                onChange={(e) => setForm({ ...form, branchId: e.target.value })}
                className="rounded-xl border border-slate-300 px-3 py-2 text-sm"
              >
                {branches.map((b) => (
                  <option key={b.id} value={b.id}>{b.name}</option>
                ))}
              </select>
              <select
                required
                value={form.patientId}
                onChange={(e) => setForm({ ...form, patientId: e.target.value })}
                className="rounded-xl border border-slate-300 px-3 py-2 text-sm"
              >
                <option value="">Select Patient *</option>
                {patients.map((p) => (
                  <option key={p.id} value={p.id}>{p.fullName}</option>
                ))}
              </select>
            </div>
            <input
              type="text"
              placeholder="Clinical Diagnosis"
              value={form.diagnosis}
              onChange={(e) => setForm({ ...form, diagnosis: e.target.value })}
              className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
            />

            <div className="space-y-3">
              <div className="flex items-center justify-between">
                <span className="text-xs font-bold text-slate-700">Medicines</span>
                <button
                  type="button"
                  onClick={addItem}
                  className="inline-flex items-center gap-1 text-xs font-semibold text-teal-700"
                >
                  <Plus className="h-3.5 w-3.5" /> Add Medicine
                </button>
              </div>
              {form.items.map((item, idx) => (
                <div key={idx} className="rounded-xl border border-slate-200 bg-slate-50 p-3 space-y-2">
                  <div className="flex items-center gap-2">
                    <select
                      onChange={(e) => applyMedicinePreset(idx, e.target.value)}
                      className="flex-1 rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-xs"
                    >
                      <option value="">Quick-fill from Dental Medicine Catalog...</option>
                      {medicines.map((m) => (
                        <option key={m.id} value={m.id}>{m.name}</option>
                      ))}
                    </select>
                    {form.items.length > 1 && (
                      <button
                        type="button"
                        onClick={() => setForm((p) => ({ ...p, items: p.items.filter((_, i) => i !== idx) }))}
                        className="text-rose-600 p-1"
                      >
                        <Trash2 className="h-3.5 w-3.5" />
                      </button>
                    )}
                  </div>
                  <div className="grid grid-cols-2 gap-2">
                    <input
                      required
                      type="text"
                      placeholder="Medicine Name"
                      value={item.medicineName}
                      onChange={(e) => updateItem(idx, 'medicineName', e.target.value)}
                      className="rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-xs"
                    />
                    <input
                      required
                      type="text"
                      placeholder="Dosage (500 mg)"
                      value={item.dosage}
                      onChange={(e) => updateItem(idx, 'dosage', e.target.value)}
                      className="rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-xs"
                    />
                    <input
                      required
                      type="text"
                      placeholder="Frequency (1-0-1)"
                      value={item.frequency}
                      onChange={(e) => updateItem(idx, 'frequency', e.target.value)}
                      className="rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-xs"
                    />
                    <input
                      required
                      type="text"
                      placeholder="Duration (5 days)"
                      value={item.duration}
                      onChange={(e) => updateItem(idx, 'duration', e.target.value)}
                      className="rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-xs"
                    />
                  </div>
                  <input
                    type="text"
                    placeholder="Instructions (Take after food)"
                    value={item.instructions}
                    onChange={(e) => updateItem(idx, 'instructions', e.target.value)}
                    className="w-full rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-xs"
                  />
                </div>
              ))}
            </div>

            <textarea
              rows={2}
              placeholder="Additional Doctor Notes"
              value={form.additionalNotes}
              onChange={(e) => setForm({ ...form, additionalNotes: e.target.value })}
              className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
            />
            <button type="submit" className="w-full rounded-xl bg-teal-600 py-3 text-xs font-semibold text-white hover:bg-teal-700">
              Issue Prescription
            </button>
          </form>
        )}
      </div>
    </div>
  );
}
