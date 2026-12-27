import React, { useEffect, useState } from 'react';
import { Sun, Moon, Monitor } from 'lucide-react';
import api, { extractErrorMessage } from '../../api/client';
import { useAuth } from '../../context/AuthContext';
import { useTheme, ThemeMode } from '../../context/ThemeContext';
import { useToast } from '../../context/ToastContext';
import { Button, Card, PageHeader } from '../../components/ui';

export const SettingsPage: React.FC = () => {
  const { user, refreshProfile } = useAuth();
  const { mode, setMode } = useTheme();
  const toast = useToast();

  const [profile, setProfile] = useState({ firstName: user?.firstName || '', lastName: user?.lastName || '', phone: user?.phone || '' });
  const [pw, setPw] = useState({ currentPassword: '', newPassword: '' });
  const [prefs, setPrefs] = useState({
    attendanceAlerts: true, examAlerts: true, resultAlerts: true,
    assignmentAlerts: true, feeAlerts: true, announcements: true, emailDigest: false,
  });

  useEffect(() => {
    api.get('/communication/notifications/preferences').then((r) => setPrefs(r.data.data)).catch(() => {});
  }, []);

  const saveProfile = async (e: React.FormEvent) => {
    e.preventDefault();
    try { await api.put('/auth/profile', profile); await refreshProfile(); toast.success('Profile updated.'); }
    catch (err) { toast.error(extractErrorMessage(err)); }
  };

  const changePassword = async (e: React.FormEvent) => {
    e.preventDefault();
    try { await api.post('/auth/change-password', pw); setPw({ currentPassword: '', newPassword: '' }); toast.success('Password updated.'); }
    catch (err) { toast.error(extractErrorMessage(err)); }
  };

  const savePrefs = async () => {
    try { await api.put('/communication/notifications/preferences', prefs); toast.success('Notification preferences saved.'); }
    catch (err) { toast.error(extractErrorMessage(err)); }
  };

  return (
    <div className="space-y-6 max-w-4xl">
      <PageHeader title="Profile & Settings" description="Manage your personal information, password, appearance, and alert preferences." />

      <Card>
        <h2 className="text-sm font-semibold mb-4">Appearance</h2>
        <div className="grid grid-cols-3 gap-3 max-w-md">
          {([
            { id: 'light', label: 'Light', icon: <Sun className="w-4 h-4" /> },
            { id: 'dark', label: 'Dark', icon: <Moon className="w-4 h-4" /> },
            { id: 'system', label: 'System', icon: <Monitor className="w-4 h-4" /> },
          ] as Array<{ id: ThemeMode; label: string; icon: React.ReactNode }>).map((t) => (
            <button
              key={t.id}
              onClick={() => setMode(t.id)}
              className={`flex items-center justify-center gap-2 py-2.5 px-3 rounded-xl border text-sm font-medium transition ${
                mode === t.id
                  ? 'border-navy-800 bg-navy-50 text-navy-900 dark:border-tealaccent-500 dark:bg-slate-800 dark:text-tealaccent-100'
                  : 'border-slate-200 dark:border-slate-800 text-slate-600 dark:text-slate-400 hover:bg-slate-50 dark:hover:bg-slate-800/60'
              }`}
            >
              {t.icon} {t.label}
            </button>
          ))}
        </div>
      </Card>

      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
        <Card>
          <h2 className="text-sm font-semibold mb-4">Personal Profile</h2>
          <form onSubmit={saveProfile} className="space-y-3">
            <div><label className="ssms-label">First Name</label><input className="ssms-input" required value={profile.firstName} onChange={(e) => setProfile({ ...profile, firstName: e.target.value })} /></div>
            <div><label className="ssms-label">Last Name</label><input className="ssms-input" required value={profile.lastName} onChange={(e) => setProfile({ ...profile, lastName: e.target.value })} /></div>
            <div><label className="ssms-label">Phone</label><input className="ssms-input" value={profile.phone} onChange={(e) => setProfile({ ...profile, phone: e.target.value })} /></div>
            <Button type="submit" size="sm">Save Profile</Button>
          </form>
        </Card>

        <Card>
          <h2 className="text-sm font-semibold mb-4">Change Password</h2>
          <form onSubmit={changePassword} className="space-y-3">
            <div><label className="ssms-label">Current Password</label><input type="password" className="ssms-input" required value={pw.currentPassword} onChange={(e) => setPw({ ...pw, currentPassword: e.target.value })} /></div>
            <div><label className="ssms-label">New Password (min 8 chars)</label><input type="password" minLength={8} className="ssms-input" required value={pw.newPassword} onChange={(e) => setPw({ ...pw, newPassword: e.target.value })} /></div>
            <Button type="submit" size="sm" variant="teal">Update Password</Button>
          </form>
        </Card>
      </div>

      <Card>
        <h2 className="text-sm font-semibold mb-4">Notification Preferences</h2>
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 text-sm mb-4">
          {([
            ['attendanceAlerts', 'Attendance Alerts'],
            ['examAlerts', 'Examination Schedules'],
            ['resultAlerts', 'Published Results'],
            ['assignmentAlerts', 'Assignments & Grades'],
            ['feeAlerts', 'Fee Invoices & Receipts'],
            ['announcements', 'Campus Announcements'],
          ] as Array<[keyof typeof prefs, string]>).map(([key, label]) => (
            <label key={key} className="flex items-center gap-2.5 cursor-pointer">
              <input type="checkbox" checked={!!prefs[key]} onChange={(e) => setPrefs({ ...prefs, [key]: e.target.checked })} className="rounded border-slate-300 text-navy-800 focus:ring-navy-700" />
              <span>{label}</span>
            </label>
          ))}
        </div>
        <Button size="sm" onClick={savePrefs}>Save Preferences</Button>
      </Card>
    </div>
  );
};
