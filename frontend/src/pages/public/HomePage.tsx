import React from 'react';
import { Link } from 'react-router-dom';
import {
  ArrowRight, ShieldCheck, GraduationCap, CalendarCheck2, ClipboardList,
  CalendarRange, Wallet, BookOpen, MessageSquare, FileBarChart2, Building2, CheckCircle2
} from 'lucide-react';
import { Button, Card } from '../../components/ui';

const capabilities = [
  { icon: <GraduationCap className="w-5 h-5" />, title: 'Student Lifecycle', desc: 'Digital admissions, auto ID generation, documents, bulk Excel import/export, and guardian linking.' },
  { icon: <CalendarCheck2 className="w-5 h-5" />, title: 'Attendance Engine', desc: 'Subject-wise and daily attendance with duplicate prevention, audit trails, and low-attendance alerts.' },
  { icon: <ClipboardList className="w-5 h-5" />, title: 'Exams & SGPA/CGPA', desc: 'Configurable grading rules, marks validation, automatic GPA computation, and PDF marksheets.' },
  { icon: <CalendarRange className="w-5 h-5" />, title: 'Conflict-Free Timetables', desc: 'Weekly section and faculty schedules with real-time room, teacher, and class overlap checks.' },
  { icon: <Wallet className="w-5 h-5" />, title: 'Fees & Scholarships', desc: 'Course-wise fee plans, concession workflows, verified payment tracking, and official PDF receipts.' },
  { icon: <BookOpen className="w-5 h-5" />, title: 'Assignments & Materials', desc: 'Coursework distribution, deadline tracking, student submissions, grading, and document repository.' },
];

const roles = [
  { role: 'Super Admin', desc: 'Multi-institution governance, admin provisioning, RBAC permissions, and audit trails.' },
  { role: 'College Admin', desc: 'Admissions, faculty records, departments, courses, fees, timetables, and reporting.' },
  { role: 'Principal', desc: 'Executive visibility into institutional performance, pass rates, and attendance.' },
  { role: 'Head of Department', desc: 'Department students, faculty workloads, subjects, and timetable scheduling.' },
  { role: 'Teacher / Faculty', desc: 'Daily attendance, marks entry, assignment evaluation, and study materials.' },
  { role: 'Student & Parent', desc: 'Authorized personal and linked-child access to results, attendance, fees, and notices.' },
];

