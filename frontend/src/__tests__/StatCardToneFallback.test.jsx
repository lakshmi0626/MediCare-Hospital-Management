import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import StatCard from '../components/StatCard';
describe('StatCard tone fallback', () => { it('uses the default tone class for an unsupported tone', () => { const { container } = render(<StatCard title="Patients" value={4} icon={() => <svg data-testid="icon" />} tone="unknown" />); expect(screen.getByTestId('icon').parentElement.className).toContain('bg-emerald-50'); expect(container).toBeInTheDocument(); }); });