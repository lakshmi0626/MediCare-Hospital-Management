import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import Modal from '../components/Modal';
describe('Modal title association', () => { it('exposes the visible title as the dialog accessible name', () => { render(<Modal open onClose={() => {}} title="Appointment details">Body</Modal>); expect(screen.getByRole('dialog', { name: 'Appointment details' })).toBeInTheDocument(); }); });