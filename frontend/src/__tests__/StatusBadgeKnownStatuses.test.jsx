import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import StatusBadge from '../components/StatusBadge';

describe('StatusBadge known statuses', () => {
  it.each([['IN_CONSULTATION','IN CONSULTATION'],['PARTIALLY_PAID','PARTIALLY PAID'],['NO_SHOW','NO SHOW']])('formats %s for display', (status, label) => {
    render(<StatusBadge status={status} />);
    expect(screen.getByRole('status')).toHaveTextContent(label);
  });
});