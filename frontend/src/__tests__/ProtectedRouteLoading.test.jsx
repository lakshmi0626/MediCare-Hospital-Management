import { render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import ProtectedRoute from '../components/ProtectedRoute';
import * as AuthContext from '../context/AuthContext';

describe('ProtectedRoute loading state', () => {
  it('shows an accessible loading status before checking access', () => {
    vi.spyOn(AuthContext, 'useAuth').mockReturnValue({ user: null, loading: true });
    render(<MemoryRouter><ProtectedRoute><div>Private content</div></ProtectedRoute></MemoryRouter>);
    expect(screen.getByRole('status')).toHaveTextContent('Loading MediCare workspace');
    expect(screen.queryByText('Private content')).not.toBeInTheDocument();
    vi.restoreAllMocks();
  });
});