export const HomePage: React.FC = () => (
  <div>
    {/* Hero */}
    <section className="relative bg-white dark:bg-slate-950 border-b border-slate-200/80 dark:border-slate-800">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-20 lg:py-28 grid grid-cols-1 lg:grid-cols-12 gap-12 items-center">
        <div className="lg:col-span-7">
          <p className="text-xs font-semibold uppercase tracking-[0.16em] text-tealaccent-700 dark:text-tealaccent-100 mb-4">
            Enterprise Educational SaaS Platform
          </p>
          <h1 className="text-4xl sm:text-5xl font-extrabold tracking-tight text-slate-900 dark:text-white leading-[1.1]">
            Run every academic operation from one unified system.
          </h1>
          <p className="mt-6 text-lg text-slate-600 dark:text-slate-300 leading-relaxed max-w-2xl">
            Smart Student Management System brings admissions, attendance, examinations, SGPA/CGPA results, conflict-free timetabling, fee ledgers, and campus communication together inside a single secure workspace.
          </p>
          <div className="mt-8 flex flex-wrap gap-3">
            <Link to="/login">
              <Button size="lg" icon={<ArrowRight className="w-4 h-4" />}>Sign In to Portal</Button>
            </Link>
            <Link to="/modules">
              <Button size="lg" variant="outline">Explore Modules</Button>
            </Link>
          </div>
          <div className="mt-8 flex flex-wrap gap-x-6 gap-y-2 text-xs text-slate-500 dark:text-slate-400">
            <span className="inline-flex items-center gap-1.5"><CheckCircle2 className="w-4 h-4 text-tealaccent-600" /> 7 Role-Based Portals</span>
            <span className="inline-flex items-center gap-1.5"><CheckCircle2 className="w-4 h-4 text-tealaccent-600" /> PostgreSQL + Flyway</span>
            <span className="inline-flex items-center gap-1.5"><CheckCircle2 className="w-4 h-4 text-tealaccent-600" /> JWT & BCrypt Security</span>
          </div>
        </div>

        {/* Clean product architecture preview card */}
        <div className="lg:col-span-5">
          <div className="ssms-card p-6 bg-slate-50/70 dark:bg-slate-900 border-slate-200 dark:border-slate-800 space-y-4">
            <div className="flex items-center justify-between border-b border-slate-200 dark:border-slate-800 pb-3">
              <span className="text-xs font-semibold uppercase tracking-wider text-slate-500">Platform Architecture</span>
              <span className="text-[11px] font-semibold text-tealaccent-700 dark:text-tealaccent-100">Multi-Tenant Ready</span>
            </div>
            <div className="grid grid-cols-2 gap-3">
              {[
                { icon: <Building2 className="w-4 h-4" />, t: 'Multi-Campus', s: 'Scoped institutions' },
                { icon: <ShieldCheck className="w-4 h-4" />, t: 'RBAC & Audit', s: '24 permissions' },
                { icon: <FileBarChart2 className="w-4 h-4" />, t: 'PDF & Excel', s: 'Live exports' },
                { icon: <MessageSquare className="w-4 h-4" />, t: 'Messaging', s: 'Alerts & notices' },
              ].map((item) => (
                <div key={item.t} className="rounded-xl bg-white dark:bg-slate-950 border border-slate-200 dark:border-slate-800 p-3.5">
                  <div className="text-navy-800 dark:text-tealaccent-100 mb-2">{item.icon}</div>
                  <p className="text-sm font-semibold text-slate-900 dark:text-white">{item.t}</p>
                  <p className="text-xs text-slate-500 dark:text-slate-400">{item.s}</p>
                </div>
              ))}
            </div>
            <div className="rounded-xl bg-navy-900 text-white p-4 text-xs leading-relaxed">
              <p className="font-semibold text-tealaccent-100">Verified Demo Sandbox Included</p>
              <p className="mt-1 text-slate-300">Explore pre-seeded workflows for Super Admin, Admin, Principal, HOD, Teacher, Student, and Parent right from the sign-in screen.</p>
            </div>
          </div>
        </div>
      </div>
    </section>

    {/* Core Capabilities */}
    <section className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-20">
      <div className="max-w-2xl mb-12">
        <h2 className="text-3xl font-bold tracking-tight text-slate-900 dark:text-white">Core Institutional Capabilities</h2>
        <p className="mt-3 text-slate-600 dark:text-slate-400">Designed for real college administration without brittle spreadsheets or disconnected portals.</p>
      </div>
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
        {capabilities.map((c) => (
          <Card key={c.title} className="hover:border-slate-300 dark:hover:border-slate-700 transition">
            <div className="w-10 h-10 rounded-xl bg-navy-50 dark:bg-navy-900/60 text-navy-800 dark:text-tealaccent-100 flex items-center justify-center mb-4">
              {c.icon}
            </div>
            <h3 className="text-base font-semibold text-slate-900 dark:text-white">{c.title}</h3>
            <p className="mt-2 text-sm text-slate-600 dark:text-slate-400 leading-relaxed">{c.desc}</p>
          </Card>
        ))}
      </div>
    </section>

    {/* Role-based Access */}
    <section className="bg-white dark:bg-slate-950 border-y border-slate-200 dark:border-slate-800">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-20">
        <div className="max-w-2xl mb-12">
          <h2 className="text-3xl font-bold tracking-tight text-slate-900 dark:text-white">Purpose-Built for Every Stakeholder</h2>
          <p className="mt-3 text-slate-600 dark:text-slate-400">Backend-enforced authorization ensures each user sees strictly what they are permitted to manage or view.</p>
        </div>
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-5">
          {roles.map((r) => (
            <div key={r.role} className="p-5 rounded-xl border border-slate-200 dark:border-slate-800 bg-[#F6F7F9] dark:bg-slate-900">
              <h3 className="text-sm font-bold text-navy-800 dark:text-tealaccent-100">{r.role}</h3>
              <p className="mt-1.5 text-sm text-slate-600 dark:text-slate-400">{r.desc}</p>
            </div>
          ))}
        </div>
      </div>
    </section>

    {/* CTA */}
    <section className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-20">
      <div className="rounded-2xl bg-navy-900 text-white p-8 sm:p-12 flex flex-col md:flex-row items-start md:items-center justify-between gap-6">
        <div>
          <h2 className="text-2xl sm:text-3xl font-bold tracking-tight">Ready to streamline your campus?</h2>
          <p className="mt-2 text-slate-300 max-w-xl">Launch the portal with your institutional account or contact our team for deployment guidance.</p>
        </div>
        <div className="flex flex-wrap gap-3">
          <Link to="/register"><Button variant="teal" size="lg">Create Account</Button></Link>
          <Link to="/contact"><Button variant="outline" size="lg" className="!text-white !border-slate-600 hover:!bg-navy-800">Contact Us</Button></Link>
        </div>
      </div>
    </section>
  </div>
);
