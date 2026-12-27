import React, { useEffect, useState } from 'react';
import { Plus } from 'lucide-react';
import api, { extractErrorMessage } from '../../api/client';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { Badge, Button, Card, Modal, PageHeader, Tabs, statusBadgeVariant } from '../../components/ui';

export const InstitutionsPage: React.FC = () => {
  const toast = useToast();
  const [institutions, setInstitutions] = useState<any[]>([]);
  const [inquiries, setInquiries] = useState<any[]>([]);
  const [tab, setTab] = useState('institutions');
  const [open, setOpen] = useState(false);
  const [form, setForm] = useState({ code: '', name: '', shortName: '', email: '', phone: '', city: '', state: '', accreditation: '' });

  const load = () => {
    api.get('/admin/institutions').then((r) => setInstitutions(r.data.data || [])).catch(() => {});
    api.get('/admin/inquiries').then((r) => setInquiries(r.data.data || [])).catch(() => {});
  };
  useEffect(() => { load(); }, []);

  const createInst = async (e: React.FormEvent) => {
    e.preventDefault();
    try { await api.post('/admin/institutions', form); toast.success('Institution registered.'); setOpen(false); setForm({ code: '', name: '', shortName: '', email: '', phone: '', city: '', state: '', accreditation: '' }); load(); }
    catch (err) { toast.error(extractErrorMessage(err)); }
  };

  return (
    <div>
      <PageHeader title="Institution Governance" description="Super Admin workspace for multi-campus registration and public inquiries." actions={<Button size="sm" icon={<Plus className="w-4 h-4" />} onClick={() => setOpen(true)}>Register Institution</Button>} />
      <Tabs active={tab} onChange={setTab} tabs={[{ id: 'institutions', label: 'Institutions', count: institutions.length }, { id: 'inquiries', label: 'Contact Inquiries', count: inquiries.length }]} />
      {tab === 'institutions' ? (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          {institutions.map((i) => (
            <Card key={i.id}>
              <div className="flex justify-between items-start"><div><span className="font-mono text-xs text-tealaccent-700 dark:text-tealaccent-100 font-bold">{i.code}</span><h3 className="text-lg font-bold">{i.name}</h3></div><Badge variant={statusBadgeVariant(i.status)}>{i.status}</Badge></div>
              <p className="text-xs text-slate-500 mt-2">{[i.city, i.state, i.country].filter(Boolean).join(', ')} · {i.accreditation || 'Accreditation pending'}</p>
              <p className="text-xs text-slate-500 mt-1">{i.email} · {i.phone}</p>
            </Card>
          ))}
        </div>
      ) : (
        <Card padding={false} className="overflow-x-auto">
          <table className="w-full text-sm">
            <thead className="text-[11px] uppercase tracking-wider text-slate-500 border-b border-slate-200 dark:border-slate-800"><tr><th className="text-left p-3">Sender</th><th className="text-left p-3">Institution</th><th className="text-left p-3">Message</th><th className="text-left p-3">Status</th></tr></thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
              {inquiries.map((q) => <tr key={q.id}><td className="p-3 font-medium">{q.name}<div className="text-xs text-slate-500">{q.email}</div></td><td className="p-3 text-xs">{q.institution || '-'}</td><td className="p-3 text-xs">{q.message}</td><td className="p-3"><Badge variant="info">{q.status}</Badge></td></tr>)}
            </tbody>
          </table>
        </Card>
      )}
      <Modal open={open} onClose={() => setOpen(false)} title="Register New Institution" size="md">
        <form onSubmit={createInst} className="space-y-4">
          <div className="grid grid-cols-2 gap-3">
            <div><label className="ssms-label">Code *</label><input className="ssms-input" required value={form.code} onChange={(e) => setForm({ ...form, code: e.target.value })} /></div>
            <div><label className="ssms-label">Short Name</label><input className="ssms-input" value={form.shortName} onChange={(e) => setForm({ ...form, shortName: e.target.value })} /></div>
          </div>
          <div><label className="ssms-label">Institution Name *</label><input className="ssms-input" required value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} /></div>
          <div className="grid grid-cols-2 gap-3">
            <div><label className="ssms-label">Email</label><input type="email" className="ssms-input" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} /></div>
            <div><label className="ssms-label">City</label><input className="ssms-input" value={form.city} onChange={(e) => setForm({ ...form, city: e.target.value })} /></div>
          </div>
          <div className="flex justify-end gap-2"><Button variant="outline" type="button" onClick={() => setOpen(false)}>Cancel</Button><Button type="submit">Register</Button></div>
        </form>
      </Modal>
    </div>
  );
};

