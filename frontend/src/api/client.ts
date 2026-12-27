import axios, { AxiosError } from 'axios';

export const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || '/api/v1';

const api = axios.create({
  baseURL: API_BASE_URL,
  headers: { 'Content-Type': 'application/json' },
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('ssms_access_token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

let isRefreshing = false;
let pendingQueue: Array<(token: string | null) => void> = [];

const flushQueue = (token: string | null) => {
  pendingQueue.forEach((cb) => cb(token));
  pendingQueue = [];
};

api.interceptors.response.use(
  (res) => res,
  async (error: AxiosError<{ message?: string }>) => {
    const original = error.config as any;
    if (error.response?.status === 401 && !original?._retry && !original?.url?.includes('/auth/login') && !original?.url?.includes('/auth/refresh')) {
      const refreshToken = localStorage.getItem('ssms_refresh_token');
      if (!refreshToken) {
        localStorage.removeItem('ssms_access_token');
        localStorage.removeItem('ssms_user');
        if (window.location.pathname.startsWith('/app')) {
          window.location.href = '/login';
        }
        return Promise.reject(error);
      }
      if (isRefreshing) {
        return new Promise((resolve, reject) => {
          pendingQueue.push((newToken) => {
            if (!newToken) return reject(error);
            original.headers.Authorization = `Bearer ${newToken}`;
            resolve(api(original));
          });
        });
      }
      original._retry = true;
      isRefreshing = true;
      try {
        const resp = await axios.post(`${API_BASE_URL}/auth/refresh`, { refreshToken });
        const { accessToken, refreshToken: newRefresh } = resp.data.data;
        localStorage.setItem('ssms_access_token', accessToken);
        localStorage.setItem('ssms_refresh_token', newRefresh);
        flushQueue(accessToken);
        original.headers.Authorization = `Bearer ${accessToken}`;
        return api(original);
      } catch (e) {
        flushQueue(null);
        localStorage.removeItem('ssms_access_token');
        localStorage.removeItem('ssms_refresh_token');
        localStorage.removeItem('ssms_user');
        if (window.location.pathname.startsWith('/app')) {
          window.location.href = '/login';
        }
        return Promise.reject(e);
      } finally {
        isRefreshing = false;
      }
    }
    return Promise.reject(error);
  }
);

export function extractErrorMessage(err: unknown, fallback = 'Something went wrong. Please try again.'): string {
  if (axios.isAxiosError(err)) {
    const status = err.response?.status;
    const data = err.response?.data as any;
    if (!err.response || status === 502 || status === 503 || status === 504) {
      const isRemote = /^https?:\/\//i.test(API_BASE_URL) && !/localhost|127\.0\.0\.1/i.test(API_BASE_URL);
      return isRemote
        ? 'Cannot reach the backend server right now. If using a free host (like Render), it may be waking up — please wait 30–60 seconds and try again.'
        : 'Cannot reach the backend server (port 8080). Make sure Spring Boot is running and connected to your database.';
    }
    if (data?.data && typeof data.data === 'object' && !Array.isArray(data.data)) {
      const first = Object.values(data.data)[0];
      if (typeof first === 'string') return `${data.message || 'Validation error'}: ${first}`;
    }
    if (data?.message) return data.message;
    if (status === 405) {
      return 'Backend API is not configured for this site (HTTP 405). Set VITE_API_BASE_URL in Vercel Environment Variables to your deployed Spring Boot backend URL (ending in /api/v1) and redeploy.';
    }
    if (status === 401) return 'Invalid email/username or password.';
    if (status === 403) return 'Access denied. You do not have permission for this action.';
    if (status && status >= 500) return 'Server error occurred. Check the backend terminal for details.';
  }
  return fallback;
}

export async function downloadBlob(url: string, filename: string) {
  const resp = await api.get(url, { responseType: 'blob' });
  const blobUrl = window.URL.createObjectURL(new Blob([resp.data]));
  const link = document.createElement('a');
  link.href = blobUrl;
  link.setAttribute('download', filename);
  document.body.appendChild(link);
  link.click();
  link.remove();
  window.URL.revokeObjectURL(blobUrl);
}

export default api;
