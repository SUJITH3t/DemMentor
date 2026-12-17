import { useEffect, useRef, useState } from 'react';
import { Client } from '@stomp/stompjs';
import { Image as ImageIcon, Send } from 'lucide-react';
import { useSearchParams } from 'react-router-dom';
import { api, fetchAuthenticatedBlobUrl, WS_URL } from '../lib/api';
import { useAuth } from '../context/AuthContext';
import { PatientSummary } from '../types';

export function ChatPage() {
  const { user } = useAuth();
  const [searchParams] = useSearchParams();
  const initialPatientId = searchParams.get('patientId');

  const [conversations, setConversations] = useState<any[]>([]);
  const [patients, setPatients] = useState<PatientSummary[]>([]);
  const [activeConv, setActiveConv] = useState<any>(null);
  const [messages, setMessages] = useState<any[]>([]);
  const [text, setText] = useState('');
  const [error, setError] = useState('');
  const [attachmentUrls, setAttachmentUrls] = useState<Record<string, string>>({});
  const stompRef = useRef<Client | null>(null);
  const fileInputRef = useRef<HTMLInputElement | null>(null);

  const loadConversations = async () => {
    try {
      const [convRes, patRes] = await Promise.all([
        api.get('/chat/conversations'),
        api.get('/patients'),
      ]);
      const list = convRes.data.data || [];
      setConversations(list);
      setPatients(patRes.data.data || []);

      if (initialPatientId) {
        const startRes = await api.post(`/chat/conversations/with-patient/${initialPatientId}`);
        setActiveConv(startRes.data.data);
      } else if (list.length > 0 && !activeConv) {
        setActiveConv(list[0]);
      }
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Unable to load conversations');
    }
  };

  useEffect(() => {
    loadConversations();
  }, [initialPatientId]);

  useEffect(() => {
    if (!activeConv) return;
    api.get(`/chat/conversations/${activeConv.id}/messages`).then(async (res) => {
      const msgs = res.data.data || [];
      setMessages(msgs);
      for (const m of msgs) {
        if (m.hasAttachment && !attachmentUrls[m.id]) {
          try {
            const url = await fetchAuthenticatedBlobUrl(`/chat/messages/${m.id}/attachment`);
            setAttachmentUrls((prev) => ({ ...prev, [m.id]: url }));
          } catch {
            // ignore
          }
        }
      }
    });

    const token = localStorage.getItem('dm_access_token');
    const wsEndpoint = WS_URL.replace(/^http/, 'ws');
    const client = new Client({
      brokerURL: wsEndpoint,
      connectHeaders: token ? { Authorization: `Bearer ${token}` } : {},
      reconnectDelay: 5000,
      onConnect: () => {
        client.subscribe(`/topic/chat/${activeConv.id}`, (frame) => {
          const incoming = JSON.parse(frame.body);
          setMessages((prev) => (prev.some((m) => m.id === incoming.id) ? prev : [...prev, incoming]));
        });
      },
    });
    client.activate();
    stompRef.current = client;

    return () => {
      client.deactivate();
    };
  }, [activeConv?.id]);

  const startConversationWith = async (patientId: string) => {
    if (!patientId) return;
    setError('');
    try {
      const res = await api.post(`/chat/conversations/with-patient/${patientId}`);
      setActiveConv(res.data.data);
      await loadConversations();
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Unable to open chat');
    }
  };

  const sendMessage = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!activeConv || !text.trim()) return;
    setError('');
    try {
      const res = await api.post('/chat/messages', {
        conversationId: activeConv.id,
        content: text.trim(),
      });
      const created = res.data.data;
      setMessages((prev) => (prev.some((m) => m.id === created.id) ? prev : [...prev, created]));
      setText('');
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Failed sending message');
    }
  };

  const sendImage = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file || !activeConv) return;
    const formData = new FormData();
    formData.append('file', file);
    try {
      const res = await api.post(`/chat/conversations/${activeConv.id}/image`, formData, {
        headers: { 'Content-Type': 'multipart/form-data' },
      });
      const created = res.data.data;
      setMessages((prev) => (prev.some((m) => m.id === created.id) ? prev : [...prev, created]));
      const url = await fetchAuthenticatedBlobUrl(`/chat/messages/${created.id}/attachment`);
      setAttachmentUrls((prev) => ({ ...prev, [created.id]: url }));
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Failed sending image');
    }
  };

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Patient Chat</h1>
          <p className="text-sm text-slate-500">Real-time WebSocket communication with your clinic patients.</p>
        </div>
        <select
          onChange={(e) => startConversationWith(e.target.value)}
          value=""
          className="rounded-xl border border-slate-300 bg-white px-3.5 py-2 text-xs font-semibold"
        >
          <option value="">+ Start Chat with Patient...</option>
          {patients.map((p) => (
            <option key={p.id} value={p.id}>{p.fullName} ({p.phone})</option>
          ))}
        </select>
      </div>

      {error && <div className="rounded-xl border border-rose-200 bg-rose-50 p-3 text-sm text-rose-800">{error}</div>}

      <div className="grid h-[70vh] overflow-hidden rounded-2xl border border-slate-200 bg-white lg:grid-cols-12">
        <div className="border-r border-slate-200 overflow-y-auto lg:col-span-4">
          <div className="border-b border-slate-100 px-4 py-3 text-xs font-bold uppercase tracking-wider text-slate-400">
            Conversations
          </div>
          {conversations.length === 0 ? (
            <div className="p-6 text-center text-xs text-slate-400">No conversations yet.</div>
          ) : (
            conversations.map((c) => (
              <button
                key={c.id}
                onClick={() => setActiveConv(c)}
                className={`w-full border-b border-slate-100 px-4 py-3.5 text-left transition ${
                  activeConv?.id === c.id ? 'bg-teal-50' : 'hover:bg-slate-50'
                }`}
              >
                <div className="text-sm font-bold text-slate-900">{c.patientName}</div>
                <div className="mt-0.5 truncate text-xs text-slate-500">
                  {c.lastMessagePreview || 'No messages yet'}
                </div>
              </button>
            ))
          )}
        </div>

        <div className="flex flex-col lg:col-span-8">
          {!activeConv ? (
            <div className="flex flex-1 items-center justify-center text-xs text-slate-400">
              Select or start a patient conversation.
            </div>
          ) : (
            <>
              <div className="border-b border-slate-100 px-5 py-3.5">
                <div className="text-sm font-bold text-slate-900">{activeConv.patientName}</div>
                <div className="text-xs text-slate-500">Encrypted real-time session</div>
              </div>

              <div className="flex-1 space-y-3 overflow-y-auto bg-slate-50/50 p-5">
                {messages.map((m) => {
                  const mine = m.senderUserId === user?.id;
                  return (
                    <div key={m.id} className={`flex ${mine ? 'justify-end' : 'justify-start'}`}>
                      <div
                        className={`max-w-md rounded-2xl px-4 py-2.5 text-xs ${
                          mine ? 'bg-teal-600 text-white' : 'border border-slate-200 bg-white text-slate-800'
                        }`}
                      >
                        {m.hasAttachment && attachmentUrls[m.id] && (
                          <img src={attachmentUrls[m.id]} alt="Attachment" className="mb-2 max-h-48 rounded-xl" />
                        )}
                        <div>{m.content}</div>
                        <div className={`mt-1 text-[10px] ${mine ? 'text-teal-100' : 'text-slate-400'}`}>
                          {new Date(m.createdAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
                        </div>
                      </div>
                    </div>
                  );
                })}
              </div>

              <form onSubmit={sendMessage} className="flex items-center gap-2 border-t border-slate-200 p-3.5">
                <input ref={fileInputRef} type="file" accept="image/*" className="hidden" onChange={sendImage} />
                <button
                  type="button"
                  onClick={() => fileInputRef.current?.click()}
                  className="rounded-xl border border-slate-300 p-2.5 text-slate-600 hover:bg-slate-50"
                  title="Share image"
                >
                  <ImageIcon className="h-4 w-4" />
                </button>
                <input
                  type="text"
                  value={text}
                  onChange={(e) => setText(e.target.value)}
                  placeholder="Write a message to your patient..."
                  className="flex-1 rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm focus:border-teal-600 focus:outline-none"
                />
                <button
                  type="submit"
                  className="inline-flex items-center gap-1.5 rounded-xl bg-teal-600 px-4 py-2.5 text-xs font-semibold text-white hover:bg-teal-700"
                >
                  <Send className="h-3.5 w-3.5" /> Send
                </button>
              </form>
            </>
          )}
        </div>
      </div>
    </div>
  );
}
