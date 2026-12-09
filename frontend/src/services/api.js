import axios from 'axios';

const API_BASE_URL = import.meta.env.VITE_API_URL || '/api';

const api = axios.create({
  baseURL: API_BASE_URL,
  timeout: 30000,
  headers: {
    'Content-Type': 'application/json',
  },
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('medicare_token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401 && !error.config?.url?.includes('/auth/login')) {
      localStorage.removeItem('medicare_token');
      localStorage.removeItem('medicare_user');
      if (window.location.pathname !== '/login') {
        window.location.href = '/login';
      }
    }
    return Promise.reject(error);
  }
);

export function sanitizeDownloadFilename(disposition, fallbackFilename) {
  if (!disposition) return fallbackFilename;

  const extendedMatch = disposition.match(/filename\*\s*=\s*(?:UTF-8'')?([^;]+)/i);
  const regularMatch = disposition.match(/filename\s*=\s*"([^"]*)"|filename\s*=\s*([^;\s]+)/i);
  let candidate = extendedMatch?.[1]?.trim();

  if (candidate) {
    candidate = candidate.replace(/^["']|["']$/g, '');
    try {
      candidate = decodeURIComponent(candidate);
    } catch {
      candidate = null;
    }
  }

  candidate ||= regularMatch?.[1] ?? regularMatch?.[2];
  if (!candidate) return fallbackFilename;

  const cleaned = candidate
    .replace(/[\\/]/g, '/')
    .split('/')
    .pop()
    ?.replace(/[\\u0000-\\u001F\\u007F]/g, '')
    .trim();

  return cleaned && cleaned !== '.' && cleaned !== '..' ? cleaned : fallbackFilename;
}

export async function downloadProtectedFile(url, fallbackFilename) {
  const response = await api.get(url, { responseType: 'blob' });
  const disposition = response.headers['content-disposition'];
  const filename = sanitizeDownloadFilename(disposition, fallbackFilename);
  const blobUrl = window.URL.createObjectURL(new Blob([response.data]));
  const link = document.createElement('a');
  link.href = blobUrl;
  link.setAttribute('download', filename);
  document.body.appendChild(link);
  link.click();
  link.remove();
  window.URL.revokeObjectURL(blobUrl);
}

export default api;
