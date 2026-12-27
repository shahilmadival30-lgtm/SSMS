import React, { useEffect, useState } from 'react';
import { Plus, Trash2 } from 'lucide-react';
import api, { extractErrorMessage } from '../../api/client';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { Badge, Button, Card, Modal, PageHeader } from '../../components/ui';

const DAYS = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY'];

export const TimetablePage: React.FC = () => {
  const { hasRole } = useAuth();
  const toast = useToast();
  const canManage = hasRole('SUPER_ADMIN', 'ADMIN', 'HOD');

  const [slots, setSlots] = useState<any[]>([]);
  const [courses, setCourses] = useState<any[]>([]);
  const [sections, setSections] = useState<any[]>([]);
  const [subjects, setSubjects] = useState<any[]>([]);
  const [faculty, setFaculty] = useState<any[]>([]);
  const [rooms, setRooms] = useState<any[]>([]);
  const [open, setOpen] = useState(false);

  const [form, setForm] = useState({
    courseId: '', semesterId: '', sectionId: '', subjectId: '', facultyId: '', classroomId: '',
    dayOfWeek: 'MONDAY', startTime: '09:00', endTime: '10:00', published: true,
  });

  const load = () => {
    api.get('/timetables').then((r) => setSlots(r.data.data || [])).catch(() => {});
  };

  useEffect(() => {
    load();
    if (canManage) {
      api.get('/academics/courses').then((r) => setCourses(r.data.data || [])).catch(() => {});
      api.get('/academics/sections').then((r) => setSections(r.data.data || [])).catch(() => {});
      api.get('/academics/subjects').then((r) => setSubjects(r.data.data || [])).catch(() => {});
      api.get('/faculty?size=50').then((r) => setFaculty(r.data.data.content || [])).catch(() => {});
      api.get('/academics/classrooms').then((r) => setRooms(r.data.data || [])).catch(() => {});
    }
  }, []);

  const createSlot = async (e: React.FormEvent) => {
    e.preventDefault();
    const sec = sections.find((s) => String(s.id) === form.sectionId);
    try {
      await api.post('/timetables', {
        courseId: Number(form.courseId || sec?.courseId),
        semesterId: Number(form.semesterId || sec?.semesterId),
        sectionId: Number(form.sectionId),
        subjectId: Number(form.subjectId),
        facultyId: Number(form.facultyId),
        classroomId: Number(form.classroomId),
        dayOfWeek: form.dayOfWeek,
        startTime: form.startTime,
        endTime: form.endTime,
        published: form.published,
      });
      toast.success('Timetable slot added.');
      setOpen(false);
      load();
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  const remove = async (id: number) => {
    try { await api.delete(`/timetables/${id}`); toast.success('Slot removed.'); load(); }
    catch (err) { toast.error(extractErrorMessage(err)); }
  };

  return (
    <div>
      <PageHeader
        title="Weekly Timetable"
        description="Conflict-checked schedules preventing teacher, classroom, and section overlaps."
        actions={canManage && <Button size="sm" icon={<Plus className="w-4 h-4" />} onClick={() => setOpen(true)}>Add Class Slot</Button>}
      />

      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
        {DAYS.map((day) => {
          const daySlots = slots.filter((s) => s.dayOfWeek === day);
          return (
            <Card key={day}>
              <div className="flex items-center justify-between mb-3 pb-2 border-b border-slate-100 dark:border-slate-800">
                <h2 className="text-xs font-bold uppercase tracking-wider text-navy-800 dark:text-tealaccent-100">{day}</h2>
                <span className="text-[11px] text-slate-400 tabular-nums">{daySlots.length} class(es)</span>
              </div>
              {daySlots.length === 0 ? (
                <p className="text-xs text-slate-400 py-4 text-center">No classes scheduled</p>
              ) : (
                <div className="space-y-2.5">
                  {daySlots.map((slot) => (
                    <div key={slot.id} className="p-3 rounded-xl bg-slate-50 dark:bg-slate-800/60 border border-slate-200/70 dark:border-slate-700/60 text-xs">
                      <div className="flex items-start justify-between gap-2">
                        <span className="font-mono font-bold text-tealaccent-700 dark:text-tealaccent-100 tabular-nums">{slot.startTime.slice(0, 5)} – {slot.endTime.slice(0, 5)}</span>
                        <div className="flex items-center gap-1">
                          <Badge variant="neutral">{slot.roomNumber}</Badge>
                          {canManage && <button onClick={() => remove(slot.id)} className="text-slate-400 hover:text-red-600 p-0.5" aria-label="Remove slot"><Trash2 className="w-3.5 h-3.5" /></button>}
                        </div>
                      </div>
                      <p className="font-semibold text-sm text-slate-900 dark:text-white mt-1">{slot.subjectCode} · {slot.subjectName}</p>
                      <p className="text-slate-500 mt-0.5">{slot.facultyName} · Sec {slot.sectionName}</p>
                    </div>
                  ))}
                </div>
              )}
            </Card>
          );
        })}
      </div>

      <Modal open={open} onClose={() => setOpen(false)} title="Schedule Timetable Slot" subtitle="Automatic overlap detection checks teacher, room, and section availability.">
        <form onSubmit={createSlot} className="space-y-4">
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div><label className="ssms-label">Section *</label><select className="ssms-input" required value={form.sectionId} onChange={(e) => setForm({ ...form, sectionId: e.target.value })}><option value="">Select</option>{sections.map((s) => <option key={s.id} value={s.id}>{s.courseName} — {s.semesterName} Sec {s.name}</option>)}</select></div>
            <div><label className="ssms-label">Subject *</label><select className="ssms-input" required value={form.subjectId} onChange={(e) => setForm({ ...form, subjectId: e.target.value })}><option value="">Select</option>{subjects.map((s) => <option key={s.id} value={s.id}>{s.code} — {s.name}</option>)}</select></div>
            <div><label className="ssms-label">Faculty *</label><select className="ssms-input" required value={form.facultyId} onChange={(e) => setForm({ ...form, facultyId: e.target.value })}><option value="">Select</option>{faculty.map((f) => <option key={f.id} value={f.id}>{f.fullName}</option>)}</select></div>
            <div><label className="ssms-label">Classroom *</label><select className="ssms-input" required value={form.classroomId} onChange={(e) => setForm({ ...form, classroomId: e.target.value })}><option value="">Select</option>{rooms.map((r) => <option key={r.id} value={r.id}>{r.roomNumber} ({r.building})</option>)}</select></div>
            <div><label className="ssms-label">Day *</label><select className="ssms-input" value={form.dayOfWeek} onChange={(e) => setForm({ ...form, dayOfWeek: e.target.value })}>{DAYS.map((d) => <option key={d} value={d}>{d}</option>)}</select></div>
            <div className="grid grid-cols-2 gap-2">
              <div><label className="ssms-label">Start *</label><input type="time" className="ssms-input" required value={form.startTime} onChange={(e) => setForm({ ...form, startTime: e.target.value })} /></div>
              <div><label className="ssms-label">End *</label><input type="time" className="ssms-input" required value={form.endTime} onChange={(e) => setForm({ ...form, endTime: e.target.value })} /></div>
            </div>
          </div>
          <div className="flex justify-end gap-2"><Button variant="outline" type="button" onClick={() => setOpen(false)}>Cancel</Button><Button type="submit">Add Slot</Button></div>
        </form>
      </Modal>
    </div>
  );
};
