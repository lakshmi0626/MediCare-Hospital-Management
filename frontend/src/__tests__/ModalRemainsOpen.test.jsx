import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import Modal from '../components/Modal';
describe('Modal open state', () => { it('renders dialog content while open', () => { render(<Modal open onClose={() => {}} title="Patient record"><p>Medical history</p></Modal>); expect(screen.getByRole('dialog')).toBeInTheDocument(); expect(screen.getByText('Medical history')).toBeInTheDocument(); }); });