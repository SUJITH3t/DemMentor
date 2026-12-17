import { Link } from 'react-router-dom';
import { ShieldCheck } from 'lucide-react';

export function Footer() {
  return (
    <footer className="border-t border-slate-200 bg-slate-950 text-slate-300">
      <div className="mx-auto max-w-7xl px-4 py-12 sm:px-6 lg:px-8">
        <div className="grid gap-8 md:grid-cols-4">
          <div className="md:col-span-2">
            <div className="flex items-center gap-2.5">
              <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-teal-600 text-white">
                <ShieldCheck className="h-5 w-5" />
              </div>
              <span className="text-lg font-bold text-white">Den Mentor</span>
            </div>
            <p className="mt-3 max-w-md text-sm leading-relaxed text-slate-400">
              Built exclusively for independent dental practitioners and multi-branch dental clinic organizations.
              Private, encrypted, multi-tenant healthcare software with a connected patient mobile app.
            </p>
          </div>
          <div>
            <h4 className="text-sm font-semibold text-white">Platform</h4>
            <ul className="mt-3 space-y-2 text-sm text-slate-400">
              <li><a href="/#features" className="hover:text-teal-400">Clinical Modules</a></li>
              <li><a href="/#multi-branch" className="hover:text-teal-400">Multi-Branch Clinics</a></li>
              <li><a href="/#patient-app" className="hover:text-teal-400">Patient Mobile App</a></li>
              <li><a href="/#pricing" className="hover:text-teal-400">Subscription Plans</a></li>
            </ul>
          </div>
          <div>
            <h4 className="text-sm font-semibold text-white">Account & Legal</h4>
            <ul className="mt-3 space-y-2 text-sm text-slate-400">
              <li><Link to="/register" className="hover:text-teal-400">Doctor Registration</Link></li>
              <li><Link to="/login" className="hover:text-teal-400">Doctor Login</Link></li>
              <li><Link to="/terms" className="hover:text-teal-400">Terms of Service</Link></li>
              <li><Link to="/privacy" className="hover:text-teal-400">Privacy & HIPAA/DPDP Policy</Link></li>
            </ul>
          </div>
        </div>
        <div className="mt-10 flex flex-col items-center justify-between gap-4 border-t border-slate-800 pt-6 text-xs text-slate-500 sm:flex-row">
          <p>© {new Date().getFullYear()} Den Mentor Healthcare Technologies. All rights reserved.</p>
          <p>Exclusive Dental Clinic Management SaaS • India & Global</p>
        </div>
      </div>
    </footer>
  );
}

