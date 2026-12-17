import { useEffect, useState } from 'react';
import { Building2, CreditCard, DollarSign, Mail, Users } from 'lucide-react';
import { api } from '../lib/api';
import { SubscriptionPlan } from '../types';

export function AdminOverviewPage() {
  const [overview, setOverview] = useState<any>(null);

  useEffect(() => {
    api.get('/admin/overview').then((res) => setOverview(res.data.data));
  }, []);

  if (!overview) return <div className="p-6 text-sm text-slate-500">Loading platform overview...</div>;

  const cards = [
    { label: 'Registered Doctors', value: overview.totalDoctors, icon: Users },
    { label: 'Clinic Organizations', value: overview.totalOrganizations, icon: Building2 },
    { label: 'Total Clinic Branches', value: overview.totalBranches, icon: Building2 },
    { label: 'Active Subscriptions', value: overview.activeSubscriptions, icon: CreditCard },
    { label: 'Verified Payments', value: overview.totalPaymentsVerified, icon: DollarSign },
    { label: 'Platform Revenue (INR)', value: `₹${Number(overview.totalRevenueInr || 0).toLocaleString('en-IN')}`, icon: DollarSign },
    { label: 'Open Sales Inquiries', value: overview.openInquiries, icon: Mail },
  ];

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">Super Admin Platform Overview</h1>
        <p className="text-sm text-slate-500">Manage Den Mentor SaaS subscriptions, doctors, pricing, and platform settings. Private patient clinical notes remain isolated.</p>
      </div>
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        {cards.map((c) => (
          <div key={c.label} className="rounded-2xl border border-slate-200 bg-white p-5">
            <c.icon className="h-5 w-5 text-teal-600" />
            <div className="mt-3 text-2xl font-extrabold text-slate-900">{c.value}</div>
            <div className="text-xs text-slate-500">{c.label}</div>
          </div>
        ))}
      </div>
    </div>
  );
}

