import React, { useEffect, useState } from 'react';
import { AlertTriangle, CheckCircle2, Save } from 'lucide-react';
import api, { extractErrorMessage } from '../../api/client';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { Badge, Button, Card, EmptyState, PageHeader, Tabs, statusBadgeVariant } from '../../components/ui';

export const AttendancePage: React.FC = () => {
  const { user, hasRole } = useAuth();
  const toast = useToast();
  const isStaff = hasRole('SUPER_ADMIN', 'ADMIN', 'PRINCIPAL', 'HOD', 'TEACHER');
  const canMark = hasRole('SUPER_ADMIN', 'ADMIN', 'HOD', 'TEACHER');

  const [tab, setTab] = useState(isStaff ? 'mark' : 'report');
  const [subjects, setSubjects] = useState<any[]>([]);
  const [subjectId, setSubjectId] = useState('');
  const [date, setDate] = useState(new Date().toISOString().slice(0, 10));
  const [sheet, setSheet] = useState<any[]>([]);
  const [saving, setSaving] = useState(false);

  const [summary, setSummary] = useState<{ students: any[]; lowAttendanceAlerts: any[] }>({ students: [], lowAttendanceAlerts: [] });
  const [studentReport, setStudentReport] = useState<any>(null);

  useEffect(() => {
    if (isStaff) {
      api.get('/academics/subjects').then((r) => {
        const list = r.data.data || [];
        setSubjects(list);
        if (list.length > 0) setSubjectId(String(list[0].id));
      }).catch(() => {});
      api.get('/attendance/summary').then((r) => setSummary(r.data.data || { students: [], lowAttendanceAlerts: [] })).catch(() => {});
    } else if (hasRole('STUDENT') && user?.studentId) {
      api.get(`/attendance/student/${user.studentId}`).then((r) => setStudentReport(r.data.data)).catch(() => {});
    } else if (hasRole('PARENT')) {
      api.get('/students/my-children').then((r) => {
        const first = (r.data.data || [])[0];
        if (first) api.get(`/attendance/student/${first.id}`).then((res) => setStudentReport(res.data.data));
      }).catch(() => {});
    }
  }, []);

  const loadSheet = () => {
    if (!subjectId || !date) return;
    api.get(`/attendance/sheet?subjectId=${subjectId}&date=${date}`)
      .then((r) => setSheet(r.data.data || []))
      .catch((e) => toast.error(extractErrorMessage(e)));
  };

  useEffect(() => { if (isStaff && subjectId) loadSheet(); }, [subjectId, date]);

  const setStatus = (studentId: number, status: string) => {
    setSheet((prev) => prev.map((row) => (row.studentId === studentId ? { ...row, status } : row)));
  };

  const saveAttendance = async () => {
    if (!subjectId || sheet.length === 0) return;
    setSaving(true);
    try {
      await api.post('/attendance/mark', {
        subjectId: Number(subjectId),
        date,
        sessionSlot: 'SESSION_1',
        records: sheet.map((r) => ({ studentId: r.studentId, status: r.status, remarks: r.remarks || '' })),
      });
      toast.success('Attendance saved and audit trail updated.');
      loadSheet();
      api.get('/attendance/summary').then((r) => setSummary(r.data.data || { students: [], lowAttendanceAlerts: [] }));
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  if (!isStaff) {
    return (
      <div>
        <PageHeader title="Attendance Record" description="Subject-wise attendance percentages and recent session history." />
        {!studentReport ? <Card><EmptyState title="No attendance data available" /></Card> : (
          <div className="space-y-6">
            <Card>
              <div className="flex flex-wrap items-center justify-between gap-4">
                <div>
                  <p className="text-xs uppercase font-semibold text-slate-500">{studentReport.studentCode}</p>
                  <h2 className="text-xl font-bold">{studentReport.studentName}</h2>
                </div>
                <div className="text-right">
                  <p className="text-3xl font-bold tabular-nums">{studentReport.percentage}%</p>
                  <p className="text-xs text-slate-500">{studentReport.attended} / {studentReport.totalClasses} classes attended</p>
                </div>
              </div>
              {studentReport.lowAttendanceAlert && (
                <div className="mt-4 p-3 rounded-lg bg-red-50 dark:bg-red-950/40 border border-red-200 dark:border-red-900 text-xs text-red-700 dark:text-red-300 flex items-center gap-2">
                  <AlertTriangle className="w-4 h-4 shrink-0" /> Attendance is below the 75% institutional minimum requirement.
                </div>
              )}
            </Card>
            <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
              {(studentReport.subjectSummary || []).map((s: any) => (
                <Card key={s.subjectId}>
                  <p className="font-mono text-xs text-tealaccent-700 dark:text-tealaccent-100">{s.subjectCode}</p>
                  <h3 className="font-semibold text-sm mt-0.5">{s.subjectName}</h3>
                  <div className="mt-3 flex items-baseline justify-between">
                    <span className="text-2xl font-bold tabular-nums">{s.percentage}%</span>
                    <span className="text-xs text-slate-500">{s.attended}/{s.totalClasses}</span>
                  </div>
                </Card>
              ))}
            </div>
            <Card padding={false} className="overflow-x-auto">
              <table className="w-full text-sm">
                <thead className="text-[11px] uppercase tracking-wider text-slate-500 border-b border-slate-200 dark:border-slate-800">
                  <tr><th className="text-left p-3">Date</th><th className="text-left p-3">Subject</th><th className="text-left p-3">Slot</th><th className="text-left p-3">Status</th></tr>
                </thead>
                <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                  {(studentReport.history || []).map((h: any) => (
                    <tr key={h.id}><td className="p-3 tabular-nums">{h.date}</td><td className="p-3">{h.subjectCode} — {h.subjectName}</td><td className="p-3 text-xs text-slate-500">{h.slot}</td><td className="p-3"><Badge variant={statusBadgeVariant(h.status)}>{h.status}</Badge></td></tr>
                  ))}
                </tbody>
              </table>
            </Card>
          </div>
        )}
      </div>
    );
  }

  return (
    <div>
      <PageHeader title="Attendance Management" description="Daily subject-wise marking, duplicate prevention, audit logs, and low-attendance alerts." />
      <Tabs active={tab} onChange={setTab} tabs={[
        { id: 'mark', label: 'Mark Attendance' },
        { id: 'summary', label: 'Student Summary', count: summary.students.length },
        { id: 'alerts', label: 'Low Attendance (<75%)', count: summary.lowAttendanceAlerts.length },
      ]} />

      {tab === 'mark' && (
        <Card padding={false}>
          <div className="p-4 border-b border-slate-200 dark:border-slate-800 flex flex-wrap items-end gap-4">
            <div className="flex-1 min-w-[200px]"><label className="ssms-label">Subject</label>
              <select className="ssms-input" value={subjectId} onChange={(e) => setSubjectId(e.target.value)}>
                {subjects.map((s) => <option key={s.id} value={s.id}>{s.code} — {s.name}</option>)}
              </select>
            </div>
            <div><label className="ssms-label">Date</label><input type="date" className="ssms-input" value={date} onChange={(e) => setDate(e.target.value)} /></div>
            {canMark && <Button loading={saving} icon={<Save className="w-4 h-4" />} onClick={saveAttendance}>Save Attendance</Button>}
          </div>
          <div className="p-4 overflow-x-auto">
            {sheet.length === 0 ? <EmptyState title="No students enrolled in this subject's semester" /> : (
              <table className="w-full text-sm">
                <thead className="text-[11px] uppercase tracking-wider text-slate-500 border-b border-slate-200 dark:border-slate-800">
                  <tr><th className="text-left py-2.5">Student ID</th><th className="text-left py-2.5">Name</th><th className="text-left py-2.5">Status</th><th className="text-right py-2.5">Recorded</th></tr>
                </thead>
                <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                  {sheet.map((row) => (
                    <tr key={row.studentId}>
                      <td className="py-3 font-mono text-xs">{row.studentCode}</td>
                      <td className="py-3 font-medium">{row.fullName}</td>
                      <td className="py-3">
                        <div className="flex flex-wrap gap-1.5">
                          {['PRESENT', 'ABSENT', 'LEAVE', 'LATE'].map((st) => (
                            <button
                              key={st}
                              disabled={!canMark}
                              onClick={() => setStatus(row.studentId, st)}
                              className={`px-2.5 py-1 rounded-md text-[11px] font-semibold border transition ${
                                row.status === st
                                  ? st === 'PRESENT' ? 'bg-emerald-600 text-white border-emerald-600'
                                    : st === 'ABSENT' ? 'bg-red-600 text-white border-red-600'
                                    : 'bg-amber-500 text-white border-amber-500'
                                  : 'bg-white dark:bg-slate-900 border-slate-200 dark:border-slate-700 text-slate-600 dark:text-slate-300'
                              }`}
                            >
                              {st}
                            </button>
                          ))}
                        </div>
                      </td>
                      <td className="py-3 text-right">{row.marked ? <CheckCircle2 className="w-4 h-4 text-emerald-600 inline" /> : <span className="text-xs text-slate-400">Draft</span>}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            )}
          </div>
        </Card>
      )}

      {(tab === 'summary' || tab === 'alerts') && (
        <Card padding={false} className="overflow-x-auto">
          <table className="w-full text-sm">
            <thead className="text-[11px] uppercase tracking-wider text-slate-500 border-b border-slate-200 dark:border-slate-800">
              <tr><th className="text-left p-3">Student ID</th><th className="text-left p-3">Student</th><th className="text-left p-3">Department</th><th className="text-right p-3">Attended</th><th className="text-right p-3">Percentage</th><th className="text-left p-3 pl-4">Standing</th></tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
              {(tab === 'summary' ? summary.students : summary.lowAttendanceAlerts).map((r) => (
                <tr key={r.studentId}>
                  <td className="p-3 font-mono text-xs">{r.studentCode}</td>
                  <td className="p-3 font-semibold">{r.studentName}</td>
                  <td className="p-3">{r.departmentName}</td>
                  <td className="p-3 text-right tabular-nums">{r.attended}/{r.totalClasses}</td>
                  <td className="p-3 text-right font-bold tabular-nums">{r.percentage}%</td>
                  <td className="p-3 pl-4"><Badge variant={r.percentage < 75 ? 'danger' : 'success'}>{r.percentage < 75 ? 'LOW' : 'GOOD'}</Badge></td>
                </tr>
              ))}
            </tbody>
          </table>
        </Card>
      )}
    </div>
  );
};
