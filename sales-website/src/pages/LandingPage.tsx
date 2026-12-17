import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import {
  Building2,
  CalendarCheck,
  Check,
  ChevronDown,
  FileText,
  Lock,
  MessageSquare,
  Shield,
  Smartphone,
  Sparkles,
  Stethoscope,
  Users,
  XCircle,
} from 'lucide-react';
import { api } from '../lib/api';
import { SubscriptionPlan } from '../types';

const BRANCH_DEMO = [
  {
    name: 'Coimbatore Main Branch',
    code: 'MAIN-01',
    city: 'RS Puram, Coimbatore',
    hours: '09:00 AM – 08:30 PM',
    appointmentsToday: 14,
    activeChairs: '4 Dental Chairs • 2 Staff',
    services: ['Root Canal Treatment — ₹4,500', 'Teeth Cleaning — ₹1,200', 'Dental Implant — ₹25,000'],
  },
  {
    name: 'Chennai Branch',
    code: 'BR-02',
    city: 'T Nagar, Chennai',
    hours: '09:30 AM – 08:00 PM',
    appointmentsToday: 11,
    activeChairs: '3 Dental Chairs • 2 Staff',
    services: ['Root Canal Treatment — ₹5,000', 'Teeth Whitening — ₹6,500', 'Braces — ₹32,000'],
  },
  {
    name: 'Tiruppur Branch',
    code: 'BR-03',
    city: 'Avinashi Road, Tiruppur',
    hours: '10:00 AM – 07:30 PM',
    appointmentsToday: 8,
    activeChairs: '2 Dental Chairs • 1 Staff',
    services: ['Consultation — ₹400', 'Tooth Extraction — ₹1,200', 'Crown and Bridge — ₹5,000'],
  },
];

const FAQS = [
  {
    q: 'Is my clinic and patient data isolated from other doctors on Den Mentor?',
    a: 'Yes. Every clinic organization has strict tenant isolation enforced at both the API authorization layer and PostgreSQL query level. No other doctor or Super Admin can access your private clinical notes, X-rays, or patient records.',
  },
  {
    q: 'Can I manage multiple branches under one doctor login?',
    a: 'Yes. Using the header branch switcher, you can view organization-wide metrics across all branches or filter immediately into Coimbatore Main, Chennai, or Tiruppur without logging out.',
  },
  {
    q: 'How do patients connect to my clinic on the Den Mentor Mobile App?',
    a: 'Each clinic organization receives a unique Clinic Invitation Code (e.g., DM-ARJ482). Patients download the common Den Mentor mobile app, enter your clinic code once, and access appointments, prescriptions, shared X-rays, and doctor chat.',
  },
  {
    q: 'What happens to my patient records if my subscription expires?',
    a: 'Medical and dental records are never deleted on subscription expiry. Operational mutations are paused until you renew, while existing patient records and billing/renewal controls remain preserved.',
  },
  {
    q: 'Can I configure branch-specific staff permissions?',
    a: 'Yes. You can create staff accounts assigned to specific branches and grant only the permissions they need—such as patient registration, appointment confirmation, check-in, or basic billing—while keeping restricted clinical notes doctor-only.',
  },
];