export function AdminOrganizationsPage() {
  const [orgs, setOrgs] = useState<any[]>([]);
  const [msg, setMsg] = useState('');

  const load = () => api.get('/admin/organizations').then((res) => setOrgs(res.data.data || []));
  useEffect(() => { load(); }, []);

  const toggleStatus = async (org: any) => {
    const next = org.doctorStatus === 'ACTIVE' ? 'SUSPENDED' : 'ACTIVE';
    await api.patch(`/admin/doctors/${org.doctorUserId}/status`, { status: next });
    setMsg(`Updated ${org.organizationName} to ${next}`);
    await load();
  };

  return (
    <div className="space-y-4">
      <h1 className="text-2xl font-bold text-slate-900">Registered Doctors & Clinic Organizations</h1>
      {msg && <div className="rounded-xl bg-teal-50 p-3 text-xs font-semibold text-teal-800">{msg}</div>}
      <div className="overflow-x-auto rounded-2xl border border-slate-200 bg-white">
        <table className="min-w-full divide-y divide-slate-200 text-left text-xs">
          <thead className="bg-slate-50 font-semibold uppercase text-slate-500">
            <tr>
              <th className="px-4 py-3">Doctor & Clinic</th>
              <th className="px-4 py-3">Clinic Code</th>
              <th className="px-4 py-3">Branches</th>
              <th className="px-4 py-3">Subscription</th>
              <th className="px-4 py-3">Status</th>
              <th className="px-4 py-3 text-right">Action</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {orgs.map((o) => (
              <tr key={o.organizationId}>
                <td className="px-4 py-3">
                  <div className="font-bold text-slate-900">{o.organizationName}</div>
                  <div className="text-slate-500">{o.doctorName} • {o.doctorEmail}</div>
                </td>
                <td className="px-4 py-3 font-semibold">{o.clinicCode}</td>
                <td className="px-4 py-3">{o.branchCount}</td>
                <td className="px-4 py-3">
                  <div className="font-semibold">{o.planName}</div>
                  <div className="text-slate-400">{o.subscriptionStatus}</div>
                </td>
                <td className="px-4 py-3">
                  <span className={`rounded-full px-2.5 py-0.5 font-semibold ${o.organizationStatus === 'ACTIVE' ? 'bg-emerald-50 text-emerald-700' : 'bg-rose-50 text-rose-700'}`}>
                    {o.organizationStatus}
                  </span>
                </td>
                <td className="px-4 py-3 text-right">
                  <button
                    onClick={() => toggleStatus(o)}
                    className="rounded-lg border border-slate-300 px-3 py-1 font-semibold hover:bg-slate-50"
                  >
                    {o.doctorStatus === 'ACTIVE' ? 'Suspend' : 'Activate'}
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}

export function AdminPlansPage() {
  const [plans, setPlans] = useState<SubscriptionPlan[]>([]);
  const [editing, setEditing] = useState<any>(null);
  const [msg, setMsg] = useState('');

  const load = () => api.get('/admin/plans').then((res) => setPlans(res.data.data || []));
  useEffect(() => { load(); }, []);

  const savePlan = async (e: React.FormEvent) => {
    e.preventDefault();
    const payload = {
      ...editing,
      monthlyPriceInr: Number(editing.monthlyPriceInr),
      yearlyPriceInr: Number(editing.yearlyPriceInr),
      maxBranches: Number(editing.maxBranches),
      maxStaffPerBranch: Number(editing.maxStaffPerBranch),
      features: typeof editing.features === 'string'
        ? editing.features.split('\n').map((s: string) => s.trim()).filter(Boolean)
        : editing.features,
    };
    if (editing.id) {
      await api.put(`/admin/plans/${editing.id}`, payload);
      setMsg('Subscription plan updated');
    } else {
      await api.post('/admin/plans', payload);
      setMsg('Subscription plan created');
    }
    setEditing(null);
    await load();
  };

  return (
    <div className="space-y-4">
      <div className="flex items-center justify-between">
        <h1 className="text-2xl font-bold text-slate-900">Configurable Subscription Plans</h1>
        <button
          onClick={() =>
            setEditing({
              code: '', name: '', tagline: '', monthlyPriceInr: 1999, yearlyPriceInr: 19990,
              maxBranches: 2, maxStaffPerBranch: 4, patientMobileAppEnabled: true,
              doctorPatientChatEnabled: true, xrayDocumentVaultEnabled: false,
              followupRemindersEnabled: true, staffPermissionsEnabled: true,
              prioritySupportEnabled: false, features: '', popular: false, active: true, sortOrder: 4,
            })
          }
          className="rounded-xl bg-teal-600 px-4 py-2 text-xs font-semibold text-white"
        >
          + New Plan
        </button>
      </div>
      {msg && <div className="rounded-xl bg-emerald-50 p-3 text-xs font-semibold text-emerald-800">{msg}</div>}

      <div className="grid gap-4 md:grid-cols-3">
        {plans.map((p) => (
          <div key={p.id} className="rounded-2xl border border-slate-200 bg-white p-5 flex flex-col justify-between">
            <div>
              <div className="flex items-center justify-between">
                <h3 className="font-bold text-slate-900">{p.name}</h3>
                <span className="text-[11px] font-semibold text-slate-400">{p.code}</span>
              </div>
              <div className="mt-2 text-lg font-extrabold text-teal-700">
                ₹{p.monthlyPriceInr}/mo • ₹{p.yearlyPriceInr}/yr
              </div>
              <div className="mt-2 text-xs text-slate-500">
                Branches: {p.maxBranches < 0 ? 'Unlimited' : p.maxBranches} • Staff/Branch: {p.maxStaffPerBranch < 0 ? 'Unlimited' : p.maxStaffPerBranch}
              </div>
            </div>
            <button
              onClick={() => setEditing({ ...p, features: (p.features || []).join('\n') })}
              className="mt-4 w-full rounded-xl border border-slate-300 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-50"
            >
              Edit Plan & Pricing
            </button>
          </div>
        ))}
      </div>

      {editing && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4">
          <form onSubmit={savePlan} className="w-full max-w-lg max-h-[90vh] overflow-y-auto rounded-2xl bg-white p-6 space-y-3">
            <h2 className="text-lg font-bold">{editing.id ? `Edit ${editing.name}` : 'Create Plan'}</h2>
            <div className="grid grid-cols-2 gap-3">
              <input required placeholder="Code (STARTER)" value={editing.code} onChange={(e) => setEditing({ ...editing, code: e.target.value })} className="rounded-xl border px-3 py-2 text-sm" />
              <input required placeholder="Plan Name" value={editing.name} onChange={(e) => setEditing({ ...editing, name: e.target.value })} className="rounded-xl border px-3 py-2 text-sm" />
            </div>
            <input placeholder="Tagline" value={editing.tagline || ''} onChange={(e) => setEditing({ ...editing, tagline: e.target.value })} className="w-full rounded-xl border px-3 py-2 text-sm" />
            <div className="grid grid-cols-2 gap-3">
              <input type="number" placeholder="Monthly INR" value={editing.monthlyPriceInr} onChange={(e) => setEditing({ ...editing, monthlyPriceInr: e.target.value })} className="rounded-xl border px-3 py-2 text-sm" />
              <input type="number" placeholder="Yearly INR" value={editing.yearlyPriceInr} onChange={(e) => setEditing({ ...editing, yearlyPriceInr: e.target.value })} className="rounded-xl border px-3 py-2 text-sm" />
            </div>
            <div className="grid grid-cols-2 gap-3">
              <input type="number" placeholder="Max Branches (-1 unlimited)" value={editing.maxBranches} onChange={(e) => setEditing({ ...editing, maxBranches: e.target.value })} className="rounded-xl border px-3 py-2 text-sm" />
              <input type="number" placeholder="Max Staff (-1 unlimited)" value={editing.maxStaffPerBranch} onChange={(e) => setEditing({ ...editing, maxStaffPerBranch: e.target.value })} className="rounded-xl border px-3 py-2 text-sm" />
            </div>
            <div className="grid grid-cols-2 gap-2 text-xs">
              <label className="flex items-center gap-2"><input type="checkbox" checked={editing.doctorPatientChatEnabled} onChange={(e) => setEditing({ ...editing, doctorPatientChatEnabled: e.target.checked })} /> Doctor-Patient Chat</label>
              <label className="flex items-center gap-2"><input type="checkbox" checked={editing.xrayDocumentVaultEnabled} onChange={(e) => setEditing({ ...editing, xrayDocumentVaultEnabled: e.target.checked })} /> X-Ray & Document Vault</label>
              <label className="flex items-center gap-2"><input type="checkbox" checked={editing.followupRemindersEnabled} onChange={(e) => setEditing({ ...editing, followupRemindersEnabled: e.target.checked })} /> Follow-up Reminders</label>
              <label className="flex items-center gap-2"><input type="checkbox" checked={editing.active} onChange={(e) => setEditing({ ...editing, active: e.target.checked })} /> Active Publicly</label>
            </div>
            <textarea rows={3} placeholder="Features (one per line)" value={editing.features} onChange={(e) => setEditing({ ...editing, features: e.target.value })} className="w-full rounded-xl border px-3 py-2 text-xs" />
            <div className="flex justify-end gap-2">
              <button type="button" onClick={() => setEditing(null)} className="rounded-xl border px-4 py-2 text-xs font-semibold">Cancel</button>
              <button type="submit" className="rounded-xl bg-teal-600 px-5 py-2 text-xs font-semibold text-white">Save Plan</button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
}

export function AdminPaymentsPage() {
  const [payments, setPayments] = useState<any[]>([]);
  useEffect(() => {
    api.get('/admin/payments').then((res) => setPayments(res.data.data || []));
  }, []);

  return (
    <div className="space-y-4">
      <h1 className="text-2xl font-bold text-slate-900">Platform Payment Transactions</h1>
      <div className="overflow-x-auto rounded-2xl border border-slate-200 bg-white">
        <table className="min-w-full divide-y divide-slate-200 text-left text-xs">
          <thead className="bg-slate-50 font-semibold uppercase text-slate-500">
            <tr>
              <th className="px-4 py-3">Organization</th>
              <th className="px-4 py-3">Plan</th>
              <th className="px-4 py-3">Order / Payment ID</th>
              <th className="px-4 py-3">Amount</th>
              <th className="px-4 py-3">Status</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {payments.map((p) => (
              <tr key={p.id}>
                <td className="px-4 py-3 font-bold text-slate-900">{p.organizationName}</td>
                <td className="px-4 py-3">{p.planName} ({p.billingCycle})</td>
                <td className="px-4 py-3 text-slate-500">{p.razorpayOrderId} {p.razorpayPaymentId ? `• ${p.razorpayPaymentId}` : ''}</td>
                <td className="px-4 py-3 font-bold">₹{p.amountInr}</td>
                <td className="px-4 py-3"><span className="rounded-full bg-slate-100 px-2.5 py-0.5 font-semibold">{p.status}</span></td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}

export function AdminInquiriesPage() {
  const [inquiries, setInquiries] = useState<any[]>([]);
  const load = () => api.get('/admin/inquiries').then((res) => setInquiries(res.data.data || []));
  useEffect(() => { load(); }, []);

  const markResolved = async (id: string) => {
    await api.patch(`/admin/inquiries/${id}/status`, null, { params: { status: 'RESOLVED' } });
    await load();
  };

  return (
    <div className="space-y-4">
      <h1 className="text-2xl font-bold text-slate-900">Sales & Support Inquiries</h1>
      {inquiries.length === 0 ? (
        <div className="rounded-2xl border border-slate-200 bg-white p-8 text-center text-sm text-slate-500">
          No sales or support inquiries yet. Inquiries submitted from the Sales Website Contact Us form will appear here.
        </div>
      ) : (
        <div className="space-y-3">
          {inquiries.map((inq) => (
            <div key={inq.id} className="rounded-2xl border border-slate-200 bg-white p-5 flex justify-between items-start gap-4">
              <div className="text-xs">
                <div className="font-bold text-sm text-slate-900">{inq.fullName} ({inq.clinicName || 'Clinic'})</div>
                <div className="text-slate-500">{inq.email} • {inq.phone || '-'}</div>
                <p className="mt-2 text-slate-700">{inq.message}</p>
              </div>
              <div className="flex items-center gap-2">
                <span className="rounded-full bg-slate-100 px-2.5 py-0.5 text-[11px] font-semibold">{inq.status}</span>
                {inq.status !== 'RESOLVED' && (
                  <button onClick={() => markResolved(inq.id)} className="rounded-lg bg-teal-600 px-3 py-1 text-xs font-semibold text-white">
                    Mark Resolved
                  </button>
                )}
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}

export function AdminSettingsPage() {
  const [settings, setSettings] = useState<any[]>([]);
  const [msg, setMsg] = useState('');

  const load = () => api.get('/admin/settings').then((res) => setSettings(res.data.data || []));
  useEffect(() => { load(); }, []);

  const save = async (key: string, value: string) => {
    await api.put(`/admin/settings/${key}`, { settingValue: value });
    setMsg(`Saved ${key}`);
    await load();
  };

  return (
    <div className="space-y-4 max-w-2xl">
      <h1 className="text-2xl font-bold text-slate-900">Platform Settings</h1>
      {msg && <div className="rounded-xl bg-emerald-50 p-3 text-xs font-semibold text-emerald-800">{msg}</div>}
      <div className="space-y-3">
        {settings.map((s) => (
          <div key={s.settingKey} className="rounded-2xl border border-slate-200 bg-white p-4">
            <div className="text-xs font-bold text-slate-900">{s.settingKey}</div>
            <div className="text-[11px] text-slate-500 mb-2">{s.description}</div>
            <input
              type="text"
              defaultValue={s.settingValue}
              onBlur={(e) => save(s.settingKey, e.target.value)}
              className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
            />
          </div>
        ))}
      </div>
    </div>
  );
}
