import React, { useState } from 'react';
import { FileDown, FileSpreadsheet } from 'lucide-react';
import { downloadBlob, extractErrorMessage } from '../../api/client';
import { useToast } from '../../context/ToastContext';
import { Button, Card, PageHeader } from '../../components/ui';

const REPORTS = [
  { id: 'students', title: 'Student Directory Report', desc: 'Complete roster with IDs, department, course, semester, and status.' },
  { id: 'faculty', title: 'Faculty Roster Report', desc: 'Registered faculty members, qualifications, designations, and departments.' },
  { id: 'attendance', title: 'Attendance Analytics Report', desc: 'Student attendance counts and cumulative percentage standings.' },
  { id: 'results', title: 'Examination Results Report', desc: 'Published exam outcomes with percentages, SGPA, CGPA, and pass/fail status.' },
  { id: 'fees', title: 'Fee Collection & Dues Report', desc: 'Net payables, verified collections, concessions, and pending balances.' },
  { id: 'departments', title: 'Department Summary Report', desc: 'Department heads, student headcounts, and faculty strength.' },
];

export const ReportsPage: React.FC = () => {
  const toast = useToast();
  const [busy, setBusy] = useState('');

  const runExport = async (type: string, format: 'pdf' | 'excel') => {
    setBusy(`${type}-${format}`);
    try {
      await downloadBlob(`/reports/${type}?format=${format}`, `${type}-report.${format === 'pdf' ? 'pdf' : 'xlsx'}`);
      toast.success(`${type} ${format.toUpperCase()} downloaded.`);
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setBusy('');
    }
  };

  return (
    <div>
      <PageHeader title="Reports & Analytics" description="Generate live institutional reports directly from PostgreSQL in PDF and Excel formats." />
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5">
        {REPORTS.map((r) => (
          <Card key={r.id} className="flex flex-col justify-between">
            <div>
              <h2 className="text-base font-bold text-slate-900 dark:text-white">{r.title}</h2>
              <p className="mt-1.5 text-sm text-slate-500 dark:text-slate-400">{r.desc}</p>
            </div>
            <div className="mt-5 pt-4 border-t border-slate-100 dark:border-slate-800 flex gap-2">
              <Button size="sm" variant="primary" loading={busy === `${r.id}-pdf`} icon={<FileDown className="w-3.5 h-3.5" />} onClick={() => runExport(r.id, 'pdf')}>PDF</Button>
              <Button size="sm" variant="outline" loading={busy === `${r.id}-excel`} icon={<FileSpreadsheet className="w-3.5 h-3.5" />} onClick={() => runExport(r.id, 'excel')}>Excel</Button>
            </div>
          </Card>
        ))}
      </div>
    </div>
  );
};
