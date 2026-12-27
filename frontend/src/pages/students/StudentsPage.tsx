import React, { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { Plus, Download, Upload, Eye, Archive, Mail, Phone, MapPin } from 'lucide-react';
import api, { downloadBlob, extractErrorMessage } from '../../api/client';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import {
  Badge, Button, Card, ConfirmDialog, EmptyState, Modal, PageHeader,
  Pagination, SearchInput, SkeletonRows, statusBadgeVariant
} from '../../components/ui';

export const StudentsPage: React.FC = () => {
  const { hasRole } = useAuth();
  const toast = useToast();
  const [params] = useSearchParams();

  const [students, setStudents] = useState<any[]>([]);
  const [departments, setDepartments] = useState<any[]>([]);
  const [courses, setCourses] = useState<any[]>([]);
  const [loading, setLoading] = useState(true);
  const [q, setQ] = useState(params.get('q') || '');
  const [deptFilter, setDeptFilter] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);

  const [admitOpen, setAdmitOpen] = useState(false);
  const [saving, setSaving] = useState(false);
  const [selected, setSelected] = useState<any>(null);
  const [archiveTarget, setArchiveTarget] = useState<any>(null);
  const [importOpen, setImportOpen] = useState(false);
  const [importFile, setImportFile] = useState<File | null>(null);
  const [importMeta, setImportMeta] = useState({ departmentId: '', courseId: '' });

  const [form, setForm] = useState({
    firstName: '', lastName: '', email: '', phone: '', departmentId: '', courseId: '',
    rollNumber: '', gender: 'MALE', bloodGroup: 'O+', guardianName: '', guardianPhone: '',
    address: '', city: '', state: '',
  });

  const canManage = hasRole('SUPER_ADMIN', 'ADMIN');

  const fetchStudents = () => {
    setLoading(true);
    const qs = new URLSearchParams({ page: String(page), size: '15' });
    if (q) qs.set('q', q);
    if (deptFilter) qs.set('departmentId', deptFilter);
    if (statusFilter) qs.set('status', statusFilter);
    api.get(`/students?${qs.toString()}`)
      .then((res) => {
        setStudents(res.data.data.content || []);
        setTotalPages(res.data.data.totalPages || 0);
        setTotalElements(res.data.data.totalElements || 0);
      })
      .catch((err) => toast.error(extractErrorMessage(err)))
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    fetchStudents();
  }, [page, deptFilter, statusFilter]);

  useEffect(() => {
    if (!hasRole('PARENT')) {
      api.get('/academics/departments').then((r) => setDepartments(r.data.data || [])).catch(() => {});
      api.get('/academics/courses').then((r) => setCourses(r.data.data || [])).catch(() => {});
    }
  }, []);

  const handleAdmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    try {
      await api.post('/students', { ...form, departmentId: Number(form.departmentId), courseId: Number(form.courseId) });
      toast.success('Student admitted successfully.');
      setAdmitOpen(false);
      setForm({ firstName: '', lastName: '', email: '', phone: '', departmentId: '', courseId: '', rollNumber: '', gender: 'MALE', bloodGroup: 'O+', guardianName: '', guardianPhone: '', address: '', city: '', state: '' });
      fetchStudents();
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  const handleArchive = async () => {
    if (!archiveTarget) return;
    try {
      await api.delete(`/students/${archiveTarget.id}`);
      toast.success('Student archived.');
      setArchiveTarget(null);
      fetchStudents();
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  const handleImport = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!importFile) return;
    const fd = new FormData();
    fd.append('file', importFile);
    fd.append('departmentId', importMeta.departmentId);
    fd.append('courseId', importMeta.courseId);
    try {
      const res = await api.post('/students/import/excel', fd, { headers: { 'Content-Type': 'multipart/form-data' } });
      toast.success(`Imported ${res.data.data.imported} student(s).`);
      setImportOpen(false);
      fetchStudents();
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  return (
    <div>
      <PageHeader
        title="Student Management"
        description="Manage admissions, student profiles, academic allocations, and Excel import/export."
        actions={canManage && (
          <>
            <Button variant="outline" size="sm" icon={<Upload className="w-4 h-4" />} onClick={() => setImportOpen(true)}>Import Excel</Button>
            <Button variant="outline" size="sm" icon={<Download className="w-4 h-4" />} onClick={() => downloadBlob('/students/export/excel', 'students.xlsx')}>Export Excel</Button>
            <Button size="sm" icon={<Plus className="w-4 h-4" />} onClick={() => setAdmitOpen(true)}>Admit Student</Button>
          </>
        )}
      />

      <Card padding={false}>
        <div className="p-4 border-b border-slate-200 dark:border-slate-800 flex flex-col sm:flex-row gap-3">
          <form onSubmit={(e) => { e.preventDefault(); setPage(0); fetchStudents(); }} className="flex-1 flex gap-2">
            <SearchInput value={q} onChange={setQ} placeholder="Search name, student ID, admission no, email…" className="flex-1" />
            <Button variant="secondary" type="submit" size="md">Search</Button>
          </form>
          {!hasRole('PARENT') && (
            <>
              <select className="ssms-input sm:w-48" value={deptFilter} onChange={(e) => { setDeptFilter(e.target.value); setPage(0); }}>
                <option value="">All Departments</option>
                {departments.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}
              </select>
              <select className="ssms-input sm:w-36" value={statusFilter} onChange={(e) => { setStatusFilter(e.target.value); setPage(0); }}>
                <option value="">All Status</option>
                <option value="ACTIVE">Active</option>
                <option value="GRADUATED">Graduated</option>
                <option value="SUSPENDED">Suspended</option>
              </select>
            </>
          )}
        </div>

        <div className="p-4 overflow-x-auto">
          {loading ? <SkeletonRows rows={6} /> : students.length === 0 ? (
            <EmptyState title="No students found" description="Try adjusting filters or admit a new student." />
          ) : (
            <table className="w-full text-sm min-w-[760px]">
              <thead className="text-[11px] uppercase tracking-wider text-slate-500 border-b border-slate-200 dark:border-slate-800">
                <tr>
                  <th className="text-left py-3 px-2">Student</th>
                  <th className="text-left py-3 px-2">Student ID</th>
                  <th className="text-left py-3 px-2">Department / Course</th>
                  <th className="text-left py-3 px-2">Semester</th>
                  <th className="text-left py-3 px-2">Status</th>
                  <th className="text-right py-3 px-2">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                {students.map((s) => (
                  <tr key={s.id} className="hover:bg-slate-50/70 dark:hover:bg-slate-800/40 transition">
                    <td className="py-3 px-2">
                      <div className="flex items-center gap-3">
                        <div className="w-8 h-8 rounded-full bg-navy-100 dark:bg-navy-900 text-navy-800 dark:text-navy-200 text-xs font-bold flex items-center justify-center shrink-0">
                          {s.firstName?.[0]}{s.lastName?.[0]}
                        </div>
                        <div>
                          <p className="font-semibold text-slate-900 dark:text-white">{s.fullName}</p>
                          <p className="text-xs text-slate-500">{s.email}</p>
                        </div>
                      </div>
                    </td>
                    <td className="py-3 px-2 font-mono text-xs tabular-nums">{s.studentCode}<div className="text-[10px] text-slate-400">{s.admissionNumber}</div></td>
                    <td className="py-3 px-2"><div className="font-medium">{s.departmentName}</div><div className="text-xs text-slate-500">{s.courseName}</div></td>
                    <td className="py-3 px-2 text-xs">{s.semesterName || '-'} {s.sectionName ? `· Sec ${s.sectionName}` : ''}</td>
                    <td className="py-3 px-2"><Badge variant={statusBadgeVariant(s.status)}>{s.status}</Badge></td>
                    <td className="py-3 px-2 text-right">
                      <div className="inline-flex items-center gap-1">
                        <Button variant="ghost" size="sm" onClick={() => setSelected(s)} icon={<Eye className="w-4 h-4" />}>View</Button>
                        {canManage && <Button variant="ghost" size="sm" className="!text-red-600" onClick={() => setArchiveTarget(s)} icon={<Archive className="w-4 h-4" />} />}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>
        <Pagination page={page} totalPages={totalPages} totalElements={totalElements} onChange={setPage} />
      </Card>

      {/* Admit Modal */}
      <Modal open={admitOpen} onClose={() => setAdmitOpen(false)} title="Admit New Student" subtitle="Student ID and admission number are generated automatically.">
        <form onSubmit={handleAdmit} className="space-y-4">
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div><label className="ssms-label">First Name *</label><input className="ssms-input" required value={form.firstName} onChange={(e) => setForm({ ...form, firstName: e.target.value })} /></div>
            <div><label className="ssms-label">Last Name *</label><input className="ssms-input" required value={form.lastName} onChange={(e) => setForm({ ...form, lastName: e.target.value })} /></div>
            <div><label className="ssms-label">Email *</label><input type="email" className="ssms-input" required value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} /></div>
            <div><label className="ssms-label">Phone</label><input className="ssms-input" value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} /></div>
            <div><label className="ssms-label">Department *</label>
              <select className="ssms-input" required value={form.departmentId} onChange={(e) => setForm({ ...form, departmentId: e.target.value })}>
                <option value="">Select department</option>
                {departments.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}
              </select>
            </div>
            <div><label className="ssms-label">Course *</label>
              <select className="ssms-input" required value={form.courseId} onChange={(e) => setForm({ ...form, courseId: e.target.value })}>
                <option value="">Select course</option>
                {courses.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
              </select>
            </div>
            <div><label className="ssms-label">Guardian Name</label><input className="ssms-input" value={form.guardianName} onChange={(e) => setForm({ ...form, guardianName: e.target.value })} /></div>
            <div><label className="ssms-label">Guardian Phone</label><input className="ssms-input" value={form.guardianPhone} onChange={(e) => setForm({ ...form, guardianPhone: e.target.value })} /></div>
            <div><label className="ssms-label">City</label><input className="ssms-input" value={form.city} onChange={(e) => setForm({ ...form, city: e.target.value })} /></div>
            <div><label className="ssms-label">State</label><input className="ssms-input" value={form.state} onChange={(e) => setForm({ ...form, state: e.target.value })} /></div>
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <Button variant="outline" type="button" onClick={() => setAdmitOpen(false)}>Cancel</Button>
            <Button type="submit" loading={saving}>Admit Student</Button>
          </div>
        </form>
      </Modal>

      {/* Profile Modal */}
      <Modal open={!!selected} onClose={() => setSelected(null)} title={selected?.fullName || 'Student Profile'} subtitle={selected?.studentCode}>
        {selected && (
          <div className="space-y-5 text-sm">
            <div className="flex flex-wrap gap-2">
              <Badge variant={statusBadgeVariant(selected.status)}>{selected.status}</Badge>
              <Badge variant="info">{selected.departmentName}</Badge>
              <Badge variant="neutral">{selected.courseName}</Badge>
            </div>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 bg-slate-50 dark:bg-slate-800/50 rounded-xl p-4">
              <div className="flex items-center gap-2"><Mail className="w-4 h-4 text-slate-400" /> {selected.email}</div>
              <div className="flex items-center gap-2"><Phone className="w-4 h-4 text-slate-400" /> {selected.phone || 'Not provided'}</div>
              <div className="flex items-center gap-2 sm:col-span-2"><MapPin className="w-4 h-4 text-slate-400 shrink-0" /> {[selected.address, selected.city, selected.state, selected.postalCode].filter(Boolean).join(', ') || 'Not provided'}</div>
              <div><span className="text-slate-500">Admission No:</span> <strong className="font-mono text-xs">{selected.admissionNumber}</strong></div>
              <div><span className="text-slate-500">Roll No:</span> <strong className="font-mono text-xs">{selected.rollNumber || '-'}</strong></div>
              <div><span className="text-slate-500">Semester:</span> <strong>{selected.semesterName || '-'}</strong></div>
              <div><span className="text-slate-500">Section:</span> <strong>{selected.sectionName || '-'}</strong></div>
              <div><span className="text-slate-500">Date of Birth:</span> <strong>{selected.dateOfBirth || '-'}</strong></div>
              <div><span className="text-slate-500">Gender / Blood Group:</span> <strong>{[selected.gender, selected.bloodGroup].filter(Boolean).join(' · ') || '-'}</strong></div>
              <div><span className="text-slate-500">Nationality / Category:</span> <strong>{[selected.nationality, selected.category].filter(Boolean).join(' · ') || '-'}</strong></div>
              <div><span className="text-slate-500">Admission Date:</span> <strong>{selected.admissionDate || '-'}</strong></div>
              <div className="sm:col-span-2"><span className="text-slate-500">Previous Education:</span> <strong>{selected.previousEducation || '-'}</strong></div>
              <div><span className="text-slate-500">Guardian:</span> <strong>{selected.guardianName || '-'}{selected.guardianRelation ? ` (${selected.guardianRelation})` : ''}</strong></div>
              <div><span className="text-slate-500">Guardian Phone:</span> <strong>{selected.guardianPhone || '-'}</strong></div>
              <div className="sm:col-span-2"><span className="text-slate-500">Guardian Email:</span> <strong>{selected.guardianEmail || '-'}</strong></div>
            </div>
          </div>
        )}
      </Modal>

      {/* Import Modal */}
      <Modal open={importOpen} onClose={() => setImportOpen(false)} title="Bulk Import Students (Excel)" subtitle="Upload an .xlsx spreadsheet with columns: FirstName, LastName, Email, Phone.">
        <form onSubmit={handleImport} className="space-y-4">
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div><label className="ssms-label">Department *</label>
              <select className="ssms-input" required value={importMeta.departmentId} onChange={(e) => setImportMeta({ ...importMeta, departmentId: e.target.value })}>
                <option value="">Select</option>{departments.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}
              </select>
            </div>
            <div><label className="ssms-label">Course *</label>
              <select className="ssms-input" required value={importMeta.courseId} onChange={(e) => setImportMeta({ ...importMeta, courseId: e.target.value })}>
                <option value="">Select</option>{courses.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
              </select>
            </div>
          </div>
          <div><label className="ssms-label">Excel File (.xlsx) *</label><input type="file" accept=".xlsx" required className="ssms-input" onChange={(e) => setImportFile(e.target.files?.[0] || null)} /></div>
          <div className="flex justify-end gap-2">
            <Button variant="outline" type="button" onClick={() => setImportOpen(false)}>Cancel</Button>
            <Button type="submit">Upload & Import</Button>
          </div>
        </form>
      </Modal>

      <ConfirmDialog
        open={!!archiveTarget}
        title="Archive Student"
        message={`Are you sure you want to archive ${archiveTarget?.fullName} (${archiveTarget?.studentCode})? The record will be soft-deleted and hidden from active lists.`}
        confirmLabel="Archive"
        onConfirm={handleArchive}
        onCancel={() => setArchiveTarget(null)}
      />
    </div>
  );
};
