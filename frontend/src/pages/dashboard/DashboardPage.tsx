import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Users, GraduationCap, Building2, BookOpen, CalendarCheck2, Wallet,
  ClipboardList, Award, AlertCircle, Building, TrendingUp, ArrowRight
} from 'lucide-react';
import {
  ResponsiveContainer, BarChart, Bar, XAxis, YAxis, CartesianGrid, Tooltip, PieChart, Pie, Cell
} from 'recharts';
import api, { extractErrorMessage } from '../../api/client';
import { useAuth } from '../../context/AuthContext';
import { Badge, Card, ErrorState, PageHeader, SkeletonRows, StatCard, statusBadgeVariant } from '../../components/ui';

const fmtCurrency = (v: number | string | undefined) => {
  const num = Number(v || 0);
  return '₹' + num.toLocaleString('en-IN', { maximumFractionDigits: 0 });
};

export const DashboardPage: React.FC = () => {
  const { user } = useAuth();
  const [data, setData] = useState<any>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = () => {
    setLoading(true);
    setError('');
    api.get('/dashboard')
      .then((res) => setData(res.data.data))
      .catch((err) => setError(extractErrorMessage(err)))
      .finally(() => setLoading(false));
  };

  useEffect(() => { load(); }, []);

  if (loading) return <div className="space-y-6"><SkeletonRows rows={2} /><SkeletonRows rows={5} /></div>;
  if (error || !data) return <ErrorState message={error || 'Unable to load dashboard'} onRetry={load} />;

  const role: string = data.role;

  // SUPER ADMIN DASHBOARD
  if (role === 'SUPER_ADMIN') {
    return (
      <div>
        <PageHeader
          title="Platform Governance Dashboard"
          description="Live multi-institution metrics, user directory totals, and system audit activity on EduTrack."
          actions={<Link to="/app/admin/institutions" className="text-xs font-semibold text-navy-800 dark:text-tealaccent-100 hover:underline flex items-center gap-1">Manage institutions <ArrowRight className="w-3.5 h-3.5" /></Link>}
        />
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4 mb-6">
          <StatCard label="Institutions" value={data.totalInstitutions ?? 0} hint={`${data.activeInstitutions ?? 0} active`} icon={<Building className="w-5 h-5" />} tone="navy" />
          <StatCard label="Platform Users" value={data.totalUsers ?? 0} icon={<Users className="w-5 h-5" />} tone="teal" />
          <StatCard label="Total Students" value={data.totalStudents ?? 0} icon={<GraduationCap className="w-5 h-5" />} tone="emerald" />
          <StatCard label="Fees Collected" value={fmtCurrency(data.totalFeesCollected)} hint={`Pending: ${fmtCurrency(data.totalFeesPending)}`} icon={<Wallet className="w-5 h-5" />} tone="amber" />
        </div>

        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
          <Card className="lg:col-span-7">
            <h2 className="text-sm font-semibold mb-4">Registered Institutions</h2>
            <div className="overflow-x-auto">
              <table className="w-full text-sm">
                <thead className="text-[11px] uppercase tracking-wider text-slate-500 border-b border-slate-200 dark:border-slate-800">
                  <tr>
                    <th className="text-left py-2.5">Code</th>
                    <th className="text-left py-2.5">Institution</th>
                    <th className="text-right py-2.5">Students</th>
                    <th className="text-right py-2.5">Faculty</th>
                    <th className="text-left py-2.5 pl-4">Status</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                  {(data.institutions || []).map((inst: any) => (
                    <tr key={inst.id}>
                      <td className="py-3 font-mono text-xs">{inst.code}</td>
                      <td className="py-3 font-medium">{inst.name}<div className="text-xs text-slate-500">{inst.city}</div></td>
                      <td className="py-3 text-right tabular-nums">{inst.students}</td>
                      <td className="py-3 text-right tabular-nums">{inst.faculty}</td>
                      <td className="py-3 pl-4"><Badge variant={statusBadgeVariant(inst.status)}>{inst.status}</Badge></td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </Card>

          <Card className="lg:col-span-5">
            <h2 className="text-sm font-semibold mb-4">Recent Audit Activity</h2>
            <div className="space-y-3">
              {(data.recentActivity || []).slice(0, 7).map((a: any) => (
                <div key={a.id} className="text-xs border-b border-slate-100 dark:border-slate-800 pb-2.5 last:border-0">
                  <div className="flex items-center justify-between gap-2">
                    <span className="font-semibold text-slate-900 dark:text-white">{a.action} · {a.entityType}</span>
                    <span className="text-[10px] text-slate-400">{a.actorUsername || 'system'}</span>
                  </div>
                  <p className="text-slate-500 dark:text-slate-400 mt-0.5">{a.details}</p>
                </div>
              ))}
            </div>
          </Card>
        </div>
      </div>
    );
  }

  // STUDENT DASHBOARD
  if (role === 'STUDENT') {
    return (
      <div>
        <PageHeader
          title={`Welcome, ${user?.firstName}`}
          description={`${data.studentCode || ''} · ${data.courseName || ''} · ${data.semesterName || ''}`}
        />
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4 mb-6">
          <StatCard label="Attendance" value={`${data.attendancePercentage ?? 0}%`} hint={(data.attendancePercentage ?? 100) < 75 ? 'Below 75% threshold' : 'Good standing'} icon={<CalendarCheck2 className="w-5 h-5" />} tone={(data.attendancePercentage ?? 100) < 75 ? 'rose' : 'teal'} />
          <StatCard label="Cumulative CGPA" value={Number(data.latestCgpa || 0).toFixed(2)} hint="Out of 10.00" icon={<Award className="w-5 h-5" />} tone="navy" />
          <StatCard label="Pending Fees" value={fmtCurrency(data.pendingFee)} icon={<Wallet className="w-5 h-5" />} tone={Number(data.pendingFee || 0) > 0 ? 'amber' : 'emerald'} />
          <StatCard label="Active Assignments" value={data.activeAssignments ?? 0} icon={<BookOpen className="w-5 h-5" />} tone="navy" />
        </div>

        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
          <Card className="lg:col-span-7">
            <h2 className="text-sm font-semibold mb-4">Attendance by Subject (%)</h2>
            {(data.attendanceBySubject || []).length === 0 ? (
              <p className="text-xs text-slate-500 py-8 text-center">No attendance sessions recorded yet.</p>
            ) : (
              <div className="h-64">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={data.attendanceBySubject}>
                    <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" vertical={false} />
                    <XAxis dataKey="subject" tick={{ fontSize: 12 }} />
                    <YAxis domain={[0, 100]} tick={{ fontSize: 12 }} />
                    <Tooltip />
                    <Bar dataKey="percentage" fill="#1E3A5F" radius={[6, 6, 0, 0]} />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            )}
          </Card>
          <Card className="lg:col-span-5 space-y-5">
            <div>
              <h2 className="text-sm font-semibold mb-3">Latest Exam Results</h2>
              {(data.recentResults || []).length === 0 ? (
                <p className="text-xs text-slate-500">No published results yet.</p>
              ) : (data.recentResults || []).map((r: any, idx: number) => (
                <div key={idx} className="flex items-center justify-between py-2 border-b border-slate-100 dark:border-slate-800 last:border-0 text-xs">
                  <div>
                    <p className="font-semibold">{r.examinationName}</p>
                    <p className="text-slate-500">SGPA {r.sgpa} · {r.percentage}%</p>
                  </div>
                  <Badge variant={statusBadgeVariant(r.status)}>{r.status}</Badge>
                </div>
              ))}
            </div>
            <div>
              <h2 className="text-sm font-semibold mb-2">Recent Announcements</h2>
              {(data.recentAnnouncements || []).slice(0, 3).map((a: any) => (
                <div key={a.id} className="py-1.5 text-xs flex items-center justify-between gap-2">
                  <span className="truncate">{a.title}</span>
                  <Badge variant={statusBadgeVariant(a.priority)}>{a.priority}</Badge>
                </div>
              ))}
            </div>
          </Card>
        </div>
      </div>
    );
  }

  // PARENT DASHBOARD
  if (role === 'PARENT') {
    const children: any[] = data.children || [];
    return (
      <div>
        <PageHeader title={`Parent Portal — ${user?.firstName}`} description="Monitor linked children's attendance, academic progress, and fee status." />
        {children.length === 0 ? (
          <Card><p className="text-sm text-slate-500 py-8 text-center">No student profiles are linked to your parent account yet. Contact your college administrator to link your child.</p></Card>
        ) : (
          <div className="grid grid-cols-1 lg:grid-cols-2 gap-6 mb-6">
            {children.map((ch) => (
              <Card key={ch.id}>
                <div className="flex items-start justify-between mb-4">
                  <div>
                    <h2 className="text-lg font-bold">{ch.fullName}</h2>
                    <p className="text-xs text-slate-500">{ch.studentCode} · {ch.courseName} · {ch.departmentName}</p>
                  </div>
                  <Badge variant="info">{ch.relationship}</Badge>
                </div>
                <div className="grid grid-cols-3 gap-3 text-center">
                  <div className="p-3 rounded-xl bg-slate-50 dark:bg-slate-800/70">
                    <p className="text-[11px] text-slate-500">Attendance</p>
                    <p className="text-lg font-bold tabular-nums mt-0.5">{ch.attendancePercentage}%</p>
                  </div>
                  <div className="p-3 rounded-xl bg-slate-50 dark:bg-slate-800/70">
                    <p className="text-[11px] text-slate-500">CGPA</p>
                    <p className="text-lg font-bold tabular-nums mt-0.5">{Number(ch.cgpa || 0).toFixed(2)}</p>
                  </div>
                  <div className="p-3 rounded-xl bg-slate-50 dark:bg-slate-800/70">
                    <p className="text-[11px] text-slate-500">Pending Fee</p>
                    <p className="text-base font-bold tabular-nums mt-0.5">{fmtCurrency(ch.pendingFee)}</p>
                  </div>
                </div>
              </Card>
            ))}
          </div>
        )}
        <Card>
          <h2 className="text-sm font-semibold mb-3">Institutional Announcements</h2>
          <div className="divide-y divide-slate-100 dark:divide-slate-800">
            {(data.recentAnnouncements || []).map((a: any) => (
              <div key={a.id} className="py-2.5 flex items-center justify-between text-sm">
                <span>{a.title}</span>
                <Badge variant={statusBadgeVariant(a.priority)}>{a.priority}</Badge>
              </div>
            ))}
          </div>
        </Card>
      </div>
    );
  }

  // STAFF DASHBOARDS (ADMIN, PRINCIPAL, HOD, TEACHER)
  const feePie = [
    { name: 'Collected', value: Number(data.feesCollected || 0) },
    { name: 'Pending', value: Number(data.feesPending || 0) },
  ];
  const PIE_COLORS = ['#0F766E', '#D97706'];

  return (
    <div>
      <PageHeader
        title={`${role === 'ADMIN' ? 'Administrator' : role === 'PRINCIPAL' ? 'Principal' : role === 'HOD' ? 'Department Head' : 'Faculty'} Dashboard`}
        description={`${user?.institutionName || 'EduTrack Workspace'} · Real-time metrics backed by PostgreSQL.`}
      />

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4 mb-6">
        <StatCard label="Students" value={data.totalStudents ?? 0} hint={`${data.totalCourses ?? 0} courses`} icon={<GraduationCap className="w-5 h-5" />} tone="navy" />
        <StatCard label="Faculty" value={data.totalFaculty ?? 0} hint={`${data.totalDepartments ?? 0} departments`} icon={<Users className="w-5 h-5" />} tone="teal" />
        <StatCard label="Attendance Rate" value={`${data.attendancePercentage ?? 0}%`} hint={`Exam pass rate: ${data.passRate ?? 0}%`} icon={<CalendarCheck2 className="w-5 h-5" />} tone="emerald" />
        <StatCard label="Fees Collected" value={fmtCurrency(data.feesCollected)} hint={`Pending: ${fmtCurrency(data.feesPending)}`} icon={<Wallet className="w-5 h-5" />} tone="amber" />
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 mb-6">
        <Card className="lg:col-span-8">
          <div className="flex items-center justify-between mb-4">
            <h2 className="text-sm font-semibold flex items-center gap-2"><TrendingUp className="w-4 h-4 text-tealaccent-600" /> Department Overview</h2>
            <span className="text-xs text-slate-500">Students & Attendance %</span>
          </div>
          <div className="h-64">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={data.departmentBreakdown || []}>
                <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" vertical={false} />
                <XAxis dataKey="department" tick={{ fontSize: 12 }} />
                <YAxis tick={{ fontSize: 12 }} />
                <Tooltip />
                <Bar dataKey="students" name="Students" fill="#1E3A5F" radius={[6, 6, 0, 0]} />
                <Bar dataKey="attendance" name="Attendance %" fill="#0F766E" radius={[6, 6, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </Card>

        <Card className="lg:col-span-4">
          <h2 className="text-sm font-semibold mb-4">Fee Collection Split</h2>
          {feePie[0].value + feePie[1].value === 0 ? (
            <p className="text-xs text-slate-500 py-16 text-center">No fee ledgers issued yet.</p>
          ) : (
            <div className="h-52">
              <ResponsiveContainer width="100%" height="100%">
                <PieChart>
                  <Pie data={feePie} cx="50%" cy="50%" innerRadius={50} outerRadius={78} paddingAngle={3} dataKey="value">
                    {feePie.map((_, i) => <Cell key={i} fill={PIE_COLORS[i]} />)}
                  </Pie>
                  <Tooltip formatter={(val: any) => fmtCurrency(val)} />
                </PieChart>
              </ResponsiveContainer>
            </div>
          )}
          <div className="flex justify-center gap-6 text-xs mt-2">
            <span className="flex items-center gap-1.5"><span className="w-2.5 h-2.5 rounded-full bg-tealaccent-700" /> Collected</span>
            <span className="flex items-center gap-1.5"><span className="w-2.5 h-2.5 rounded-full bg-amber-600" /> Pending</span>
          </div>
        </Card>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
        {role === 'TEACHER' && (data.todayClasses || []).length > 0 ? (
          <Card className="lg:col-span-7">
            <h2 className="text-sm font-semibold mb-3">My Weekly Timetable Slots</h2>
            <div className="divide-y divide-slate-100 dark:divide-slate-800">
              {data.todayClasses.map((t: any, i: number) => (
                <div key={i} className="py-2.5 flex items-center justify-between text-xs">
                  <div>
                    <p className="font-semibold">{t.subject}</p>
                    <p className="text-slate-500">{t.day} · {t.time} · Sec {t.section}</p>
                  </div>
                  <Badge variant="info">{t.room}</Badge>
                </div>
              ))}
            </div>
          </Card>
        ) : (
          <Card className="lg:col-span-7">
            <h2 className="text-sm font-semibold mb-3">Recent System Activity</h2>
            <div className="divide-y divide-slate-100 dark:divide-slate-800">
              {(data.recentActivity || []).slice(0, 6).map((a: any) => (
                <div key={a.id} className="py-2.5 flex items-start justify-between gap-3 text-xs">
                  <div>
                    <p className="font-semibold text-slate-900 dark:text-white">{a.action} · {a.entityType}</p>
                    <p className="text-slate-500 mt-0.5">{a.details}</p>
                  </div>
                  <span className="text-[11px] text-slate-400 shrink-0">{a.actorUsername || 'system'}</span>
                </div>
              ))}
            </div>
          </Card>
        )}

        <Card className="lg:col-span-5">
          <h2 className="text-sm font-semibold mb-3 flex items-center gap-2"><AlertCircle className="w-4 h-4 text-navy-700 dark:text-tealaccent-100" /> Announcements</h2>
          <div className="space-y-3">
            {(data.recentAnnouncements || []).map((a: any) => (
              <div key={a.id} className="p-3 rounded-xl bg-slate-50 dark:bg-slate-800/60 text-xs">
                <div className="flex items-start justify-between gap-2">
                  <p className="font-semibold text-slate-900 dark:text-white">{a.title}</p>
                  <Badge variant={statusBadgeVariant(a.priority)}>{a.priority}</Badge>
                </div>
                <p className="text-slate-500 mt-1">Audience: {a.audience}</p>
              </div>
            ))}
          </div>
        </Card>
      </div>
    </div>
  );
};
