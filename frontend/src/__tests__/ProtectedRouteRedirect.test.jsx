import { render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes, useLocation } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import ProtectedRoute from '../components/ProtectedRoute';
import * as AuthContext from '../context/AuthContext';

function Login() { const location = useLocation(); return <p>Login from {location.state?.from?.pathname}</p>; }

describe('ProtectedRoute unauthenticated redirect', () => {
  it('redirects to login and preserves the requested location', () => {
    vi.spyOn(AuthContext, 'useAuth').mockReturnValue({ user: null, loading: false });
    render(<MemoryRouter initialEntries={['/patients']}><Routes><Route path="/patients" element={<ProtectedRoute><p>Private</p></ProtectedRoute>} /><Route path="/login" element={<Login />} /></Routes></MemoryRouter>);
    expect(screen.getByText('Login from /patients')).toBeInTheDocument();
    vi.restoreAllMocks();
  });
});