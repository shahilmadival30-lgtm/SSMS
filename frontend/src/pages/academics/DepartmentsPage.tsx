import React, { useEffect, useState } from 'react';
import { Plus } from 'lucide-react';
import api, { extractErrorMessage } from '../../api/client';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { Badge, Button, Card, Modal, PageHeader, Tabs, statusBadgeVariant } from '../../components/ui';

export const DepartmentsPage: React.FC = () => {
  const { hasRole } = useAuth();
  const toast = useToast();
  const canManage = hasRole('SUPER_ADMIN', 'ADMIN');

  const [tab, setTab] = useState('departments');
  const [departments, setDepartments] = useState<any[]>([]);
  const [courses, setCourses] = useState<any[]>([]);
  const [subjects, setSubjects] = useState<any[]>([]);
  const [classrooms, setClassrooms] = useState<any[]>([]);

  const [deptOpen, setDeptOpen] = useState(false);
  const [courseOpen, setCourseOpen] = useState(false);
  const [subOpen, setSubOpen] = useState(false);
  const [roomOpen, setRoomOpen] = useState(false);

  const [dForm, setDForm] = useState({ code: '', name: '', building: '', email: '', description: '' });
  const [cForm, setCForm] = useState({ code: '', name: '', departmentId: '', degreeType: 'UNDERGRADUATE', durationYears: '4', totalSemesters: '8' });
  const [sForm, setSForm] = useState({ code: '', name: '', departmentId: '', courseId: '', semesterId: '', credits: '4.0', subjectType: 'THEORY' });
  const [rForm, setRForm] = useState({ roomNumber: '', building: '', floor: '', capacity: '60', roomType: 'LECTURE_HALL' });

  const loadAll = () => {
    api.get('/academics/departments').then((r) => setDepartments(r.data.data || []));
    api.get('/academics/courses').then((r) => setCourses(r.data.data || []));
    api.get('/academics/subjects').then((r) => setSubjects(r.data.data || []));
    api.get('/academics/classrooms').then((r) => setClassrooms(r.data.data || []));
  };

  useEffect(() => { loadAll(); }, []);

  const selectedCourseObj = courses.find((c) => String(c.id) === sForm.courseId);

  const addDept = async (e: React.FormEvent) => {
    e.preventDefault();
    try { await api.post('/academics/departments', dForm); toast.success('Department created.'); setDeptOpen(false); setDForm({ code: '', name: '', building: '', email: '', description: '' }); loadAll(); }
    catch (err) { toast.error(extractErrorMessage(err)); }
  };
  const addCourse = async (e: React.FormEvent) => {
    e.preventDefault();
    try { await api.post('/academics/courses', { ...cForm, departmentId: Number(cForm.departmentId), durationYears: Number(cForm.durationYears), totalSemesters: Number(cForm.totalSemesters) }); toast.success('Course created.'); setCourseOpen(false); loadAll(); }
    catch (err) { toast.error(extractErrorMessage(err)); }
  };
  const addSubject = async (e: React.FormEvent) => {
    e.preventDefault();
    try { await api.post('/academics/subjects', { ...sForm, departmentId: Number(sForm.departmentId), courseId: Number(sForm.courseId), semesterId: Number(sForm.semesterId), credits: Number(sForm.credits) }); toast.success('Subject created.'); setSubOpen(false); loadAll(); }
    catch (err) { toast.error(extractErrorMessage(err)); }
  };
  const addRoom = async (e: React.FormEvent) => {
    e.preventDefault();
    try { await api.post('/academics/classrooms', { ...rForm, capacity: Number(rForm.capacity) }); toast.success('Classroom added.'); setRoomOpen(false); loadAll(); }
    catch (err) { toast.error(extractErrorMessage(err)); }
  };

  return (
    <div>
      <PageHeader
        title="Departments & Courses"
        description="Configure academic structure, programs, semesters, subjects, and classrooms."
        actions={canManage && (
          <Button size="sm" icon={<Plus className="w-4 h-4" />} onClick={() => {
            if (tab === 'departments') setDeptOpen(true);
            else if (tab === 'courses') setCourseOpen(true);
            else if (tab === 'subjects') setSubOpen(true);
            else setRoomOpen(true);
          }}>
            Add {tab === 'departments' ? 'Department' : tab === 'courses' ? 'Course' : tab === 'subjects' ? 'Subject' : 'Classroom'}
          </Button>
        )}
      />

      <Tabs
        active={tab}
        onChange={setTab}
        tabs={[
          { id: 'departments', label: 'Departments', count: departments.length },
          { id: 'courses', label: 'Courses', count: courses.length },
          { id: 'subjects', label: 'Subjects', count: subjects.length },
          { id: 'classrooms', label: 'Classrooms', count: classrooms.length },
        ]}
      />

      {tab === 'departments' && (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
          {departments.map((d) => (
            <Card key={d.id}>
              <div className="flex items-start justify-between">
                <div>
                  <span className="font-mono text-xs text-tealaccent-700 dark:text-tealaccent-100 font-semibold">{d.code}</span>
                  <h3 className="text-base font-bold mt-0.5">{d.name}</h3>
                </div>
                <Badge variant={statusBadgeVariant(d.status)}>{d.status}</Badge>
              </div>
              <p className="text-xs text-slate-500 mt-2">HOD: <strong className="text-slate-700 dark:text-slate-200">{d.hodName}</strong></p>
              <p className="text-xs text-slate-500 mt-1">{d.building || 'Campus Block'} · {d.email || '-'}</p>
              <div className="mt-4 pt-3 border-t border-slate-100 dark:border-slate-800 flex gap-6 text-xs">
                <span><strong className="tabular-nums">{d.studentCount}</strong> Students</span>
                <span><strong className="tabular-nums">{d.facultyCount}</strong> Faculty</span>
              </div>
            </Card>
          ))}
        </div>
      )}

      {tab === 'courses' && (
        <Card padding={false} className="overflow-x-auto">
          <table className="w-full text-sm">
            <thead className="text-[11px] uppercase tracking-wider text-slate-500 border-b border-slate-200 dark:border-slate-800">
              <tr><th className="text-left p-3">Code</th><th className="text-left p-3">Course Name</th><th className="text-left p-3">Department</th><th className="text-left p-3">Degree</th><th className="text-right p-3">Duration</th><th className="text-left p-3 pl-4">Status</th></tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
              {courses.map((c) => (
                <tr key={c.id}><td className="p-3 font-mono text-xs">{c.code}</td><td className="p-3 font-semibold">{c.name}</td><td className="p-3">{c.departmentName}</td><td className="p-3 text-xs">{c.degreeType}</td><td className="p-3 text-right tabular-nums text-xs">{c.durationYears} yrs / {c.totalSemesters} sems</td><td className="p-3 pl-4"><Badge variant={statusBadgeVariant(c.status)}>{c.status}</Badge></td></tr>
              ))}
            </tbody>
          </table>
        </Card>
      )}

      {tab === 'subjects' && (
        <Card padding={false} className="overflow-x-auto">
          <table className="w-full text-sm">
            <thead className="text-[11px] uppercase tracking-wider text-slate-500 border-b border-slate-200 dark:border-slate-800">
              <tr><th className="text-left p-3">Code</th><th className="text-left p-3">Subject</th><th className="text-left p-3">Course / Sem</th><th className="text-left p-3">Type</th><th className="text-right p-3">Credits</th><th className="text-right p-3">Marks</th></tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
              {subjects.map((s) => (
                <tr key={s.id}><td className="p-3 font-mono text-xs">{s.code}</td><td className="p-3 font-semibold">{s.name}</td><td className="p-3 text-xs">{s.courseName} · {s.semesterName}</td><td className="p-3"><Badge variant="info">{s.subjectType}</Badge></td><td className="p-3 text-right tabular-nums">{s.credits}</td><td className="p-3 text-right tabular-nums text-xs">{s.maxInternalMarks} + {s.maxExternalMarks}</td></tr>
              ))}
            </tbody>
          </table>
        </Card>
      )}

      {tab === 'classrooms' && (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
          {classrooms.map((r) => (
            <Card key={r.id}>
              <p className="font-mono text-sm font-bold text-navy-800 dark:text-tealaccent-100">{r.roomNumber}</p>
              <p className="text-xs text-slate-500 mt-1">{r.building} · Floor {r.floor || '-'}</p>
              <div className="mt-3 flex items-center justify-between text-xs"><Badge variant="neutral">{r.roomType}</Badge><span className="tabular-nums font-medium">{r.capacity} seats</span></div>
            </Card>
          ))}
        </div>
      )}

      {/* Modals */}
      <Modal open={deptOpen} onClose={() => setDeptOpen(false)} title="Create Department" size="md">
        <form onSubmit={addDept} className="space-y-4">
          <div className="grid grid-cols-2 gap-3">
            <div><label className="ssms-label">Code *</label><input className="ssms-input" required value={dForm.code} onChange={(e) => setDForm({ ...dForm, code: e.target.value })} /></div>
            <div><label className="ssms-label">Building</label><input className="ssms-input" value={dForm.building} onChange={(e) => setDForm({ ...dForm, building: e.target.value })} /></div>
          </div>
          <div><label className="ssms-label">Name *</label><input className="ssms-input" required value={dForm.name} onChange={(e) => setDForm({ ...dForm, name: e.target.value })} /></div>
          <div><label className="ssms-label">Email</label><input type="email" className="ssms-input" value={dForm.email} onChange={(e) => setDForm({ ...dForm, email: e.target.value })} /></div>
          <div className="flex justify-end gap-2"><Button variant="outline" type="button" onClick={() => setDeptOpen(false)}>Cancel</Button><Button type="submit">Create</Button></div>
        </form>
      </Modal>

      <Modal open={courseOpen} onClose={() => setCourseOpen(false)} title="Create Course" size="md">
        <form onSubmit={addCourse} className="space-y-4">
          <div className="grid grid-cols-2 gap-3">
            <div><label className="ssms-label">Code *</label><input className="ssms-input" required value={cForm.code} onChange={(e) => setCForm({ ...cForm, code: e.target.value })} /></div>
            <div><label className="ssms-label">Department *</label><select className="ssms-input" required value={cForm.departmentId} onChange={(e) => setCForm({ ...cForm, departmentId: e.target.value })}><option value="">Select</option>{departments.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}</select></div>
          </div>
          <div><label className="ssms-label">Course Name *</label><input className="ssms-input" required value={cForm.name} onChange={(e) => setCForm({ ...cForm, name: e.target.value })} /></div>
          <div className="grid grid-cols-2 gap-3">
            <div><label className="ssms-label">Duration (Years)</label><input type="number" min={1} max={8} className="ssms-input" value={cForm.durationYears} onChange={(e) => setCForm({ ...cForm, durationYears: e.target.value })} /></div>
            <div><label className="ssms-label">Total Semesters</label><input type="number" min={1} max={16} className="ssms-input" value={cForm.totalSemesters} onChange={(e) => setCForm({ ...cForm, totalSemesters: e.target.value })} /></div>
          </div>
          <div className="flex justify-end gap-2"><Button variant="outline" type="button" onClick={() => setCourseOpen(false)}>Cancel</Button><Button type="submit">Create</Button></div>
        </form>
      </Modal>

      <Modal open={subOpen} onClose={() => setSubOpen(false)} title="Create Subject" size="md">
        <form onSubmit={addSubject} className="space-y-4">
          <div className="grid grid-cols-2 gap-3">
            <div><label className="ssms-label">Code *</label><input className="ssms-input" required value={sForm.code} onChange={(e) => setSForm({ ...sForm, code: e.target.value })} /></div>
            <div><label className="ssms-label">Credits</label><input type="number" step="0.5" className="ssms-input" value={sForm.credits} onChange={(e) => setSForm({ ...sForm, credits: e.target.value })} /></div>
          </div>
          <div><label className="ssms-label">Subject Name *</label><input className="ssms-input" required value={sForm.name} onChange={(e) => setSForm({ ...sForm, name: e.target.value })} /></div>
          <div className="grid grid-cols-2 gap-3">
            <div><label className="ssms-label">Department *</label><select className="ssms-input" required value={sForm.departmentId} onChange={(e) => setSForm({ ...sForm, departmentId: e.target.value })}><option value="">Select</option>{departments.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}</select></div>
            <div><label className="ssms-label">Course *</label><select className="ssms-input" required value={sForm.courseId} onChange={(e) => setSForm({ ...sForm, courseId: e.target.value, semesterId: '' })}><option value="">Select</option>{courses.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}</select></div>
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div><label className="ssms-label">Semester *</label><select className="ssms-input" required value={sForm.semesterId} onChange={(e) => setSForm({ ...sForm, semesterId: e.target.value })}><option value="">Select</option>{(selectedCourseObj?.semesters || []).map((sm: any) => <option key={sm.id} value={sm.id}>{sm.name}</option>)}</select></div>
            <div><label className="ssms-label">Type</label><select className="ssms-input" value={sForm.subjectType} onChange={(e) => setSForm({ ...sForm, subjectType: e.target.value })}><option value="THEORY">Theory</option><option value="PRACTICAL">Practical</option><option value="ELECTIVE">Elective</option></select></div>
          </div>
          <div className="flex justify-end gap-2"><Button variant="outline" type="button" onClick={() => setSubOpen(false)}>Cancel</Button><Button type="submit">Create</Button></div>
        </form>
      </Modal>

      <Modal open={roomOpen} onClose={() => setRoomOpen(false)} title="Add Classroom" size="md">
        <form onSubmit={addRoom} className="space-y-4">
          <div className="grid grid-cols-2 gap-3">
            <div><label className="ssms-label">Room Number *</label><input className="ssms-input" required value={rForm.roomNumber} onChange={(e) => setRForm({ ...rForm, roomNumber: e.target.value })} /></div>
            <div><label className="ssms-label">Capacity</label><input type="number" className="ssms-input" value={rForm.capacity} onChange={(e) => setRForm({ ...rForm, capacity: e.target.value })} /></div>
            <div><label className="ssms-label">Building</label><input className="ssms-input" value={rForm.building} onChange={(e) => setRForm({ ...rForm, building: e.target.value })} /></div>
            <div><label className="ssms-label">Type</label><select className="ssms-input" value={rForm.roomType} onChange={(e) => setRForm({ ...rForm, roomType: e.target.value })}><option value="LECTURE_HALL">Lecture Hall</option><option value="LAB">Lab</option><option value="SEMINAR_HALL">Seminar Hall</option></select></div>
          </div>
          <div className="flex justify-end gap-2"><Button variant="outline" type="button" onClick={() => setRoomOpen(false)}>Cancel</Button><Button type="submit">Add Room</Button></div>
        </form>
      </Modal>
    </div>
  );
};
