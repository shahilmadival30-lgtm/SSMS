import React, { useEffect, useState } from 'react';
import { Plus, Send, Pin, Calendar } from 'lucide-react';
import api, { extractErrorMessage } from '../../api/client';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { Badge, Button, Card, EmptyState, Modal, PageHeader, Tabs, statusBadgeVariant } from '../../components/ui';

export const CommunicationPage: React.FC = () => {
  const { hasRole } = useAuth();
  const toast = useToast();
  const canAnnounce = hasRole('SUPER_ADMIN', 'ADMIN', 'PRINCIPAL', 'HOD', 'TEACHER');
  const canCalendar = hasRole('SUPER_ADMIN', 'ADMIN', 'PRINCIPAL', 'HOD');

  const [tab, setTab] = useState('announcements');
  const [announcements, setAnnouncements] = useState<any[]>([]);
  const [messages, setMessages] = useState<{ inbox: any[]; sent: any[] }>({ inbox: [], sent: [] });
  const [recipients, setRecipients] = useState<any[]>([]);
  const [calendar, setCalendar] = useState<any[]>([]);

  const [annOpen, setAnnOpen] = useState(false);
  const [msgOpen, setMsgOpen] = useState(false);
  const [evOpen, setEvOpen] = useState(false);

  const [aForm, setAForm] = useState({ title: '', content: '', audience: 'ALL', priority: 'NORMAL', pinned: false });
  const [mForm, setMForm] = useState({ recipientId: '', subject: '', body: '' });
  const [eForm, setEForm] = useState({ title: '', eventType: 'EVENT', startDate: '', endDate: '', description: '' });

  const load = () => {
    api.get('/communication/announcements').then((r) => setAnnouncements(r.data.data || [])).catch(() => {});
    api.get('/communication/messages').then((r) => setMessages(r.data.data || { inbox: [], sent: [] })).catch(() => {});
    api.get('/communication/recipients').then((r) => setRecipients(r.data.data || [])).catch(() => {});
    api.get('/communication/calendar').then((r) => setCalendar(r.data.data || [])).catch(() => {});
  };

  useEffect(() => { load(); }, []);

  const postAnn = async (e: React.FormEvent) => {
    e.preventDefault();
    try { await api.post('/communication/announcements', aForm); toast.success('Announcement published.'); setAnnOpen(false); load(); }
    catch (err) { toast.error(extractErrorMessage(err)); }
  };
  const sendMsg = async (e: React.FormEvent) => {
    e.preventDefault();
    try { await api.post('/communication/messages', { ...mForm, recipientId: Number(mForm.recipientId) }); toast.success('Message sent.'); setMsgOpen(false); setMForm({ recipientId: '', subject: '', body: '' }); load(); }
    catch (err) { toast.error(extractErrorMessage(err)); }
  };
  const addEv = async (e: React.FormEvent) => {
    e.preventDefault();
    try { await api.post('/communication/calendar', eForm); toast.success('Calendar event added.'); setEvOpen(false); load(); }
    catch (err) { toast.error(extractErrorMessage(err)); }
  };

  return (
    <div>
      <PageHeader
        title="Communication Center"
        description="Institutional announcements, direct authorized messaging, and academic calendar."
        actions={
          <>
            {tab === 'announcements' && canAnnounce && <Button size="sm" icon={<Plus className="w-4 h-4" />} onClick={() => setAnnOpen(true)}>New Announcement</Button>}
            {tab === 'messages' && <Button size="sm" icon={<Send className="w-4 h-4" />} onClick={() => setMsgOpen(true)}>Compose</Button>}
            {tab === 'calendar' && canCalendar && <Button size="sm" icon={<Plus className="w-4 h-4" />} onClick={() => setEvOpen(true)}>Add Event</Button>}
          </>
        }
      />

      <Tabs active={tab} onChange={setTab} tabs={[
        { id: 'announcements', label: 'Announcements', count: announcements.length },
        { id: 'messages', label: 'Messages', count: messages.inbox.length },
        { id: 'calendar', label: 'Academic Calendar', count: calendar.length },
      ]} />

      {tab === 'announcements' && (
        <div className="space-y-4">
          {announcements.map((a) => (
            <Card key={a.id}>
              <div className="flex flex-wrap items-start justify-between gap-2">
                <h3 className="text-base font-bold flex items-center gap-2">
                  {a.pinned && <Pin className="w-4 h-4 text-tealaccent-600" />} {a.title}
                </h3>
                <div className="flex gap-2"><Badge variant={statusBadgeVariant(a.priority)}>{a.priority}</Badge><Badge variant="neutral">{a.audience}</Badge></div>
              </div>
              <p className="mt-2 text-sm text-slate-600 dark:text-slate-300 leading-relaxed">{a.content}</p>
              <p className="mt-3 text-xs text-slate-400">Posted by {a.authorName} · {a.departmentName}</p>
            </Card>
          ))}
        </div>
      )}

      {tab === 'messages' && (
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
          <Card><h3 className="text-sm font-semibold mb-3">Inbox</h3>
            {messages.inbox.length === 0 ? <EmptyState title="Inbox empty" /> : (
              <div className="divide-y divide-slate-100 dark:divide-slate-800">
                {messages.inbox.map((m) => (
                  <div key={m.id} className="py-3 text-xs"><div className="flex justify-between"><strong>{m.senderName}</strong><span className="text-slate-400">{new Date(m.createdAt).toLocaleDateString()}</span></div><p className="font-semibold mt-0.5">{m.subject}</p><p className="text-slate-500 mt-1">{m.body}</p></div>
                ))}
              </div>
            )}
          </Card>
          <Card><h3 className="text-sm font-semibold mb-3">Sent</h3>
            {messages.sent.length === 0 ? <EmptyState title="No sent messages" /> : (
              <div className="divide-y divide-slate-100 dark:divide-slate-800">
                {messages.sent.map((m) => (
                  <div key={m.id} className="py-3 text-xs"><div className="flex justify-between"><strong>To: {m.recipientName}</strong><span className="text-slate-400">{new Date(m.createdAt).toLocaleDateString()}</span></div><p className="font-semibold mt-0.5">{m.subject}</p><p className="text-slate-500 mt-1">{m.body}</p></div>
                ))}
              </div>
            )}
          </Card>
        </div>
      )}

      {tab === 'calendar' && (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
          {calendar.map((ev) => (
            <Card key={ev.id}>
              <div className="flex items-start justify-between"><Badge variant="info">{ev.eventType}</Badge><Calendar className="w-4 h-4 text-slate-400" /></div>
              <h3 className="font-bold mt-2">{ev.title}</h3>
              <p className="text-xs text-slate-500 mt-1 tabular-nums">{ev.startDate} → {ev.endDate}</p>
              {ev.description && <p className="text-xs text-slate-500 mt-2">{ev.description}</p>}
            </Card>
          ))}
        </div>
      )}

      <Modal open={annOpen} onClose={() => setAnnOpen(false)} title="Publish Announcement" size="md">
        <form onSubmit={postAnn} className="space-y-4">
          <div><label className="ssms-label">Title *</label><input className="ssms-input" required value={aForm.title} onChange={(e) => setAForm({ ...aForm, title: e.target.value })} /></div>
          <div><label className="ssms-label">Message *</label><textarea rows={4} className="ssms-input" required value={aForm.content} onChange={(e) => setAForm({ ...aForm, content: e.target.value })} /></div>
          <div className="grid grid-cols-2 gap-3">
            <div><label className="ssms-label">Audience</label><select className="ssms-input" value={aForm.audience} onChange={(e) => setAForm({ ...aForm, audience: e.target.value })}><option value="ALL">All</option><option value="STUDENTS">Students</option><option value="FACULTY">Faculty</option><option value="PARENTS">Parents</option></select></div>
            <div><label className="ssms-label">Priority</label><select className="ssms-input" value={aForm.priority} onChange={(e) => setAForm({ ...aForm, priority: e.target.value })}><option value="NORMAL">Normal</option><option value="HIGH">High</option><option value="URGENT">Urgent</option></select></div>
          </div>
          <div className="flex justify-end gap-2"><Button variant="outline" type="button" onClick={() => setAnnOpen(false)}>Cancel</Button><Button type="submit">Publish</Button></div>
        </form>
      </Modal>

      <Modal open={msgOpen} onClose={() => setMsgOpen(false)} title="Send Direct Message" size="md">
        <form onSubmit={sendMsg} className="space-y-4">
          <div><label className="ssms-label">Recipient *</label><select className="ssms-input" required value={mForm.recipientId} onChange={(e) => setMForm({ ...mForm, recipientId: e.target.value })}><option value="">Select user</option>{recipients.map((u) => <option key={u.id} value={u.id}>{u.fullName} ({u.role})</option>)}</select></div>
          <div><label className="ssms-label">Subject</label><input className="ssms-input" value={mForm.subject} onChange={(e) => setMForm({ ...mForm, subject: e.target.value })} /></div>
          <div><label className="ssms-label">Message *</label><textarea rows={4} className="ssms-input" required value={mForm.body} onChange={(e) => setMForm({ ...mForm, body: e.target.value })} /></div>
          <div className="flex justify-end gap-2"><Button variant="outline" type="button" onClick={() => setMsgOpen(false)}>Cancel</Button><Button type="submit">Send</Button></div>
        </form>
      </Modal>

      <Modal open={evOpen} onClose={() => setEvOpen(false)} title="Add Calendar Event" size="md">
        <form onSubmit={addEv} className="space-y-4">
          <div><label className="ssms-label">Title *</label><input className="ssms-input" required value={eForm.title} onChange={(e) => setEForm({ ...eForm, title: e.target.value })} /></div>
          <div><label className="ssms-label">Type</label><select className="ssms-input" value={eForm.eventType} onChange={(e) => setEForm({ ...eForm, eventType: e.target.value })}><option value="EVENT">Event</option><option value="HOLIDAY">Holiday</option><option value="EXAM">Exam</option><option value="WORKSHOP">Workshop</option><option value="VACATION">Vacation</option></select></div>
          <div className="grid grid-cols-2 gap-3">
            <div><label className="ssms-label">Start *</label><input type="date" className="ssms-input" required value={eForm.startDate} onChange={(e) => setEForm({ ...eForm, startDate: e.target.value })} /></div>
            <div><label className="ssms-label">End *</label><input type="date" className="ssms-input" required value={eForm.endDate} onChange={(e) => setEForm({ ...eForm, endDate: e.target.value })} /></div>
          </div>
          <div className="flex justify-end gap-2"><Button variant="outline" type="button" onClick={() => setEvOpen(false)}>Cancel</Button><Button type="submit">Save Event</Button></div>
        </form>
      </Modal>
    </div>
  );
};
