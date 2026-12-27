import React from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { ThemeProvider } from './context/ThemeContext';
import { ToastProvider } from './context/ToastContext';
import { AuthProvider, useAuth } from './context/AuthContext';
import { PublicLayout } from './components/layout/PublicLayout';
import { AppLayout } from './components/layout/AppLayout';
import { HomePage } from './pages/public/HomePage';
import { AboutPage, ContactPage, FeaturesPage, ModulesPage } from './pages/public/StaticPublicPages';
import { ForgotPasswordPage, LoginPage, RegisterPage } from './pages/auth/AuthPages';
import { DashboardPage } from './pages/dashboard/DashboardPage';
import { StudentsPage } from './pages/students/StudentsPage';
import { FacultyPage } from './pages/faculty/FacultyPage';
import { DepartmentsPage } from './pages/academics/DepartmentsPage';
import { AttendancePage } from './pages/attendance/AttendancePage';
import { ExamsPage } from './pages/exams/ExamsPage';
import { TimetablePage } from './pages/timetable/TimetablePage';
import { FeesPage } from './pages/fees/FeesPage';
import { CourseworkPage } from './pages/coursework/CourseworkPage';
import { CommunicationPage } from './pages/communication/CommunicationPage';
import { ReportsPage } from './pages/reports/ReportsPage';
import { InstitutionsPage, UsersAndRolesPage } from './pages/admin/AdminPages';
import { SettingsPage } from './pages/settings/SettingsPage';

const ProtectedRoute: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const { isAuthenticated, loading } = useAuth();
  if (loading) {
    return <div className="min-h-screen flex items-center justify-center text-sm text-slate-500">Loading workspace…</div>;
  }
  return isAuthenticated ? <>{children}</> : <Navigate to="/login" replace />;
};

export const App: React.FC = () => (
  <ThemeProvider>
    <ToastProvider>
      <AuthProvider>
        <BrowserRouter>
          <Routes>
            {/* Public Website */}
            <Route element={<PublicLayout />}>
              <Route path="/" element={<HomePage />} />
              <Route path="/about" element={<AboutPage />} />
              <Route path="/features" element={<FeaturesPage />} />
              <Route path="/modules" element={<ModulesPage />} />
              <Route path="/contact" element={<ContactPage />} />
              <Route path="/login" element={<LoginPage />} />
              <Route path="/register" element={<RegisterPage />} />
              <Route path="/forgot-password" element={<ForgotPasswordPage />} />
            </Route>

            {/* Authenticated Workspace */}
            <Route path="/app" element={<ProtectedRoute><AppLayout /></ProtectedRoute>}>
              <Route index element={<DashboardPage />} />
              <Route path="admin/institutions" element={<InstitutionsPage />} />
              <Route path="admin/users" element={<UsersAndRolesPage />} />
              <Route path="students" element={<StudentsPage />} />
              <Route path="faculty" element={<FacultyPage />} />
              <Route path="departments" element={<DepartmentsPage />} />
              <Route path="attendance" element={<AttendancePage />} />
              <Route path="exams" element={<ExamsPage />} />
              <Route path="timetable" element={<TimetablePage />} />
              <Route path="fees" element={<FeesPage />} />
              <Route path="coursework" element={<CourseworkPage />} />
              <Route path="communication" element={<CommunicationPage />} />
              <Route path="reports" element={<ReportsPage />} />
              <Route path="settings" element={<SettingsPage />} />
            </Route>

            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
        </BrowserRouter>
      </AuthProvider>
    </ToastProvider>
  </ThemeProvider>
);

export default App;
