import React, { useEffect, useState } from 'react';
import { Plus, Upload, FileText, Download, CheckCircle2 } from 'lucide-react';
import api, { extractErrorMessage } from '../../api/client';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { Badge, Button, Card, EmptyState, Modal, PageHeader, Tabs, statusBadgeVariant } from '../../components/ui';

export const CourseworkPage: React.FC = () => {
  const { hasRole } = useAuth();
  const toast = useToast();
  const canManage = hasRole('SUPER_ADMIN', 'ADMIN', 'HOD', 'TEACHER');
  const isStudent = hasRole('STUDENT');

  const [tab, setTab] = useState('assignments');
  const [assignments, setAssignments] = useState<any[]>([]);
  const [materials, setMaterials] = useState<any[]>([]);
  const [subjects, setSubjects] = useState<any[]>([]);

  const [assignOpen, setAssignOpen] = useState(false);
  const [matOpen, setMatOpen] = useState(false);
  const [submitTarget, setSubmitTarget] = useState<any>(null);
  const [subsTarget, setSubsTarget] = useState<any>(null);
  const [subs, setSubs] = useState<any[]>([]);

  const [aForm, setAForm] = useState({ subjectId: '', title: '', description: '', dueDate: '', maxMarks: '20' });
  const [mForm, setMForm] = useState({ subjectId: '', title: '', description: '', materialType: 'PDF' });
  const [mFile, setMFile] = useState<File | null>(null);
  const [subContent, setSubContent] = useState('');
  const [subFile, setSubFile] = useState<File | null>(null);
  const [gradeDraft, setGradeDraft] = useState<Record<number, { marks: string; feedback: string }>>({});

  const load = () => {
    api.get('/coursework/assignments').then((r) => setAssignments(r.data.data || [])).catch(() => {});
    api.get('/coursework/materials').then((r) => setMaterials(r.data.data || [])).catch(() => {});
    api.get('/academics/subjects').then((r) => setSubjects(r.data.data || [])).catch(() => {});
  };

  useEffect(() => { load(); }, []);

  const createAssign = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await api.post('/coursework/assignments', {
        subjectId: Number(aForm.subjectId),
        title: aForm.title,
        description: aForm.description,
        dueDate: new Date(aForm.dueDate).toISOString(),
        maxMarks: Number(aForm.maxMarks),
      });
      toast.success('Assignment published.');
      setAssignOpen(false);
      load();
    } catch (err) { toast.error(extractErrorMessage(err)); }
  };

  const uploadMat = async (e: React.FormEvent) => {
    e.preventDefault();
    const fd = new FormData();
    fd.append('subjectId', mForm.subjectId);
    fd.append('title', mForm.title);
    fd.append('description', mForm.description);
    fd.append('materialType', mForm.materialType);
    if (mFile) fd.append('file', mFile);
    try {
      await api.post('/coursework/materials', fd, { headers: { 'Content-Type': 'multipart/form-data' } });
      toast.success('Study material uploaded.');
      setMatOpen(false);
      load();
    } catch (err) { toast.error(extractErrorMessage(err)); }
  };

  const submitWork = async (e: React.FormEvent) => {
    e.preventDefault();
    const fd = new FormData();
    if (subContent) fd.append('content', subContent);
    if (subFile) fd.append('file', subFile);
    try {
      await api.post(`/coursework/assignments/${submitTarget.id}/submit`, fd, { headers: { 'Content-Type': 'multipart/form-data' } });
      toast.success('Assignment submitted.');
      setSubmitTarget(null);
      setSubContent('');
      setSubFile(null);
      load();
    } catch (err) { toast.error(extractErrorMessage(err)); }
  };

  const openSubmissions = async (a: any) => {
    setSubsTarget(a);
    const r = await api.get(`/coursework/assignments/${a.id}/submissions`);
    setSubs(r.data.data || []);
  };

  const gradeSubmission = async (subId: number) => {
    const d = gradeDraft[subId];
    if (!d?.marks) return;
    try {
      await api.post(`/coursework/submissions/${subId}/grade`, { marksObtained: Number(d.marks), feedback: d.feedback || '' });
      toast.success('Submission graded.');
      if (subsTarget) openSubmissions(subsTarget);
    } catch (err) { toast.error(extractErrorMessage(err)); }
  };

  return (
    <div>
      <PageHeader
        title="Assignments & Study Materials"
        description="Coursework management, student submissions, grading feedback, and subject notes repository."
        actions={canManage && (
          <Button size="sm" icon={<Plus className="w-4 h-4" />} onClick={() => tab === 'assignments' ? setAssignOpen(true) : setMatOpen(true)}>
            {tab === 'assignments' ? 'New Assignment' : 'Upload Material'}
          </Button>
        )}
      />

      <Tabs active={tab} onChange={setTab} tabs={[
        { id: 'assignments', label: 'Assignments', count: assignments.length },
        { id: 'materials', label: 'Study Materials', count: materials.length },
      ]} />

      {tab === 'assignments' && (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          {assignments.length === 0 ? <Card className="md:col-span-2"><EmptyState title="No assignments yet" /></Card> : assignments.map((a) => (
            <Card key={a.id}>
              <div className="flex items-start justify-between gap-2">
                <div>
                  <span className="font-mono text-xs text-tealaccent-700 dark:text-tealaccent-100">{a.subjectCode}</span>
                  <h3 className="text-base font-bold mt-0.5">{a.title}</h3>
                </div>
                <Badge variant={statusBadgeVariant(a.mySubmissionStatus || a.status)}>{a.mySubmissionStatus || a.status}</Badge>
              </div>
              <p className="text-xs text-slate-600 dark:text-slate-400 mt-2">{a.description}</p>
              <div className="mt-3 text-xs text-slate-500 flex flex-wrap gap-4">
                <span>Due: <strong>{new Date(a.dueDate).toLocaleDateString()}</strong></span>
                <span>Max Marks: <strong>{a.maxMarks}</strong></span>
                <span>Faculty: {a.facultyName}</span>
              </div>
              {isStudent && a.myMarks !== undefined && a.myMarks !== null && (
                <div className="mt-3 p-2.5 rounded-lg bg-emerald-50 dark:bg-emerald-950/40 text-xs text-emerald-800 dark:text-emerald-300 flex items-center gap-2">
                  <CheckCircle2 className="w-4 h-4" /> Score: <strong>{a.myMarks}/{a.maxMarks}</strong> {a.myFeedback ? `— ${a.myFeedback}` : ''}
                </div>
              )}
              <div className="mt-4 pt-3 border-t border-slate-100 dark:border-slate-800 flex items-center justify-between">
                <span className="text-xs text-slate-500 tabular-nums">{a.submissionCount} submission(s)</span>
                {isStudent && <Button size="sm" variant="teal" icon={<Upload className="w-3.5 h-3.5" />} onClick={() => setSubmitTarget(a)}>{a.mySubmissionStatus ? 'Resubmit' : 'Submit'}</Button>}
                {canManage && <Button size="sm" variant="outline" onClick={() => openSubmissions(a)}>Review Submissions</Button>}
              </div>
            </Card>
          ))}
        </div>
      )}

      {tab === 'materials' && (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
          {materials.length === 0 ? <Card className="md:col-span-3"><EmptyState title="No study materials uploaded" /></Card> : materials.map((m) => (
            <Card key={m.id}>
              <div className="flex items-start justify-between">
                <div className="p-2 rounded-lg bg-navy-50 dark:bg-navy-900/60 text-navy-800 dark:text-tealaccent-100"><FileText className="w-4 h-4" /></div>
                <Badge variant="info">{m.materialType}</Badge>
              </div>
              <h3 className="font-bold text-sm mt-3">{m.title}</h3>
              <p className="text-xs text-slate-500 mt-1">{m.subjectCode} — {m.subjectName}</p>
              <p className="text-xs text-slate-500 mt-2">{m.description}</p>
              <div className="mt-4 pt-3 border-t border-slate-100 dark:border-slate-800 flex items-center justify-between text-xs">
                <span className="text-slate-400">By {m.uploadedBy}</span>
                {m.fileUrl ? (
                  <a href={m.fileUrl} target="_blank" rel="noreferrer" className="text-tealaccent-700 dark:text-tealaccent-100 font-semibold inline-flex items-center gap-1 hover:underline"><Download className="w-3.5 h-3.5" /> Download</a>
                ) : <span className="text-slate-400">{m.fileName || 'Reference'}</span>}
              </div>
            </Card>
          ))}
        </div>
      )}

      {/* Modals */}
      <Modal open={assignOpen} onClose={() => setAssignOpen(false)} title="Create Assignment" size="md">
        <form onSubmit={createAssign} className="space-y-4">
          <div><label className="ssms-label">Subject *</label><select className="ssms-input" required value={aForm.subjectId} onChange={(e) => setAForm({ ...aForm, subjectId: e.target.value })}><option value="">Select</option>{subjects.map((s) => <option key={s.id} value={s.id}>{s.code} — {s.name}</option>)}</select></div>
          <div><label className="ssms-label">Title *</label><input className="ssms-input" required value={aForm.title} onChange={(e) => setAForm({ ...aForm, title: e.target.value })} /></div>
          <div><label className="ssms-label">Description</label><textarea rows={3} className="ssms-input" value={aForm.description} onChange={(e) => setAForm({ ...aForm, description: e.target.value })} /></div>
          <div className="grid grid-cols-2 gap-3">
            <div><label className="ssms-label">Due Date *</label><input type="datetime-local" className="ssms-input" required value={aForm.dueDate} onChange={(e) => setAForm({ ...aForm, dueDate: e.target.value })} /></div>
            <div><label className="ssms-label">Max Marks</label><input type="number" className="ssms-input" value={aForm.maxMarks} onChange={(e) => setAForm({ ...aForm, maxMarks: e.target.value })} /></div>
          </div>
          <div className="flex justify-end gap-2"><Button variant="outline" type="button" onClick={() => setAssignOpen(false)}>Cancel</Button><Button type="submit">Publish</Button></div>
        </form>
      </Modal>

      <Modal open={matOpen} onClose={() => setMatOpen(false)} title="Upload Study Material" size="md">
        <form onSubmit={uploadMat} className="space-y-4">
          <div><label className="ssms-label">Subject *</label><select className="ssms-input" required value={mForm.subjectId} onChange={(e) => setMForm({ ...mForm, subjectId: e.target.value })}><option value="">Select</option>{subjects.map((s) => <option key={s.id} value={s.id}>{s.code} — {s.name}</option>)}</select></div>
          <div><label className="ssms-label">Title *</label><input className="ssms-input" required value={mForm.title} onChange={(e) => setMForm({ ...mForm, title: e.target.value })} /></div>
          <div><label className="ssms-label">Type</label><select className="ssms-input" value={mForm.materialType} onChange={(e) => setMForm({ ...mForm, materialType: e.target.value })}><option value="PDF">PDF</option><option value="NOTES">Notes</option><option value="SLIDES">Slides</option><option value="DOCUMENT">Document</option></select></div>
          <div><label className="ssms-label">Description</label><textarea rows={2} className="ssms-input" value={mForm.description} onChange={(e) => setMForm({ ...mForm, description: e.target.value })} /></div>
          <div><label className="ssms-label">Attachment (PDF/DOCX/PPTX, max 10MB)</label><input type="file" className="ssms-input" onChange={(e) => setMFile(e.target.files?.[0] || null)} /></div>
          <div className="flex justify-end gap-2"><Button variant="outline" type="button" onClick={() => setMatOpen(false)}>Cancel</Button><Button type="submit">Upload</Button></div>
        </form>
      </Modal>

      <Modal open={!!submitTarget} onClose={() => setSubmitTarget(null)} title={`Submit — ${submitTarget?.title}`} size="md">
        <form onSubmit={submitWork} className="space-y-4">
          <div><label className="ssms-label">Submission Notes / Answer</label><textarea rows={4} className="ssms-input" value={subContent} onChange={(e) => setSubContent(e.target.value)} /></div>
          <div><label className="ssms-label">Attach File (optional)</label><input type="file" className="ssms-input" onChange={(e) => setSubFile(e.target.files?.[0] || null)} /></div>
          <div className="flex justify-end gap-2"><Button variant="outline" type="button" onClick={() => setSubmitTarget(null)}>Cancel</Button><Button type="submit">Submit Work</Button></div>
        </form>
      </Modal>

      <Modal open={!!subsTarget} onClose={() => setSubsTarget(null)} title={`Submissions — ${subsTarget?.title}`} size="xl">
        {subs.length === 0 ? <EmptyState title="No submissions yet" /> : (
          <div className="space-y-3">
            {subs.map((s) => {
              const g = gradeDraft[s.id] || { marks: s.marksObtained ?? '', feedback: s.feedback ?? '' };
              return (
                <div key={s.id} className="p-4 rounded-xl border border-slate-200 dark:border-slate-800 space-y-2">
                  <div className="flex items-center justify-between">
                    <div><span className="font-semibold">{s.studentName}</span> <span className="text-xs font-mono text-slate-400">({s.studentCode})</span></div>
                    <Badge variant={statusBadgeVariant(s.status)}>{s.status}</Badge>
                  </div>
                  <p className="text-xs text-slate-600 dark:text-slate-300">{s.content}</p>
                  <div className="flex flex-wrap items-center gap-2 pt-2">
                    <input type="number" step="0.5" placeholder="Marks" className="ssms-input !py-1.5 w-24" value={g.marks} onChange={(e) => setGradeDraft({ ...gradeDraft, [s.id]: { ...g, marks: e.target.value } })} />
                    <input placeholder="Feedback" className="ssms-input !py-1.5 flex-1 min-w-[160px]" value={g.feedback} onChange={(e) => setGradeDraft({ ...gradeDraft, [s.id]: { ...g, feedback: e.target.value } })} />
                    <Button size="sm" onClick={() => gradeSubmission(s.id)}>Save Grade</Button>
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </Modal>
    </div>
  );
};
