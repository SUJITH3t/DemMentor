import { useEffect, useState } from 'react';
import { Building2, Plus, Trash2, UserPlus } from 'lucide-react';
import { api } from '../lib/api';
import { useAuth } from '../context/AuthContext';
import { BranchSummary } from '../types';

interface PermissionItem {
  id: string;
  code: string;
  name: string;
  category: string;
}

interface StaffItem {
  id: string;
  branchId: string;
  branchName: string;
  userId: string;
  fullName: string;
  email: string;
  phone?: string;
  designation: string;
  permissions: string[];
  active: boolean;
}

export function BranchesStaffPage() {
  const { refreshProfile } = useAuth();
  const [branches, setBranches] = useState<BranchSummary[]>([]);
  const [staff, setStaff] = useState<StaffItem[]>([]);
  const [permissions, setPermissions] = useState<PermissionItem[]>([]);
  const [tab, setTab] = useState<'branches' | 'staff'>('branches');
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const [branchForm, setBranchForm] = useState({
    id: '',
    name: '',
    branchCode: '',
    address: '',
    city: '',
    state: '',
    phone: '',
    email: '',
    openingTime: '09:00',
    closingTime: '20:00',
    workingDays: 'MON,TUE,WED,THU,FRI,SAT',
    availableDoctors: '',
    active: true,
  });

  const [staffForm, setStaffForm] = useState({
    branchId: '',
    fullName: '',
    email: '',
    phone: '',
    password: '',
    designation: 'Front Desk Receptionist',
    permissions: ['PATIENT_REGISTER', 'APPOINTMENT_MANAGE', 'PATIENT_CHECKIN'] as string[],
  });

  const loadAll = async () => {
    try {
      const [brRes, stRes, permRes] = await Promise.all([
        api.get('/branches'),
        api.get('/staff'),
        api.get('/permissions'),
      ]);
      const brList: BranchSummary[] = brRes.data.data || [];
      setBranches(brList);
      setStaff(stRes.data.data || []);
      setPermissions(permRes.data.data || []);
      if (brList.length > 0 && !staffForm.branchId) {
        setStaffForm((prev) => ({ ...prev, branchId: brList[0].id }));
      }
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Failed to load branches & staff');
    }
  };

  useEffect(() => {
    loadAll();
  }, []);

  const saveBranch = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setSuccess('');
    try {
      if (branchForm.id) {
        await api.put(`/branches/${branchForm.id}`, branchForm);
        setSuccess('Branch updated successfully');
      } else {
        await api.post('/branches', branchForm);
        setSuccess('Branch created successfully');
      }
      setBranchForm({
        id: '',
        name: '',
        branchCode: '',
        address: '',
        city: '',
        state: '',
        phone: '',
        email: '',
        openingTime: '09:00',
        closingTime: '20:00',
        workingDays: 'MON,TUE,WED,THU,FRI,SAT',
        availableDoctors: '',
        active: true,
      });
      await loadAll();
      await refreshProfile();
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Unable to save branch');
    }
  };

  const deleteBranch = async (id: string) => {
    if (!confirm('Deactivate and remove this branch?')) return;
    setError('');
    try {
      await api.delete(`/branches/${id}`);
      setSuccess('Branch removed');
      await loadAll();
      await refreshProfile();
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Unable to remove branch');
    }
  };

  const createStaff = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setSuccess('');
    try {
      await api.post('/staff', staffForm);
      setSuccess('Branch staff account created');
      setStaffForm({
        branchId: branches[0]?.id || '',
        fullName: '',
        email: '',
        phone: '',
        password: '',
        designation: 'Front Desk Receptionist',
        permissions: ['PATIENT_REGISTER', 'APPOINTMENT_MANAGE', 'PATIENT_CHECKIN'],
      });
      await loadAll();
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Unable to add staff');
    }
  };

  const toggleStaffActive = async (item: StaffItem) => {
    try {
      await api.patch(`/staff/${item.id}`, { active: !item.active });
      await loadAll();
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Unable to update staff');
    }
  };

  const removeStaff = async (item: StaffItem) => {
    if (!confirm(`Remove staff member ${item.fullName}?`)) return;
    setError('');
    setSuccess('');
    try {
      await api.delete(`/staff/${item.id}`);
      setSuccess(`Removed staff member ${item.fullName}`);
      await loadAll();
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Unable to remove staff');
    }
  };

  const togglePermission = (code: string) => {
    setStaffForm((prev) => ({
      ...prev,
      permissions: prev.permissions.includes(code)
        ? prev.permissions.filter((p) => p !== code)
        : [...prev.permissions, code],
    }));
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Branches & Staff Management</h1>
          <p className="text-sm text-slate-500">Manage clinic locations, hours, and branch-scoped staff permissions.</p>
        </div>
        <div className="inline-flex rounded-xl border border-slate-200 bg-white p-1">
          <button
            onClick={() => setTab('branches')}
            className={`rounded-lg px-4 py-1.5 text-xs font-semibold ${
              tab === 'branches' ? 'bg-teal-600 text-white' : 'text-slate-600'
            }`}
          >
            Clinic Branches ({branches.length})
          </button>
          <button
            onClick={() => setTab('staff')}
            className={`rounded-lg px-4 py-1.5 text-xs font-semibold ${
              tab === 'staff' ? 'bg-teal-600 text-white' : 'text-slate-600'
            }`}
          >
            Branch Staff ({staff.length})
          </button>
        </div>
      </div>

      {error && <div className="rounded-xl border border-rose-200 bg-rose-50 p-3.5 text-sm text-rose-800">{error}</div>}
      {success && <div className="rounded-xl border border-emerald-200 bg-emerald-50 p-3.5 text-sm text-emerald-800">{success}</div>}

      {tab === 'branches' ? (
        <div className="grid gap-6 lg:grid-cols-12">
          <div className="space-y-4 lg:col-span-7">
            {branches.map((b) => (
              <div key={b.id} className="rounded-2xl border border-slate-200 bg-white p-5">
                <div className="flex items-start justify-between gap-3">
                  <div className="flex items-start gap-3">
                    <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-teal-50 text-teal-700">
                      <Building2 className="h-5 w-5" />
                    </div>
                    <div>
                      <div className="flex items-center gap-2">
                        <h3 className="font-bold text-slate-900">{b.name}</h3>
                        <span className="rounded bg-slate-100 px-2 py-0.5 text-[11px] font-semibold text-slate-600">
                          {b.branchCode}
                        </span>
                      </div>
                      <p className="mt-1 text-xs text-slate-600">{b.address} {b.city ? `• ${b.city}` : ''}</p>
                      <p className="mt-1 text-xs text-slate-500">
                        Phone: {b.phone} • Hours: {b.openingTime?.slice(0, 5)} – {b.closingTime?.slice(0, 5)} ({b.workingDays})
                      </p>
                      {b.availableDoctors && (
                        <p className="mt-1 text-xs text-teal-700">Doctors: {b.availableDoctors}</p>
                      )}
                    </div>
                  </div>
                  <div className="flex items-center gap-2">
                    <button
                      onClick={() =>
                        setBranchForm({
                          id: b.id,
                          name: b.name,
                          branchCode: b.branchCode,
                          address: b.address || '',
                          city: b.city || '',
                          state: b.state || '',
                          phone: b.phone || '',
                          email: b.email || '',
                          openingTime: b.openingTime?.slice(0, 5) || '09:00',
                          closingTime: b.closingTime?.slice(0, 5) || '20:00',
                          workingDays: b.workingDays || 'MON,TUE,WED,THU,FRI,SAT',
                          availableDoctors: b.availableDoctors || '',
                          active: b.active,
                        })
                      }
                      className="rounded-lg border border-slate-200 px-3 py-1 text-xs font-semibold text-slate-700 hover:bg-slate-50"
                    >
                      Edit
                    </button>
                    <button
                      onClick={() => deleteBranch(b.id)}
                      className="rounded-lg border border-rose-200 p-1.5 text-rose-600 hover:bg-rose-50"
                      title="Delete Branch"
                    >
                      <Trash2 className="h-3.5 w-3.5" />
                    </button>
                  </div>
                </div>
              </div>
            ))}
          </div>

          <form onSubmit={saveBranch} className="rounded-2xl border border-slate-200 bg-white p-6 space-y-4 lg:col-span-5 h-fit">
            <h2 className="flex items-center gap-2 text-base font-bold text-slate-900">
              <Plus className="h-4 w-4 text-teal-600" />
              {branchForm.id ? 'Edit Branch' : 'Add New Clinic Branch'}
            </h2>
            <input
              required
              type="text"
              placeholder="Branch Name (e.g., Chennai Branch)"
              value={branchForm.name}
              onChange={(e) => setBranchForm({ ...branchForm, name: e.target.value })}
              className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
            />
            <div className="grid grid-cols-2 gap-3">
              <input
                type="text"
                placeholder="Branch Code (e.g., CHN-02)"
                value={branchForm.branchCode}
                onChange={(e) => setBranchForm({ ...branchForm, branchCode: e.target.value })}
                className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
              />
              <input
                required
                type="text"
                placeholder="Phone Number"
                value={branchForm.phone}
                onChange={(e) => setBranchForm({ ...branchForm, phone: e.target.value })}
                className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
              />
            </div>
            <input
              required
              type="text"
              placeholder="Full Street Address"
              value={branchForm.address}
              onChange={(e) => setBranchForm({ ...branchForm, address: e.target.value })}
              className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
            />
            <div className="grid grid-cols-2 gap-3">
              <input
                type="text"
                placeholder="City"
                value={branchForm.city}
                onChange={(e) => setBranchForm({ ...branchForm, city: e.target.value })}
                className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
              />
              <input
                type="email"
                placeholder="Branch Email"
                value={branchForm.email}
                onChange={(e) => setBranchForm({ ...branchForm, email: e.target.value })}
                className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
              />
            </div>
            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="text-[11px] font-semibold text-slate-500">Opening Time</label>
                <input
                  type="time"
                  value={branchForm.openingTime}
                  onChange={(e) => setBranchForm({ ...branchForm, openingTime: e.target.value })}
                  className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
              <div>
                <label className="text-[11px] font-semibold text-slate-500">Closing Time</label>
                <input
                  type="time"
                  value={branchForm.closingTime}
                  onChange={(e) => setBranchForm({ ...branchForm, closingTime: e.target.value })}
                  className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
            </div>
            <input
              type="text"
              placeholder="Working Days (MON,TUE,WED,THU,FRI,SAT)"
              value={branchForm.workingDays}
              onChange={(e) => setBranchForm({ ...branchForm, workingDays: e.target.value })}
              className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
            />
            <input
              type="text"
              placeholder="Available Doctors (e.g., Dr. Arjun, Dr. Divya)"
              value={branchForm.availableDoctors}
              onChange={(e) => setBranchForm({ ...branchForm, availableDoctors: e.target.value })}
              className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
            />
            <div className="flex gap-2">
              {branchForm.id && (
                <button
                  type="button"
                  onClick={() =>
                    setBranchForm({
                      id: '', name: '', branchCode: '', address: '', city: '', state: '',
                      phone: '', email: '', openingTime: '09:00', closingTime: '20:00',
                      workingDays: 'MON,TUE,WED,THU,FRI,SAT', availableDoctors: '', active: true,
                    })
                  }
                  className="rounded-xl border border-slate-300 px-4 py-2.5 text-xs font-semibold text-slate-700"
                >
                  Cancel
                </button>
              )}
              <button
                type="submit"
                className="flex-1 rounded-xl bg-teal-600 py-2.5 text-xs font-semibold text-white hover:bg-teal-700"
              >
                {branchForm.id ? 'Save Branch Changes' : 'Create Branch'}
              </button>
            </div>
          </form>
        </div>
      ) : (
        <div className="grid gap-6 lg:grid-cols-12">
          <div className="space-y-3 lg:col-span-7">
            {staff.length === 0 ? (
              <div className="rounded-2xl border border-slate-200 bg-white p-8 text-center text-sm text-slate-500">
                No branch staff added yet.
              </div>
            ) : (
              staff.map((s) => (
                <div key={s.id} className="rounded-2xl border border-slate-200 bg-white p-5">
                  <div className="flex items-start justify-between">
                    <div>
                      <div className="flex items-center gap-2">
                        <h3 className="font-bold text-slate-900">{s.fullName}</h3>
                        <span className="rounded-full bg-teal-50 px-2.5 py-0.5 text-[11px] font-semibold text-teal-800">
                          {s.branchName}
                        </span>
                      </div>
                      <p className="text-xs text-slate-500">{s.designation} • {s.email}</p>
                      <div className="mt-2.5 flex flex-wrap gap-1.5">
                        {s.permissions.map((p) => (
                          <span key={p} className="rounded bg-slate-100 px-2 py-0.5 text-[10px] font-semibold text-slate-700">
                            {p}
                          </span>
                        ))}
                      </div>
                    </div>
                    <div className="flex items-center gap-2">
                      <button
                        onClick={() => toggleStaffActive(s)}
                        className={`rounded-lg px-3 py-1 text-xs font-semibold ${
                          s.active ? 'bg-emerald-50 text-emerald-700' : 'bg-slate-200 text-slate-600'
                        }`}
                      >
                        {s.active ? 'Active' : 'Inactive'}
                      </button>
                      <button
                        onClick={() => removeStaff(s)}
                        className="rounded-lg border border-rose-200 p-1.5 text-rose-600 hover:bg-rose-50"
                        title="Remove Staff"
                      >
                        <Trash2 className="h-3.5 w-3.5" />
                      </button>
                    </div>
                  </div>
                </div>
              ))
            )}
          </div>

          <form onSubmit={createStaff} className="rounded-2xl border border-slate-200 bg-white p-6 space-y-4 lg:col-span-5 h-fit">
            <h2 className="flex items-center gap-2 text-base font-bold text-slate-900">
              <UserPlus className="h-4 w-4 text-teal-600" />
              Add Branch Staff Account
            </h2>
            <select
              required
              value={staffForm.branchId}
              onChange={(e) => setStaffForm({ ...staffForm, branchId: e.target.value })}
              className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
            >
              {branches.map((b) => (
                <option key={b.id} value={b.id}>{b.name}</option>
              ))}
            </select>
            <input
              required
              type="text"
              placeholder="Staff Full Name"
              value={staffForm.fullName}
              onChange={(e) => setStaffForm({ ...staffForm, fullName: e.target.value })}
              className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
            />
            <input
              required
              type="email"
              placeholder="Staff Email"
              value={staffForm.email}
              onChange={(e) => setStaffForm({ ...staffForm, email: e.target.value })}
              className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
            />
            <div className="grid grid-cols-2 gap-3">
              <input
                type="text"
                placeholder="Phone"
                value={staffForm.phone}
                onChange={(e) => setStaffForm({ ...staffForm, phone: e.target.value })}
                className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
              />
              <input
                required
                type="password"
                placeholder="Password"
                value={staffForm.password}
                onChange={(e) => setStaffForm({ ...staffForm, password: e.target.value })}
                className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
              />
            </div>
            <input
              type="text"
              placeholder="Designation (e.g., Front Desk)"
              value={staffForm.designation}
              onChange={(e) => setStaffForm({ ...staffForm, designation: e.target.value })}
              className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
            />
            <div>
              <div className="text-xs font-bold text-slate-700 mb-2">Configurable Permissions</div>
              <div className="max-h-48 overflow-y-auto space-y-1.5 rounded-xl border border-slate-200 p-3">
                {permissions.map((perm) => (
                  <label key={perm.code} className="flex items-center gap-2 text-xs text-slate-700 cursor-pointer">
                    <input
                      type="checkbox"
                      checked={staffForm.permissions.includes(perm.code)}
                      onChange={() => togglePermission(perm.code)}
                      className="rounded text-teal-600"
                    />
                    <span className="font-medium">{perm.name}</span>
                  </label>
                ))}
              </div>
            </div>
            <button
              type="submit"
              className="w-full rounded-xl bg-teal-600 py-2.5 text-xs font-semibold text-white hover:bg-teal-700"
            >
              Create Staff Account
            </button>
          </form>
        </div>
      )}
    </div>
  );
}
