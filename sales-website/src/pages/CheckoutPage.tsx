import { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { Check, CreditCard, Lock, ShieldCheck } from 'lucide-react';
import { api, getSavedAuth, redirectToDashboard } from '../lib/api';
import { CheckoutOrderResponse, SubscriptionPlan } from '../types';

declare global {
  interface Window {
    Razorpay: any;
  }
}

export function CheckoutPage() {
  const [searchParams] = useSearchParams();
  const saved = getSavedAuth();

  const [plans, setPlans] = useState<SubscriptionPlan[]>([]);
  const [selectedPlanId, setSelectedPlanId] = useState(searchParams.get('planId') || '');
  const [billingCycle, setBillingCycle] = useState<'MONTHLY' | 'YEARLY'>(
    searchParams.get('cycle') === 'YEARLY' ? 'YEARLY' : 'MONTHLY'
  );
  const [loading, setLoading] = useState(true);
  const [processing, setProcessing] = useState(false);
  const [error, setError] = useState('');
  const [activatedMsg, setActivatedMsg] = useState('');
  const [testOrderModal, setTestOrderModal] = useState<CheckoutOrderResponse | null>(null);

  useEffect(() => {
    api
      .get('/public/plans')
      .then((res) => {
        const list: SubscriptionPlan[] = res.data.data || [];
        setPlans(list);
        if (!selectedPlanId && list.length > 0) {
          const popular = list.find((p) => p.popular) || list[0];
          setSelectedPlanId(popular.id);
        }
      })
      .finally(() => setLoading(false));
  }, [selectedPlanId]);

  const selectedPlan = plans.find((p) => p.id === selectedPlanId);
  const basePrice = selectedPlan
    ? billingCycle === 'YEARLY'
      ? selectedPlan.yearlyPriceInr
      : selectedPlan.monthlyPriceInr
    : 0;
  const gstAmount = Math.round(basePrice * 0.18 * 100) / 100;
  const totalAmount = Math.round((basePrice + gstAmount) * 100) / 100;

  const verifyPaymentOnBackend = async (
    razorpayOrderId: string,
    razorpayPaymentId: string,
    razorpaySignature: string
  ) => {
    setProcessing(true);
    setError('');
    try {
      await api.post('/subscriptions/checkout/verify', {
        razorpayOrderId,
        razorpayPaymentId,
        razorpaySignature,
      });
      setTestOrderModal(null);
      setActivatedMsg('Payment verified & subscription activated! Launching your Doctor Dashboard...');
      if (saved) {
        setTimeout(() => {
          redirectToDashboard(saved.accessToken, saved.refreshToken);
        }, 1200);
      }
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Payment verification failed on server.');
    } finally {
      setProcessing(false);
    }
  };

  const startCheckout = async () => {
    if (!saved) {
      setError('Please register or log in as a doctor before purchasing a subscription.');
      return;
    }
    if (!selectedPlan) return;
    setProcessing(true);
    setError('');
    try {
      const res = await api.post('/subscriptions/checkout/order', {
        planId: selectedPlan.id,
        billingCycle,
      });
      const order: CheckoutOrderResponse = res.data.data;

      if (order.testMode) {
        setTestOrderModal(order);
        setProcessing(false);
        return;
      }

      const rzp = new window.Razorpay({
        key: order.razorpayKeyId,
        amount: order.amountPaise,
        currency: order.currency,
        name: 'Den Mentor',
        description: `${order.planName} (${order.billingCycle})`,
        order_id: order.razorpayOrderId,
        prefill: {
          name: saved.user.fullName,
          email: saved.user.email,
          contact: saved.user.phone,
        },
        handler: (response: any) => {
          verifyPaymentOnBackend(
            response.razorpay_order_id,
            response.razorpay_payment_id,
            response.razorpay_signature
          );
        },
        theme: { color: '#0d9488' },
      });
      rzp.on('payment.failed', (resp: any) => {
        setError(resp?.error?.description || 'Payment failed at Razorpay gateway.');
        setProcessing(false);
      });
      rzp.open();
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Unable to initiate payment checkout.');
      setProcessing(false);
    }
  };

  if (!saved) {
    return (
      <div className="mx-auto max-w-lg px-4 py-20 text-center">
        <h1 className="text-2xl font-bold text-slate-900">Sign In Required for Checkout</h1>
        <p className="mt-2 text-sm text-slate-600">
          Please register your dental clinic or log in first so your subscription links to your organization.
        </p>
        <div className="mt-6 flex justify-center gap-3">
          <Link to="/register" className="rounded-xl bg-teal-600 px-5 py-2.5 text-sm font-semibold text-white">
            Register Clinic
          </Link>
          <Link to="/login" className="rounded-xl border border-slate-300 px-5 py-2.5 text-sm font-semibold text-slate-700">
            Doctor Login
          </Link>
        </div>
      </div>
    );
  }

  return (
    <div className="bg-slate-50 py-14">
      <div className="mx-auto max-w-5xl px-4 sm:px-6">
        <div className="mb-8 flex flex-wrap items-center justify-between gap-4">
          <div>
            <div className="text-xs font-bold uppercase tracking-widest text-teal-600">Subscription Checkout</div>
            <h1 className="mt-1 text-2xl font-bold text-slate-900">
              Activate Den Mentor for {saved.user.organizationName || saved.user.fullName}
            </h1>
          </div>
          <div className="inline-flex rounded-xl border border-slate-200 bg-white p-1">
            <button
              onClick={() => setBillingCycle('MONTHLY')}
              className={`rounded-lg px-4 py-1.5 text-xs font-semibold ${
                billingCycle === 'MONTHLY' ? 'bg-teal-600 text-white' : 'text-slate-600'
              }`}
            >
              Monthly
            </button>
            <button
              onClick={() => setBillingCycle('YEARLY')}
              className={`rounded-lg px-4 py-1.5 text-xs font-semibold ${
                billingCycle === 'YEARLY' ? 'bg-teal-600 text-white' : 'text-slate-600'
              }`}
            >
              Yearly
            </button>
          </div>
        </div>

        {error && (
          <div className="mb-6 rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-800">{error}</div>
        )}
        {activatedMsg && (
          <div className="mb-6 rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm font-semibold text-emerald-800">
            {activatedMsg}
          </div>
        )}

        {loading ? (
          <div className="text-sm text-slate-500">Loading plans...</div>
        ) : (
          <div className="grid gap-8 lg:grid-cols-12">
            <div className="space-y-4 lg:col-span-7">
              {plans.map((plan) => {
                const price = billingCycle === 'YEARLY' ? plan.yearlyPriceInr : plan.monthlyPriceInr;
                const selected = plan.id === selectedPlanId;
                return (
                  <div
                    key={plan.id}
                    onClick={() => setSelectedPlanId(plan.id)}
                    className={`cursor-pointer rounded-2xl border p-5 transition ${
                      selected
                        ? 'border-teal-600 bg-white ring-2 ring-teal-600/20'
                        : 'border-slate-200 bg-white hover:border-slate-300'
                    }`}
                  >
                    <div className="flex items-center justify-between">
                      <div>
                        <h3 className="text-lg font-bold text-slate-900">{plan.name}</h3>
                        <p className="text-xs text-slate-500">{plan.tagline}</p>
                      </div>
                      <div className="text-right">
                        <div className="text-xl font-extrabold text-slate-900">
                          ₹{Number(price).toLocaleString('en-IN')}
                        </div>
                        <div className="text-xs text-slate-400">per {billingCycle === 'YEARLY' ? 'year' : 'month'}</div>
                      </div>
                    </div>
                    <div className="mt-3 flex flex-wrap gap-2">
                      {plan.features.slice(0, 4).map((f) => (
                        <span
                          key={f}
                          className="inline-flex items-center gap-1 rounded-full bg-slate-100 px-2.5 py-0.5 text-[11px] font-medium text-slate-700"
                        >
                          <Check className="h-3 w-3 text-teal-600" />
                          {f}
                        </span>
                      ))}
                    </div>
                  </div>
                );
              })}
            </div>

            <div className="lg:col-span-5">
              <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
                <h2 className="text-lg font-bold text-slate-900">Order Summary</h2>
                <div className="mt-4 space-y-3 border-b border-slate-100 pb-4 text-sm">
                  <div className="flex justify-between">
                    <span className="text-slate-600">Selected Plan</span>
                    <span className="font-semibold text-slate-900">{selectedPlan?.name}</span>
                  </div>
                  <div className="flex justify-between">
                    <span className="text-slate-600">Billing Cycle</span>
                    <span className="font-semibold text-slate-900">{billingCycle}</span>
                  </div>
                  <div className="flex justify-between">
                    <span className="text-slate-600">Subtotal</span>
                    <span className="font-semibold text-slate-900">₹{basePrice.toLocaleString('en-IN')}</span>
                  </div>
                  <div className="flex justify-between">
                    <span className="text-slate-600">GST (18%)</span>
                    <span className="font-semibold text-slate-900">₹{gstAmount.toLocaleString('en-IN')}</span>
                  </div>
                </div>

                <div className="mt-4 flex items-center justify-between">
                  <span className="text-base font-bold text-slate-900">Total Payable</span>
                  <span className="text-2xl font-extrabold text-teal-700">
                    ₹{totalAmount.toLocaleString('en-IN')}
                  </span>
                </div>

                <button
                  onClick={startCheckout}
                  disabled={processing || !selectedPlan}
                  className="mt-6 flex w-full items-center justify-center gap-2 rounded-xl bg-teal-600 py-3.5 text-sm font-semibold text-white hover:bg-teal-700 disabled:opacity-60"
                >
                  <CreditCard className="h-4 w-4" />
                  {processing ? 'Processing...' : 'Pay Securely with Razorpay'}
                </button>

                <div className="mt-4 flex items-center justify-center gap-1.5 text-xs text-slate-500">
                  <Lock className="h-3.5 w-3.5 text-teal-600" />
                  Server-side HMAC-SHA256 signature verification
                </div>
              </div>
            </div>
          </div>
        )}
      </div>

      {/* Signed Razorpay Test-Mode Checkout Modal (shown only when live Razorpay keys are not set) */}
      {testOrderModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/60 p-4">
          <div className="w-full max-w-md rounded-2xl bg-white p-6 shadow-xl">
            <div className="flex items-center gap-2 text-teal-700">
              <ShieldCheck className="h-5 w-5" />
              <span className="text-xs font-bold uppercase tracking-wider">Razorpay Sandbox Checkout</span>
            </div>
            <h3 className="mt-2 text-lg font-bold text-slate-900">{testOrderModal.planName}</h3>
            <p className="mt-1 text-xs text-slate-500">Order ID: {testOrderModal.razorpayOrderId}</p>
            <div className="mt-4 rounded-xl bg-slate-50 p-4 text-sm">
              <div className="flex justify-between font-bold text-slate-900">
                <span>Amount</span>
                <span>₹{Number(testOrderModal.amountInr).toLocaleString('en-IN')}</span>
              </div>
              <p className="mt-2 text-xs text-slate-500">
                Live Razorpay keys are not configured in `.env`. Confirming below submits the backend-issued HMAC-SHA256
                signature to `/api/v1/subscriptions/checkout/verify` to test real server-side verification and invoice creation.
              </p>
            </div>
            <div className="mt-5 flex gap-3">
              <button
                onClick={() => setTestOrderModal(null)}
                className="flex-1 rounded-xl border border-slate-300 py-2.5 text-xs font-semibold text-slate-700"
              >
                Cancel
              </button>
              <button
                disabled={processing}
                onClick={() =>
                  verifyPaymentOnBackend(
                    testOrderModal.razorpayOrderId,
                    testOrderModal.testPaymentIdHint || 'pay_dev_001',
                    testOrderModal.testSignatureHint || ''
                  )
                }
                className="flex-1 rounded-xl bg-teal-600 py-2.5 text-xs font-semibold text-white hover:bg-teal-700"
              >
                {processing ? 'Verifying...' : 'Complete Verified Payment'}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}

