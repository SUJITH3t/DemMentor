import { useEffect, useState } from 'react';
import { Eye, Lock, Upload } from 'lucide-react';
import { api, fetchAuthenticatedBlobUrl } from '../lib/api';
import { useAuth } from '../context/AuthContext';
import { PatientSummary } from '../types';

export function DocumentsXraysPage() {
  const { selectedBranchId, branches } = useAuth();
  const [patients, setPatients] = useState<PatientSummary[]>([]);
  const [patientId, setPatientId] = useState('');
  const [documents, setDocuments] = useState<any[]>([]);
  const [xrays, setXrays] = useState<any[]>([]);
  const [uploadKind, setUploadKind] = useState<'xray' | 'document'>('xray');
  const [file, setFile] = useState<File | null>(null);
  const [title, setTitle] = useState('');
  const [categoryOrType, setCategoryOrType] = useState('IOPA');
  const [toothNumbers, setToothNumbers] = useState('');
  const [notes, setNotes] = useState('');
  const [sharedWithPatient, setSharedWithPatient] = useState(true);
  const [previewUrl, setPreviewUrl] = useState<string | null>(null);
  const [previewTitle, setPreviewTitle] = useState('');
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  useEffect(() => {
    api.get('/patients', { params: selectedBranchId ? { branchId: selectedBranchId } : {} }).then((res) => {
      const list: PatientSummary[] = res.data.data || [];
      setPatients(list);
      if (list.length > 0 && !patientId) {
        setPatientId(list[0].id);
      }
    });
  }, [selectedBranchId]);

  const loadFiles = async (pid: string) => {
    if (!pid) return;
    try {
      const [docRes, xrayRes] = await Promise.all([
        api.get(`/patients/${pid}/documents`),
        api.get(`/patients/${pid}/xrays`),
      ]);
      setDocuments(docRes.data.data || []);
      setXrays(xrayRes.data.data || []);
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Unable to load files');
    }
  };

  useEffect(() => {
    if (patientId) loadFiles(patientId);
  }, [patientId]);

  const handleUpload = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!patientId || !file) return;
    setError('');
    setSuccess('');

    const formData = new FormData();
    formData.append('branchId', selectedBranchId || branches[0]?.id || '');
    formData.append('title', title);
    formData.append('sharedWithPatient', String(sharedWithPatient));
    formData.append('file', file);

    try {
      if (uploadKind === 'xray') {
        formData.append('xrayType', categoryOrType);
        if (toothNumbers) formData.append('toothNumbers', toothNumbers);
        if (notes) formData.append('findings', notes);
        await api.post(`/patients/${patientId}/xrays`, formData, {
          headers: { 'Content-Type': 'multipart/form-data' },
        });
        setSuccess('Dental X-ray uploaded to private medical vault');
      } else {
        formData.append('category', categoryOrType);
        if (notes) formData.append('notes', notes);
        await api.post(`/patients/${patientId}/documents`, formData, {
          headers: { 'Content-Type': 'multipart/form-data' },
        });
        setSuccess('Document uploaded to private medical vault');
      }
      setTitle('');
      setNotes('');
      setFile(null);
      await loadFiles(patientId);
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Upload failed');
    }
  };

  const openPreview = async (url: string, label: string) => {
    try {
      const blobUrl = await fetchAuthenticatedBlobUrl(url);
      setPreviewTitle(label);
      setPreviewUrl(blobUrl);
    } catch {
      setError('Unable to stream private file');
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">X-Rays & Private Document Vault</h1>
          <p className="text-sm text-slate-500">Encrypted private storage — documents are streamed exclusively via JWT-authenticated endpoints.</p>
        </div>
        <select
          value={patientId}
          onChange={(e) => setPatientId(e.target.value)}
          className="rounded-xl border border-slate-300 bg-white px-3.5 py-2 text-sm font-semibold"
        >
          <option value="">Select Patient...</option>
          {patients.map((p) => (
            <option key={p.id} value={p.id}>{p.fullName} ({p.patientCode})</option>
          ))}
        </select>
      </div>

      {error && <div className="rounded-xl border border-rose-200 bg-rose-50 p-3 text-sm text-rose-800">{error}</div>}
      {success && <div className="rounded-xl border border-emerald-200 bg-emerald-50 p-3 text-sm text-emerald-800">{success}</div>}

      <div className="grid gap-6 lg:grid-cols-12">
        <div className="space-y-6 lg:col-span-7">
          <div className="rounded-2xl border border-slate-200 bg-white p-5">
            <h2 className="text-sm font-bold text-slate-900 mb-3">Dental X-Rays ({xrays.length})</h2>
            {xrays.length === 0 ? (
              <p className="text-xs text-slate-400">No X-rays uploaded for this patient.</p>
            ) : (
              <div className="space-y-2.5">
                {xrays.map((x) => (
                  <div key={x.id} className="flex items-center justify-between rounded-xl border border-slate-100 p-3 text-xs">
                    <div>
                      <div className="font-bold text-slate-900">{x.title} ({x.xrayType})</div>
                      <div className="text-slate-500">{x.takenAt} • Teeth: {x.toothNumbers || '-'} • {x.sharedWithPatient ? 'Shared with patient' : 'Doctor only'}</div>
                    </div>
                    <button
                      onClick={() => openPreview(`/xrays/${x.id}/download`, x.title)}
                      className="inline-flex items-center gap-1 rounded-lg bg-teal-50 px-3 py-1.5 font-semibold text-teal-700 hover:bg-teal-100"
                    >
                      <Eye className="h-3.5 w-3.5" /> View
                    </button>
                  </div>
                ))}
              </div>
            )}
          </div>

          <div className="rounded-2xl border border-slate-200 bg-white p-5">
            <h2 className="text-sm font-bold text-slate-900 mb-3">Clinical Documents & Before/After Photos ({documents.length})</h2>
            {documents.length === 0 ? (
              <p className="text-xs text-slate-400">No documents uploaded for this patient.</p>
            ) : (
              <div className="space-y-2.5">
                {documents.map((d) => (
                  <div key={d.id} className="flex items-center justify-between rounded-xl border border-slate-100 p-3 text-xs">
                    <div>
                      <div className="font-bold text-slate-900">{d.title} ({d.documentCategory})</div>
                      <div className="text-slate-500">{d.originalFileName} • {d.sharedWithPatient ? 'Shared with patient' : 'Doctor only'}</div>
                    </div>
                    <button
                      onClick={() => openPreview(`/documents/${d.id}/download`, d.title)}
                      className="inline-flex items-center gap-1 rounded-lg bg-slate-100 px-3 py-1.5 font-semibold text-slate-700 hover:bg-slate-200"
                    >
                      <Eye className="h-3.5 w-3.5" /> Open
                    </button>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>

        <form onSubmit={handleUpload} className="rounded-2xl border border-slate-200 bg-white p-6 space-y-4 lg:col-span-5 h-fit">
          <div className="flex items-center justify-between">
            <h2 className="flex items-center gap-2 text-base font-bold text-slate-900">
              <Upload className="h-4 w-4 text-teal-600" /> Secure Upload
            </h2>
            <Lock className="h-4 w-4 text-slate-400" />
          </div>

          <div className="grid grid-cols-2 gap-2 rounded-xl bg-slate-100 p-1">
            <button
              type="button"
              onClick={() => { setUploadKind('xray'); setCategoryOrType('IOPA'); }}
              className={`rounded-lg py-1.5 text-xs font-semibold ${uploadKind === 'xray' ? 'bg-white text-slate-900 shadow-xs' : 'text-slate-600'}`}
            >
              Dental X-Ray
            </button>
            <button
              type="button"
              onClick={() => { setUploadKind('document'); setCategoryOrType('BEFORE_IMAGE'); }}
              className={`rounded-lg py-1.5 text-xs font-semibold ${uploadKind === 'document' ? 'bg-white text-slate-900 shadow-xs' : 'text-slate-600'}`}
            >
              Document / Photo
            </button>
          </div>

          <select
            value={categoryOrType}
            onChange={(e) => setCategoryOrType(e.target.value)}
            className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
          >
            {uploadKind === 'xray' ? (
              <>
                <option value="IOPA">IOPA</option>
                <option value="OPG">OPG</option>
                <option value="CBCT">CBCT</option>
                <option value="BITEWING">Bitewing</option>
              </>
            ) : (
              <>
                <option value="BEFORE_IMAGE">Before-Treatment Photo</option>
                <option value="AFTER_IMAGE">After-Treatment Photo</option>
                <option value="REPORT">Treatment Report</option>
                <option value="SCANNED_DOC">Scanned Document</option>
              </>
            )}
          </select>

          <input
            required
            type="text"
            placeholder="Title (e.g., Molar #46 Pre-op X-Ray)"
            value={title}
            onChange={(e) => setTitle(e.target.value)}
            className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
          />

          {uploadKind === 'xray' && (
            <input
              type="text"
              placeholder="Tooth Numbers (optional)"
              value={toothNumbers}
              onChange={(e) => setToothNumbers(e.target.value)}
              className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
            />
          )}

          <textarea
            rows={2}
            placeholder={uploadKind === 'xray' ? 'Radiographic Findings' : 'Notes'}
            value={notes}
            onChange={(e) => setNotes(e.target.value)}
            className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
          />

          <input
            required
            type="file"
            accept="image/jpeg,image/png,image/webp,application/pdf"
            onChange={(e) => setFile(e.target.files?.[0] || null)}
            className="w-full text-xs text-slate-600"
          />

          <label className="flex items-center gap-2 text-xs text-slate-700">
            <input
              type="checkbox"
              checked={sharedWithPatient}
              onChange={(e) => setSharedWithPatient(e.target.checked)}
            />
            Allow patient to view in mobile app
          </label>

          <button type="submit" disabled={!patientId} className="w-full rounded-xl bg-teal-600 py-2.5 text-xs font-semibold text-white">
            Upload to Private Vault
          </button>
        </form>
      </div>

      {previewUrl && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/75 p-4">
          <div className="w-full max-w-3xl rounded-2xl bg-white p-4">
            <div className="flex items-center justify-between border-b border-slate-100 pb-3">
              <span className="text-sm font-bold text-slate-900">{previewTitle}</span>
              <button
                onClick={() => { URL.revokeObjectURL(previewUrl); setPreviewUrl(null); }}
                className="rounded-lg bg-slate-100 px-3 py-1 text-xs font-semibold"
              >
                Close
              </button>
            </div>
            <div className="mt-3 max-h-[75vh] overflow-auto flex justify-center">
              <img src={previewUrl} alt={previewTitle} className="max-h-[70vh] rounded-xl object-contain" />
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
