import React, { createContext, useCallback, useContext, useEffect, useState } from 'react';
import api from '../api/client';

export interface UserProfile {
  id: number;
  username: string;
  email: string;
  firstName: string;
  lastName: string;
  fullName: string;
  phone?: string;
  avatarUrl?: string;
  status: string;
  roles: string[];
  primaryRole: string;
  permissions: string[];
  institutionId?: number;
  institutionName?: string;
  institutionCode?: string;
  studentId?: number;
  studentCode?: string;
  facultyId?: number;
  facultyCode?: string;
  departmentId?: number;
  parentId?: number;
}

interface AuthContextValue {
  user: UserProfile | null;
  loading: boolean;
  isAuthenticated: boolean;
  login: (identifier: string, password: string) => Promise<UserProfile>;
  register: (payload: Record<string, unknown>) => Promise<{ pendingApproval: boolean; message: string; user?: UserProfile }>;
  logout: () => Promise<void>;
  refreshProfile: () => Promise<void>;
  hasRole: (...roles: string[]) => boolean;
}

const AuthContext = createContext<AuthContextValue | null>(null);

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [user, setUser] = useState<UserProfile | null>(() => {
    const raw = localStorage.getItem('ssms_user');
    try { return raw ? JSON.parse(raw) : null; } catch { return null; }
  });
  const [loading, setLoading] = useState<boolean>(!!localStorage.getItem('ssms_access_token'));

  const refreshProfile = useCallback(async () => {
    const token = localStorage.getItem('ssms_access_token');
    if (!token) {
      setUser(null);
      setLoading(false);
      return;
    }
    try {
      const res = await api.get('/auth/me');
      setUser(res.data.data);
      localStorage.setItem('ssms_user', JSON.stringify(res.data.data));
    } catch {
      localStorage.removeItem('ssms_access_token');
      localStorage.removeItem('ssms_refresh_token');
      localStorage.removeItem('ssms_user');
      setUser(null);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    if (localStorage.getItem('ssms_access_token')) {
      refreshProfile();
    } else {
      setLoading(false);
    }
  }, [refreshProfile]);

  const login = async (identifier: string, password: string): Promise<UserProfile> => {
    const res = await api.post('/auth/login', { identifier, password });
    const { accessToken, refreshToken, user: profile } = res.data.data;
    localStorage.setItem('ssms_access_token', accessToken);
    localStorage.setItem('ssms_refresh_token', refreshToken);
    localStorage.setItem('ssms_user', JSON.stringify(profile));
    setUser(profile);
    return profile;
  };

  const register = async (payload: Record<string, unknown>) => {
    const res = await api.post('/auth/register', payload);
    const { pendingApproval, accessToken, refreshToken, user: profile } = res.data.data;
    if (!pendingApproval && accessToken) {
      localStorage.setItem('ssms_access_token', accessToken);
      localStorage.setItem('ssms_refresh_token', refreshToken);
      localStorage.setItem('ssms_user', JSON.stringify(profile));
      setUser(profile);
    }
    return {
      pendingApproval: !!pendingApproval,
      message: res.data.message || 'Registration successful',
      user: profile,
    };
  };

  const logout = async () => {
    const refreshToken = localStorage.getItem('ssms_refresh_token');
    try {
      await api.post('/auth/logout', refreshToken ? { refreshToken } : {});
    } catch { /* ignore network errors during logout */ }
    localStorage.removeItem('ssms_access_token');
    localStorage.removeItem('ssms_refresh_token');
    localStorage.removeItem('ssms_user');
    setUser(null);
  };

  const hasRole = (...roles: string[]) => {
    if (!user) return false;
    return roles.some((r) => user.roles.includes(r));
  };

  return (
    <AuthContext.Provider value={{ user, loading, isAuthenticated: !!user, login, register, logout, refreshProfile, hasRole }}>
      {children}
    </AuthContext.Provider>
  );
};

export const useAuth = () => {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
};
