import React, { useEffect, useState } from 'react';
import { Plus, BookOpen, Eye, Mail, Phone, MapPin } from 'lucide-react';
import api, { extractErrorMessage } from '../../api/client';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { Badge, Button, Card, EmptyState, Modal, PageHeader, SearchInput, SkeletonRows, statusBadgeVariant } from '../../components/ui';

export const FacultyPage: React.FC = () => {
  const { hasRole } = useAuth();
  const toast = useToast();
  const canManage = hasRole('SUPER_ADMIN', 'ADMIN');

  const [faculty, setFaculty] = useState<any[]>([]);
  const [departments, setDepartments] = useState<any[]>([]);
  const [subjects, setSubjects] = useState<any[]>([]);
  const [loading, setLoading] = useState(true);
  const [q, setQ] = useState('');
  const [addOpen, setAddOpen] = useState(false);
  const [selected, setSelected] = useState<any>(null);
  const [assignTarget, setAssignTarget] = useState<any>(null);
  const [assignSubjectId, setAssignSubjectId] = useState('');
  const [form, setForm] = useState({ firstName: '', lastName: '', email: '', phone: '', departmentId: '', designation: 'Assistant Professor', qualification: '', specialization: '', experienceYears: '0', role: 'TEACHER' });

  const load = () => {
    setLoading(true);
    api.get(`/faculty${q ? `?q=${encodeURIComponent(q)}` : ''}`)
      .then((r) => setFaculty(r.data.data.content || []))
      .catch((e) => toast.error(extractErrorMessage(e)))
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    load();
    api.get('/academics/departments').then((r) => setDepartments(r.data.data || [])).catch(() => {});
    api.get('/academics/subjects').then((r) => setSubjects(r.data.data || [])).catch(() => {});
  }, []);

  const handleAdd = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await api.post('/faculty', { ...form, departmentId: Number(form.departmentId), experienceYears: Number(form.experienceYears || 0) });
      toast.success('Faculty member registered.');
      setAddOpen(false);
      load();
    } catch (err) { toast.error(extractErrorMessage(err)); }
  };

  const handleAssign = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!assignTarget || !assignSubjectId) return;
    try {
      await api.post(`/faculty/${assignTarget.id}/assign-subject`, { subjectId: Number(assignSubjectId) });
      toast.success('Subject assigned.');
      setAssignTarget(null);
      setAssignSubjectId('');
      load();
    } catch (err) { toast.error(extractErrorMessage(err)); }
  };

  return (
    <div>
      <PageHeader
        title="Faculty Management"
        description="Profiles, qualifications, department allocations, subject assignments, and workloads."
        actions={canManage && <Button size="sm" icon={<Plus className="w-4 h-4" />} onClick={() => setAddOpen(true)}>Register Faculty</Button>}
      />

      <Card padding={false}>
        <div className="p-4 border-b border-slate-200 dark:border-slate-800 flex gap-2">
          <SearchInput value={q} onChange={setQ} placeholder="Search faculty name, ID, designation…" className="flex-1 max-w-md" />
          <Button variant="secondary" onClick={load}>Search</Button>
        </div>
        <div className="p-4 overflow-x-auto">
          {loading ? <SkeletonRows /> : faculty.length === 0 ? <EmptyState title="No faculty found" /> : (
            <table className="w-full text-sm min-w-[780px]">
              <thead className="text-[11px] uppercase tracking-wider text-slate-500 border-b border-slate-200 dark:border-slate-800">
                <tr>
                  <th className="text-left py-3 px-2">Faculty</th>
                  <th className="text-left py-3 px-2">Code</th>
                  <th className="text-left py-3 px-2">Department</th>
                  <th className="text-left py-3 px-2">Qualification</th>
                  <th className="text-left py-3 px-2">Assigned Subjects</th>
                  <th className="text-left py-3 px-2">Status</th>
                  <th className="text-right py-3 px-2">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                {faculty.map((f) => (
                  <tr key={f.id}>
                    <td className="py-3 px-2"><div className="font-semibold">{f.fullName}</div><div className="text-xs text-slate-500">{f.designation} · {f.email}</div></td>
                    <td className="py-3 px-2 font-mono text-xs">{f.facultyCode}</td>
                    <td className="py-3 px-2">{f.departmentName}</td>
                    <td className="py-3 px-2 text-xs">{f.qualification || '-'}<div className="text-slate-400">{f.experienceYears} yrs exp</div></td>
                    <td className="py-3 px-2">
                      <div className="flex flex-wrap gap-1">
                        {(f.assignedSubjects || []).map((s: any) => <Badge key={s.id} variant="info">{s.code}</Badge>)}
                        {(f.assignedSubjects || []).length === 0 && <span className="text-xs text-slate-400">None</span>}
                      </div>
                    </td>
                    <td className="py-3 px-2"><Badge variant={statusBadgeVariant(f.status)}>{f.status}</Badge></td>
                    <td className="py-3 px-2 text-right">
                      <div className="inline-flex items-center gap-1">
                        <Button variant="ghost" size="sm" icon={<Eye className="w-4 h-4" />} onClick={() => setSelected(f)}>View</Button>
                        {hasRole('SUPER_ADMIN', 'ADMIN', 'HOD') && (
                          <Button variant="ghost" size="sm" icon={<BookOpen className="w-3.5 h-3.5" />} onClick={() => setAssignTarget(f)}>Assign</Button>
                        )}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>
      </Card>

      {/* Profile Modal */}
      <Modal open={!!selected} onClose={() => setSelected(null)} title={selected?.fullName || 'Faculty Profile'} subtitle={selected?.facultyCode}>
        {selected && (
          <div className="space-y-5 text-sm">
            <div className="flex flex-wrap gap-2">
              <Badge variant={statusBadgeVariant(selected.status)}>{selected.status}</Badge>
              <Badge variant="info">{selected.departmentName}</Badge>
              <Badge variant="neutral">{selected.designation}</Badge>
            </div>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 bg-slate-50 dark:bg-slate-800/50 rounded-xl p-4">
              <div className="flex items-center gap-2"><Mail className="w-4 h-4 text-slate-400" /> {selected.email}</div>
              <div className="flex items-center gap-2"><Phone className="w-4 h-4 text-slate-400" /> {selected.phone || 'Not provided'}</div>
              <div className="flex items-center gap-2 sm:col-span-2"><MapPin className="w-4 h-4 text-slate-400 shrink-0" /> {[selected.address, selected.city, selected.state].filter(Boolean).join(', ') || 'Not provided'}</div>
              <div><span className="text-slate-500">Qualification:</span> <strong>{selected.qualification || '-'}</strong></div>
              <div><span className="text-slate-500">Specialization:</span> <strong>{selected.specialization || '-'}</strong></div>
              <div><span className="text-slate-500">Experience:</span> <strong>{selected.experienceYears ?? 0} yrs</strong></div>
              <div><span className="text-slate-500">Joined:</span> <strong>{selected.dateOfJoining || '-'}</strong></div>
              <div><span className="text-slate-500">Date of Birth:</span> <strong>{selected.dateOfBirth || '-'}</strong></div>
              <div><span className="text-slate-500">Gender / Blood Group:</span> <strong>{[selected.gender, selected.bloodGroup].filter(Boolean).join(' · ') || '-'}</strong></div>
              <div><span className="text-slate-500">Employment Type:</span> <strong>{selected.employmentType || '-'}</strong></div>
              <div><span className="text-slate-500">Emergency Contact:</span> <strong>{selected.emergencyContact || '-'}</strong></div>
              <div className="sm:col-span-2">
                <span className="text-slate-500">Assigned Subjects:</span>{' '}
                <div className="flex flex-wrap gap-1.5 mt-1.5">
                  {(selected.assignedSubjects || []).map((s: any) => (
                    <Badge key={s.id} variant="info">{s.code} — {s.name}</Badge>
                  ))}
                  {(selected.assignedSubjects || []).length === 0 && <span className="text-xs text-slate-400">None assigned</span>}
                </div>
              </div>
            </div>
          </div>
        )}
      </Modal>

      <Modal open={addOpen} onClose={() => setAddOpen(false)} title="Register Faculty Member">
        <form onSubmit={handleAdd} className="space-y-4">
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div><label className="ssms-label">First Name *</label><input className="ssms-input" required value={form.firstName} onChange={(e) => setForm({ ...form, firstName: e.target.value })} /></div>
            <div><label className="ssms-label">Last Name *</label><input className="ssms-input" required value={form.lastName} onChange={(e) => setForm({ ...form, lastName: e.target.value })} /></div>
            <div><label className="ssms-label">Email *</label><input type="email" className="ssms-input" required value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} /></div>
            <div><label className="ssms-label">Department *</label>
              <select className="ssms-input" required value={form.departmentId} onChange={(e) => setForm({ ...form, departmentId: e.target.value })}>
                <option value="">Select</option>{departments.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}
              </select>
            </div>
            <div><label className="ssms-label">Designation</label><input className="ssms-input" value={form.designation} onChange={(e) => setForm({ ...form, designation: e.target.value })} /></div>
            <div><label className="ssms-label">Qualification</label><input className="ssms-input" value={form.qualification} onChange={(e) => setForm({ ...form, qualification: e.target.value })} /></div>
            <div><label className="ssms-label">Experience (Years)</label><input type="number" min={0} className="ssms-input" value={form.experienceYears} onChange={(e) => setForm({ ...form, experienceYears: e.target.value })} /></div>
            <div><label className="ssms-label">Role</label>
              <select className="ssms-input" value={form.role} onChange={(e) => setForm({ ...form, role: e.target.value })}>
                <option value="TEACHER">Teacher</option><option value="HOD">HOD</option>
              </select>
            </div>
          </div>
          <div className="flex justify-end gap-2">
            <Button variant="outline" type="button" onClick={() => setAddOpen(false)}>Cancel</Button>
            <Button type="submit">Save Faculty</Button>
          </div>
        </form>
      </Modal>

      <Modal open={!!assignTarget} onClose={() => setAssignTarget(null)} title={`Assign Subject to ${assignTarget?.fullName}`} size="md">
        <form onSubmit={handleAssign} className="space-y-4">
          <div><label className="ssms-label">Subject *</label>
            <select className="ssms-input" required value={assignSubjectId} onChange={(e) => setAssignSubjectId(e.target.value)}>
              <option value="">Select subject</option>
              {subjects.map((s) => <option key={s.id} value={s.id}>{s.code} — {s.name}</option>)}
            </select>
          </div>
          <div className="flex justify-end gap-2">
            <Button variant="outline" type="button" onClick={() => setAssignTarget(null)}>Cancel</Button>
            <Button type="submit">Assign Subject</Button>
          </div>
        </form>
      </Modal>
    </div>
  );
};
