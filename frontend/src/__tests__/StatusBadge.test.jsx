import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import StatusBadge from '../components/StatusBadge';

describe('StatusBadge', () => {
  it('normalizes whitespace/case and renders accessible status role', () => {
    render(<StatusBadge status="  sample_collected  " />);
    const badge = screen.getByRole('status');
    expect(badge).toHaveTextContent('SAMPLE COLLECTED');
  });

  it('renders UNKNOWN fallback when status is empty', () => {
    render(<StatusBadge status="" />);
    expect(screen.getByRole('status')).toHaveTextContent('UNKNOWN');
  });
});
