import React, { useState } from 'react';
import { Shield, Layers, Database, Cpu, Lock, CheckCircle2, Mail, MapPin, Phone } from 'lucide-react';
import { Button, Card } from '../../components/ui';
import api, { extractErrorMessage } from '../../api/client';
import { useToast } from '../../context/ToastContext';

export const AboutPage: React.FC = () => (
  <div className="max-w-5xl mx-auto px-4 sm:px-6 py-16 space-y-12">
    <div>
      <p className="text-xs font-semibold uppercase tracking-widest text-tealaccent-700 dark:text-tealaccent-100">About SSMS</p>
      <h1 className="mt-2 text-3xl sm:text-4xl font-bold tracking-tight">Engineered for academic integrity and operational clarity.</h1>
      <p className="mt-4 text-base text-slate-600 dark:text-slate-300 leading-relaxed">
        The Smart Student Management System replaces fragmented legacy tools with a unified, strongly typed, relational platform. Every workflow—from student admission and daily roll-call to SGPA/CGPA transcript publishing and fee receipt auditing—is backed by transactional PostgreSQL integrity and strict role-based security.
      </p>
    </div>
    <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
      {[
        { icon: <Shield className="w-5 h-5" />, t: 'Security by Design', d: 'BCrypt hashing, rotating JWT sessions, rate limiting, and service-layer tenant isolation.' },
        { icon: <Database className="w-5 h-5" />, t: 'Normalized Schema', d: '35 core relational tables plus Flyway migrations enforcing referential integrity.' },
        { icon: <Cpu className="w-5 h-5" />, t: 'Modern Stack', d: 'React 18 + TypeScript frontend paired with Java 21 Spring Boot 3.4 REST APIs.' },
      ].map((i) => (
        <Card key={i.t}>
          <div className="text-navy-800 dark:text-tealaccent-100 mb-3">{i.icon}</div>
          <h3 className="font-semibold text-slate-900 dark:text-white">{i.t}</h3>
          <p className="mt-1.5 text-sm text-slate-600 dark:text-slate-400">{i.d}</p>
        </Card>
      ))}
    </div>
  </div>
);

export const FeaturesPage: React.FC = () => {
  const features = [
    { cat: 'Governance & Security', items: ['Multi-institution registration & scoping', '7 system roles with 24 granular permissions', 'Immutable audit trail for sensitive actions', 'Account activation & suspension controls'] },
    { cat: 'Academic Administration', items: ['Departments, courses, semesters & sections', 'Faculty profiles, workloads & subject mapping', 'Student admissions with auto-ID generation', 'Bulk Excel import & spreadsheet export'] },
    { cat: 'Daily Operations', items: ['Subject-wise attendance & duplicate prevention', 'Automated low-attendance (<75%) alerts', 'Conflict-free weekly timetable scheduling', 'Academic calendar & campus announcements'] },
    { cat: 'Examinations & Finance', items: ['Configurable grading scales & GPA rules', 'Marks validation against maximum limits', 'SGPA/CGPA computation & PDF marksheets', 'Fee plans, scholarships & PDF receipts'] },
  ];
  return (
    <div className="max-w-6xl mx-auto px-4 sm:px-6 py-16">
      <div className="max-w-2xl mb-12">
        <p className="text-xs font-semibold uppercase tracking-widest text-tealaccent-700 dark:text-tealaccent-100">Capabilities</p>
        <h1 className="mt-2 text-3xl sm:text-4xl font-bold tracking-tight">Platform Features</h1>
      </div>
      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
        {features.map((f) => (
          <Card key={f.cat}>
            <h2 className="text-base font-bold text-navy-800 dark:text-tealaccent-100 mb-4 flex items-center gap-2"><Layers className="w-4 h-4" /> {f.cat}</h2>
            <ul className="space-y-2.5 text-sm text-slate-600 dark:text-slate-300">
              {f.items.map((it) => (
                <li key={it} className="flex items-start gap-2.5"><CheckCircle2 className="w-4 h-4 text-tealaccent-600 shrink-0 mt-0.5" /> {it}</li>
              ))}
            </ul>
          </Card>
        ))}
      </div>
    </div>
  );
};

