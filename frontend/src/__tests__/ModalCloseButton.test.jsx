import { render, screen, fireEvent } from '@testing-library/react';
import { describe, expect, it, vi } from 'vitest';
import Modal from '../components/Modal';

describe('Modal close button', () => {
  it('calls the close handler from its labelled close button', () => {
    const onClose = vi.fn();
    render(<Modal open onClose={onClose} title="Edit patient">Content</Modal>);
    fireEvent.click(screen.getByRole('button', { name: 'Close modal' }));
    expect(onClose).toHaveBeenCalledTimes(1);
  });
});