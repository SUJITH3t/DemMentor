import { useEffect, useState } from 'react';
import { CreditCard, Download, ShieldCheck } from 'lucide-react';
import { api, downloadAuthenticatedFile } from '../lib/api';
import { useAuth } from '../context/AuthContext';
import { SubscriptionPlan } from '../types';

declare global {
  interface Window {
    Razorpay: any;
  }
}

export function SubscriptionBillingPage() {
  const { user, refreshProfile } = useAuth();
  const [currentSub, setCurrentSub] = useState<any>(null);
  const [plans, setPlans] = useState<SubscriptionPlan[]>([]);
  const [payments, setPayments] = useState<any[]>([]);
  const [invoices, setInvoices] = useState<any[]>([]);
  const [cycle, setCycle] = useState<'MONTHLY' | 'YEARLY'>('MONTHLY');
  const [testModal, setTestModal] = useState<any>(null);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const loadAll = async () => {
    try {
      const [subRes, plansRes, payRes, invRes] = await Promise.all([
        api.get('/subscriptions/current'),
        api.get('/public/plans'),
        api.get('/subscriptions/payments'),
        api.get('/subscriptions/invoices'),
      ]);
      setCurrentSub(subRes.data.data);
      setPlans(plansRes.data.data || []);
      setPayments(payRes.data.data || []);
      setInvoices(invRes.data.data || []);
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Unable to load billing details');
    }
  };

  useEffect(() => {
    loadAll();
  }, []);

  const verifyPayment = async (orderId: string, paymentId: string, signature: string) => {
    try {
      await api.post('/subscriptions/checkout/verify', {
        razorpayOrderId: orderId,
        razorpayPaymentId: paymentId,
        razorpaySignature: signature,
      });
      setTestModal(null);
      setSuccess('Subscription activated and invoice generated!');
      await loadAll();
      await refreshProfile();
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Payment verification failed');
    }
  };

  const subscribeOrChangePlan = async (planId: string) => {
    setError('');
    setSuccess('');
    try {
      const res = await api.post('/subscriptions/checkout/order', { planId, billingCycle: cycle });
      const order = res.data.data;
      if (order.testMode) {
        setTestModal(order);
        return;
      }
      const rzp = new window.Razorpay({
        key: order.razorpayKeyId,
        amount: order.amountPaise,
        currency: order.currency,
        name: 'Den Mentor',
        description: `${order.planName} (${order.billingCycle})`,
        order_id: order.razorpayOrderId,
        prefill: { name: user?.fullName, email: user?.email, contact: user?.phone },
        handler: (resp: any) => verifyPayment(resp.razorpay_order_id, resp.razorpay_payment_id, resp.razorpay_signature),
        theme: { color: '#0d9488' },
      });
      rzp.open();
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Unable to create checkout order');
    }
  };

  const toggleAutoRenew = async () => {
    if (!currentSub) return;
    try {
      await api.post('/subscriptions/auto-renew', null, { params: { enabled: !currentSub.autoRenew } });
      await loadAll();
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Unable to update renewal setting');
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">Subscription & Billing</h1>
        <p className="text-sm text-slate-500">Manage your Den Mentor plan, renewals, Razorpay payments, and GST invoices.</p>
      </div>

      {error && <div className="rounded-xl border border-rose-200 bg-rose-50 p-3 text-sm text-rose-800">{error}</div>}
      {success && <div className="rounded-xl border border-emerald-200 bg-emerald-50 p-3 text-sm text-emerald-800">{success}</div>}

      {/* Current Subscription Summary */}
      <div className="rounded-2xl border border-slate-200 bg-white p-6">
        <div className="flex flex-wrap items-center justify-between gap-4">
          <div>
            <div className="text-xs font-bold uppercase tracking-wider text-teal-600">Current Subscription</div>
            <h2 className="mt-1 text-xl font-bold text-slate-900">
              {currentSub ? `${currentSub.planName} (${currentSub.billingCycle})` : 'No Active Subscription'}
            </h2>
            {currentSub && (
              <p className="mt-1 text-xs text-slate-500">
                Status: <strong>{currentSub.status}</strong> • Start:{' '}
                {currentSub.startDate ? new Date(currentSub.startDate).toLocaleDateString() : '-'} • Expiry:{' '}
                {currentSub.expiryDate ? new Date(currentSub.expiryDate).toLocaleDateString() : '-'}
              </p>
            )}
          </div>
          {currentSub && currentSub.status === 'ACTIVE' && (
            <button
              onClick={toggleAutoRenew}
              className="rounded-xl border border-slate-300 px-4 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-50"
            >
              Auto-Renew: {currentSub.autoRenew ? 'ON (Click to Pause)' : 'OFF (Click to Enable)'}
            </button>
          )}
        </div>
      </div>

      {/* Upgrade / Downgrade / Renew Plans */}
      <div className="rounded-2xl border border-slate-200 bg-white p-6 space-y-4">
        <div className="flex items-center justify-between">
          <h2 className="text-base font-bold text-slate-900">Upgrade, Downgrade or Renew</h2>
          <div className="inline-flex rounded-xl border border-slate-200 bg-slate-50 p-1">
            <button
              onClick={() => setCycle('MONTHLY')}
              className={`rounded-lg px-3 py-1 text-xs font-semibold ${cycle === 'MONTHLY' ? 'bg-white shadow-xs' : 'text-slate-600'}`}
            >
              Monthly
            </button>
            <button
              onClick={() => setCycle('YEARLY')}
              className={`rounded-lg px-3 py-1 text-xs font-semibold ${cycle === 'YEARLY' ? 'bg-white shadow-xs' : 'text-slate-600'}`}
            >
              Yearly
            </button>
          </div>
        </div>

        <div className="grid gap-4 md:grid-cols-3">
          {plans.map((p) => (
            <div key={p.id} className="rounded-xl border border-slate-200 p-4 flex flex-col justify-between">
              <div>
                <div className="font-bold text-slate-900">{p.name}</div>
                <div className="mt-1 text-xl font-extrabold text-teal-700">
                  ₹{Number(cycle === 'YEARLY' ? p.yearlyPriceInr : p.monthlyPriceInr).toLocaleString('en-IN')}
                  <span className="text-xs font-normal text-slate-500"> / {cycle === 'YEARLY' ? 'yr' : 'mo'}</span>
                </div>
                <div className="mt-2 text-xs text-slate-500">
                  Branches: {p.maxBranches < 0 ? 'Unlimited' : p.maxBranches} • Chat: {p.doctorPatientChatEnabled ? 'Yes' : 'No'} • X-Ray Vault: {p.xrayDocumentVaultEnabled ? 'Yes' : 'No'}
                </div>
              </div>
              <button
                onClick={() => subscribeOrChangePlan(p.id)}
                className="mt-4 inline-flex items-center justify-center gap-1.5 rounded-xl bg-teal-600 py-2 text-xs font-semibold text-white hover:bg-teal-700"
              >
                <CreditCard className="h-3.5 w-3.5" />
                {currentSub?.planId === p.id ? 'Renew Plan' : 'Switch to Plan'}
              </button>
            </div>
          ))}
        </div>
      </div>

      {/* Invoices & Payment History */}
      <div className="grid gap-6 lg:grid-cols-2">
        <div className="rounded-2xl border border-slate-200 bg-white p-5">
          <h3 className="text-sm font-bold text-slate-900 mb-3">Invoices</h3>
          {invoices.length === 0 ? (
            <p className="text-xs text-slate-400">No invoices issued yet.</p>
          ) : (
            <div className="space-y-2">
              {invoices.map((inv) => (
                <div key={inv.id} className="flex items-center justify-between rounded-xl border border-slate-100 p-3 text-xs">
                  <div>
                    <div className="font-bold text-slate-900">{inv.invoiceNumber} • {inv.planName}</div>
                    <div className="text-slate-500">Total ₹{inv.totalInr} • {new Date(inv.issuedAt).toLocaleDateString()}</div>
                  </div>
                  <button
                    onClick={() => downloadAuthenticatedFile(`/subscriptions/invoices/${inv.id}/pdf`, `${inv.invoiceNumber}.pdf`)}
                    className="inline-flex items-center gap-1 rounded-lg border border-slate-200 px-3 py-1.5 font-semibold text-slate-700"
                  >
                    <Download className="h-3.5 w-3.5" /> PDF
                  </button>
                </div>
              ))}
            </div>
          )}
        </div>

        <div className="rounded-2xl border border-slate-200 bg-white p-5">
          <h3 className="text-sm font-bold text-slate-900 mb-3">Payment History</h3>
          {payments.length === 0 ? (
            <p className="text-xs text-slate-400">No payments recorded yet.</p>
          ) : (
            <div className="space-y-2">
              {payments.map((pay) => (
                <div key={pay.id} className="flex items-center justify-between rounded-xl border border-slate-100 p-3 text-xs">
                  <div>
                    <div className="font-bold text-slate-900">{pay.planName} ({pay.billingCycle})</div>
                    <div className="text-slate-500">{pay.razorpayOrderId}</div>
                  </div>
                  <div className="text-right">
                    <div className="font-bold">₹{pay.amountInr}</div>
                    <span className="rounded-full bg-slate-100 px-2 py-0.5 text-[10px] font-semibold">{pay.status}</span>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>

      {testModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/60 p-4">
          <div className="w-full max-w-md rounded-2xl bg-white p-6 shadow-xl">
            <div className="flex items-center gap-2 text-teal-700 text-xs font-bold uppercase">
              <ShieldCheck className="h-4 w-4" /> Razorpay Dev Verification
            </div>
            <h3 className="mt-2 text-lg font-bold text-slate-900">{testModal.planName} — ₹{testModal.amountInr}</h3>
            <p className="mt-2 text-xs text-slate-500">Order: {testModal.razorpayOrderId}</p>
            <div className="mt-5 flex gap-3">
              <button onClick={() => setTestModal(null)} className="flex-1 rounded-xl border border-slate-300 py-2 text-xs font-semibold">
                Cancel
              </button>
              <button
                onClick={() => verifyPayment(testModal.razorpayOrderId, testModal.testPaymentIdHint, testModal.testSignatureHint)}
                className="flex-1 rounded-xl bg-teal-600 py-2 text-xs font-semibold text-white"
              >
                Verify & Activate
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
