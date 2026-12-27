import React, { useEffect, useState } from 'react';
import { Plus, Download, Send, FileCheck2 } from 'lucide-react';
import api, { downloadBlob, extractErrorMessage } from '../../api/client';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { Badge, Button, Card, EmptyState, Modal, PageHeader, statusBadgeVariant } from '../../components/ui';

export const ExamsPage: React.FC = () => {
  const { user, hasRole } = useAuth();
  const toast = useToast();
  const isStaff = hasRole('SUPER_ADMIN', 'ADMIN', 'PRINCIPAL', 'HOD', 'TEACHER');
  const canManage = hasRole('SUPER_ADMIN', 'ADMIN', 'HOD');

  const [exams, setExams] = useState<any[]>([]);
  const [courses, setCourses] = useState<any[]>([]);
  const [subjects, setSubjects] = useState<any[]>([]);
  const [students, setStudents] = useState<any[]>([]);
  const [studentResults, setStudentResults] = useState<any[]>([]);
  const [selectedResults, setSelectedResults] = useState<any[]>([]);
  const [viewResultsExam, setViewResultsExam] = useState<any>(null);

  const [createOpen, setCreateOpen] = useState(false);
  const [marksOpen, setMarksOpen] = useState<any>(null);
  const [markSubjectId, setMarkSubjectId] = useState('');
  const [markDraft, setMarkDraft] = useState<Record<number, { internal: string; external: string; assignment: string }>>({});
  const [examForm, setExamForm] = useState({ name: '', examType: 'SEMESTER', courseId: '', startDate: '', endDate: '', description: '' });

  const load = () => {
    api.get('/exams').then((r) => setExams(r.data.data || [])).catch(() => {});
    if (isStaff) {
      api.get('/academics/courses').then((r) => setCourses(r.data.data || [])).catch(() => {});
      api.get('/academics/subjects').then((r) => setSubjects(r.data.data || [])).catch(() => {});
      api.get('/students?size=100').then((r) => setStudents(r.data.data.content || [])).catch(() => {});
    } else if (hasRole('STUDENT') && user?.studentId) {
      api.get(`/exams/results/student/${user.studentId}`).then((r) => setStudentResults(r.data.data || [])).catch(() => {});
    } else if (hasRole('PARENT')) {
      api.get('/students/my-children').then((r) => {
        const first = (r.data.data || [])[0];
        if (first) api.get(`/exams/results/student/${first.id}`).then((res) => setStudentResults(res.data.data || []));
      }).catch(() => {});
    }
  };

  useEffect(() => { load(); }, []);

  const createExam = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await api.post('/exams', { ...examForm, courseId: examForm.courseId ? Number(examForm.courseId) : null });
      toast.success('Examination scheduled.');
      setCreateOpen(false);
      load();
    } catch (err) { toast.error(extractErrorMessage(err)); }
  };

  const publish = async (examId: number) => {
    try {
      const r = await api.post(`/exams/${examId}/publish`);
      toast.success(`Published ${r.data.data.publishedCount} student results.`);
      load();
    } catch (err) { toast.error(extractErrorMessage(err)); }
  };

  const openResults = async (exam: any) => {
    setViewResultsExam(exam);
    const r = await api.get(`/exams/${exam.id}/results`);
    setSelectedResults(r.data.data || []);
  };

  const saveMarks = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!marksOpen || !markSubjectId) return;
    try {
      // Ensure subject is scheduled on exam first
      await api.post(`/exams/${marksOpen.id}/subjects`, {
        subjectId: Number(markSubjectId), examDate: marksOpen.startDate, maxMarks: 100, passingMarks: 40,
      });
      const marks = students.filter((s) => markDraft[s.id]).map((s) => ({
        studentId: s.id,
        internalMarks: Number(markDraft[s.id].internal || 0),
        externalMarks: Number(markDraft[s.id].external || 0),
        assignmentMarks: Number(markDraft[s.id].assignment || 0),
        absent: false,
      }));
      if (marks.length === 0) { toast.error('Enter marks for at least one student.'); return; }
      await api.post(`/exams/${marksOpen.id}/marks`, { subjectId: Number(markSubjectId), marks });
      toast.success('Marks saved and graded.');
      setMarksOpen(null);
      load();
    } catch (err) { toast.error(extractErrorMessage(err)); }
  };

  return (
    <div>
      <PageHeader
        title="Examinations & Results"
        description="Manage exam schedules, marks validation, automatic SGPA/CGPA grading, and official PDF marksheets."
        actions={canManage && <Button size="sm" icon={<Plus className="w-4 h-4" />} onClick={() => setCreateOpen(true)}>Create Exam</Button>}
      />

      {!isStaff && (
        <div className="space-y-4 mb-8">
          <h2 className="text-sm font-semibold uppercase tracking-wider text-slate-500">Published Results & Marksheets</h2>
          {studentResults.length === 0 ? <Card><EmptyState title="No published results yet" /></Card> : studentResults.map((r) => (
            <Card key={r.id}>
              <div className="flex flex-wrap items-start justify-between gap-4 mb-4">
                <div>
                  <h3 className="text-base font-bold">{r.examinationName}</h3>
                  <p className="text-xs text-slate-500">{r.studentCode} · Percentage: <strong>{r.percentage}%</strong> · SGPA: <strong>{r.sgpa}</strong> · CGPA: <strong>{r.cgpa}</strong></p>
                </div>
                <div className="flex items-center gap-2">
                  <Badge variant={statusBadgeVariant(r.resultStatus)}>{r.resultStatus}</Badge>
                  <Button size="sm" variant="outline" icon={<Download className="w-3.5 h-3.5" />} onClick={() => downloadBlob(`/exams/results/${r.id}/marksheet/pdf`, `marksheet-${r.studentCode}.pdf`)}>PDF Marksheet</Button>
                </div>
              </div>
              <div className="overflow-x-auto">
                <table className="w-full text-xs">
                  <thead className="text-slate-500 border-b border-slate-200 dark:border-slate-800">
                    <tr><th className="text-left py-2">Code</th><th className="text-left py-2">Subject</th><th className="text-right py-2">Credits</th><th className="text-right py-2">Marks</th><th className="text-right py-2">Grade</th></tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                    {(r.subjects || []).map((s: any, idx: number) => (
                      <tr key={idx}><td className="py-2 font-mono">{s.subjectCode}</td><td className="py-2">{s.subjectName}</td><td className="py-2 text-right tabular-nums">{s.credits}</td><td className="py-2 text-right tabular-nums">{s.totalMarks}/{s.maxMarks}</td><td className="py-2 text-right font-bold">{s.grade}</td></tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </Card>
          ))}
        </div>
      )}

      {exams.length === 0 ? (
        <Card><EmptyState title="No examinations scheduled yet" description="Create an examination to schedule subjects, record marks, and publish results." /></Card>
      ) : (
      <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
        {exams.map((ex) => (
          <Card key={ex.id}>
            <div className="flex items-start justify-between gap-2">
              <div>
                <Badge variant="info">{ex.examType}</Badge>
                <h3 className="text-base font-bold mt-2">{ex.name}</h3>
                <p className="text-xs text-slate-500 mt-0.5">{ex.courseName} · {ex.startDate} to {ex.endDate}</p>
              </div>
              <Badge variant={statusBadgeVariant(ex.status)}>{ex.status}</Badge>
            </div>
            <div className="mt-3 text-xs text-slate-500">Scheduled subjects: {(ex.subjects || []).map((s: any) => s.subjectCode).join(', ') || 'None yet'}</div>
            {isStaff && (
              <div className="mt-4 pt-3 border-t border-slate-100 dark:border-slate-800 flex flex-wrap gap-2">
                {hasRole('SUPER_ADMIN', 'ADMIN', 'HOD', 'TEACHER') && (
                  <Button size="sm" variant="secondary" icon={<FileCheck2 className="w-3.5 h-3.5" />} onClick={() => { setMarksOpen(ex); setMarkSubjectId(subjects[0]?.id ? String(subjects[0].id) : ''); }}>Enter Marks</Button>
                )}
                {hasRole('SUPER_ADMIN', 'ADMIN') && ex.status !== 'PUBLISHED' && (
                  <Button size="sm" variant="teal" icon={<Send className="w-3.5 h-3.5" />} onClick={() => publish(ex.id)}>Publish Results</Button>
                )}
                <Button size="sm" variant="outline" onClick={() => openResults(ex)}>View Results</Button>
              </div>
            )}
          </Card>
        ))}
      </div>
      )}

      <Modal open={createOpen} onClose={() => setCreateOpen(false)} title="Create Examination" size="md">
        <form onSubmit={createExam} className="space-y-4">
          <div><label className="ssms-label">Exam Name *</label><input className="ssms-input" required value={examForm.name} onChange={(e) => setExamForm({ ...examForm, name: e.target.value })} /></div>
          <div className="grid grid-cols-2 gap-3">
            <div><label className="ssms-label">Type</label><select className="ssms-input" value={examForm.examType} onChange={(e) => setExamForm({ ...examForm, examType: e.target.value })}><option value="INTERNAL">Internal</option><option value="MIDTERM">Midterm</option><option value="SEMESTER">Semester</option><option value="PRACTICAL">Practical</option></select></div>
            <div><label className="ssms-label">Course</label><select className="ssms-input" value={examForm.courseId} onChange={(e) => setExamForm({ ...examForm, courseId: e.target.value })}><option value="">All Courses</option>{courses.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}</select></div>
            <div><label className="ssms-label">Start Date *</label><input type="date" className="ssms-input" required value={examForm.startDate} onChange={(e) => setExamForm({ ...examForm, startDate: e.target.value })} /></div>
            <div><label className="ssms-label">End Date *</label><input type="date" className="ssms-input" required value={examForm.endDate} onChange={(e) => setExamForm({ ...examForm, endDate: e.target.value })} /></div>
          </div>
          <div className="flex justify-end gap-2"><Button variant="outline" type="button" onClick={() => setCreateOpen(false)}>Cancel</Button><Button type="submit">Create</Button></div>
        </form>
      </Modal>

      <Modal open={!!marksOpen} onClose={() => setMarksOpen(null)} title={`Enter Marks — ${marksOpen?.name}`} size="xl">
        <form onSubmit={saveMarks} className="space-y-4">
          <div className="max-w-sm"><label className="ssms-label">Subject *</label>
            <select className="ssms-input" required value={markSubjectId} onChange={(e) => setMarkSubjectId(e.target.value)}>
              {subjects.map((s) => <option key={s.id} value={s.id}>{s.code} — {s.name}</option>)}
            </select>
          </div>
          <div className="overflow-x-auto max-h-72 border border-slate-200 dark:border-slate-800 rounded-lg">
            <table className="w-full text-xs">
              <thead className="bg-slate-50 dark:bg-slate-800"><tr><th className="text-left p-2.5">Student</th><th className="text-left p-2.5">Internal (0-40)</th><th className="text-left p-2.5">External (0-60)</th><th className="text-left p-2.5">Assign.</th></tr></thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                {students.map((s) => {
                  const row = markDraft[s.id] || { internal: '', external: '', assignment: '' };
                  return (
                    <tr key={s.id}>
                      <td className="p-2.5 font-medium">{s.fullName}<div className="text-[10px] text-slate-400">{s.studentCode}</div></td>
                      <td className="p-2"><input type="number" min={0} max={100} className="ssms-input !py-1 w-24" value={row.internal} onChange={(e) => setMarkDraft({ ...markDraft, [s.id]: { ...row, internal: e.target.value } })} /></td>
                      <td className="p-2"><input type="number" min={0} max={100} className="ssms-input !py-1 w-24" value={row.external} onChange={(e) => setMarkDraft({ ...markDraft, [s.id]: { ...row, external: e.target.value } })} /></td>
                      <td className="p-2"><input type="number" min={0} max={100} className="ssms-input !py-1 w-24" value={row.assignment} onChange={(e) => setMarkDraft({ ...markDraft, [s.id]: { ...row, assignment: e.target.value } })} /></td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
          <div className="flex justify-end gap-2"><Button variant="outline" type="button" onClick={() => setMarksOpen(null)}>Cancel</Button><Button type="submit">Save & Compute Grades</Button></div>
        </form>
      </Modal>

      <Modal open={!!viewResultsExam} onClose={() => setViewResultsExam(null)} title={`Results — ${viewResultsExam?.name}`} size="xl">
        {selectedResults.length === 0 ? <EmptyState title="Results not published yet" /> : (
          <table className="w-full text-sm">
            <thead className="text-[11px] uppercase tracking-wider text-slate-500 border-b border-slate-200 dark:border-slate-800">
              <tr><th className="text-left p-2.5">Student</th><th className="text-right p-2.5">Obtained</th><th className="text-right p-2.5">%</th><th className="text-right p-2.5">SGPA</th><th className="text-left p-2.5 pl-4">Status</th><th className="text-right p-2.5">Marksheet</th></tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
              {selectedResults.map((r) => (
                <tr key={r.id}>
                  <td className="p-2.5 font-semibold">{r.studentName}<div className="text-[10px] font-mono text-slate-400">{r.studentCode}</div></td>
                  <td className="p-2.5 text-right tabular-nums">{r.totalObtained}/{r.totalMaximum}</td>
                  <td className="p-2.5 text-right tabular-nums">{r.percentage}%</td>
                  <td className="p-2.5 text-right font-bold tabular-nums">{r.sgpa}</td>
                  <td className="p-2.5 pl-4"><Badge variant={statusBadgeVariant(r.resultStatus)}>{r.resultStatus}</Badge></td>
                  <td className="p-2.5 text-right"><Button size="sm" variant="ghost" icon={<Download className="w-3.5 h-3.5" />} onClick={() => downloadBlob(`/exams/results/${r.id}/marksheet/pdf`, `marksheet-${r.studentCode}.pdf`)}>PDF</Button></td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </Modal>
    </div>
  );
};
