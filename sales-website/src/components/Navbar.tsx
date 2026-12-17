import { Link, useLocation } from 'react-router-dom';
import { ShieldCheck, Menu, X } from 'lucide-react';
import { useState } from 'react';
import { getSavedAuth, redirectToDashboard } from '../lib/api';

export function Navbar() {
  const [mobileOpen, setMobileOpen] = useState(false);
  const location = useLocation();
  const isHome = location.pathname === '/';
  const saved = getSavedAuth();

  const navLink = (hash: string, label: string) =>
    isHome ? (
      <a href={hash} className="text-sm font-medium text-slate-600 hover:text-teal-700 transition">
        {label}
      </a>
    ) : (
      <Link to={`/${hash}`} className="text-sm font-medium text-slate-600 hover:text-teal-700 transition">
        {label}
      </Link>
    );

  return (
    <header className="sticky top-0 z-40 border-b border-slate-200/80 bg-white/95 backdrop-blur">
      <div className="mx-auto flex max-w-7xl items-center justify-between px-4 py-3.5 sm:px-6 lg:px-8">
        <Link to="/" className="flex items-center gap-2.5">
          <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-teal-600 text-white shadow-sm">
            <ShieldCheck className="h-5 w-5" />
          </div>
          <div>
            <span className="text-lg font-bold tracking-tight text-slate-900">Den Mentor</span>
            <span className="ml-2 hidden rounded-full bg-teal-50 px-2 py-0.5 text-[11px] font-semibold text-teal-700 sm:inline-block">
              Dental SaaS
            </span>
          </div>
        </Link>

        <nav className="hidden items-center gap-7 md:flex">
          {navLink('#features', 'Features')}
          {navLink('#multi-branch', 'Multi-Branch')}
          {navLink('#patient-app', 'Patient App')}
          {navLink('#pricing', 'Pricing')}
          {navLink('#faq', 'FAQ')}
          {navLink('#contact', 'Contact')}
        </nav>

        <div className="hidden items-center gap-3 md:flex">
          {saved ? (
            <>
              <button
                onClick={() => redirectToDashboard(saved.accessToken, saved.refreshToken)}
                className="rounded-lg border border-slate-200 px-3.5 py-2 text-sm font-semibold text-slate-700 hover:bg-slate-50"
              >
                Open Dashboard
              </button>
              <Link
                to="/checkout"
                className="rounded-lg bg-teal-600 px-4 py-2 text-sm font-semibold text-white shadow-sm hover:bg-teal-700"
              >
                Manage Plan
              </Link>
            </>
          ) : (
            <>
              <Link
                to="/login"
                className="rounded-lg px-3.5 py-2 text-sm font-semibold text-slate-700 hover:bg-slate-100"
              >
                Doctor Login
              </Link>
              <Link
                to="/register"
                className="rounded-lg bg-teal-600 px-4 py-2 text-sm font-semibold text-white shadow-sm hover:bg-teal-700"
              >
                Start Your Clinic
              </Link>
            </>
          )}
        </div>

        <button
          onClick={() => setMobileOpen(!mobileOpen)}
          className="rounded-lg p-2 text-slate-600 hover:bg-slate-100 md:hidden"
          aria-label="Toggle Menu"
        >
          {mobileOpen ? <X className="h-5 w-5" /> : <Menu className="h-5 w-5" />}
        </button>
      </div>

      {mobileOpen && (
        <div className="border-t border-slate-100 bg-white px-4 py-4 md:hidden">
          <div className="flex flex-col gap-3">
            {navLink('#features', 'Features')}
            {navLink('#multi-branch', 'Multi-Branch')}
            {navLink('#patient-app', 'Patient App')}
            {navLink('#pricing', 'Pricing')}
            {navLink('#faq', 'FAQ')}
            {navLink('#contact', 'Contact')}
            <hr className="border-slate-100" />
            <Link to="/login" className="text-sm font-semibold text-slate-700" onClick={() => setMobileOpen(false)}>
              Doctor Login
            </Link>
            <Link
              to="/register"
              className="rounded-lg bg-teal-600 px-4 py-2.5 text-center text-sm font-semibold text-white"
              onClick={() => setMobileOpen(false)}
            >
              Register Clinic
            </Link>
          </div>
        </div>
      )}
    </header>
  );
}

