export function TermsPage() {
  return (
    <div className="mx-auto max-w-4xl px-4 py-16 sm:px-6 lg:px-8">
      <h1 className="text-3xl font-bold text-slate-900">Terms of Service</h1>
      <p className="mt-2 text-sm text-slate-500">Effective Date: December 2026</p>
      <div className="mt-8 space-y-6 text-sm leading-relaxed text-slate-700">
        <section>
          <h2 className="text-lg font-bold text-slate-900">1. SaaS Platform License</h2>
          <p className="mt-2">
            Den Mentor grants independent dental doctors and dental clinic organizations a non-exclusive,
            subscription-based license to access the Den Mentor Doctor Dashboard and connected Patient Mobile App.
          </p>
        </section>
        <section>
          <h2 className="text-lg font-bold text-slate-900">2. Multi-Tenant Data Ownership</h2>
          <p className="mt-2">
            Each dental clinic organization retains full ownership of its patient records, dental histories,
            prescriptions, and uploaded radiographs. Den Mentor strictly isolates organizational data and never
            permits cross-clinic access.
          </p>
        </section>
        <section>
          <h2 className="text-lg font-bold text-slate-900">3. Subscription Billing & Expiry</h2>
          <p className="mt-2">
            Subscriptions are billed monthly or yearly via Razorpay. If a subscription expires, operational mutations
            are paused until renewal, while existing medical and dental records remain safely preserved and accessible
            in read-only mode.
          </p>
        </section>
      </div>
    </div>
  );
}

export function PrivacyPage() {
  return (
    <div className="mx-auto max-w-4xl px-4 py-16 sm:px-6 lg:px-8">
      <h1 className="text-3xl font-bold text-slate-900">Privacy & Medical Data Protection Policy</h1>
      <p className="mt-2 text-sm text-slate-500">Effective Date: December 2026</p>
      <div className="mt-8 space-y-6 text-sm leading-relaxed text-slate-700">
        <section>
          <h2 className="text-lg font-bold text-slate-900">1. Sensitive Dental & Health Data</h2>
          <p className="mt-2">
            Dental X-rays, clinical notes, and patient documents are stored in private, non-public storage vaults.
            Every document download requires authenticated JWT authorization and verified organization or patient ownership.
          </p>
        </section>
        <section>
          <h2 className="text-lg font-bold text-slate-900">2. Role-Based & Branch-Level Access</h2>
          <p className="mt-2">
            Super Admin platform operators manage subscriptions and plans without automatic access to private patient
            clinical notes. Branch staff only access branches and permissions explicitly granted by the clinic owner doctor.
          </p>
        </section>
        <section>
          <h2 className="text-lg font-bold text-slate-900">3. Audit Logging & Encryption</h2>
          <p className="mt-2">
            All authentication events, prescription creations, clinical updates, and payment verifications are recorded
            in immutable audit logs. Passwords are hashed using BCrypt and payments are verified server-side via HMAC-SHA256.
          </p>
        </section>
      </div>
    </div>
  );
}

