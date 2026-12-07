import { render, screen, fireEvent } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import Layout from '../components/Layout';
import * as AuthContext from '../context/AuthContext';
import api from '../services/api';

describe('Layout accessibility', () => {
  it('closes notification popover on Escape and exposes ARIA attributes', async () => {
    vi.spyOn(AuthContext, 'useAuth').mockReturnValue({
      user: { role: 'ADMIN', fullName: 'System Admin' },
      logout: vi.fn(),
      darkMode: false,
      toggleDarkMode: vi.fn(),
    });
    vi.spyOn(api, 'get').mockResolvedValue({ data: { items: [], unreadCount: 0 } });

    render(
      <MemoryRouter initialEntries={['/dashboard']}>
        <Layout />
      </MemoryRouter>
    );

    expect(screen.getByRole('navigation', { name: 'Primary navigation' })).toBeInTheDocument();
    const bell = screen.getByRole('button', { name: 'Notifications' });
    expect(bell).toHaveAttribute('aria-expanded', 'false');

    fireEvent.click(bell);
    expect(bell).toHaveAttribute('aria-expanded', 'true');
    expect(screen.getByText('No notifications')).toBeInTheDocument();

    fireEvent.keyDown(window, { key: 'Escape' });
    expect(bell).toHaveAttribute('aria-expanded', 'false');

    vi.restoreAllMocks();
  });
});
