import { useEffect, useState } from 'react';
import { api } from '../lib/api';
import { useAuth } from '../context/AuthContext';

export function ServicesPage() {
  const { selectedBranchId, branches, user } = useAuth();
  const [orgServices, setOrgServices] = useState<any[]>([]);
  const [branchServices, setBranchServices] = useState<any[]>([]);
  const [activeBranch, setActiveBranch] = useState('');
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const [newSvc, setNewSvc] = useState({
    name: '',
    category: 'General',
    defaultPrice: '1000',
    durationMinutes: '30',
  });

  useEffect(() => {
    const target = selectedBranchId || branches[0]?.id || '';
    if (target) setActiveBranch(target);
  }, [selectedBranchId, branches]);

  const loadServices = async () => {
    try {
      const orgRes = await api.get('/services');
      setOrgServices(orgRes.data.data || []);
      if (activeBranch) {
        const brRes = await api.get(`/branches/${activeBranch}/services`);
        setBranchServices(brRes.data.data || []);
      }
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Unable to load services');
    }
  };

  useEffect(() => {
    if (activeBranch) loadServices();
  }, [activeBranch]);

  const addOrgService = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setSuccess('');
    try {
      await api.post('/services', {
        ...newSvc,
        defaultPrice: Number(newSvc.defaultPrice),
        durationMinutes: Number(newSvc.durationMinutes),
      });
      setSuccess('Clinic service added across branches');
      setNewSvc({ name: '', category: 'General', defaultPrice: '1000', durationMinutes: '30' });
      await loadServices();
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Unable to add service');
    }
  };

  const updateBranchService = async (bs: any, price: number, available: boolean) => {
    try {
      await api.put(`/branches/${activeBranch}/services`, {
        dentalServiceId: bs.dentalServiceId,
        price,
        durationMinutes: bs.durationMinutes,
        available,
      });
      setSuccess(`Updated ${bs.serviceName} for selected branch`);
      await loadServices();
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Unable to update branch pricing');
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Clinic Services & Branch Pricing</h1>
          <p className="text-sm text-slate-500">Configure service availability and branch-specific pricing.</p>
        </div>
        <select
          value={activeBranch}
          onChange={(e) => setActiveBranch(e.target.value)}
          className="rounded-xl border border-slate-300 bg-white px-3.5 py-2 text-xs font-semibold"
        >
          {branches.map((b) => (
            <option key={b.id} value={b.id}>{b.name}</option>
          ))}
        </select>
      </div>

      {error && <div className="rounded-xl border border-rose-200 bg-rose-50 p-3 text-sm text-rose-800">{error}</div>}
      {success && <div className="rounded-xl border border-emerald-200 bg-emerald-50 p-3 text-sm text-emerald-800">{success}</div>}

      <div className="grid gap-6 lg:grid-cols-12">
        <div className="overflow-hidden rounded-2xl border border-slate-200 bg-white lg:col-span-8">
          <table className="min-w-full divide-y divide-slate-200 text-left text-sm">
            <thead className="bg-slate-50 text-xs font-semibold uppercase tracking-wider text-slate-500">
              <tr>
                <th className="px-5 py-3">Service</th>
                <th className="px-5 py-3">Category</th>
                <th className="px-5 py-3">Branch Price (INR)</th>
                <th className="px-5 py-3 text-right">Availability</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {branchServices.map((bs) => (
                <tr key={bs.id}>
                  <td className="px-5 py-3 font-bold text-slate-900 text-xs">{bs.serviceName}</td>
                  <td className="px-5 py-3 text-xs text-slate-500">{bs.category}</td>
                  <td className="px-5 py-3">
                    {user?.role === 'DOCTOR' ? (
                      <input
                        type="number"
                        defaultValue={bs.price}
                        onBlur={(e) => updateBranchService(bs, Number(e.target.value), bs.available)}
                        className="w-28 rounded-lg border border-slate-300 px-2.5 py-1 text-xs font-semibold"
                      />
                    ) : (
                      <span className="text-xs font-semibold">₹{bs.price}</span>
                    )}
                  </td>
                  <td className="px-5 py-3 text-right">
                    {user?.role === 'DOCTOR' ? (
                      <button
                        onClick={() => updateBranchService(bs, bs.price, !bs.available)}
                        className={`rounded-full px-3 py-1 text-[11px] font-semibold ${
                          bs.available ? 'bg-emerald-50 text-emerald-700' : 'bg-slate-200 text-slate-600'
                        }`}
                      >
                        {bs.available ? 'Available' : 'Disabled'}
                      </button>
                    ) : (
                      <span className="text-xs">{bs.available ? 'Available' : 'Disabled'}</span>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>

        {user?.role === 'DOCTOR' && (
          <form onSubmit={addOrgService} className="rounded-2xl border border-slate-200 bg-white p-6 space-y-4 lg:col-span-4 h-fit">
            <h2 className="text-base font-bold text-slate-900">Add New Dental Service ({orgServices.length})</h2>
            <input
              required
              type="text"
              placeholder="Service Name (e.g., Smile Design)"
              value={newSvc.name}
              onChange={(e) => setNewSvc({ ...newSvc, name: e.target.value })}
              className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
            />
            <input
              required
              type="text"
              placeholder="Category (Cosmetic)"
              value={newSvc.category}
              onChange={(e) => setNewSvc({ ...newSvc, category: e.target.value })}
              className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
            />
            <div className="grid grid-cols-2 gap-3">
              <input
                required
                type="number"
                placeholder="Default Price"
                value={newSvc.defaultPrice}
                onChange={(e) => setNewSvc({ ...newSvc, defaultPrice: e.target.value })}
                className="rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
              />
              <input
                required
                type="number"
                placeholder="Duration (min)"
                value={newSvc.durationMinutes}
                onChange={(e) => setNewSvc({ ...newSvc, durationMinutes: e.target.value })}
                className="rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
              />
            </div>
            <button type="submit" className="w-full rounded-xl bg-teal-600 py-2.5 text-xs font-semibold text-white">
              Add Service
            </button>
          </form>
        )}
      </div>
    </div>
  );
}
