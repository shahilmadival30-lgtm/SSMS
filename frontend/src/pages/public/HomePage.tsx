import React from 'react';
import { Link } from 'react-router-dom';
import {
  ArrowRight, ShieldCheck, GraduationCap, UserSquare2, CalendarCheck2,
  ClipboardList, CalendarRange, Wallet, BookOpen, FileBarChart2, CheckCircle2
} from 'lucide-react';
import { Button, Card } from '../../components/ui';

const capabilities = [
  { icon: <GraduationCap className="w-5 h-5" />, title: 'Student Management', desc: 'Admissions, auto-generated IDs, profiles, department allocation, and Excel export/import.' },
  { icon: <CalendarCheck2 className="w-5 h-5" />, title: 'Attendance Tracking', desc: 'Daily subject-wise marking, duplicate prevention, percentage calculation, and low-attendance alerts.' },
  { icon: <ClipboardList className="w-5 h-5" />, title: 'Exams & Results', desc: 'Marks validation, automatic grades, SGPA/CGPA computation, and downloadable PDF marksheets.' },
  { icon: <CalendarRange className="w-5 h-5" />, title: 'Timetable Scheduler', desc: 'Clean weekly schedules with automatic teacher, room, and section conflict detection.' },
  { icon: <Wallet className="w-5 h-5" />, title: 'Fees & Receipts', desc: 'Fee structures, scholarships, payment tracking, pending balances, and official PDF receipts.' },
  { icon: <BookOpen className="w-5 h-5" />, title: 'Assignments & Notes', desc: 'Create assignments, collect submissions, grade with feedback, and share study materials.' },
];

const portals = [
  {
    role: 'Admin Portal',
    id: 'admin',
    icon: <ShieldCheck className="w-5 h-5" />,
    desc: 'Full control over students, teachers, departments, courses, fees, exams, timetables, users, and reports.',
    points: ['Student & Teacher records', 'Fee plans & payment verification', 'PDF & Excel reports'],
  },
  {
    role: 'Teacher Portal',
    id: 'teacher',
    icon: <UserSquare2 className="w-5 h-5" />,
    desc: 'Everything faculty need daily — mark attendance, enter exam marks, share notes, and manage assignments.',
    points: ['Daily class attendance', 'Marks entry & grading', 'Weekly teaching schedule'],
  },
  {
    role: 'Student Portal',
    id: 'student',
    icon: <GraduationCap className="w-5 h-5" />,
    desc: 'Clear personal dashboard showing attendance percentage, latest exam results, assignments, fees, and notices.',
    points: ['Attendance & low-alert status', 'SGPA/CGPA & PDF marksheets', 'Submit assignments online'],
  },
];

