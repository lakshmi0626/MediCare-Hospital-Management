import { render, screen } from '@testing-library/react';
import { describe, expect, it, vi } from 'vitest';
import { AuthProvider, useAuth } from '../context/AuthContext';

function OutsideConsumer() {
  useAuth();
  return null;
}

function InsideConsumer() {
  const { isAuthenticated, user } = useAuth();
  return <div>{isAuthenticated ? user.username : 'anonymous'}</div>;
}

describe('AuthContext', () => {
  it('cleans up corrupt localStorage JSON on startup', () => {
    localStorage.clear();
    localStorage.setItem('medicare_user', '{corrupt-json');

    render(
      <AuthProvider>
        <InsideConsumer />
      </AuthProvider>
    );

    expect(screen.getByText('anonymous')).toBeInTheDocument();
    expect(localStorage.getItem('medicare_user')).toBeNull();
  });

  it('throws clear error when useAuth is used outside AuthProvider', () => {
    const spy = vi.spyOn(console, 'error').mockImplementation(() => {});
    expect(() => render(<OutsideConsumer />)).toThrow('useAuth must be used within an AuthProvider');
    spy.mockRestore();
  });
});