export function LandingPage() {
  const navigate = useNavigate();
  const [plans, setPlans] = useState<SubscriptionPlan[]>([]);
  const [plansLoading, setPlansLoading] = useState(true);
  const [billingCycle, setBillingCycle] = useState<'MONTHLY' | 'YEARLY'>('MONTHLY');
  const [activeBranchIdx, setActiveBranchIdx] = useState(0);
  const [activeAppTab, setActiveAppTab] = useState<'appointments' | 'rx' | 'chat'>('appointments');
  const [openFaq, setOpenFaq] = useState<number | null>(0);

  // Contact form
  const [contactForm, setContactForm] = useState({
    fullName: '',
    email: '',
    phone: '',
    clinicName: '',
    branchesCount: 1,
    message: '',
  });
  const [contactStatus, setContactStatus] = useState<'idle' | 'submitting' | 'sent' | 'error'>('idle');
  const [contactMsg, setContactMsg] = useState('');

  useEffect(() => {
    api
      .get('/public/plans')
      .then((res) => setPlans(res.data.data || []))
      .catch(() => setPlans([]))
      .finally(() => setPlansLoading(false));
  }, []);

  const handleContactSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setContactStatus('submitting');
    try {
      const res = await api.post('/public/contact', contactForm);
      setContactStatus('sent');
      setContactMsg(res.data.message || 'Thank you! Our team will contact you shortly.');
      setContactForm({ fullName: '', email: '', phone: '', clinicName: '', branchesCount: 1, message: '' });
    } catch (err: any) {
      setContactStatus('error');
      setContactMsg(err?.response?.data?.message || 'Unable to submit inquiry right now.');
    }
  };

  const selectedDemo = BRANCH_DEMO[activeBranchIdx];

  return (
    <div>
      {/* 1. HERO SECTION */}
      <section className="relative overflow-hidden bg-gradient-to-b from-teal-50/70 via-white to-white pt-14 pb-20 lg:pt-20 lg:pb-24">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <div className="grid items-center gap-12 lg:grid-cols-12">
            <div className="lg:col-span-7">
              <div className="inline-flex items-center gap-2 rounded-full border border-teal-200 bg-teal-50 px-3.5 py-1.5 text-xs font-semibold text-teal-800">
                <Sparkles className="h-3.5 w-3.5 text-teal-600" />
                Built Exclusively for Independent Dental Clinics & Multi-Branch Practices
              </div>
              <h1 className="mt-5 text-4xl font-extrabold tracking-tight text-slate-900 sm:text-5xl lg:leading-[1.12]">
                Manage Your Dental Practice Smarter with{' '}
                <span className="text-teal-600">Den Mentor</span>
              </h1>
              <p className="mt-5 max-w-2xl text-lg leading-relaxed text-slate-600">
                One platform to manage your dental clinics, patients, appointments, prescriptions, and dental records.
              </p>

              <div className="mt-8 flex flex-wrap items-center gap-4">
                <Link
                  to="/register"
                  className="rounded-xl bg-teal-600 px-6 py-3.5 text-sm font-semibold text-white shadow-md shadow-teal-600/20 hover:bg-teal-700 transition"
                >
                  Register Your Clinic
                </Link>
                <a
                  href="#pricing"
                  className="rounded-xl border border-slate-300 bg-white px-6 py-3.5 text-sm font-semibold text-slate-800 hover:bg-slate-50 transition"
                >
                  View Subscription Plans
                </a>
                <Link
                  to="/login"
                  className="px-3 py-3 text-sm font-semibold text-teal-700 hover:text-teal-800"
                >
                  Doctor Login →
                </Link>
              </div>

              <div className="mt-10 grid grid-cols-3 gap-4 border-t border-slate-200 pt-6 sm:max-w-lg">
                <div>
                  <div className="text-xl font-bold text-slate-900">100% Isolated</div>
                  <div className="text-xs text-slate-500">Multi-tenant clinic privacy</div>
                </div>
                <div>
                  <div className="text-xl font-bold text-slate-900">Multi-Branch</div>
                  <div className="text-xs text-slate-500">Instant header branch switch</div>
                </div>
                <div>
                  <div className="text-xl font-bold text-slate-900">Patient App</div>
                  <div className="text-xs text-slate-500">Connected iOS & Android care</div>
                </div>
              </div>
            </div>

            {/* Clean Clinical Operations Card Preview (No charts!) */}
            <div className="lg:col-span-5">
              <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-xl shadow-slate-200/60">
                <div className="flex items-center justify-between border-b border-slate-100 pb-3.5">
                  <div>
                    <div className="text-xs font-semibold uppercase tracking-wider text-teal-700">
                      Arjun Dental Care
                    </div>
                    <div className="text-sm font-bold text-slate-900">Doctor Operations View</div>
                  </div>
                  <span className="rounded-lg border border-teal-200 bg-teal-50 px-2.5 py-1 text-xs font-semibold text-teal-800">
                    All Branches ▼
                  </span>
                </div>

                <div className="mt-4 grid grid-cols-2 gap-3">
                  <div className="rounded-xl border border-slate-100 bg-slate-50 p-3">
                    <div className="text-xs text-slate-500">Today's Appointments</div>
                    <div className="mt-1 text-2xl font-bold text-slate-900">14</div>
                  </div>
                  <div className="rounded-xl border border-slate-100 bg-slate-50 p-3">
                    <div className="text-xs text-slate-500">Active Branches</div>
                    <div className="mt-1 text-2xl font-bold text-teal-700">3</div>
                  </div>
                </div>

                <div className="mt-4 space-y-2.5">
                  <div className="text-xs font-semibold uppercase tracking-wider text-slate-400">
                    Today's Chair Schedule
                  </div>
                  {[
                    { time: '10:00 AM', patient: 'Karthik S', proc: 'Root Canal Treatment', status: 'Confirmed' },
                    { time: '11:15 AM', patient: 'Priya N', proc: 'Teeth Cleaning', status: 'Pending' },
                    { time: '04:30 PM', patient: 'Rohan V', proc: 'Dental Implant Consult', status: 'Confirmed' },
                  ].map((item) => (
                    <div
                      key={item.time}
                      className="flex items-center justify-between rounded-xl border border-slate-100 px-3 py-2.5 text-xs"
                    >
                      <div>
                        <div className="font-semibold text-slate-800">
                          {item.time} • {item.patient}
                        </div>
                        <div className="text-slate-500">{item.proc}</div>
                      </div>
                      <span
                        className={`rounded-full px-2.5 py-0.5 font-medium ${
                          item.status === 'Confirmed'
                            ? 'bg-emerald-50 text-emerald-700'
                            : 'bg-amber-50 text-amber-700'
                        }`}
                      >
                        {item.status}
                      </span>
                    </div>
                  ))}
                </div>

                <div className="mt-4 flex items-center justify-between rounded-xl bg-sky-50 px-3.5 py-2.5 text-xs text-sky-900">
                  <span className="font-medium">Double-booking slot protection active</span>
                  <Shield className="h-4 w-4 text-sky-600" />
                </div>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* 2. ABOUT DEN MENTOR */}
      <section id="about" className="border-y border-slate-100 bg-slate-50/70 py-16">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <div className="mx-auto max-w-3xl text-center">
            <span className="text-xs font-bold uppercase tracking-widest text-teal-600">About Den Mentor</span>
            <h2 className="mt-2 text-3xl font-bold tracking-tight text-slate-900">
              Purpose-Built for Dental Clinics — Not Bloated Hospital Software
            </h2>
            <p className="mt-4 text-base leading-relaxed text-slate-600">
              General hospital ERPs bury dental practitioners under inpatient wards, ICU beds, and unnecessary analytics.
              Den Mentor is crafted strictly around dental workflows: tooth-level clinical history, chair-side appointments,
              digital prescriptions, X-ray vaults, multi-branch switching, and a unified Patient Mobile App.
            </p>
          </div>
        </div>
      </section>

      {/* 3. FEATURES SECTION */}
      <section id="features" className="py-20">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <div className="max-w-2xl">
            <span className="text-xs font-bold uppercase tracking-widest text-teal-600">Core Modules</span>
            <h2 className="mt-2 text-3xl font-bold tracking-tight text-slate-900">
              Everything Required to Run a Modern Dental Practice
            </h2>
          </div>

          <div className="mt-12 grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
            {[
              {
                icon: Building2,
                title: 'Multi-Branch Clinic Switching',
                desc: 'Add branches with independent opening hours, staff, and service pricing. Switch views instantly from the header.',
              },
              {
                icon: CalendarCheck,
                title: 'Double-Booking Proof Scheduling',
                desc: 'Backend transactional locking prevents overlapping doctor slots across appointments from staff or mobile patients.',
              },
              {
                icon: Stethoscope,
                title: 'Dental Treatments & Tooth History',
                desc: 'Track Root Canals, Implants, Crowns, custom treatments, chief complaints, and chronological dental history.',
              },
              {
                icon: FileText,
                title: 'Digital Prescriptions & PDF Print',
                desc: 'Prescribe from preloaded dental medicines with dosage, frequency, and duration. Print or share clean PDFs.',
              },
              {
                icon: Lock,
                title: 'Private X-Ray & Document Vault',
                desc: 'Store IOPA, OPG, CBCT, and before/after treatment images privately. Never exposed through public URLs.',
              },
              {
                icon: MessageSquare,
                title: 'Real-Time Doctor–Patient Chat',
                desc: 'WebSocket-powered clinical messaging and follow-up reminders directly connected to the patient mobile app.',
              },
            ].map((feat) => (
              <div
                key={feat.title}
                className="rounded-2xl border border-slate-200 bg-white p-6 hover:border-teal-300 hover:shadow-md transition"
              >
                <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-teal-50 text-teal-700">
                  <feat.icon className="h-5 w-5" />
                </div>
                <h3 className="mt-4 text-lg font-bold text-slate-900">{feat.title}</h3>
                <p className="mt-2 text-sm leading-relaxed text-slate-600">{feat.desc}</p>
              </div>
            ))}
          </div>
        </div>
      </section>

      {/* 4. HOW IT WORKS + 5. BENEFITS FOR DENTAL DOCTORS */}
      <section className="border-y border-slate-100 bg-slate-50 py-20">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <div className="grid gap-12 lg:grid-cols-2">
            <div>
              <span className="text-xs font-bold uppercase tracking-widest text-teal-600">How It Works</span>
              <h2 className="mt-2 text-3xl font-bold text-slate-900">Go Live in Four Simple Steps</h2>
              <div className="mt-8 space-y-5">
                {[
                  {
                    step: '01',
                    title: 'Register Your Clinic Organization',
                    desc: 'Create your doctor account and main clinic branch. Den Mentor automatically generates your unique Clinic Code.',
                  },
                  {
                    step: '02',
                    title: 'Choose Your Subscription Plan',
                    desc: 'Pick Starter, Professional, or Enterprise with Monthly or Yearly billing via secure Razorpay verification.',
                  },
                  {
                    step: '03',
                    title: 'Configure Branches, Services & Staff',
                    desc: 'Add additional clinic branches, set branch-specific service prices, and assign granular staff permissions.',
                  },
                  {
                    step: '04',
                    title: 'Connect Patients via Den Mentor App',
                    desc: 'Share your Clinic Code so patients can book visits, download prescriptions, view shared X-rays, and chat.',
                  },
                ].map((s) => (
                  <div key={s.step} className="flex gap-4 rounded-xl border border-slate-200 bg-white p-4">
                    <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg bg-teal-600 text-xs font-bold text-white">
                      {s.step}
                    </div>
                    <div>
                      <h4 className="font-bold text-slate-900">{s.title}</h4>
                      <p className="mt-1 text-sm text-slate-600">{s.desc}</p>
                    </div>
                  </div>
                ))}
              </div>
            </div>

            <div className="rounded-2xl border border-slate-200 bg-white p-8 shadow-sm">
              <span className="text-xs font-bold uppercase tracking-widest text-sky-600">Benefits for Doctors</span>
              <h2 className="mt-2 text-2xl font-bold text-slate-900">Why Dental Owners Switch to Den Mentor</h2>
              <ul className="mt-6 space-y-4">
                {[
                  'Zero clutter — simple cards, tables, and patient timelines instead of confusing analytical charts.',
                  'Complete organizational isolation — your patient database is yours alone.',
                  'Configurable staff access — receptionists handle check-ins without viewing restricted clinical notes.',
                  'Instant prescription PDFs & automated follow-up reminders reduce missed check-ups.',
                  'Safe data preservation — patient records are never deleted if a subscription lapses.',
                ].map((benefit) => (
                  <li key={benefit} className="flex items-start gap-3 text-sm text-slate-700">
                    <span className="mt-0.5 flex h-5 w-5 shrink-0 items-center justify-center rounded-full bg-teal-100 text-teal-700">
                      <Check className="h-3.5 w-3.5" />
                    </span>
                    <span>{benefit}</span>
                  </li>
                ))}
              </ul>
              <div className="mt-8 rounded-xl bg-teal-50 p-4 text-sm text-teal-900">
                <strong>Ready to modernize?</strong> Start with your main branch today and scale effortlessly as you open new locations.
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* 6. MULTIPLE CLINIC BRANCH MANAGEMENT EXPLANATION */}
      <section id="multi-branch" className="py-20">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <div className="grid items-center gap-12 lg:grid-cols-12">
            <div className="lg:col-span-5">
              <span className="text-xs font-bold uppercase tracking-widest text-teal-600">
                Multi-Branch Architecture
              </span>
              <h2 className="mt-2 text-3xl font-bold text-slate-900">
                Switch Clinic Branches Without Logging Out
              </h2>
              <p className="mt-4 text-sm leading-relaxed text-slate-600">
                Whether you run a single practice or an organization like <strong>Arjun Dental Care</strong> across
                Coimbatore, Chennai, and Tiruppur, Den Mentor keeps each branch's staff, schedules, and service pricing
                organized under one unified login.
              </p>
              <div className="mt-6 space-y-2.5">
                {BRANCH_DEMO.map((branch, idx) => (
                  <button
                    key={branch.code}
                    onClick={() => setActiveBranchIdx(idx)}
                    className={`flex w-full items-center justify-between rounded-xl border px-4 py-3 text-left transition ${
                      activeBranchIdx === idx
                        ? 'border-teal-600 bg-teal-50/80 text-teal-950'
                        : 'border-slate-200 bg-white text-slate-700 hover:bg-slate-50'
                    }`}
                  >
                    <div>
                      <div className="text-sm font-bold">{branch.name}</div>
                      <div className="text-xs text-slate-500">{branch.city}</div>
                    </div>
                    <span className="rounded-md bg-white px-2 py-0.5 text-xs font-semibold text-slate-600 border border-slate-200">
                      {branch.code}
                    </span>
                  </button>
                ))}
              </div>
            </div>

            <div className="lg:col-span-7">
              <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-lg shadow-slate-200/50">
                <div className="flex flex-wrap items-center justify-between gap-4 border-b border-slate-100 pb-4">
                  <div>
                    <div className="text-xs font-semibold text-teal-600">SELECTED BRANCH VIEW</div>
                    <h3 className="text-xl font-bold text-slate-900">{selectedDemo.name}</h3>
                    <p className="text-xs text-slate-500">{selectedDemo.city} • {selectedDemo.hours}</p>
                  </div>
                  <div className="rounded-xl bg-slate-900 px-3.5 py-2 text-xs font-semibold text-white">
                    {selectedDemo.appointmentsToday} Today's Visits
                  </div>
                </div>

                <div className="mt-5 grid gap-4 sm:grid-cols-2">
                  <div className="rounded-xl border border-slate-100 bg-slate-50 p-4">
                    <div className="flex items-center gap-2 text-xs font-semibold text-slate-500">
                      <Users className="h-4 w-4 text-teal-600" />
                      Branch Setup
                    </div>
                    <div className="mt-2 text-sm font-semibold text-slate-900">{selectedDemo.activeChairs}</div>
                    <div className="mt-1 text-xs text-slate-500">Branch-scoped staff permissions active</div>
                  </div>
                  <div className="rounded-xl border border-slate-100 bg-slate-50 p-4">
                    <div className="flex items-center gap-2 text-xs font-semibold text-slate-500">
                      <Stethoscope className="h-4 w-4 text-sky-600" />
                      Branch-Specific Pricing
                    </div>
                    <ul className="mt-2 space-y-1 text-xs font-medium text-slate-700">
                      {selectedDemo.services.map((s) => (
                        <li key={s}>{s}</li>
                      ))}
                    </ul>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* 7. PATIENT MOBILE APPLICATION PREVIEW */}
      <section id="patient-app" className="border-y border-slate-100 bg-slate-900 py-20 text-white">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <div className="grid items-center gap-12 lg:grid-cols-12">
            <div className="lg:col-span-6">
              <div className="inline-flex items-center gap-2 rounded-full bg-teal-500/20 px-3 py-1 text-xs font-semibold text-teal-300">
                <Smartphone className="h-3.5 w-3.5" />
                Flutter Patient Mobile Application
              </div>
              <h2 className="mt-4 text-3xl font-bold">
                Give Every Patient Their Own Dental Companion App
              </h2>
              <p className="mt-4 text-sm leading-relaxed text-slate-300">
                Patients connect to your clinic using your unique invitation code. They can book appointments across your
                branches, view shared X-rays and treatment history, download prescriptions, and chat securely with you.
              </p>

              <div className="mt-7 flex flex-wrap gap-2">
                {[
                  { id: 'appointments', label: 'Appointments' },
                  { id: 'rx', label: 'Prescriptions & X-Rays' },
                  { id: 'chat', label: 'Doctor Chat' },
                ].map((tab) => (
                  <button
                    key={tab.id}
                    onClick={() => setActiveAppTab(tab.id as any)}
                    className={`rounded-lg px-4 py-2 text-xs font-semibold transition ${
                      activeAppTab === tab.id
                        ? 'bg-teal-500 text-white'
                        : 'bg-slate-800 text-slate-300 hover:bg-slate-700'
                    }`}
                  >
                    {tab.label}
                  </button>
                ))}
              </div>
            </div>

            <div className="lg:col-span-6 flex justify-center">
              <div className="w-full max-w-xs rounded-[2rem] border-4 border-slate-700 bg-white p-4 text-slate-900 shadow-2xl">
                <div className="mx-auto mb-3 h-1.5 w-14 rounded-full bg-slate-200" />
                <div className="rounded-xl bg-teal-600 p-3.5 text-white">
                  <div className="text-[11px] text-teal-100">Connected Clinic • DM-ARJ482</div>
                  <div className="text-sm font-bold">Arjun Dental Care</div>
                </div>

                {activeAppTab === 'appointments' && (
                  <div className="mt-4 space-y-2.5 text-xs">
                    <div className="font-semibold text-slate-500">UPCOMING VISIT</div>
                    <div className="rounded-xl border border-slate-200 p-3">
                      <div className="font-bold text-slate-900">Root Canal Follow-up</div>
                      <div className="mt-1 text-slate-500">Coimbatore Main • Tomorrow, 10:30 AM</div>
                      <span className="mt-2 inline-block rounded-full bg-emerald-50 px-2 py-0.5 font-semibold text-emerald-700">
                        Confirmed
                      </span>
                    </div>
                    <div className="rounded-xl bg-teal-50 p-3 text-center font-semibold text-teal-800">
                      + Book New Appointment
                    </div>
                  </div>
                )}

                {activeAppTab === 'rx' && (
                  <div className="mt-4 space-y-2.5 text-xs">
                    <div className="font-semibold text-slate-500">MY PRESCRIPTIONS</div>
                    <div className="rounded-xl border border-slate-200 p-3">
                      <div className="font-bold text-slate-900">RX-482910 • Dr. Arjun</div>
                      <div className="mt-1 text-slate-600">Amoxicillin 500mg — 1-0-1 (5 days)</div>
                      <div className="mt-2 font-semibold text-teal-700">Download Prescription PDF ↓</div>
                    </div>
                    <div className="rounded-xl border border-slate-200 p-3">
                      <div className="font-bold text-slate-900">Shared X-Ray • IOPA #46</div>
                      <div className="text-slate-500">Private encrypted preview available</div>
                    </div>
                  </div>
                )}

                {activeAppTab === 'chat' && (
                  <div className="mt-4 space-y-2 text-xs">
                    <div className="font-semibold text-slate-500">SECURE DOCTOR CHAT</div>
                    <div className="rounded-xl bg-slate-100 p-2.5 text-slate-800">
                      Hello Doctor, mild sensitivity after yesterday's filling. Is that normal?
                    </div>
                    <div className="ml-6 rounded-xl bg-teal-600 p-2.5 text-white">
                      Yes, mild sensitivity for 24-48h is normal. Continue the prescribed gel and avoid very cold drinks.
                    </div>
                  </div>
                )}
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* 8 & 9. PRICING AND SUBSCRIPTION PLANS (MONTHLY / YEARLY) */}
      <section id="pricing" className="py-20">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <div className="text-center">
            <span className="text-xs font-bold uppercase tracking-widest text-teal-600">Transparent Pricing</span>
            <h2 className="mt-2 text-3xl font-bold text-slate-900">Plans That Grow With Your Dental Practice</h2>
            <p className="mt-3 text-sm text-slate-600">
              All plan pricing and limits are managed dynamically by Den Mentor. Upgrade or downgrade anytime.
            </p>

            <div className="mt-7 inline-flex items-center rounded-xl border border-slate-200 bg-slate-100 p-1">
              <button
                onClick={() => setBillingCycle('MONTHLY')}
                className={`rounded-lg px-4 py-2 text-xs font-semibold transition ${
                  billingCycle === 'MONTHLY' ? 'bg-white text-slate-900 shadow-sm' : 'text-slate-600'
                }`}
              >
                Monthly Billing
              </button>
              <button
                onClick={() => setBillingCycle('YEARLY')}
                className={`rounded-lg px-4 py-2 text-xs font-semibold transition ${
                  billingCycle === 'YEARLY' ? 'bg-white text-slate-900 shadow-sm' : 'text-slate-600'
                }`}
              >
                Yearly Billing <span className="ml-1 text-teal-600">(Save ~17%)</span>
              </button>
            </div>
          </div>

          {plansLoading ? (
            <div className="mt-12 text-center text-sm text-slate-500">Loading subscription plans...</div>
          ) : (
            <div className="mt-12 grid gap-8 lg:grid-cols-3">
              {plans.map((plan) => {
                const price = billingCycle === 'YEARLY' ? plan.yearlyPriceInr : plan.monthlyPriceInr;
                return (
                  <div
                    key={plan.id}
                    className={`flex flex-col rounded-2xl border p-7 ${
                      plan.popular
                        ? 'border-teal-600 bg-white shadow-xl shadow-teal-600/10 ring-1 ring-teal-600'
                        : 'border-slate-200 bg-white'
                    }`}
                  >
                    <div className="flex items-center justify-between">
                      <h3 className="text-xl font-bold text-slate-900">{plan.name}</h3>
                      {plan.popular && (
                        <span className="rounded-full bg-teal-50 px-3 py-1 text-xs font-bold text-teal-700">
                          Most Popular
                        </span>
                      )}
                    </div>
                    <p className="mt-2 text-sm text-slate-600">{plan.tagline}</p>

                    <div className="mt-6 flex items-baseline gap-1">
                      <span className="text-4xl font-extrabold text-slate-900">
                        ₹{Number(price).toLocaleString('en-IN')}
                      </span>
                      <span className="text-sm text-slate-500">
                        / {billingCycle === 'YEARLY' ? 'year' : 'month'}
                      </span>
                    </div>
                    <div className="mt-1 text-xs text-slate-400">+ 18% GST • Razorpay verified</div>

                    <ul className="mt-6 flex-1 space-y-3 border-t border-slate-100 pt-6 text-sm text-slate-700">
                      {plan.features.map((f) => (
                        <li key={f} className="flex items-start gap-2.5">
                          <Check className="mt-0.5 h-4 w-4 shrink-0 text-teal-600" />
                          <span>{f}</span>
                        </li>
                      ))}
                      <li className="flex items-start gap-2.5">
                        {plan.doctorPatientChatEnabled ? (
                          <Check className="mt-0.5 h-4 w-4 shrink-0 text-teal-600" />
                        ) : (
                          <XCircle className="mt-0.5 h-4 w-4 shrink-0 text-slate-300" />
                        )}
                        <span className={plan.doctorPatientChatEnabled ? '' : 'text-slate-400'}>
                          Doctor–Patient Real-Time Chat
                        </span>
                      </li>
                      <li className="flex items-start gap-2.5">
                        {plan.xrayDocumentVaultEnabled ? (
                          <Check className="mt-0.5 h-4 w-4 shrink-0 text-teal-600" />
                        ) : (
                          <XCircle className="mt-0.5 h-4 w-4 shrink-0 text-slate-300" />
                        )}
                        <span className={plan.xrayDocumentVaultEnabled ? '' : 'text-slate-400'}>
                          Private X-Ray & Document Vault
                        </span>
                      </li>
                    </ul>

                    <button
                      onClick={() => navigate(`/register?planId=${plan.id}&cycle=${billingCycle}`)}
                      className={`mt-8 w-full rounded-xl py-3 text-sm font-semibold transition ${
                        plan.popular
                          ? 'bg-teal-600 text-white hover:bg-teal-700'
                          : 'bg-slate-900 text-white hover:bg-slate-800'
                      }`}
                    >
                      Select {plan.name}
                    </button>
                  </div>
                );
              })}
            </div>
          )}
        </div>
      </section>

      {/* 10. FAQ SECTION */}
      <section id="faq" className="border-t border-slate-100 bg-slate-50 py-20">
        <div className="mx-auto max-w-4xl px-4 sm:px-6 lg:px-8">
          <div className="text-center">
            <span className="text-xs font-bold uppercase tracking-widest text-teal-600">FAQ</span>
            <h2 className="mt-2 text-3xl font-bold text-slate-900">Frequently Asked Questions</h2>
          </div>

          <div className="mt-10 space-y-3">
            {FAQS.map((item, idx) => (
              <div key={item.q} className="rounded-xl border border-slate-200 bg-white">
                <button
                  onClick={() => setOpenFaq(openFaq === idx ? null : idx)}
                  className="flex w-full items-center justify-between px-5 py-4 text-left text-sm font-bold text-slate-900"
                >
                  <span>{item.q}</span>
                  <ChevronDown
                    className={`h-4 w-4 shrink-0 text-slate-500 transition ${openFaq === idx ? 'rotate-180' : ''}`}
                  />
                </button>
                {openFaq === idx && (
                  <div className="border-t border-slate-100 px-5 py-3.5 text-sm leading-relaxed text-slate-600">
                    {item.a}
                  </div>
                )}
              </div>
            ))}
          </div>
        </div>
      </section>

      {/* 11. CONTACT US */}
      <section id="contact" className="py-20">
        <div className="mx-auto max-w-5xl px-4 sm:px-6 lg:px-8">
          <div className="grid gap-10 rounded-3xl border border-slate-200 bg-white p-8 shadow-sm lg:grid-cols-12 lg:p-10">
            <div className="lg:col-span-5">
              <span className="text-xs font-bold uppercase tracking-widest text-teal-600">Contact Us</span>
              <h2 className="mt-2 text-2xl font-bold text-slate-900">Talk to Our Dental SaaS Onboarding Team</h2>
              <p className="mt-3 text-sm leading-relaxed text-slate-600">
                Have multiple clinic branches or custom onboarding questions? Send us a message and our team will assist you.
              </p>
              <div className="mt-6 space-y-2 text-sm text-slate-700">
                <div><strong>Email:</strong> support@denmentor.com</div>
                <div><strong>Phone:</strong> +91 98765 43210</div>
                <div><strong>Hours:</strong> Mon – Sat, 9:00 AM – 7:00 PM IST</div>
              </div>
            </div>

            <form onSubmit={handleContactSubmit} className="space-y-4 lg:col-span-7">
              <div className="grid gap-4 sm:grid-cols-2">
                <input
                  required
                  type="text"
                  placeholder="Doctor / Contact Name"
                  value={contactForm.fullName}
                  onChange={(e) => setContactForm({ ...contactForm, fullName: e.target.value })}
                  className="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm focus:border-teal-600 focus:outline-none"
                />
                <input
                  required
                  type="email"
                  placeholder="Email Address"
                  value={contactForm.email}
                  onChange={(e) => setContactForm({ ...contactForm, email: e.target.value })}
                  className="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm focus:border-teal-600 focus:outline-none"
                />
              </div>
              <div className="grid gap-4 sm:grid-cols-2">
                <input
                  type="text"
                  placeholder="Phone Number"
                  value={contactForm.phone}
                  onChange={(e) => setContactForm({ ...contactForm, phone: e.target.value })}
                  className="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm focus:border-teal-600 focus:outline-none"
                />
                <input
                  type="text"
                  placeholder="Clinic Name"
                  value={contactForm.clinicName}
                  onChange={(e) => setContactForm({ ...contactForm, clinicName: e.target.value })}
                  className="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm focus:border-teal-600 focus:outline-none"
                />
              </div>
              <textarea
                required
                rows={3}
                placeholder="Tell us about your clinic branches and requirements..."
                value={contactForm.message}
                onChange={(e) => setContactForm({ ...contactForm, message: e.target.value })}
                className="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm focus:border-teal-600 focus:outline-none"
              />
              {contactStatus === 'sent' && (
                <div className="rounded-xl bg-emerald-50 p-3 text-xs font-medium text-emerald-800">{contactMsg}</div>
              )}
              {contactStatus === 'error' && (
                <div className="rounded-xl bg-rose-50 p-3 text-xs font-medium text-rose-800">{contactMsg}</div>
              )}
              <button
                type="submit"
                disabled={contactStatus === 'submitting'}
                className="rounded-xl bg-teal-600 px-6 py-3 text-sm font-semibold text-white hover:bg-teal-700 disabled:opacity-60"
              >
                {contactStatus === 'submitting' ? 'Sending...' : 'Send Inquiry'}
              </button>
            </form>
          </div>
        </div>
      </section>
    </div>
  );
}

