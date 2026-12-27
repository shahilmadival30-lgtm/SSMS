import React, { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { ArrowRight, KeyRound, ShieldCheck } from 'lucide-react';
import { BrandLogo, Button, Card } from '../../components/ui';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import api, { extractErrorMessage } from '../../api/client';

const DEMO_ACCOUNTS = [
  { role: 'Admin', email: 'admin@sait.edu', pass: 'Admin@123' },
  { role: 'HOD (CSE)', email: 'hod.cse@sait.edu', pass: 'Hod@12345' },
  { role: 'Teacher', email: 'teacher@sait.edu', pass: 'Teacher@123' },
  { role: 'Student', email: 'student@sait.edu', pass: 'Student@123' },
];

export const LoginPage: React.FC = () => {
  const { login } = useAuth();
  const navigate = useNavigate();
  const toast = useToast();
  const [identifier, setIdentifier] = useState('');
  const [password, setPassword] = useState('');
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setLoading(true);
    try {
      await login(identifier, password);
      toast.success('Welcome back!');
      navigate('/app');
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  const quickFill = (email: string, pass: string) => {
    setIdentifier(email);
    setPassword(pass);
  };

  return (
    <div className="min-h-[calc(100vh-4rem)] flex items-center justify-center p-4 sm:p-8">
      <div className="w-full max-w-5xl grid grid-cols-1 lg:grid-cols-12 gap-8 items-stretch">
        <div className="lg:col-span-6 ssms-card p-7 sm:p-9 flex flex-col justify-center">
          <div className="mb-6">
            <BrandLogo />
            <h1 className="mt-6 text-2xl font-bold tracking-tight text-slate-900 dark:text-white">Sign in to EduTrack</h1>
            <p className="mt-1 text-sm text-slate-500 dark:text-slate-400">Use your institutional email or username to access the EduTrack workspace.</p>
          </div>
          <form onSubmit={handleSubmit} className="space-y-4">
            <div>
              <label className="ssms-label" htmlFor="login-id">Email or Username</label>
              <input id="login-id" className="ssms-input" required placeholder="name@institution.edu" value={identifier} onChange={(e) => setIdentifier(e.target.value)} />
            </div>
            <div>
              <div className="flex items-center justify-between mb-1.5">
                <label className="ssms-label !mb-0" htmlFor="login-pass">Password</label>
                <Link to="/forgot-password" className="text-xs font-medium text-tealaccent-700 dark:text-tealaccent-100 hover:underline">Forgot password?</Link>
              </div>
              <input id="login-pass" type="password" className="ssms-input" required placeholder="••••••••" value={password} onChange={(e) => setPassword(e.target.value)} />
            </div>
            <Button type="submit" loading={loading} className="w-full" size="lg" icon={<ArrowRight className="w-4 h-4" />}>Sign In</Button>
          </form>
          <p className="mt-6 text-center text-xs text-slate-500">
            New student, teacher, or HOD? <Link to="/register" className="font-semibold text-navy-800 dark:text-tealaccent-100 hover:underline">Create an account</Link>
          </p>
        </div>

        <div className="lg:col-span-6 rounded-2xl bg-navy-900 text-white p-7 sm:p-9 flex flex-col justify-between">
          <div>
            <div className="inline-flex items-center gap-2 text-xs font-semibold uppercase tracking-wider text-tealaccent-100 mb-3">
              <ShieldCheck className="w-4 h-4" /> Seeded Role Accounts (Local Demo)
            </div>
            <h2 className="text-xl font-bold tracking-tight">Explore every role dashboard</h2>
            <p className="mt-2 text-sm text-slate-300">Select any role below to autofill its seeded credentials from PostgreSQL and test role-based access controls.</p>
            <div className="mt-5 grid grid-cols-1 sm:grid-cols-2 gap-2.5">
              {DEMO_ACCOUNTS.map((acc) => (
                <button
                  key={acc.email}
                  type="button"
                  onClick={() => quickFill(acc.email, acc.pass)}
                  className="text-left p-3 rounded-xl bg-navy-800/80 hover:bg-navy-700 border border-navy-700 transition"
                >
                  <p className="text-xs font-bold text-tealaccent-100">{acc.role}</p>
                  <p className="text-[11px] text-slate-300 truncate mt-0.5">{acc.email}</p>
                </button>
              ))}
            </div>
          </div>
          <p className="mt-6 text-[11px] text-slate-400">Protected by Spring Security, BCrypt hashing, rate limiting, and rotating JWT refresh tokens.</p>
        </div>
      </div>
    </div>
  );
};

export const RegisterPage: React.FC = () => {
  const { register } = useAuth();
  const navigate = useNavigate();
  const toast = useToast();
  const [institutions, setInstitutions] = useState<Array<{ id: number; name: string }>>([]);
  const [form, setForm] = useState({ firstName: '', lastName: '', username: '', email: '', phone: '', password: '', requestedRole: 'STUDENT', institutionId: '' });
  const [loading, setLoading] = useState(false);
  const [pendingMsg, setPendingMsg] = useState('');

  useEffect(() => {
    api.get('/public/institutions').then((r) => setInstitutions(r.data.data || [])).catch(() => {});
  }, []);

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    setLoading(true);
    try {
      const result = await register({ ...form, institutionId: form.institutionId ? Number(form.institutionId) : undefined });
      if (result.pendingApproval) {
        setPendingMsg(result.message);
        toast.info('Registration submitted for Admin approval.');
      } else {
        toast.success('Account created successfully.');
        navigate('/app');
      }
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  if (pendingMsg) {
    return (
      <div className="min-h-[calc(100vh-4rem)] flex items-center justify-center p-4 sm:p-8">
        <Card className="w-full max-w-md p-8 text-center">
          <BrandLogo />
          <h1 className="mt-5 text-xl font-bold tracking-tight">Pending Admin Approval</h1>
          <p className="mt-2 text-sm text-slate-600 dark:text-slate-300">{pendingMsg}</p>
          <Link to="/login" className="block mt-6"><Button className="w-full">Back to Sign In</Button></Link>
        </Card>
      </div>
    );
  }

  return (
    <div className="min-h-[calc(100vh-4rem)] flex items-center justify-center p-4 sm:p-8">
      <Card className="w-full max-w-lg p-7 sm:p-9">
        <BrandLogo />
        <h1 className="mt-5 text-2xl font-bold tracking-tight">Create your account</h1>
        <p className="mt-1 text-sm text-slate-500 mb-6">Students get instant access. Teacher and HOD accounts require Admin approval. Admin accounts cannot be self-registered.</p>
        <form onSubmit={submit} className="space-y-4">
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div><label className="ssms-label">First Name *</label><input className="ssms-input" required value={form.firstName} onChange={(e) => setForm({ ...form, firstName: e.target.value })} /></div>
            <div><label className="ssms-label">Last Name *</label><input className="ssms-input" required value={form.lastName} onChange={(e) => setForm({ ...form, lastName: e.target.value })} /></div>
          </div>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div><label className="ssms-label">Username *</label><input className="ssms-input" required value={form.username} onChange={(e) => setForm({ ...form, username: e.target.value })} /></div>
            <div><label className="ssms-label">Account Role *</label>
              <select className="ssms-input" value={form.requestedRole} onChange={(e) => setForm({ ...form, requestedRole: e.target.value })}>
                <option value="STUDENT">Student (Instant access)</option>
                <option value="TEACHER">Teacher (Admin approval)</option>
                <option value="HOD">HOD (Admin approval)</option>
              </select>
            </div>
          </div>
          <div><label className="ssms-label">Email Address *</label><input type="email" className="ssms-input" required value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} /></div>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div><label className="ssms-label">Institution</label>
              <select className="ssms-input" value={form.institutionId} onChange={(e) => setForm({ ...form, institutionId: e.target.value })}>
                <option value="">Default institution</option>
                {institutions.map((i) => <option key={i.id} value={i.id}>{i.name}</option>)}
              </select>
            </div>
            <div><label className="ssms-label">Phone</label><input className="ssms-input" value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} /></div>
          </div>
          <div><label className="ssms-label">Password (min 8 characters) *</label><input type="password" minLength={8} className="ssms-input" required value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} /></div>
          <Button type="submit" loading={loading} className="w-full" size="lg">Register</Button>
        </form>
        <p className="mt-5 text-center text-xs text-slate-500">Already have an account? <Link to="/login" className="font-semibold text-navy-800 dark:text-tealaccent-100 hover:underline">Sign in</Link></p>
      </Card>
    </div>
  );
};

