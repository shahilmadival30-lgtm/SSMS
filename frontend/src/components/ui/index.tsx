import React from 'react';
import { Loader2, Search, ChevronLeft, ChevronRight, Inbox, AlertTriangle } from 'lucide-react';

// Brand Logo
export const BrandLogo: React.FC<{ size?: number; compact?: boolean; light?: boolean }> = ({ size = 34, compact = false, light = false }) => (
  <div className="flex items-center gap-2.5 select-none">
    <svg width={size} height={size} viewBox="0 0 40 40" fill="none" className="shrink-0">
      <rect width="40" height="40" rx="10" fill={light ? '#FFFFFF' : '#1E3A5F'} />
      <path d="M20 9L7 15.5L20 22L33 15.5L20 9Z" fill={light ? '#1E3A5F' : '#FFFFFF'} />
      <path d="M12 19.5V25.5C12 27.985 15.582 30 20 30C24.418 30 28 27.985 28 25.5V19.5L20 23.5L12 19.5Z" fill={light ? '#0F766E' : '#5EEAD4'} />
      <path d="M31.5 16.5V24.5" stroke={light ? '#0F766E' : '#5EEAD4'} strokeWidth="2" strokeLinecap="round" />
    </svg>
    {!compact && (
      <div className="leading-tight">
        <div className={`font-bold tracking-tight text-sm ${light ? 'text-white' : 'text-slate-900 dark:text-white'}`}>
          EduTrack
        </div>
        <div className={`text-[10px] font-medium tracking-wide uppercase ${light ? 'text-slate-300' : 'text-slate-500 dark:text-slate-400'}`}>
          Student Management System
        </div>
      </div>
    )}
  </div>
);

// Button
export interface ButtonProps extends React.ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: 'primary' | 'secondary' | 'outline' | 'danger' | 'ghost' | 'teal';
  size?: 'sm' | 'md' | 'lg';
  loading?: boolean;
  icon?: React.ReactNode;
}
export const Button: React.FC<ButtonProps> = ({
  variant = 'primary', size = 'md', loading = false, icon, children, className = '', disabled, ...rest
}) => {
  const sizes = {
    sm: 'px-3 py-1.5 text-xs gap-1.5 rounded-lg',
    md: 'px-4 py-2 text-sm gap-2 rounded-lg',
    lg: 'px-5 py-2.5 text-sm gap-2 rounded-xl',
  };
  const variants = {
    primary: 'bg-navy-800 text-white hover:bg-navy-900 dark:bg-navy-600 dark:hover:bg-navy-500 border border-transparent shadow-sm',
    teal: 'bg-tealaccent-700 text-white hover:bg-tealaccent-800 border border-transparent shadow-sm',
    secondary: 'bg-slate-100 text-slate-800 hover:bg-slate-200 dark:bg-slate-800 dark:text-slate-100 dark:hover:bg-slate-700 border border-slate-200 dark:border-slate-700',
    outline: 'bg-transparent text-slate-700 hover:bg-slate-100 dark:text-slate-200 dark:hover:bg-slate-800 border border-slate-300 dark:border-slate-700',
    danger: 'bg-red-600 text-white hover:bg-red-700 border border-transparent',
    ghost: 'bg-transparent text-slate-600 hover:bg-slate-100 dark:text-slate-300 dark:hover:bg-slate-800 border border-transparent',
  };
  return (
    <button
      disabled={disabled || loading}
      className={`inline-flex items-center justify-center font-medium transition active:scale-[0.99] disabled:opacity-50 disabled:cursor-not-allowed whitespace-nowrap ${sizes[size]} ${variants[variant]} ${className}`}
      {...rest}
    >
      {loading ? <Loader2 className="w-4 h-4 animate-spin" /> : icon}
      {children}
    </button>
  );
};

// Card
export const Card: React.FC<{ children: React.ReactNode; className?: string; padding?: boolean }> = ({
  children, className = '', padding = true,
}) => (
  <div className={`ssms-card ${padding ? 'p-5' : ''} ${className}`}>{children}</div>
);

// Stat KPI Card
export const StatCard: React.FC<{
  label: string; value: string | number; hint?: string; icon: React.ReactNode; tone?: 'navy' | 'teal' | 'amber' | 'rose' | 'emerald';
}> = ({ label, value, hint, icon, tone = 'navy' }) => {
  const tones = {
    navy: 'bg-navy-50 text-navy-800 dark:bg-navy-900/60 dark:text-navy-200',
    teal: 'bg-tealaccent-50 text-tealaccent-700 dark:bg-tealaccent-800/30 dark:text-tealaccent-100',
    emerald: 'bg-emerald-50 text-emerald-700 dark:bg-emerald-950/60 dark:text-emerald-300',
    amber: 'bg-amber-50 text-amber-700 dark:bg-amber-950/60 dark:text-amber-300',
    rose: 'bg-red-50 text-red-700 dark:bg-red-950/60 dark:text-red-300',
  };
  return (
    <Card className="hover:border-slate-300 dark:hover:border-slate-700 transition">
      <div className="flex items-start justify-between gap-3">
        <div>
          <p className="text-xs font-semibold uppercase tracking-wide text-slate-500 dark:text-slate-400">{label}</p>
          <p className="mt-2 text-2xl font-bold tracking-tight text-slate-900 dark:text-white tabular-nums">{value}</p>
          {hint && <p className="mt-1 text-xs text-slate-500 dark:text-slate-400">{hint}</p>}
        </div>
        <div className={`p-2.5 rounded-xl shrink-0 ${tones[tone]}`}>{icon}</div>
      </div>
    </Card>
  );
};