export const ModulesPage: React.FC = () => {
  const mods = [
    'Super Admin Governance', 'Authentication & RBAC', 'Student Management', 'Faculty Management',
    'Departments & Courses', 'Attendance Tracking', 'Examinations & Grading', 'Timetable Scheduler',
    'Fees & Scholarships', 'Assignments & Submissions', 'Study Materials Library', 'Notifications & Messaging',
    'Academic Calendar', 'Role-Specific Dashboards', 'PDF & Excel Reporting', 'Audit & Compliance Logs',
  ];
  return (
    <div className="max-w-6xl mx-auto px-4 sm:px-6 py-16">
      <div className="max-w-2xl mb-12">
        <p className="text-xs font-semibold uppercase tracking-widest text-tealaccent-700 dark:text-tealaccent-100">Architecture</p>
        <h1 className="mt-2 text-3xl sm:text-4xl font-bold tracking-tight">Integrated Modules</h1>
        <p className="mt-3 text-slate-600 dark:text-slate-400">Every module operates over a documented REST API with strict validation and role scoping.</p>
      </div>
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        {mods.map((m, idx) => (
          <Card key={m} className="flex items-start gap-3">
            <span className="text-xs font-bold text-tealaccent-700 dark:text-tealaccent-100 tabular-nums mt-0.5">{String(idx + 1).padStart(2, '0')}</span>
            <div>
              <h3 className="text-sm font-semibold text-slate-900 dark:text-white">{m}</h3>
              <p className="text-xs text-slate-500 mt-1 flex items-center gap-1"><Lock className="w-3 h-3" /> Role-scoped</p>
            </div>
          </Card>
        ))}
      </div>
    </div>
  );
};

export const ContactPage: React.FC = () => {
  const toast = useToast();
  const [form, setForm] = useState({ name: '', email: '', institution: '', phone: '', subject: '', message: '' });
  const [saving, setSaving] = useState(false);
  const [submitted, setSubmitted] = useState(false);

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    try {
      await api.post('/public/contact', form);
      setSubmitted(true);
      toast.success('Inquiry submitted successfully.');
      setForm({ name: '', email: '', institution: '', phone: '', subject: '', message: '' });
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="max-w-5xl mx-auto px-4 sm:px-6 py-16 grid grid-cols-1 lg:grid-cols-12 gap-10">
      <div className="lg:col-span-5 space-y-6">
        <div>
          <p className="text-xs font-semibold uppercase tracking-widest text-tealaccent-700 dark:text-tealaccent-100">Contact</p>
          <h1 className="mt-2 text-3xl font-bold tracking-tight">Get in touch</h1>
          <p className="mt-3 text-sm text-slate-600 dark:text-slate-400">Questions about institution onboarding, deployment, or module configuration? Send us a message directly.</p>
        </div>
        <div className="space-y-4 text-sm text-slate-600 dark:text-slate-300">
          <div className="flex items-center gap-3"><Mail className="w-4 h-4 text-tealaccent-600" /> support@ssms-platform.example</div>
          <div className="flex items-center gap-3"><Phone className="w-4 h-4 text-tealaccent-600" /> +91 80 0000 0000</div>
          <div className="flex items-center gap-3"><MapPin className="w-4 h-4 text-tealaccent-600" /> Bengaluru, Karnataka, India</div>
        </div>
      </div>
      <div className="lg:col-span-7">
        <Card>
          {submitted ? (
            <div className="py-8 text-center">
              <CheckCircle2 className="w-10 h-10 text-emerald-600 mx-auto mb-3" />
              <h2 className="text-lg font-semibold">Inquiry Recorded</h2>
              <p className="mt-1 text-sm text-slate-500">Thank you for contacting us. Our team can review your inquiry from the Super Admin panel.</p>
              <Button variant="outline" size="sm" className="mt-4" onClick={() => setSubmitted(false)}>Send another message</Button>
            </div>
          ) : (
            <form onSubmit={submit} className="space-y-4">
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <div><label className="ssms-label">Full Name *</label><input className="ssms-input" required value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} /></div>
                <div><label className="ssms-label">Email *</label><input type="email" className="ssms-input" required value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} /></div>
              </div>
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <div><label className="ssms-label">Institution</label><input className="ssms-input" value={form.institution} onChange={(e) => setForm({ ...form, institution: e.target.value })} /></div>
                <div><label className="ssms-label">Phone</label><input className="ssms-input" value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} /></div>
              </div>
              <div><label className="ssms-label">Subject</label><input className="ssms-input" value={form.subject} onChange={(e) => setForm({ ...form, subject: e.target.value })} /></div>
              <div><label className="ssms-label">Message *</label><textarea rows={4} className="ssms-input" required value={form.message} onChange={(e) => setForm({ ...form, message: e.target.value })} /></div>
              <Button type="submit" loading={saving} className="w-full">Submit Inquiry</Button>
            </form>
          )}
        </Card>
      </div>
    </div>
  );
};