export const ForgotPasswordPage: React.FC = () => {
  const toast = useToast();
  const [email, setEmail] = useState('');
  const [loading, setLoading] = useState(false);
  const [done, setDone] = useState(false);

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    setLoading(true);
    try {
      await api.post('/auth/forgot-password', { email });
      setDone(true);
      toast.success('Request processed.');
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-[calc(100vh-4rem)] flex items-center justify-center p-4">
      <Card className="w-full max-w-md p-8">
        <div className="w-11 h-11 rounded-xl bg-navy-50 dark:bg-navy-900/60 text-navy-800 dark:text-tealaccent-100 flex items-center justify-center mb-4">
          <KeyRound className="w-5 h-5" />
        </div>
        <h1 className="text-xl font-bold">Reset your password</h1>
        <p className="mt-1 text-sm text-slate-500 mb-6">Enter your registered email address and we will generate reset instructions when SMTP is configured.</p>
        {done ? (
          <div className="space-y-4">
            <p className="text-sm text-emerald-700 dark:text-emerald-300 bg-emerald-50 dark:bg-emerald-950/40 p-3 rounded-lg">If an account matches that email, reset instructions have been logged.</p>
            <Link to="/login"><Button variant="outline" className="w-full">Back to Sign In</Button></Link>
          </div>
        ) : (
          <form onSubmit={submit} className="space-y-4">
            <div><label className="ssms-label">Email Address</label><input type="email" required className="ssms-input" value={email} onChange={(e) => setEmail(e.target.value)} /></div>
            <Button type="submit" loading={loading} className="w-full">Send Reset Request</Button>
            <Link to="/login" className="block text-center text-xs text-slate-500 hover:underline">Back to Sign In</Link>
          </form>
        )}
      </Card>
    </div>
  );
};