// Badge
export const Badge: React.FC<{
  children: React.ReactNode; variant?: 'success' | 'warning' | 'danger' | 'info' | 'neutral';
}> = ({ children, variant = 'neutral' }) => {
  const styles = {
    success: 'bg-emerald-50 text-emerald-700 border-emerald-200 dark:bg-emerald-950/50 dark:text-emerald-300 dark:border-emerald-900',
    warning: 'bg-amber-50 text-amber-700 border-amber-200 dark:bg-amber-950/50 dark:text-amber-300',
    danger: 'bg-red-50 text-red-700 border-red-200 dark:bg-red-950/50 dark:text-red-300',
    info: 'bg-navy-50 text-navy-700 border-navy-200 dark:bg-navy-900/50 dark:text-navy-200 dark:border-navy-800',
    neutral: 'bg-slate-100 text-slate-700 border-slate-200 dark:bg-slate-800 dark:text-slate-300 dark:border-slate-700',
  };
  return (
    <span className={`inline-flex items-center px-2.5 py-0.5 rounded-full text-[11px] font-semibold border whitespace-nowrap ${styles[variant]}`}>
      {children}
    </span>
  );
};

export function statusBadgeVariant(status?: string): 'success' | 'warning' | 'danger' | 'info' | 'neutral' {
  const s = (status || '').toUpperCase();
  if (['ACTIVE', 'PRESENT', 'PAID', 'PASS', 'PUBLISHED', 'VERIFIED', 'GRADED', 'COMPLETED'].includes(s)) return 'success';
  if (['PARTIAL', 'PENDING', 'LEAVE', 'LATE', 'SCHEDULED', 'SUBMITTED', 'ONGOING', 'HIGH'].includes(s)) return 'warning';
  if (['ABSENT', 'FAIL', 'SUSPENDED', 'OVERDUE', 'URGENT', 'FAILED', 'DROPPED'].includes(s)) return 'danger';
  if (['DRAFT', 'INFO', 'ENROLLED', 'NORMAL'].includes(s)) return 'info';
  return 'neutral';
}

// Page Header
export const PageHeader: React.FC<{
  title: string; description?: string; actions?: React.ReactNode;
}> = ({ title, description, actions }) => (
  <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4 mb-6">
    <div>
      <h1 className="text-xl sm:text-2xl font-bold tracking-tight text-slate-900 dark:text-white">{title}</h1>
      {description && <p className="mt-1 text-sm text-slate-500 dark:text-slate-400">{description}</p>}
    </div>
    {actions && <div className="flex flex-wrap items-center gap-2">{actions}</div>}
  </div>
);

// SearchInput
export const SearchInput: React.FC<{
  value: string; onChange: (val: string) => void; placeholder?: string; className?: string;
}> = ({ value, onChange, placeholder = 'Search records…', className = '' }) => (
  <div className={`relative ${className}`}>
    <Search className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
    <input
      type="search"
      value={value}
      onChange={(e) => onChange(e.target.value)}
      placeholder={placeholder}
      className="ssms-input !pl-9"
    />
  </div>
);

// Modal Dialog
export const Modal: React.FC<{
  open: boolean; onClose: () => void; title: string; subtitle?: string; size?: 'md' | 'lg' | 'xl'; children: React.ReactNode;
}> = ({ open, onClose, title, subtitle, size = 'lg', children }) => {
  if (!open) return null;
  const maxW = size === 'md' ? 'max-w-md' : size === 'xl' ? 'max-w-4xl' : 'max-w-2xl';
  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-950/55 backdrop-blur-[2px]" role="dialog" aria-modal="true">
      <div className={`w-full ${maxW} max-h-[90vh] flex flex-col bg-white dark:bg-slate-900 rounded-2xl border border-slate-200 dark:border-slate-800 shadow-elevated`}>
        <div className="flex items-start justify-between px-6 py-4 border-b border-slate-200 dark:border-slate-800">
          <div>
            <h2 className="text-lg font-semibold text-slate-900 dark:text-white">{title}</h2>
            {subtitle && <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">{subtitle}</p>}
          </div>
          <button onClick={onClose} className="text-slate-400 hover:text-slate-700 dark:hover:text-slate-200 text-xl leading-none px-1" aria-label="Close modal">
            ×
          </button>
        </div>
        <div className="p-6 overflow-y-auto flex-1">{children}</div>
      </div>
    </div>
  );
};

