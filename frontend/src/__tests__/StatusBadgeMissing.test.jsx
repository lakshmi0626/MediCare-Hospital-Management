import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import StatusBadge from '../components/StatusBadge';
describe('StatusBadge missing value', () => { it('uses UNKNOWN when status is omitted', () => { render(<StatusBadge />); expect(screen.getByRole('status')).toHaveTextContent('UNKNOWN'); }); });