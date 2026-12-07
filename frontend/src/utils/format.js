export function formatCurrency(amount, currency = 'INR') {
  const parsed = Number(amount ?? 0);
  const num = Number.isFinite(parsed) ? parsed : 0;
  if (currency === 'INR') {
    return `₹${num.toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;
  }
  return `${currency} ${num.toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;
}

export function formatDate(dateStr) {
  if (!dateStr) return '—';
  const d = new Date(dateStr);
  if (Number.isNaN(d.getTime())) return String(dateStr);
  return d.toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' });
}

export function formatDateTime(dtStr) {
  if (!dtStr) return '—';
  const d = new Date(dtStr);
  if (Number.isNaN(d.getTime())) return String(dtStr);
  return d.toLocaleString('en-IN', { day: '2-digit', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit' });
}

export const ROLE_LABELS = {
  ADMIN: 'Administrator',
  RECEPTIONIST: 'Receptionist',
  DOCTOR: 'Doctor',
  NURSE: 'Nurse',
  PHARMACIST: 'Pharmacist',
  LAB_TECH: 'Laboratory Technician',
  PATIENT: 'Patient',
};

export function formatRoleLabel(role) {
  if (!role) return 'Unknown';
  const normalized = String(role).trim().toUpperCase();
  return ROLE_LABELS[normalized] || normalized.replace(/_/g, ' ');
}

export function extractErrorMessage(err, fallback = 'Operation failed') {
  const data = err?.response?.data;
  if (typeof data === 'string' && data.trim()) {
    return data.trim();
  }
  if (Array.isArray(data?.errors) && data.errors.length > 0) {
    return data.errors.join(' | ');
  }
  if (data?.errors && typeof data.errors === 'object') {
    return Object.entries(data.errors)
      .map(([k, v]) => `${k}: ${v}`)
      .join(' | ');
  }
  return data?.message || err?.message || fallback;
}
