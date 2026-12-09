import { render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import ProtectedRoute from '../components/ProtectedRoute';
import * as AuthContext from '../context/AuthContext';
describe('ProtectedRoute authorized access', () => { it('renders children when the signed-in role is allowed', () => { vi.spyOn(AuthContext, 'useAuth').mockReturnValue({ user: { role: 'DOCTOR' }, loading: false }); render(<MemoryRouter><ProtectedRoute allowedRoles={['DOCTOR']}><p>Doctor workspace</p></ProtectedRoute></MemoryRouter>); expect(screen.getByText('Doctor workspace')).toBeInTheDocument(); vi.restoreAllMocks(); }); });