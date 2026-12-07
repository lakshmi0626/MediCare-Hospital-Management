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
  let filename = fallbackFilename;
  if (disposition && disposition.includes('filename=')) {
    const match = disposition.match(/filename="?([^";\r\n]+)"?/i);
    if (match?.[1]) {
      const cleaned = match[1].split(/[\\/]/).pop()?.trim();
      if (cleaned && cleaned !== '.' && cleaned !== '..') {
        filename = cleaned;
      }
    }
  }
  return filename;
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
