import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, Download, MessageSquare } from 'lucide-react';
import { api, downloadAuthenticatedFile } from '../lib/api';
import { useAuth } from '../context/AuthContext';

export function PatientProfilePage() {
  const { patientId } = useParams();
  const { branches, user } = useAuth();
  const [profile, setProfile] = useState<any>(null);
  const [treatments, setTreatments] = useState<any[]>([]);
  const [prescriptions, setPrescriptions] = useState<any[]>([]);
  const [tab, setTab] = useState<'medical' | 'dental' | 'treatments' | 'prescriptions'>('dental');
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const [medForm, setMedForm] = useState({
    allergies: '',
    currentMedications: '',
    medicalConditions: '',
    bloodPressure: '',
    diabetes: false,
    heartDisease: false,
    bleedingDisorder: false,
    additionalNotes: '',
  });

  const [dentalForm, setDentalForm] = useState({
    branchId: '',
    visitDate: new Date().toISOString().slice(0, 10),
    chiefComplaint: '',
    toothNumbers: '',
    toothConditionNotes: '',
    examinationNotes: '',
    previousDentalProblems: '',
    treatmentPerformed: '',
    followUpDetails: '',
    sharedWithPatient: true,
  });

  const loadAll = async () => {
    try {
      const [profRes, trRes, rxRes] = await Promise.all([
        api.get(`/patients/${patientId}/profile`),
        api.get('/treatments/records', { params: { patientId } }),
        api.get('/prescriptions', { params: { patientId } }),
      ]);
      const data = profRes.data.data;
      setProfile(data);
      setTreatments(trRes.data.data || []);
      setPrescriptions(rxRes.data.data || []);
      if (data.medicalHistory) {
        setMedForm(data.medicalHistory);
      }
      if (!dentalForm.branchId && branches.length > 0) {
        setDentalForm((p) => ({ ...p, branchId: data.patient.primaryBranchId || branches[0].id }));
      }
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Unable to load patient profile');
    }
  };

  useEffect(() => {
    loadAll();
  }, [patientId]);

  const saveMedical = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setSuccess('');
    try {
      await api.put(`/patients/${patientId}/medical-history`, medForm);
      setSuccess('Medical history updated');
      await loadAll();
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Unable to save medical history');
    }
  };

  const addDentalHistory = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setSuccess('');
    try {
      await api.post(`/patients/${patientId}/dental-history`, dentalForm);
      setSuccess('Dental history record added');
      setDentalForm((p) => ({
        ...p,
        chiefComplaint: '',
        toothNumbers: '',
        toothConditionNotes: '',
        examinationNotes: '',
        treatmentPerformed: '',
        followUpDetails: '',
      }));
      await loadAll();
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Unable to add dental history');
    }
  };

  if (!profile) {
    return <div className="p-6 text-sm text-slate-500">{error || 'Loading patient profile...'}</div>;
  }

  const p = profile.patient;
  const isDoctor = user?.role === 'DOCTOR';

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div className="flex items-center gap-3">
          <Link to="/dashboard/patients" className="rounded-xl border border-slate-200 bg-white p-2 text-slate-600 hover:bg-slate-50">
            <ArrowLeft className="h-4 w-4" />
          </Link>
          <div>
            <h1 className="text-2xl font-bold text-slate-900">{p.fullName}</h1>
            <p className="text-xs text-slate-500">
              {p.patientCode} • {p.phone} • {p.age ? `${p.age} yrs` : ''} {p.gender || ''} • {p.primaryBranchName || ''}
            </p>
          </div>
        </div>
        {isDoctor && (
          <Link
            to={`/dashboard/chat?patientId=${p.id}`}
            className="inline-flex items-center gap-2 rounded-xl bg-teal-600 px-4 py-2 text-xs font-semibold text-white hover:bg-teal-700"
          >
            <MessageSquare className="h-4 w-4" />
            Chat with Patient
          </Link>
        )}
      </div>

      {error && <div className="rounded-xl border border-rose-200 bg-rose-50 p-3 text-sm text-rose-800">{error}</div>}
      {success && <div className="rounded-xl border border-emerald-200 bg-emerald-50 p-3 text-sm text-emerald-800">{success}</div>}

      <div className="flex flex-wrap gap-2 border-b border-slate-200 pb-3">
        {[
          { id: 'dental', label: `Dental History (${profile.dentalHistory.length})` },
          { id: 'medical', label: 'Medical History & Allergies' },
          { id: 'treatments', label: `Treatments (${treatments.length})` },
          { id: 'prescriptions', label: `Prescriptions (${prescriptions.length})` },
        ].map((t) => (
          <button
            key={t.id}
            onClick={() => setTab(t.id as any)}
            className={`rounded-xl px-4 py-2 text-xs font-semibold ${
              tab === t.id ? 'bg-teal-600 text-white' : 'bg-white border border-slate-200 text-slate-700'
            }`}
          >
            {t.label}
          </button>
        ))}
      </div>

      {tab === 'dental' && (
        <div className="grid gap-6 lg:grid-cols-12">
          <div className="space-y-3 lg:col-span-7">
            {profile.dentalHistory.length === 0 ? (
              <div className="rounded-2xl border border-slate-200 bg-white p-8 text-center text-xs text-slate-400">
                No dental history recorded yet.
              </div>
            ) : (
              profile.dentalHistory.map((h: any) => (
                <div key={h.id} className="rounded-2xl border border-slate-200 bg-white p-5">
                  <div className="flex items-center justify-between text-xs">
                    <span className="font-bold text-teal-700">{h.visitDate} • {h.branchName}</span>
                    <span className="text-slate-400">Dr. {h.recordedByDoctorName}</span>
                  </div>
                  <h3 className="mt-2 font-bold text-slate-900">{h.chiefComplaint}</h3>
                  {h.toothNumbers && <div className="mt-1 text-xs font-semibold text-sky-700">Teeth: {h.toothNumbers}</div>}
                  {h.examinationNotes && <p className="mt-2 text-xs text-slate-600">Exam: {h.examinationNotes}</p>}
                  {h.treatmentPerformed && <p className="mt-1 text-xs text-slate-700">Treatment: {h.treatmentPerformed}</p>}
                </div>
              ))
            )}
          </div>

          {isDoctor && (
            <form onSubmit={addDentalHistory} className="rounded-2xl border border-slate-200 bg-white p-5 space-y-3 lg:col-span-5 h-fit">
              <h3 className="text-sm font-bold text-slate-900">Add Chronological Dental Entry</h3>
              <div className="grid grid-cols-2 gap-3">
                <select
                  value={dentalForm.branchId}
                  onChange={(e) => setDentalForm({ ...dentalForm, branchId: e.target.value })}
                  className="rounded-xl border border-slate-300 px-3 py-2 text-xs"
                >
                  {branches.map((b) => (
                    <option key={b.id} value={b.id}>{b.name}</option>
                  ))}
                </select>
                <input
                  type="date"
                  value={dentalForm.visitDate}
                  onChange={(e) => setDentalForm({ ...dentalForm, visitDate: e.target.value })}
                  className="rounded-xl border border-slate-300 px-3 py-2 text-xs"
                />
              </div>
              <input
                required
                type="text"
                placeholder="Chief Complaint (e.g., Pain in lower right molar)"
                value={dentalForm.chiefComplaint}
                onChange={(e) => setDentalForm({ ...dentalForm, chiefComplaint: e.target.value })}
                className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
              />
              <input
                type="text"
                placeholder="Tooth Numbers (e.g., #46, #47)"
                value={dentalForm.toothNumbers}
                onChange={(e) => setDentalForm({ ...dentalForm, toothNumbers: e.target.value })}
                className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
              />
              <textarea
                rows={2}
                placeholder="Dental Examination & Tooth Condition Notes"
                value={dentalForm.examinationNotes}
                onChange={(e) => setDentalForm({ ...dentalForm, examinationNotes: e.target.value })}
                className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
              />
              <textarea
                rows={2}
                placeholder="Treatment Performed / Plan"
                value={dentalForm.treatmentPerformed}
                onChange={(e) => setDentalForm({ ...dentalForm, treatmentPerformed: e.target.value })}
                className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
              />
              <label className="flex items-center gap-2 text-xs text-slate-700">
                <input
                  type="checkbox"
                  checked={dentalForm.sharedWithPatient}
                  onChange={(e) => setDentalForm({ ...dentalForm, sharedWithPatient: e.target.checked })}
                />
                Share note with patient in mobile app
              </label>
              <button type="submit" className="w-full rounded-xl bg-teal-600 py-2.5 text-xs font-semibold text-white">
                Save Dental History Entry
              </button>
            </form>
          )}
        </div>
      )}

      {tab === 'medical' && (
        <form onSubmit={saveMedical} className="max-w-2xl rounded-2xl border border-slate-200 bg-white p-6 space-y-4">
          <h2 className="text-base font-bold text-slate-900">Medical History & Allergies</h2>
          <div className="grid gap-4 sm:grid-cols-2">
            <input
              type="text"
              placeholder="Allergies (e.g., Penicillin, Latex)"
              value={medForm.allergies || ''}
              onChange={(e) => setMedForm({ ...medForm, allergies: e.target.value })}
              className="rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
            />
            <input
              type="text"
              placeholder="Blood Pressure (e.g., 120/80)"
              value={medForm.bloodPressure || ''}
              onChange={(e) => setMedForm({ ...medForm, bloodPressure: e.target.value })}
              className="rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
            />
          </div>
          <input
            type="text"
            placeholder="Current Medications"
            value={medForm.currentMedications || ''}
            onChange={(e) => setMedForm({ ...medForm, currentMedications: e.target.value })}
            className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
          />
          <div className="flex flex-wrap gap-5 text-xs font-medium text-slate-700">
            <label className="flex items-center gap-2">
              <input type="checkbox" checked={medForm.diabetes} onChange={(e) => setMedForm({ ...medForm, diabetes: e.target.checked })} />
              Diabetes
            </label>
            <label className="flex items-center gap-2">
              <input type="checkbox" checked={medForm.heartDisease} onChange={(e) => setMedForm({ ...medForm, heartDisease: e.target.checked })} />
              Heart Disease
            </label>
            <label className="flex items-center gap-2">
              <input type="checkbox" checked={medForm.bleedingDisorder} onChange={(e) => setMedForm({ ...medForm, bleedingDisorder: e.target.checked })} />
              Bleeding Disorder
            </label>
          </div>
          <textarea
            rows={3}
            placeholder="Additional Medical Notes"
            value={medForm.additionalNotes || ''}
            onChange={(e) => setMedForm({ ...medForm, additionalNotes: e.target.value })}
            className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
          />
          {isDoctor && (
            <button type="submit" className="rounded-xl bg-teal-600 px-5 py-2.5 text-xs font-semibold text-white">
              Save Medical History
            </button>
          )}
        </form>
      )}

      {tab === 'treatments' && (
        <div className="space-y-3">
          {treatments.map((t) => (
            <div key={t.id} className="flex items-center justify-between rounded-2xl border border-slate-200 bg-white p-4 text-sm">
              <div>
                <div className="font-bold text-slate-900">{t.treatmentName}</div>
                <div className="text-xs text-slate-500">{t.treatmentDate} • {t.branchName} • Tooth: {t.toothNumbers || '-'}</div>
              </div>
              <div className="text-right">
                <div className="font-bold text-slate-900">₹{t.treatmentCost}</div>
                <span className="rounded-full bg-slate-100 px-2.5 py-0.5 text-[11px] font-semibold text-slate-700">{t.status}</span>
              </div>
            </div>
          ))}
        </div>
      )}

      {tab === 'prescriptions' && (
        <div className="space-y-3">
          {prescriptions.map((rx) => (
            <div key={rx.id} className="flex items-center justify-between rounded-2xl border border-slate-200 bg-white p-4 text-sm">
              <div>
                <div className="font-bold text-slate-900">{rx.prescriptionNumber} • {rx.prescriptionDate}</div>
                <div className="text-xs text-slate-500">{rx.diagnosis || 'General Prescription'} • {rx.items.length} medicines</div>
              </div>
              <button
                onClick={() => downloadAuthenticatedFile(`/prescriptions/${rx.id}/pdf`, `${rx.prescriptionNumber}.pdf`)}
                className="inline-flex items-center gap-1.5 rounded-xl border border-slate-300 px-3 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-50"
              >
                <Download className="h-3.5 w-3.5" /> PDF
              </button>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
