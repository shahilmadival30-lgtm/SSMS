import React, { useEffect, useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { ArrowRight, KeyRound, ShieldCheck, GraduationCap, UserSquare2, CheckCircle2, AlertCircle } from 'lucide-react';
import { BrandLogo, Button, Card } from '../../components/ui';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import api, { extractErrorMessage } from '../../api/client';

const PORTAL_ACCOUNTS = [
  {
    id: 'admin',
    role: 'Admin',
    email: 'admin@sait.edu',
    pass: 'Admin@123',
    desc: 'Manage students, teachers, departments, fees, exams & reports.',
    icon: <ShieldCheck className="w-4 h-4" />,
  },
  {
    id: 'teacher',
    role: 'Teacher',
    email: 'teacher@sait.edu',
    pass: 'Teacher@123',
    desc: 'Take attendance, enter marks, post assignments & view timetable.',
    icon: <UserSquare2 className="w-4 h-4" />,
  },
  {
    id: 'student',
    role: 'Student',
    email: 'student@sait.edu',
    pass: 'Student@123',
    desc: 'View attendance, grades, PDF marksheets, assignments & fees.',
    icon: <GraduationCap className="w-4 h-4" />,
  },
];

export const LoginPage: React.FC = () => {
  const { login } = useAuth();
  const navigate = useNavigate();
  const toast = useToast();
  const [params] = useSearchParams();

  const [selectedRole, setSelectedRole] = useState<string>(params.get('role') || 'admin');
  const [identifier, setIdentifier] = useState('');
  const [password, setPassword] = useState('');
  const [loading, setLoading] = useState(false);
  const [serverStatus, setServerStatus] = useState<'checking' | 'online' | 'offline'>('checking');

  useEffect(() => {
    api.get('/public/health', { timeout: 5000 })
      .then(() => setServerStatus('online'))
      .catch(() => setServerStatus('offline'));
  }, []);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setLoading(true);
    try {
      await login(identifier.trim(), password);
      toast.success('Signed in successfully.');
      navigate('/app');
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  const quickFill = (acc: typeof PORTAL_ACCOUNTS[number]) => {
    setSelectedRole(acc.id);
    setIdentifier(acc.email);
    setPassword(acc.pass);
  };

  return (
    <div className="min-h-[calc(100vh-4rem)] flex items-center justify-center p-4 sm:p-8">
      <div className="w-full max-w-4xl grid grid-cols-1 lg:grid-cols-12 gap-6 items-stretch">
        {/* Sign-in form */}
        <div className="lg:col-span-6 ssms-card p-7 sm:p-9 flex flex-col justify-center">
          <div className="mb-6">
            <div className="flex items-center justify-between gap-2">
              <BrandLogo />
              {serverStatus === 'online' && (
                <span className="inline-flex items-center gap-1.5 text-[11px] font-medium text-emerald-700 dark:text-emerald-300 bg-emerald-50 dark:bg-emerald-950/50 border border-emerald-200 dark:border-emerald-900 px-2.5 py-1 rounded-full">
                  <CheckCircle2 className="w-3 h-3" /> Connected
                </span>
              )}
              {serverStatus === 'offline' && (
                <span className="inline-flex items-center gap-1.5 text-[11px] font-medium text-red-700 dark:text-red-300 bg-red-50 dark:bg-red-950/50 border border-red-200 dark:border-red-900 px-2.5 py-1 rounded-full">
                  <AlertCircle className="w-3 h-3" /> Server Offline
                </span>
              )}
            </div>
            <h1 className="mt-6 text-2xl font-bold tracking-tight text-slate-900 dark:text-white">Welcome back</h1>
            <p className="mt-1 text-sm text-slate-500 dark:text-slate-400">Sign in to your Admin, Teacher, or Student portal.</p>
          </div>

          {serverStatus === 'offline' && (
            <div className="mb-4 p-3 rounded-lg bg-red-50 dark:bg-red-950/40 border border-red-200 dark:border-red-900 text-xs text-red-700 dark:text-red-300">
              Backend server is not responding on port <strong>8080</strong>. Start Spring Boot and check your database connection before signing in.
            </div>
          )}

          <form onSubmit={handleSubmit} className="space-y-4">
            <div>
              <label className="ssms-label" htmlFor="login-id">Email or Username</label>
              <input
                id="login-id"
                className="ssms-input"
                required
                placeholder="name@sait.edu"
                value={identifier}
                onChange={(e) => setIdentifier(e.target.value)}
              />
            </div>
            <div>
              <div className="flex items-center justify-between mb-1.5">
                <label className="ssms-label !mb-0" htmlFor="login-pass">Password</label>
                <Link to="/forgot-password" className="text-xs font-medium text-tealaccent-700 dark:text-tealaccent-100 hover:underline">Forgot password?</Link>
              </div>
              <input
                id="login-pass"
                type="password"
                className="ssms-input"
                required
                placeholder="Enter your password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
              />
            </div>
            <Button type="submit" loading={loading} className="w-full" size="lg" icon={<ArrowRight className="w-4 h-4" />}>
              Sign In
            </Button>
          </form>

          <p className="mt-6 text-center text-xs text-slate-500">
            New student?{' '}
            <Link to="/register" className="font-semibold text-navy-800 dark:text-tealaccent-100 hover:underline">
              Create a student account
            </Link>
          </p>
        </div>

        {/* Clean 3-role quick-fill selector */}
        <div className="lg:col-span-6 rounded-2xl bg-navy-900 text-white p-7 sm:p-9 flex flex-col justify-between">
          <div>
            <p className="text-xs font-semibold uppercase tracking-wider text-tealaccent-100 mb-2">
              Demo Accounts
            </p>
            <h2 className="text-xl font-bold tracking-tight">Choose your portal</h2>
            <p className="mt-2 text-sm text-slate-300">
              Click a role below to fill in its demo email and password, then press <strong>Sign In</strong>.
            </p>

            <div className="mt-6 space-y-3">
              {PORTAL_ACCOUNTS.map((acc) => {
                const active = selectedRole === acc.id;
                return (
                  <button
                    key={acc.id}
                    type="button"
                    onClick={() => quickFill(acc)}
                    className={`w-full text-left p-4 rounded-xl border transition flex items-start gap-3.5 ${
                      active
                        ? 'bg-navy-700/90 border-tealaccent-500/70'
                        : 'bg-navy-800/70 border-navy-700 hover:bg-navy-700/60'
                    }`}
                  >
                    <div className="p-2 rounded-lg bg-navy-900/70 text-tealaccent-100 shrink-0 mt-0.5">
                      {acc.icon}
                    </div>
                    <div className="min-w-0 flex-1">
                      <div className="flex items-center justify-between gap-2">
                        <span className="text-sm font-bold text-white">{acc.role}</span>
                        <span className="text-[11px] font-mono text-tealaccent-100 truncate">{acc.email}</span>
                      </div>
                      <p className="text-xs text-slate-300 mt-1 leading-snug">{acc.desc}</p>
                    </div>
                  </button>
                );
              })}
            </div>
          </div>

          <p className="mt-6 text-[11px] text-slate-400">
            Secured with BCrypt password hashing, JWT authentication, and role-based access control.
          </p>
        </div>
      </div>
    </div>
  );
};

export const RegisterPage: React.FC = () => {
  const { register } = useAuth();
  const navigate = useNavigate();
  const toast = useToast();
  const [form, setForm] = useState({
    firstName: '', lastName: '', username: '', email: '', phone: '', password: '',
  });
  const [loading, setLoading] = useState(false);

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    setLoading(true);
    try {
      await register({ ...form, requestedRole: 'STUDENT' });
      toast.success('Student account created.');
      navigate('/app');
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-[calc(100vh-4rem)] flex items-center justify-center p-4 sm:p-8">
      <Card className="w-full max-w-md p-7 sm:p-9">
        <BrandLogo />
        <h1 className="mt-5 text-2xl font-bold tracking-tight">Student Registration</h1>
        <p className="mt-1 text-sm text-slate-500 mb-6">Create your student account. Teacher and Admin accounts are added by an Administrator.</p>
        <form onSubmit={submit} className="space-y-4">
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div><label className="ssms-label">First Name *</label><input className="ssms-input" required value={form.firstName} onChange={(e) => setForm({ ...form, firstName: e.target.value })} /></div>
            <div><label className="ssms-label">Last Name *</label><input className="ssms-input" required value={form.lastName} onChange={(e) => setForm({ ...form, lastName: e.target.value })} /></div>
          </div>
          <div><label className="ssms-label">Username *</label><input className="ssms-input" required value={form.username} onChange={(e) => setForm({ ...form, username: e.target.value })} /></div>
          <div><label className="ssms-label">Email Address *</label><input type="email" className="ssms-input" required value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} /></div>
          <div><label className="ssms-label">Phone</label><input className="ssms-input" value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} /></div>
          <div><label className="ssms-label">Password (min 8 characters) *</label><input type="password" minLength={8} className="ssms-input" required value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} /></div>
          <Button type="submit" loading={loading} className="w-full" size="lg">Create Account</Button>
        </form>
        <p className="mt-5 text-center text-xs text-slate-500">
          Already have an account? <Link to="/login" className="font-semibold text-navy-800 dark:text-tealaccent-100 hover:underline">Sign in</Link>
        </p>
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
        <p className="mt-1 text-sm text-slate-500 mb-6">Enter your registered email address to request a password reset.</p>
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
