import { render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import StatCard from '../components/StatCard';
import ProtectedRoute from '../components/ProtectedRoute';
import * as AuthContext from '../context/AuthContext';

describe('StatCard and ProtectedRoute', () => {
  it('renders StatCard fallback when value is null or undefined', () => {
    render(<StatCard title="Pending Labs" value={undefined} subtitle="Updated now" />);
    expect(screen.getByText('Pending Labs')).toBeInTheDocument();
    expect(screen.getByText('—')).toBeInTheDocument();
  });

  it('shows Access Restricted alert with Return to Dashboard link for unauthorized roles', () => {
    vi.spyOn(AuthContext, 'useAuth').mockReturnValue({
      user: { role: 'PATIENT', fullName: 'Rahul Mehta' },
      loading: false,
    });

    render(
      <MemoryRouter>
        <ProtectedRoute allowedRoles={['ADMIN']}>
          <div>Admin Secret</div>
        </ProtectedRoute>
      </MemoryRouter>
    );

    expect(screen.getByRole('alert')).toBeInTheDocument();
    expect(screen.getByText('Access Restricted')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Return to Dashboard' })).toHaveAttribute('href', '/dashboard');

    vi.restoreAllMocks();
  });
});
