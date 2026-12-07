import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { describe, expect, it, vi } from 'vitest';
import ReportsPage from '../pages/ReportsPage';
import api from '../services/api';

vi.mock('recharts', () => ({
  ResponsiveContainer: ({ children }) => <div>{children}</div>,
  BarChart: ({ children }) => <div>{children}</div>,
  Bar: () => null,
  CartesianGrid: () => null,
  XAxis: () => null,
  YAxis: () => null,
  Tooltip: () => null,
}));

describe('ReportsPage', () => {
  it('shows error banner on API failure and validates inverted date ranges', async () => {
    const getSpy = vi.spyOn(api, 'get').mockRejectedValueOnce({
      response: { data: { message: 'Analytics unavailable' } },
    });

    render(<ReportsPage />);

    expect(await screen.findByRole('alert')).toHaveTextContent('Analytics unavailable');

    fireEvent.change(screen.getByLabelText('Start date'), { target: { value: '2026-12-20' } });
    fireEvent.change(screen.getByLabelText('End date'), { target: { value: '2026-12-01' } });
    fireEvent.click(screen.getByRole('button', { name: 'Apply Dates' }));

    await waitFor(() => {
      expect(screen.getByRole('alert')).toHaveTextContent('Start date cannot be after end date.');
    });

    getSpy.mockRestore();
  });
});
