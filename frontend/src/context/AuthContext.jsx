import { createContext, useContext, useEffect, useState } from 'react';
import api from '../services/api';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    try {
      const saved = localStorage.getItem('medicare_user');
      return saved ? JSON.parse(saved) : null;
    } catch {
      localStorage.removeItem('medicare_user');
      return null;
    }
  });
  const [loading, setLoading] = useState(true);
  const [darkMode, setDarkMode] = useState(() => localStorage.getItem('medicare_dark') === 'true');

  useEffect(() => {
    const root = document.documentElement;
    if (darkMode) root.classList.add('dark');
    else root.classList.remove('dark');
    localStorage.setItem('medicare_dark', String(darkMode));
  }, [darkMode]);

  useEffect(() => {
    const token = localStorage.getItem('medicare_token');
    if (!token) {
      setLoading(false);
      return;
    }
    api
      .get('/auth/me')
      .then((res) => {
        setUser(res.data);
        localStorage.setItem('medicare_user', JSON.stringify(res.data));
      })
      .catch(() => {
        localStorage.removeItem('medicare_token');
        localStorage.removeItem('medicare_user');
        setUser(null);
      })
      .finally(() => setLoading(false));
  }, []);

  const login = async (username, password) => {
    const res = await api.post('/auth/login', { username, password });
    localStorage.setItem('medicare_token', res.data.token);
    localStorage.setItem('medicare_user', JSON.stringify(res.data.user));
    setUser(res.data.user);
    return res.data.user;
  };

  const registerPatient = async (payload) => {
    const res = await api.post('/auth/register', payload);
    localStorage.setItem('medicare_token', res.data.token);
    localStorage.setItem('medicare_user', JSON.stringify(res.data.user));
    setUser(res.data.user);
    return res.data.user;
  };

  const logout = () => {
    localStorage.removeItem('medicare_token');
    localStorage.removeItem('medicare_user');
    setUser(null);
  };

  const refreshUser = async () => {
    const res = await api.get('/auth/me');
    setUser(res.data);
    localStorage.setItem('medicare_user', JSON.stringify(res.data));
    return res.data;
  };

  return (
    <AuthContext.Provider
      value={{
        user,
        isAuthenticated: Boolean(user),
        loading,
        darkMode,
        toggleDarkMode: () => setDarkMode((d) => !d),
        login,
        registerPatient,
        logout,
        refreshUser,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return ctx;
}