export const HomePage: React.FC = () => (
  <div>
    {/* Hero */}
    <section className="bg-white dark:bg-slate-950 border-b border-slate-200/80 dark:border-slate-800">
      <div className="max-w-6xl mx-auto px-4 sm:px-6 lg:px-8 py-20 lg:py-24 text-center">
        <p className="text-xs font-semibold uppercase tracking-[0.16em] text-tealaccent-700 dark:text-tealaccent-100 mb-4">
          Smart Student Management System
        </p>
        <h1 className="text-4xl sm:text-5xl font-extrabold tracking-tight text-slate-900 dark:text-white leading-[1.12] max-w-3xl mx-auto">
          Simple, modern management for Admins, Teachers &amp; Students.
        </h1>
        <p className="mt-5 text-base sm:text-lg text-slate-600 dark:text-slate-300 leading-relaxed max-w-2xl mx-auto">
          Manage admissions, attendance, exams, timetables, fees, assignments, and announcements in one clean, secure college platform.
        </p>
        <div className="mt-8 flex flex-wrap justify-center gap-3">
          <Link to="/login">
            <Button size="lg" icon={<ArrowRight className="w-4 h-4" />}>Sign In</Button>
          </Link>
          <Link to="/register">
            <Button size="lg" variant="outline">Student Registration</Button>
          </Link>
        </div>
        <div className="mt-8 flex flex-wrap justify-center gap-x-6 gap-y-2 text-xs text-slate-500 dark:text-slate-400">
          <span className="inline-flex items-center gap-1.5"><CheckCircle2 className="w-4 h-4 text-tealaccent-600" /> Admin, Teacher &amp; Student Portals</span>
          <span className="inline-flex items-center gap-1.5"><CheckCircle2 className="w-4 h-4 text-tealaccent-600" /> Light &amp; Dark Mode</span>
          <span className="inline-flex items-center gap-1.5"><CheckCircle2 className="w-4 h-4 text-tealaccent-600" /> PDF &amp; Excel Exports</span>
        </div>
      </div>
    </section>

    {/* 3 Role Portals */}
    <section className="max-w-6xl mx-auto px-4 sm:px-6 lg:px-8 py-16">
      <div className="text-center max-w-xl mx-auto mb-10">
        <h2 className="text-2xl sm:text-3xl font-bold tracking-tight text-slate-900 dark:text-white">Three Focused Portals</h2>
        <p className="mt-2 text-sm text-slate-600 dark:text-slate-400">Each user sees only the tools and records meant for their role.</p>
      </div>
      <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
        {portals.map((p) => (
          <Card key={p.id} className="flex flex-col justify-between hover:border-slate-300 dark:hover:border-slate-700 transition">
            <div>
              <div className="w-10 h-10 rounded-xl bg-navy-50 dark:bg-navy-900/60 text-navy-800 dark:text-tealaccent-100 flex items-center justify-center mb-4">
                {p.icon}
              </div>
              <h3 className="text-lg font-bold text-slate-900 dark:text-white">{p.role}</h3>
              <p className="mt-2 text-sm text-slate-600 dark:text-slate-400 leading-relaxed">{p.desc}</p>
              <ul className="mt-4 space-y-2 text-xs text-slate-600 dark:text-slate-300">
                {p.points.map((pt) => (
                  <li key={pt} className="flex items-center gap-2">
                    <CheckCircle2 className="w-3.5 h-3.5 text-tealaccent-600 shrink-0" /> {pt}
                  </li>
                ))}
              </ul>
            </div>
            <Link to={`/login?role=${p.id}`} className="mt-6">
              <Button variant="outline" size="sm" className="w-full" icon={<ArrowRight className="w-3.5 h-3.5" />}>
                Sign in to {p.role}
              </Button>
            </Link>
          </Card>
        ))}
      </div>
    </section>

    {/* Core Features */}
    <section className="bg-white dark:bg-slate-950 border-t border-slate-200 dark:border-slate-800">
      <div className="max-w-6xl mx-auto px-4 sm:px-6 lg:px-8 py-16">
        <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4 mb-10">
          <div>
            <h2 className="text-2xl sm:text-3xl font-bold tracking-tight text-slate-900 dark:text-white">Core Features</h2>
            <p className="mt-2 text-sm text-slate-600 dark:text-slate-400">Everything required to run day-to-day college academics smoothly.</p>
          </div>
          <Link to="/modules" className="text-sm font-medium text-tealaccent-700 dark:text-tealaccent-100 hover:underline inline-flex items-center gap-1">
            <FileBarChart2 className="w-4 h-4" /> View all modules
          </Link>
        </div>
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5">
          {capabilities.map((c) => (
            <Card key={c.title} className="hover:border-slate-300 dark:hover:border-slate-700 transition">
              <div className="text-navy-800 dark:text-tealaccent-100 mb-3">{c.icon}</div>
              <h3 className="text-sm font-bold text-slate-900 dark:text-white">{c.title}</h3>
              <p className="mt-1.5 text-sm text-slate-600 dark:text-slate-400 leading-relaxed">{c.desc}</p>
            </Card>
          ))}
        </div>
      </div>
    </section>
  </div>
);
