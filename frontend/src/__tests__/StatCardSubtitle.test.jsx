import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import StatCard from '../components/StatCard';

describe('StatCard optional subtitle', () => {
  it('shows a supplied subtitle', () => {
    render(<StatCard title="Patients" value={8} subtitle="Updated today" />);
    expect(screen.getByText('Updated today')).toBeInTheDocument();
  });
  it('does not render an empty subtitle element', () => {
    const { container } = render(<StatCard title="Patients" value={8} subtitle="" />);
    expect(container.querySelectorAll('p')).toHaveLength(2);
  });
});