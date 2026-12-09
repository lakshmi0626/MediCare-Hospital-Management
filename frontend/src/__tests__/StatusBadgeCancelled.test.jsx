import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import StatusBadge from '../components/StatusBadge';
describe('StatusBadge cancelled state', () => { it('renders the cancelled label accessibly', () => { render(<StatusBadge status="CANCELLED" />); expect(screen.getByRole('status')).toHaveTextContent('CANCELLED'); }); });