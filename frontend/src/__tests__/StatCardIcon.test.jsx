import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import StatCard from '../components/StatCard';

function TestIcon() { return <svg data-testid="stat-icon" />; }

describe('StatCard icon rendering', () => {
  it('renders the supplied icon as decorative content', () => {
    render(<StatCard title="Appointments" value={12} icon={TestIcon} />);
    expect(screen.getByTestId('stat-icon')).toBeInTheDocument();
    expect(screen.getByTestId('stat-icon').parentElement).toHaveAttribute('aria-hidden', 'true');
  });
});