import { useEffect, useState } from 'react';
import { Bell, Calendar, Download, FileText, LogOut, MessageSquare, Send, ShieldCheck, Stethoscope } from 'lucide-react';
import { api, API_BASE_URL } from '../lib/api';

export function PatientPortalPage() {
  const [token, setToken] = useState<string | null>(() => localStorage.getItem('dm_patient_web_token'));
  const [user, setUser] = useState<any>(() => {
    const raw = localStorage.getItem('dm_patient_web_user');
    return raw ? JSON.parse(raw) : null;
  });

  const [isRegister, setIsRegister] = useState(false);
  const [authForm, setAuthForm] = useState({ fullName: '', email: '', phone: '', password: '', clinicCode: '' });
  const [authError, setAuthError] = useState('');

  const [tab, setTab] = useState<'home' | 'appointments' | 'history' | 'prescriptions' | 'chat' | 'notifications'>('home');
  const [clinics, setClinics] = useState<any[]>([]);
  const [appointments, setAppointments] = useState<any[]>([]);
  const [history, setHistory] = useState<any[]>([]);
  const [treatments, setTreatments] = useState<any[]>([]);
  const [prescriptions, setPrescriptions] = useState<any[]>([]);
  const [followUps, setFollowUps] = useState<any[]>([]);
  const [notifications, setNotifications] = useState<any[]>([]);
  const [clinicCodeInput, setClinicCodeInput] = useState('');
  const [msg, setMsg] = useState('');
  const [error, setError] = useState('');

  // Booking
  const [bookBranchId, setBookBranchId] = useState('');
  const [bookDate, setBookDate] = useState(new Date(Date.now() + 86400000).toISOString().slice(0, 10));
  const [bookTime, setBookTime] = useState('10:30');
  const [bookService, setBookService] = useState('Consultation');
  const [bookNotes, setBookNotes] = useState('');

  // Chat
  const [conversation, setConversation] = useState<any>(null);
  const [chatMessages, setChatMessages] = useState<any[]>([]);
  const [chatText, setChatText] = useState('');

  const pHeaders = token ? { Authorization: `Bearer ${token}` } : {};

  const loadAll = async () => {
    if (!token) return;
    try {
      const [cRes, aRes, hRes, tRes, pRes, fRes, nRes] = await Promise.all([
        api.get('/patient/clinics', { headers: pHeaders }),
        api.get('/patient/appointments', { headers: pHeaders }),
        api.get('/patient/dental-history', { headers: pHeaders }),
        api.get('/patient/treatments', { headers: pHeaders }),
        api.get('/patient/prescriptions', { headers: pHeaders }),
        api.get('/patient/follow-ups', { headers: pHeaders }),
        api.get('/notifications', { headers: pHeaders }),
      ]);
      const cList = cRes.data.data || [];
      setClinics(cList);
      setAppointments(aRes.data.data || []);
      setHistory(hRes.data.data || []);
      setTreatments(tRes.data.data || []);
      setPrescriptions(pRes.data.data || []);
      setFollowUps(fRes.data.data || []);
      setNotifications(nRes.data.data || []);
      if (cList.length > 0 && cList[0].branches?.length > 0 && !bookBranchId) {
        setBookBranchId(cList[0].branches[0].id);
      }
    } catch {
      // ignore
    }
  };

  useEffect(() => {
    if (token) loadAll();
  }, [token]);

  const handleAuth = async (e: React.FormEvent) => {
    e.preventDefault();
    setAuthError('');
    try {
      const url = isRegister ? '/auth/register/patient' : '/auth/login';
      const res = await api.post(url, authForm);
      const data = res.data.data;
      if (data.user.role !== 'PATIENT') {
        setAuthError('Please use a Patient account here (Doctors should use Doctor Login).');
        return;
      }
      localStorage.setItem('dm_patient_web_token', data.accessToken);
      localStorage.setItem('dm_patient_web_user', JSON.stringify(data.user));
      setToken(data.accessToken);
      setUser(data.user);
    } catch (err: any) {
      setAuthError(err?.response?.data?.message || 'Authentication failed');
    }
  };

  const logout = () => {
    localStorage.removeItem('dm_patient_web_token');
    localStorage.removeItem('dm_patient_web_user');
    setToken(null);
    setUser(null);
  };

  const connectClinic = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setMsg('');
    try {
      await api.post('/patient/clinics/connect', { clinicCode: clinicCodeInput.trim() }, { headers: pHeaders });
      setClinicCodeInput('');
      setMsg('Connected to dental clinic!');
      await loadAll();
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Invalid clinic code');
    }
  };

  const bookAppointment = async (e: React.FormEvent) => {
    e.preventDefault();
    if (clinics.length === 0) return;
    setError('');
    setMsg('');
    try {
      await api.post(
        '/patient/appointments',
        {
          organizationId: clinics[0].organizationId,
          branchId: bookBranchId || clinics[0].branches[0]?.id,
          serviceName: bookService,
          appointmentDate: bookDate,
          startTime: `${bookTime}:00`,
          notes: bookNotes,
        },
        { headers: pHeaders }
      );
      setBookNotes('');
      setMsg('Appointment requested successfully!');
      await loadAll();
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Unable to book appointment');
    }
  };

  const openChat = async () => {
    setTab('chat');
    if (clinics.length === 0) return;
    try {
      const convRes = await api.post(`/patient/chat/start/${clinics[0].organizationId}`, {}, { headers: pHeaders });
      const conv = convRes.data.data;
      setConversation(conv);
      const msgsRes = await api.get(`/chat/conversations/${conv.id}/messages`, { headers: pHeaders });
      setChatMessages(msgsRes.data.data || []);
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Chat unavailable');
    }
  };

  const sendChat = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!conversation || !chatText.trim()) return;
    try {
      const res = await api.post(
        '/chat/messages',
        { conversationId: conversation.id, content: chatText.trim() },
        { headers: pHeaders }
      );
      setChatMessages((prev) => [...prev, res.data.data]);
      setChatText('');
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Failed sending message');
    }
  };

  const downloadRxPdf = async (rxId: string, rxNum: string) => {
    const res = await fetch(`${API_BASE_URL}/patient/prescriptions/${rxId}/pdf`, {
      headers: { Authorization: `Bearer ${token}` },
    });
    const blob = await res.blob();
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `${rxNum}.pdf`;
    a.click();
  };

  if (!token) {
    return (
      <div className="bg-slate-50 py-16">
        <div className="mx-auto max-w-md px-4">
          <div className="rounded-2xl border border-slate-200 bg-white p-8 shadow-sm">
            <div className="flex items-center gap-2 text-teal-700 font-bold text-sm">
              <ShieldCheck className="h-5 w-5" /> Den Mentor Patient Portal
            </div>
            <h1 className="mt-2 text-2xl font-bold text-slate-900">
              {isRegister ? 'Patient Registration' : 'Patient Login'}
            </h1>
            {authError && <div className="mt-3 rounded-xl bg-rose-50 p-3 text-xs text-rose-800">{authError}</div>}
            <form onSubmit={handleAuth} className="mt-5 space-y-3.5">
              {isRegister && (
                <>
                  <input required placeholder="Full Name" value={authForm.fullName} onChange={(e) => setAuthForm({ ...authForm, fullName: e.target.value })} className="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm" />
                  <input required placeholder="Mobile Number" value={authForm.phone} onChange={(e) => setAuthForm({ ...authForm, phone: e.target.value })} className="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm" />
                </>
              )}
              <input required type="email" placeholder="Email Address" value={authForm.email} onChange={(e) => setAuthForm({ ...authForm, email: e.target.value })} className="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm" />
              <input required type="password" placeholder="Password" value={authForm.password} onChange={(e) => setAuthForm({ ...authForm, password: e.target.value })} className="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm" />
              {isRegister && (
                <input placeholder="Clinic Code (e.g. DM-AFVZE7)" value={authForm.clinicCode} onChange={(e) => setAuthForm({ ...authForm, clinicCode: e.target.value })} className="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm" />
              )}
              <button type="submit" className="w-full rounded-xl bg-teal-600 py-3 text-sm font-semibold text-white hover:bg-teal-700">
                {isRegister ? 'Create Patient Account' : 'Sign In'}
              </button>
            </form>
            <button onClick={() => setIsRegister(!isRegister)} className="mt-4 w-full text-center text-xs font-semibold text-teal-700">
              {isRegister ? 'Already registered? Sign In' : 'New patient? Register with Clinic Code'}
            </button>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="bg-slate-50 min-h-[80vh] py-8">
      <div className="mx-auto max-w-6xl px-4 space-y-6">
        <div className="flex flex-wrap items-center justify-between gap-4 rounded-2xl border border-slate-200 bg-white p-5">
          <div>
            <div className="text-xs font-bold uppercase text-teal-600">Patient Portal</div>
            <h1 className="text-xl font-bold text-slate-900">Welcome, {user?.fullName}</h1>
          </div>
          <div className="flex flex-wrap gap-2">
            {[
              { id: 'home', label: 'Home', icon: ShieldCheck },
              { id: 'appointments', label: 'Appointments', icon: Calendar },
              { id: 'history', label: 'Dental History', icon: Stethoscope },
              { id: 'prescriptions', label: 'Prescriptions', icon: FileText },
              { id: 'chat', label: 'Doctor Chat', icon: MessageSquare },
              { id: 'notifications', label: `Alerts (${notifications.filter((n) => !n.read).length})`, icon: Bell },
            ].map((t) => (
              <button
                key={t.id}
                onClick={() => (t.id === 'chat' ? openChat() : setTab(t.id as any))}
                className={`inline-flex items-center gap-1.5 rounded-xl px-3.5 py-2 text-xs font-semibold ${
                  tab === t.id ? 'bg-teal-600 text-white' : 'bg-slate-100 text-slate-700'
                }`}
              >
                <t.icon className="h-3.5 w-3.5" /> {t.label}
              </button>
            ))}
            <button onClick={logout} className="inline-flex items-center gap-1 rounded-xl border border-rose-200 px-3 py-2 text-xs font-semibold text-rose-700">
              <LogOut className="h-3.5 w-3.5" /> Logout
            </button>
          </div>
        </div>

        {error && <div className="rounded-xl bg-rose-50 p-3 text-sm text-rose-800">{error}</div>}
        {msg && <div className="rounded-xl bg-emerald-50 p-3 text-sm text-emerald-800">{msg}</div>}

        {tab === 'home' && (
          <div className="grid gap-6 md:grid-cols-2">
            <div className="rounded-2xl border border-slate-200 bg-white p-6 space-y-4">
              <h2 className="font-bold text-slate-900">Connected Dental Clinic</h2>
              {clinics.length === 0 ? (
                <form onSubmit={connectClinic} className="space-y-3">
                  <p className="text-xs text-slate-500">Enter the Clinic Code shared by your dentist (e.g., DM-AFVZE7).</p>
                  <input required placeholder="Clinic Code" value={clinicCodeInput} onChange={(e) => setClinicCodeInput(e.target.value)} className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm" />
                  <button type="submit" className="rounded-xl bg-teal-600 px-4 py-2 text-xs font-semibold text-white">Connect Clinic</button>
                </form>
              ) : (
                <div className="rounded-xl bg-teal-50 p-4">
                  <div className="text-xs font-bold text-teal-700">{clinics[0].clinicCode}</div>
                  <div className="text-lg font-bold text-slate-900">{clinics[0].organizationName}</div>
                  <div className="text-xs text-slate-600">Dr. {clinics[0].doctorName} • {clinics[0].clinicPhone}</div>
                </div>
              )}
            </div>

            <div className="rounded-2xl border border-slate-200 bg-white p-6 space-y-3">
              <h2 className="font-bold text-slate-900">Upcoming Follow-Ups ({followUps.length})</h2>
              {followUps.length === 0 ? (
                <p className="text-xs text-slate-400">No follow-ups scheduled.</p>
              ) : (
                followUps.map((f) => (
                  <div key={f.id} className="rounded-xl border border-slate-100 p-3 text-xs">
                    <div className="font-bold">{f.followUpDate} • {f.status}</div>
                    <div className="text-slate-600">{f.instructions}</div>
                  </div>
                ))
              )}
            </div>
          </div>
        )}

        {tab === 'appointments' && (
          <div className="grid gap-6 lg:grid-cols-12">
            <div className="space-y-3 lg:col-span-7">
              {appointments.map((a) => (
                <div key={a.id} className="rounded-2xl border border-slate-200 bg-white p-4 flex justify-between items-center text-xs">
                  <div>
                    <div className="font-bold text-sm text-slate-900">{a.serviceName || 'Dental Visit'}</div>
                    <div className="text-slate-500">{a.appointmentDate} at {a.startTime} • {a.branchName}</div>
                  </div>
                  <span className="rounded-full bg-slate-100 px-3 py-1 font-semibold">{a.status}</span>
                </div>
              ))}
            </div>
            {clinics.length > 0 && (
              <form onSubmit={bookAppointment} className="rounded-2xl border border-slate-200 bg-white p-5 space-y-3 lg:col-span-5 h-fit">
                <h2 className="font-bold text-slate-900">Book Appointment</h2>
                <select value={bookBranchId} onChange={(e) => setBookBranchId(e.target.value)} className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm">
                  {clinics[0].branches.map((b: any) => (
                    <option key={b.id} value={b.id}>{b.name}</option>
                  ))}
                </select>
                <input placeholder="Service (e.g., Consultation)" value={bookService} onChange={(e) => setBookService(e.target.value)} className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm" />
                <div className="grid grid-cols-2 gap-2">
                  <input type="date" value={bookDate} onChange={(e) => setBookDate(e.target.value)} className="rounded-xl border border-slate-300 px-3 py-2 text-sm" />
                  <input type="time" value={bookTime} onChange={(e) => setBookTime(e.target.value)} className="rounded-xl border border-slate-300 px-3 py-2 text-sm" />
                </div>
                <textarea rows={2} placeholder="Notes" value={bookNotes} onChange={(e) => setBookNotes(e.target.value)} className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm" />
                <button type="submit" className="w-full rounded-xl bg-teal-600 py-2.5 text-xs font-semibold text-white">Request Appointment</button>
              </form>
            )}
          </div>
        )}

        {tab === 'history' && (
          <div className="space-y-4">
            <h2 className="font-bold text-slate-900">Dental History & Treatments (Read-Only)</h2>
            {history.map((h) => (
              <div key={h.id} className="rounded-2xl border border-slate-200 bg-white p-4 text-xs">
                <div className="font-bold text-teal-700">{h.visitDate} • {h.branchName}</div>
                <div className="mt-1 font-bold text-sm text-slate-900">{h.chiefComplaint}</div>
                {h.examinationNotes && <div className="mt-1 text-slate-600">{h.examinationNotes}</div>}
              </div>
            ))}
            {treatments.map((t) => (
              <div key={t.id} className="rounded-2xl border border-slate-200 bg-white p-4 text-xs flex justify-between">
                <div>
                  <div className="font-bold text-sm">{t.treatmentName}</div>
                  <div className="text-slate-500">{t.treatmentDate} • {t.status}</div>
                </div>
                <div className="font-bold">₹{t.treatmentCost}</div>
              </div>
            ))}
          </div>
        )}

        {tab === 'prescriptions' && (
          <div className="space-y-3">
            {prescriptions.map((rx) => (
              <div key={rx.id} className="rounded-2xl border border-slate-200 bg-white p-5">
                <div className="flex justify-between items-center">
                  <div>
                    <div className="font-bold text-slate-900">{rx.prescriptionNumber} • {rx.prescriptionDate}</div>
                    <div className="text-xs text-slate-500">Dr. {rx.doctorName} • {rx.branchName}</div>
                  </div>
                  <button onClick={() => downloadRxPdf(rx.id, rx.prescriptionNumber)} className="inline-flex items-center gap-1 rounded-xl border border-slate-300 px-3 py-1.5 text-xs font-semibold">
                    <Download className="h-3.5 w-3.5" /> PDF
                  </button>
                </div>
              </div>
            ))}
          </div>
        )}

        {tab === 'chat' && (
          <div className="rounded-2xl border border-slate-200 bg-white p-5 space-y-4">
            <h2 className="font-bold text-slate-900">Chat with Doctor</h2>
            <div className="h-72 overflow-y-auto space-y-2 rounded-xl bg-slate-50 p-4">
              {chatMessages.map((m) => (
                <div key={m.id} className={`flex ${m.senderRole === 'PATIENT' ? 'justify-end' : 'justify-start'}`}>
                  <div className={`max-w-sm rounded-2xl px-4 py-2 text-xs ${m.senderRole === 'PATIENT' ? 'bg-teal-600 text-white' : 'bg-white border border-slate-200 text-slate-800'}`}>
                    {m.content}
                  </div>
                </div>
              ))}
            </div>
            <form onSubmit={sendChat} className="flex gap-2">
              <input value={chatText} onChange={(e) => setChatText(e.target.value)} placeholder="Reply to your doctor..." className="flex-1 rounded-xl border border-slate-300 px-3.5 py-2 text-sm" />
              <button type="submit" className="inline-flex items-center gap-1 rounded-xl bg-teal-600 px-4 py-2 text-xs font-semibold text-white">
                <Send className="h-3.5 w-3.5" /> Send
              </button>
            </form>
          </div>
        )}

        {tab === 'notifications' && (
          <div className="space-y-2">
            {notifications.length === 0 ? (
              <div className="rounded-2xl border border-slate-200 bg-white p-8 text-center text-xs text-slate-400">No notifications yet.</div>
            ) : (
              notifications.map((n) => (
                <div key={n.id} className="rounded-2xl border border-slate-200 bg-white p-4 text-xs">
                  <div className="font-bold text-slate-900">{n.title}</div>
                  <div className="mt-1 text-slate-600">{n.body}</div>
                </div>
              ))
            )}
          </div>
        )}
      </div>
    </div>
  );
}