export const UsersAndRolesPage: React.FC = () => {
  const { hasRole } = useAuth();
  const toast = useToast();
  const [tab, setTab] = useState('users');
  const [users, setUsers] = useState<any[]>([]);
  const [roles, setRoles] = useState<any[]>([]);
  const [logs, setLogs] = useState<any[]>([]);
  const [open, setOpen] = useState(false);
  const [form, setForm] = useState({ firstName: '', lastName: '', username: '', email: '', password: '', role: 'TEACHER' });

  const load = () => {
    api.get('/admin/users?size=50').then((r) => setUsers(r.data.data.content || [])).catch(() => {});
    api.get('/admin/roles').then((r) => setRoles(r.data.data || [])).catch(() => {});
    api.get('/admin/audit-logs?size=40').then((r) => setLogs(r.data.data.content || [])).catch(() => {});
  };
  useEffect(() => { load(); }, []);

  const createUser = async (e: React.FormEvent) => {
    e.preventDefault();
    try { await api.post('/admin/users', form); toast.success('User created.'); setOpen(false); load(); }
    catch (err) { toast.error(extractErrorMessage(err)); }
  };

  const toggleStatus = async (u: any) => {
    const next = u.status === 'ACTIVE' ? 'SUSPENDED' : 'ACTIVE';
    try { await api.patch(`/admin/users/${u.id}/status`, { status: next }); toast.success(`Status updated to ${next}.`); load(); }
    catch (err) { toast.error(extractErrorMessage(err)); }
  };

  return (
    <div>
      <PageHeader title="Users, Roles & Audit Logs" description="Manage accounts, RBAC permission matrices, and immutable audit history." actions={<Button size="sm" icon={<Plus className="w-4 h-4" />} onClick={() => setOpen(true)}>Create User</Button>} />
      <Tabs active={tab} onChange={setTab} tabs={[
        { id: 'users', label: 'Users', count: users.length },
        { id: 'roles', label: 'Roles & Permissions', count: roles.length },
        { id: 'audit', label: 'Audit Logs', count: logs.length },
      ]} />

      {tab === 'users' && (
        <Card padding={false} className="overflow-x-auto">
          <table className="w-full text-sm">
            <thead className="text-[11px] uppercase tracking-wider text-slate-500 border-b border-slate-200 dark:border-slate-800"><tr><th className="text-left p-3">User</th><th className="text-left p-3">Role</th><th className="text-left p-3">Institution</th><th className="text-left p-3">Status</th><th className="text-right p-3">Action</th></tr></thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
              {users.map((u) => (
                <tr key={u.id}>
                  <td className="p-3 font-semibold">{u.fullName}<div className="text-xs text-slate-500">{u.email}</div></td>
                  <td className="p-3">{(u.roles || []).map((r: string) => <Badge key={r} variant="info">{r}</Badge>)}</td>
                  <td className="p-3 text-xs">{u.institutionName}</td>
                  <td className="p-3"><Badge variant={statusBadgeVariant(u.status)}>{u.status}</Badge></td>
                  <td className="p-3 text-right">
                    <Button
                      size="sm"
                      variant={u.status === 'PENDING' ? 'teal' : 'outline'}
                      onClick={() => toggleStatus(u)}
                    >
                      {u.status === 'PENDING' ? 'Approve' : u.status === 'ACTIVE' ? 'Suspend' : 'Activate'}
                    </Button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </Card>
      )}

      {tab === 'roles' && (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          {roles.map((r) => (
            <Card key={r.id}>
              <h3 className="font-bold">{r.displayName} <span className="font-mono text-xs text-slate-400">({r.name})</span></h3>
              <p className="text-xs text-slate-500 mt-1">{r.description}</p>
              <div className="mt-3 flex flex-wrap gap-1">{(r.permissions || []).map((p: string) => <Badge key={p} variant="neutral">{p}</Badge>)}</div>
            </Card>
          ))}
        </div>
      )}

      {tab === 'audit' && (
        <Card padding={false} className="overflow-x-auto">
          <table className="w-full text-xs">
            <thead className="uppercase tracking-wider text-slate-500 border-b border-slate-200 dark:border-slate-800"><tr><th className="text-left p-3">Time</th><th className="text-left p-3">Actor</th><th className="text-left p-3">Action</th><th className="text-left p-3">Entity</th><th className="text-left p-3">Details</th></tr></thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
              {logs.map((l) => (
                <tr key={l.id}><td className="p-3 tabular-nums text-slate-500">{new Date(l.createdAt).toLocaleString()}</td><td className="p-3 font-medium">{l.actorUsername || 'system'}</td><td className="p-3"><Badge variant="info">{l.action}</Badge></td><td className="p-3">{l.entityType}</td><td className="p-3">{l.details}</td></tr>
              ))}
            </tbody>
          </table>
        </Card>
      )}

      <Modal open={open} onClose={() => setOpen(false)} title="Create User Account" size="md">
        <form onSubmit={createUser} className="space-y-4">
          <div className="grid grid-cols-2 gap-3">
            <div><label className="ssms-label">First Name *</label><input className="ssms-input" required value={form.firstName} onChange={(e) => setForm({ ...form, firstName: e.target.value })} /></div>
            <div><label className="ssms-label">Last Name *</label><input className="ssms-input" required value={form.lastName} onChange={(e) => setForm({ ...form, lastName: e.target.value })} /></div>
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div><label className="ssms-label">Username *</label><input className="ssms-input" required value={form.username} onChange={(e) => setForm({ ...form, username: e.target.value })} /></div>
            <div><label className="ssms-label">Role *</label>
              <select className="ssms-input" value={form.role} onChange={(e) => setForm({ ...form, role: e.target.value })}>
                <option value="STUDENT">Student</option>
                <option value="TEACHER">Teacher</option>
                <option value="HOD">HOD</option>
                {hasRole('SUPER_ADMIN') && <option value="ADMIN">Admin</option>}
              </select>
            </div>
          </div>
          <div><label className="ssms-label">Email *</label><input type="email" className="ssms-input" required value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} /></div>
          <div><label className="ssms-label">Temporary Password *</label><input type="password" minLength={8} className="ssms-input" required value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} /></div>
          <div className="flex justify-end gap-2"><Button variant="outline" type="button" onClick={() => setOpen(false)}>Cancel</Button><Button type="submit">Create</Button></div>
        </form>
      </Modal>
    </div>
  );
};
