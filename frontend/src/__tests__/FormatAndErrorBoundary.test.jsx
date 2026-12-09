import { render, screen, fireEvent } from '@testing-library/react';
import { describe, expect, it, vi } from 'vitest';
import ErrorBoundary from '../components/ErrorBoundary';
import Modal from '../components/Modal';
import { extractErrorMessage, formatCurrency, formatDate, formatDateTime, formatRoleLabel } from '../utils/format';
import { sanitizeDownloadFilename } from '../services/api';

function BrokenComponent({ shouldThrow }) {
  if (shouldThrow) {
    throw new Error('Simulated crash');
  }
  return <div>Recovered Content</div>;
}

describe('Frontend Resilience, Modal Accessibility & Utilities', () => {
  it('renders ErrorBoundary fallback on child crash and recovers on reset', () => {
    const spy = vi.spyOn(console, 'error').mockImplementation(() => {});
    const onReset = vi.fn();

    const { rerender } = render(
      <ErrorBoundary onReset={onReset}>
        <BrokenComponent shouldThrow />
      </ErrorBoundary>
    );

    expect(screen.getByRole('alert')).toBeInTheDocument();
    expect(screen.getByText('Something went wrong')).toBeInTheDocument();
    expect(screen.getByText('An unexpected error occurred while displaying this page. Please try again.')).toBeInTheDocument();
    expect(screen.queryByText('Simulated crash')).not.toBeInTheDocument();

    rerender(
      <ErrorBoundary onReset={onReset}>
        <BrokenComponent shouldThrow={false} />
      </ErrorBoundary>
    );
    fireEvent.click(screen.getByRole('button', { name: 'Try Again' }));
    expect(onReset).toHaveBeenCalledTimes(1);
    expect(screen.getByText('Recovered Content')).toBeInTheDocument();

    spy.mockRestore();
  });

  it('supports Escape key dismissal and ARIA dialog attributes in Modal', () => {
    const onClose = vi.fn();
    render(
      <Modal open onClose={onClose} title="Patient Details">
        <p>Dialog Body</p>
      </Modal>
    );

    const dialog = screen.getByRole('dialog');
    expect(dialog).toHaveAttribute('aria-modal', 'true');
    expect(screen.getByText('Patient Details')).toBeInTheDocument();

    fireEvent.keyDown(window, { key: 'Escape' });
    expect(onClose).toHaveBeenCalledTimes(1);
  });

  it('handles formatting edge cases and download filename sanitization', () => {
    expect(formatCurrency('not-a-number')).toBe('₹0.00');
    expect(formatCurrency(1500, 'USD')).toBe('USD 1,500.00');

    expect(formatRoleLabel('lab_tech')).toBe('Laboratory Technician');
    expect(formatRoleLabel('custom_role')).toBe('CUSTOM ROLE');

    expect(extractErrorMessage({ response: { data: { errors: { email: 'invalid' } } } })).toBe('email: invalid');
    expect(extractErrorMessage({ response: { data: { errors: ['err1', 'err2'] } } })).toBe('err1 | err2');
    expect(extractErrorMessage({ response: { data: 'Plain text error' } })).toBe('Plain text error');

    expect(sanitizeDownloadFilename('attachment; filename="../../evil/report.pdf"', 'fallback.pdf')).toBe('report.pdf');
    expect(sanitizeDownloadFilename('', 'fallback.pdf')).toBe('fallback.pdf');
  });
  it('formats valid dates and safely handles missing or invalid date values', () => {
    expect(formatDate(null)).toBe('—');
    expect(formatDate('not-a-date')).toBe('not-a-date');
    expect(formatDateTime('')).toBe('—');
    expect(formatDateTime('not-a-date')).toBe('not-a-date');
    expect(formatDate('2026-12-09')).toMatch(/09/);
    expect(formatDateTime('2026-12-09T10:30:00')).toMatch(/09/);
  });

});
