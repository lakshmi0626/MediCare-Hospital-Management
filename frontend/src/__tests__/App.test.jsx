import { render, screen, fireEvent } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { describe, expect, it } from 'vitest';
import { AuthProvider } from '../context/AuthContext';
import LoginPage from '../pages/LoginPage';
import StatCard from '../components/StatCard';
import StatusBadge from '../components/StatusBadge';
import ProtectedRoute from '../components/ProtectedRoute';

describe('MediCare Frontend Components', () => {
  it('renders LoginPage with Sign In, Patient Sign Up, and quick-fill role buttons', () => {
    render(
      <AuthProvider>
        <MemoryRouter>
          <LoginPage />
        </MemoryRouter>
      </AuthProvider>
    );

    expect(screen.getByText('MediCare')).toBeInTheDocument();
    expect(screen.getByPlaceholderText('Enter username or email')).toBeInTheDocument();

    fireEvent.click(screen.getByText('Admin'));
    expect(screen.getByPlaceholderText('Enter username or email').value).toBe('admin');

    fireEvent.click(screen.getByText('Patient Sign Up'));
    expect(screen.getByText('Register Patient Portal Account')).toBeInTheDocument();
  });

  it('renders StatCard and StatusBadge accurately', () => {
    render(
      <div>
        <StatCard title="Total Patients" value={128} subtitle="Active records" />
        <StatusBadge status="PARTIALLY_PAID" />
      </div>
    );

    expect(screen.getByText('Total Patients')).toBeInTheDocument();
    expect(screen.getByText('128')).toBeInTheDocument();
    expect(screen.getByText('PARTIALLY PAID')).toBeInTheDocument();
  });

  it('redirects unauthenticated users in ProtectedRoute', async () => {
    localStorage.clear();
    render(
      <AuthProvider>
        <MemoryRouter initialEntries={['/dashboard']}>
          <Routes>
            <Route path="/login" element={<div>Redirected To Login</div>} />
            <Route
              path="/dashboard"
              element={
                <ProtectedRoute>
                  <div>Protected Secret</div>
                </ProtectedRoute>
              }
            />
          </Routes>
        </MemoryRouter>
      </AuthProvider>
    );

    expect(await screen.findByText('Redirected To Login')).toBeInTheDocument();
    expect(screen.queryByText('Protected Secret')).not.toBeInTheDocument();
  });
});
