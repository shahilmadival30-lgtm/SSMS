import React, { useEffect, useState } from 'react';
import { Link, NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom';
import {
  LayoutDashboard, Users, GraduationCap, UserSquare2, Building2, CalendarCheck2,
  ClipboardList, CalendarRange, Wallet, BookOpen, MessageSquare, FileBarChart2,
  ShieldCheck, Settings, Bell, Menu, X, ChevronLeft, ChevronRight, Sun, Moon, Monitor,
  LogOut, Search, ChevronRight as CrumbSep, Building
} from 'lucide-react';
import { BrandLogo, Badge } from '../ui';
import { useAuth } from '../../context/AuthContext';
import { useTheme } from '../../context/ThemeContext';
import api from '../../api/client';

interface NavItem {
  to: string;
  label: string;
  icon: React.ReactNode;
  roles: string[];
  group: string;
}

const ALL_STAFF = ['SUPER_ADMIN', 'ADMIN', 'PRINCIPAL', 'HOD', 'TEACHER'];

const NAV_ITEMS: NavItem[] = [
  { to: '/app', label: 'Dashboard', icon: <LayoutDashboard className="w-4 h-4" />, roles: [...ALL_STAFF, 'STUDENT', 'PARENT'], group: 'Overview' },

  { to: '/app/admin/institutions', label: 'Institutions', icon: <Building className="w-4 h-4" />, roles: ['SUPER_ADMIN'], group: 'Governance' },
  { to: '/app/admin/users', label: 'Users & Roles', icon: <ShieldCheck className="w-4 h-4" />, roles: ['SUPER_ADMIN', 'ADMIN'], group: 'Governance' },

  { to: '/app/students', label: 'Students', icon: <GraduationCap className="w-4 h-4" />, roles: [...ALL_STAFF, 'PARENT'], group: 'Academics' },
  { to: '/app/faculty', label: 'Faculty', icon: <UserSquare2 className="w-4 h-4" />, roles: [...ALL_STAFF], group: 'Academics' },
  { to: '/app/departments', label: 'Departments & Courses', icon: <Building2 className="w-4 h-4" />, roles: [...ALL_STAFF], group: 'Academics' },
  { to: '/app/attendance', label: 'Attendance', icon: <CalendarCheck2 className="w-4 h-4" />, roles: [...ALL_STAFF, 'STUDENT', 'PARENT'], group: 'Academics' },
  { to: '/app/exams', label: 'Exams & Results', icon: <ClipboardList className="w-4 h-4" />, roles: [...ALL_STAFF, 'STUDENT', 'PARENT'], group: 'Academics' },
  { to: '/app/timetable', label: 'Timetable', icon: <CalendarRange className="w-4 h-4" />, roles: [...ALL_STAFF, 'STUDENT', 'PARENT'], group: 'Academics' },

  { to: '/app/fees', label: 'Fees & Scholarships', icon: <Wallet className="w-4 h-4" />, roles: ['SUPER_ADMIN', 'ADMIN', 'PRINCIPAL', 'STUDENT', 'PARENT'], group: 'Operations' },
  { to: '/app/coursework', label: 'Assignments & Materials', icon: <BookOpen className="w-4 h-4" />, roles: [...ALL_STAFF, 'STUDENT'], group: 'Operations' },
  { to: '/app/communication', label: 'Communication', icon: <MessageSquare className="w-4 h-4" />, roles: [...ALL_STAFF, 'STUDENT', 'PARENT'], group: 'Operations' },
  { to: '/app/reports', label: 'Reports & Analytics', icon: <FileBarChart2 className="w-4 h-4" />, roles: [...ALL_STAFF], group: 'Operations' },

  { to: '/app/settings', label: 'Profile & Settings', icon: <Settings className="w-4 h-4" />, roles: [...ALL_STAFF, 'STUDENT', 'PARENT'], group: 'Account' },
];

export const AppLayout: React.FC = () => {
  const { user, logout, hasRole } = useAuth();
  const { mode, setMode } = useTheme();
  const location = useLocation();
  const navigate = useNavigate();

  const [collapsed, setCollapsed] = useState(false);
  const [mobileOpen, setMobileOpen] = useState(false);
  const [notifOpen, setNotifOpen] = useState(false);
  const [profileOpen, setProfileOpen] = useState(false);
  const [unreadCount, setUnreadCount] = useState(0);
  const [notifications, setNotifications] = useState<any[]>([]);
  const [quickSearch, setQuickSearch] = useState('');

  const allowedItems = NAV_ITEMS.filter((item) => hasRole(...item.roles));
  const groups = Array.from(new Set(allowedItems.map((i) => i.group)));

  useEffect(() => {
    api.get('/communication/notifications')
      .then((res) => {
        setUnreadCount(res.data.data.unreadCount || 0);
        setNotifications(res.data.data.items || []);
      })
      .catch(() => {});
  }, [location.pathname]);

  const markAllRead = async () => {
    await api.post('/communication/notifications/read-all');
    setUnreadCount(0);
    setNotifications((prev) => prev.map((n) => ({ ...n, read: true })));
  };

  const handleSearchSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!quickSearch.trim()) return;
    navigate(`/app/students?q=${encodeURIComponent(quickSearch.trim())}`);
    setQuickSearch('');
  };

  const crumbs = location.pathname.split('/').filter(Boolean).slice(1);
  const cycleTheme = () => setMode(mode === 'light' ? 'dark' : mode === 'dark' ? 'system' : 'light');

  const handleLogout = async () => {
    await logout();
    navigate('/login');
  };

  const SidebarContent = ({ isMobile = false }: { isMobile?: boolean }) => (
    <div className="flex flex-col h-full">
      <div className={`h-16 flex items-center border-b border-slate-200 dark:border-slate-800 px-4 ${collapsed && !isMobile ? 'justify-center' : 'justify-between'}`}>
        <Link to="/app" onClick={() => setMobileOpen(false)}>
          <BrandLogo compact={collapsed && !isMobile} size={32} />
        </Link>
        {isMobile && (
          <button onClick={() => setMobileOpen(false)} className="p-1.5 rounded-lg hover:bg-slate-100 dark:hover:bg-slate-800" aria-label="Close sidebar">
            <X className="w-5 h-5" />
          </button>
        )}
      </div>

      <nav className="flex-1 overflow-y-auto px-3 py-4 space-y-5" aria-label="Workspace navigation">
        {groups.map((grp) => (
          <div key={grp}>
            {(!collapsed || isMobile) && (
              <p className="px-3 mb-1.5 text-[10px] font-semibold uppercase tracking-wider text-slate-400 dark:text-slate-500">
                {grp}
              </p>
            )}
            <div className="space-y-0.5">
              {allowedItems.filter((i) => i.group === grp).map((item) => (
                <NavLink
                  key={item.to}
                  to={item.to}
                  end={item.to === '/app'}
                  onClick={() => setMobileOpen(false)}
                  title={collapsed && !isMobile ? item.label : undefined}
                  className={({ isActive }) =>
                    `flex items-center gap-3 px-3 py-2 rounded-lg text-sm font-medium transition ${
                      isActive
                        ? 'bg-navy-800 text-white dark:bg-navy-700 shadow-sm'
                        : 'text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800 hover:text-slate-900 dark:hover:text-white'
                    } ${collapsed && !isMobile ? 'justify-center px-2' : ''}`
                  }
                >
                  <span className="shrink-0">{item.icon}</span>
                  {(!collapsed || isMobile) && <span className="truncate">{item.label}</span>}
                </NavLink>
              ))}
            </div>
          </div>
        ))}
      </nav>

      {!isMobile && (
        <div className="p-3 border-t border-slate-200 dark:border-slate-800">
          <button
            onClick={() => setCollapsed(!collapsed)}
            className="w-full flex items-center justify-center gap-2 py-2 rounded-lg text-xs font-medium text-slate-500 hover:bg-slate-100 dark:text-slate-400 dark:hover:bg-slate-800 transition"
            aria-label={collapsed ? 'Expand sidebar' : 'Collapse sidebar'}
          >
            {collapsed ? <ChevronRight className="w-4 h-4" /> : <><ChevronLeft className="w-4 h-4" /> Collapse</>}
          </button>
        </div>
      )}
    </div>
  );

  return (
    <div className="min-h-screen flex bg-[#F6F7F9] dark:bg-[#0B1120] text-slate-900 dark:text-slate-100">
      {/* Desktop Sidebar */}
      <aside className={`hidden lg:flex flex-col shrink-0 bg-white dark:bg-slate-950 border-r border-slate-200 dark:border-slate-800 transition-all duration-200 sticky top-0 h-screen ${collapsed ? 'w-[72px]' : 'w-64'}`}>
        <SidebarContent />
      </aside>

      {/* Mobile Drawer */}
      {mobileOpen && (
        <div className="lg:hidden fixed inset-0 z-50 flex">
          <div className="fixed inset-0 bg-slate-950/50" onClick={() => setMobileOpen(false)} />
          <aside className="relative w-72 max-w-[85vw] bg-white dark:bg-slate-950 h-full shadow-elevated z-10">
            <SidebarContent isMobile />
          </aside>
        </div>
      )}

      {/* Main Column */}
      <div className="flex-1 flex flex-col min-w-0">
        <header className="sticky top-0 z-30 h-16 bg-white/95 dark:bg-slate-950/95 backdrop-blur border-b border-slate-200 dark:border-slate-800 px-4 sm:px-6 flex items-center justify-between gap-4">
          <div className="flex items-center gap-3 min-w-0">
            <button onClick={() => setMobileOpen(true)} className="lg:hidden p-2 rounded-lg text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800" aria-label="Open menu">
              <Menu className="w-5 h-5" />
            </button>
            <div className="hidden sm:flex items-center gap-1.5 text-xs text-slate-500 dark:text-slate-400 truncate">
              <Link to="/app" className="hover:text-slate-900 dark:hover:text-white font-medium">Workspace</Link>
              {crumbs.map((c, idx) => (
                <React.Fragment key={idx}>
                  <CrumbSep className="w-3.5 h-3.5 shrink-0" />
                  <span className="capitalize font-medium text-slate-800 dark:text-slate-200">{c.replace(/-/g, ' ')}</span>
                </React.Fragment>
              ))}
            </div>
          </div>

          <div className="flex items-center gap-2 sm:gap-3">
            {hasRole(...ALL_STAFF) && (
              <form onSubmit={handleSearchSubmit} className="hidden md:block relative w-56">
                <Search className="w-3.5 h-3.5 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
                <input
                  value={quickSearch}
                  onChange={(e) => setQuickSearch(e.target.value)}
                  placeholder="Search students…"
                  className="w-full rounded-lg border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-900 pl-8 pr-3 py-1.5 text-xs focus:outline-none focus:ring-2 focus:ring-navy-700/20"
                />
              </form>
            )}

            <button onClick={cycleTheme} title={`Theme: ${mode}`} className="p-2 rounded-lg text-slate-500 hover:bg-slate-100 dark:text-slate-400 dark:hover:bg-slate-800" aria-label="Switch theme">
              {mode === 'light' ? <Sun className="w-4 h-4" /> : mode === 'dark' ? <Moon className="w-4 h-4" /> : <Monitor className="w-4 h-4" />}
            </button>

            {/* Notifications */}
            <div className="relative">
              <button
                onClick={() => { setNotifOpen(!notifOpen); setProfileOpen(false); }}
                className="relative p-2 rounded-lg text-slate-500 hover:bg-slate-100 dark:text-slate-400 dark:hover:bg-slate-800"
                aria-label="Notifications"
              >
                <Bell className="w-4 h-4" />
                {unreadCount > 0 && (
                  <span className="absolute top-1 right-1 w-4 h-4 rounded-full bg-tealaccent-600 text-white text-[9px] font-bold flex items-center justify-center tabular-nums">
                    {unreadCount > 9 ? '9+' : unreadCount}
                  </span>
                )}
              </button>
              {notifOpen && (
                <div className="absolute right-0 mt-2 w-80 ssms-card p-0 shadow-elevated z-50 overflow-hidden">
                  <div className="px-4 py-3 border-b border-slate-200 dark:border-slate-800 flex items-center justify-between">
                    <span className="text-sm font-semibold">Notifications</span>
                    {unreadCount > 0 && (
                      <button onClick={markAllRead} className="text-xs font-medium text-tealaccent-700 dark:text-tealaccent-100 hover:underline">Mark all read</button>
                    )}
                  </div>
                  <div className="max-h-72 overflow-y-auto divide-y divide-slate-100 dark:divide-slate-800">
                    {notifications.length === 0 ? (
                      <p className="p-4 text-xs text-slate-500 text-center">No notifications yet.</p>
                    ) : notifications.slice(0, 8).map((n) => (
                      <div key={n.id} className={`px-4 py-3 text-xs ${n.read ? 'opacity-70' : 'bg-navy-50/40 dark:bg-navy-900/20'}`}>
                        <p className="font-semibold text-slate-900 dark:text-white">{n.title}</p>
                        <p className="mt-0.5 text-slate-600 dark:text-slate-400">{n.message}</p>
                      </div>
                    ))}
                  </div>
                </div>
              )}
            </div>

            {/* Profile Menu */}
            <div className="relative">
              <button
                onClick={() => { setProfileOpen(!profileOpen); setNotifOpen(false); }}
                className="flex items-center gap-2.5 pl-1 pr-2 py-1 rounded-lg hover:bg-slate-100 dark:hover:bg-slate-800 transition"
              >
                <div className="w-8 h-8 rounded-full bg-navy-800 dark:bg-tealaccent-700 text-white text-xs font-bold flex items-center justify-center shrink-0">
                  {user?.firstName?.[0]}{user?.lastName?.[0]}
                </div>
                <div className="hidden sm:block text-left leading-tight">
                  <p className="text-xs font-semibold text-slate-900 dark:text-white truncate max-w-[130px]">{user?.fullName}</p>
                  <p className="text-[10px] text-slate-500 dark:text-slate-400">{user?.primaryRole.replace(/_/g, ' ')}</p>
                </div>
              </button>
              {profileOpen && (
                <div className="absolute right-0 mt-2 w-60 ssms-card p-2 shadow-elevated z-50">
                  <div className="px-3 py-2 border-b border-slate-100 dark:border-slate-800 mb-1">
                    <p className="text-xs font-semibold truncate">{user?.fullName}</p>
                    <p className="text-[11px] text-slate-500 truncate">{user?.email}</p>
                    <div className="mt-1.5"><Badge variant="info">{user?.primaryRole.replace(/_/g, ' ')}</Badge></div>
                  </div>
                  <Link to="/app/settings" onClick={() => setProfileOpen(false)} className="flex items-center gap-2 px-3 py-2 text-xs rounded-lg hover:bg-slate-100 dark:hover:bg-slate-800">
                    <Settings className="w-3.5 h-3.5" /> Profile & Preferences
                  </Link>
                  <button onClick={handleLogout} className="w-full flex items-center gap-2 px-3 py-2 text-xs rounded-lg text-red-600 hover:bg-red-50 dark:hover:bg-red-950/40">
                    <LogOut className="w-3.5 h-3.5" /> Sign out
                  </button>
                </div>
              )}
            </div>
          </div>
        </header>

        <main className="flex-1 p-4 sm:p-6 lg:p-8 max-w-[1440px] w-full mx-auto">
          <Outlet />
        </main>
      </div>
    </div>
  );
};