// ConfirmDialog
export const ConfirmDialog: React.FC<{
  open: boolean; title: string; message: string; confirmLabel?: string; onConfirm: () => void; onCancel: () => void; loading?: boolean;
}> = ({ open, title, message, confirmLabel = 'Confirm', onConfirm, onCancel, loading }) => (
  <Modal open={open} onClose={onCancel} title={title} size="md">
    <p className="text-sm text-slate-600 dark:text-slate-300 mb-6">{message}</p>
    <div className="flex justify-end gap-2">
      <Button variant="outline" onClick={onCancel}>Cancel</Button>
      <Button variant="danger" loading={loading} onClick={onConfirm}>{confirmLabel}</Button>
    </div>
  </Modal>
);

// Tabs
export const Tabs: React.FC<{
  tabs: Array<{ id: string; label: string; count?: number }>; active: string; onChange: (id: string) => void;
}> = ({ tabs, active, onChange }) => (
  <div className="flex flex-wrap gap-1 border-b border-slate-200 dark:border-slate-800 mb-5">
    {tabs.map((t) => (
      <button
        key={t.id}
        onClick={() => onChange(t.id)}
        className={`px-4 py-2.5 text-sm font-medium border-b-2 transition -mb-px flex items-center gap-2 ${
          active === t.id
            ? 'border-navy-800 text-navy-800 dark:border-tealaccent-500 dark:text-tealaccent-100'
            : 'border-transparent text-slate-500 hover:text-slate-800 dark:text-slate-400 dark:hover:text-slate-200'
        }`}
      >
        {t.label}
        {t.count !== undefined && (
          <span className="text-[11px] px-1.5 py-0.5 rounded-full bg-slate-100 dark:bg-slate-800 text-slate-600 dark:text-slate-300 tabular-nums">
            {t.count}
          </span>
        )}
      </button>
    ))}
  </div>
);

// Skeleton
export const SkeletonRows: React.FC<{ rows?: number }> = ({ rows = 5 }) => (
  <div className="space-y-3 animate-pulse">
    {Array.from({ length: rows }).map((_, i) => (
      <div key={i} className="h-11 bg-slate-100 dark:bg-slate-800 rounded-lg" />
    ))}
  </div>
);

// EmptyState
export const EmptyState: React.FC<{ title: string; description?: string; action?: React.ReactNode }> = ({
  title, description, action,
}) => (
  <div className="py-12 px-4 text-center flex flex-col items-center">
    <div className="w-12 h-12 rounded-2xl bg-slate-100 dark:bg-slate-800 flex items-center justify-center text-slate-400 mb-3">
      <Inbox className="w-6 h-6" />
    </div>
    <h3 className="text-sm font-semibold text-slate-900 dark:text-white">{title}</h3>
    {description && <p className="mt-1 text-xs text-slate-500 dark:text-slate-400 max-w-sm">{description}</p>}
    {action && <div className="mt-4">{action}</div>}
  </div>
);

// ErrorState
export const ErrorState: React.FC<{ message: string; onRetry?: () => void }> = ({ message, onRetry }) => (
  <div className="py-10 px-4 text-center flex flex-col items-center">
    <div className="w-11 h-11 rounded-2xl bg-red-50 dark:bg-red-950/60 flex items-center justify-center text-red-600 mb-3">
      <AlertTriangle className="w-5 h-5" />
    </div>
    <p className="text-sm font-medium text-slate-900 dark:text-white">{message}</p>
    {onRetry && <Button variant="outline" size="sm" onClick={onRetry} className="mt-3">Retry</Button>}
  </div>
);

// Pagination
export const Pagination: React.FC<{
  page: number; totalPages: number; totalElements: number; onChange: (page: number) => void;
}> = ({ page, totalPages, totalElements, onChange }) => {
  if (totalPages <= 1) return null;
  return (
    <div className="flex items-center justify-between px-4 py-3 border-t border-slate-200 dark:border-slate-800 text-xs text-slate-500 dark:text-slate-400">
      <span className="tabular-nums">Page {page + 1} of {totalPages} · {totalElements} records</span>
      <div className="flex items-center gap-1.5">
        <Button size="sm" variant="outline" disabled={page <= 0} onClick={() => onChange(page - 1)} icon={<ChevronLeft className="w-3.5 h-3.5" />}>Prev</Button>
        <Button size="sm" variant="outline" disabled={page + 1 >= totalPages} onClick={() => onChange(page + 1)}>
          Next <ChevronRight className="w-3.5 h-3.5" />
        </Button>
      </div>
    </div>
  );
};
