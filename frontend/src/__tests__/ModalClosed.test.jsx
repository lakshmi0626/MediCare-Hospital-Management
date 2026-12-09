import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import Modal from '../components/Modal';

describe('Modal closed state', () => {
  it('does not mount dialog content while closed', () => {
    render(<Modal open={false} title="Patient record"><p>Private details</p></Modal>);
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
    expect(screen.queryByText('Private details')).not.toBeInTheDocument();
  });
});