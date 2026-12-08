import { useEffect, useState } from 'react';
import { Download, FileSpreadsheet } from 'lucide-react';
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import api, { downloadProtectedFile } from '../services/api';
import StatCard from '../components/StatCard';
import { extractErrorMessage, formatCurrency } from '../utils/format';

export default function ReportsPage() {
  const todayStr = new Date().toISOString().slice(0, 10);
  const thirtyAgo = new Date(Date.now() - 30 * 86400000).toISOString().slice(0, 10);

  const [startDate, setStartDate] = useState(thirtyAgo);
  const [endDate, setEndDate] = useState(todayStr);
  const [exportType, setExportType] = useState('departments');
  const [report, setReport] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadReport = () => {
    if (startDate && endDate && startDate > endDate) {
      setError('Start date cannot be after end date.');
      setLoading(false);
      return;
    }
    setError('');
    setLoading(true);
    api
      .get('/reports/analytics', { params: { startDate, endDate } })
      .then((res) => setReport(res.data))
      .catch((err) => setError(extractErrorMessage(err, 'Failed to load analytics report')))
      .finally(() => setLoading(false));
  };

  const handleExport = async (format) => {
    if (startDate && endDate && startDate > endDate) {
      setError('Start date cannot be after end date.');
      return;
    }
    setError('');
    try {
      await downloadProtectedFile(
        `/reports/export/${format}?type=${exportType}&startDate=${startDate}&endDate=${endDate}`,
        `medicare-${exportType}.${format}`
      );
    } catch (err) {
      setError(extractErrorMessage(err, `Failed to export ${format.toUpperCase()} report`));
    }
  };

  useEffect(() => {
    loadReport();
  }, []);

  if (loading && !report) return <div className="p-8 text-center text-sm text-slate-500">Generating analytics report...</div>;

  const summary = report?.summary || {};

  return (
    <div className="space-y-6">
      {error && (
        <div role="alert" className="rounded-xl border border-rose-200 bg-rose-50 dark:bg-rose-950/40 dark:border-rose-800 px-4 py-3 text-sm text-rose-700 dark:text-rose-300 flex items-center justify-between gap-3">
          <span>{error}</span>
          <button type="button" onClick={loadReport} className="text-xs font-semibold underline cursor-pointer">
            Retry
          </button>
        </div>
      )}

      <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold">Reports & Analytics</h1>
          <p className="text-sm text-slate-500">Clinical throughput, revenue performance, pharmacy stock, and diagnostic metrics</p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <input type="date" aria-label="Start date" className="input-field w-40" value={startDate} onChange={(e) => setStartDate(e.target.value)} />
          <input type="date" aria-label="End date" className="input-field w-40" value={endDate} onChange={(e) => setEndDate(e.target.value)} />
          <button type="button" onClick={loadReport} className="btn-secondary">Apply Dates</button>

          <select aria-label="Report export type" className="input-field w-44" value={exportType} onChange={(e) => setExportType(e.target.value)}>
            <option value="departments">Department Performance</option>
            <option value="doctors">Doctor Statistics</option>
            <option value="stock">Medicine Stock</option>
            <option value="pending-payments">Pending Payments</option>
          </select>

          <button
            type="button"
            onClick={() => handleExport('csv')}
            className="btn-outline"
          >
            <FileSpreadsheet className="w-4 h-4" /> CSV
          </button>
          <button
            type="button"
            onClick={() => handleExport('pdf')}
            className="btn-primary"
          >
            <Download className="w-4 h-4" /> PDF
          </button>
        </div>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <StatCard title="New Registrations" value={summary.newPatients ?? 0} subtitle={`${summary.totalAppointments ?? 0} appointments`} />
        <StatCard title="Collected Revenue" value={formatCurrency(summary.totalCollected)} subtitle={`Billed: ${formatCurrency(summary.totalBilled)}`} />
        <StatCard title="Pending Balances" value={formatCurrency(summary.totalPending)} tone="amber" />
        <StatCard title="Pharmacy Revenue" value={formatCurrency(summary.pharmacyRevenue)} subtitle={`${summary.pharmacySalesCount ?? 0} sales | ${summary.labTestsCount ?? 0} lab tests`} />
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div className="card-surface p-5">
          <h2 className="text-sm font-semibold mb-4">Department Consultation Revenue</h2>
          <div className="h-64">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={report?.departmentPerformance || []}>
                <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                <XAxis dataKey="department" tick={{ fontSize: 11 }} />
                <YAxis tick={{ fontSize: 11 }} />
                <Tooltip />
                <Bar dataKey="consultationRevenue" name="Revenue" fill="#065f46" radius={[6, 6, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>

        <div className="card-surface p-5">
          <h2 className="text-sm font-semibold mb-4">Daily Patient Registrations</h2>
          <div className="h-64">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={report?.dailyRegistrations || []}>
                <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                <XAxis dataKey="date" tick={{ fontSize: 11 }} />
                <YAxis allowDecimals={false} tick={{ fontSize: 11 }} />
                <Tooltip />
                <Bar dataKey="count" name="Registrations" fill="#10b981" radius={[6, 6, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div className="card-surface p-5">
          <h2 className="text-sm font-semibold mb-3">Doctor Appointment Statistics</h2>
          <div className="overflow-x-auto">
            <table className="w-full text-xs">
              <thead>
                <tr className="text-left text-slate-500 border-b border-slate-100 dark:border-emerald-950">
                  <th className="py-2">Doctor</th><th className="py-2">Total</th><th className="py-2">Completed</th><th className="py-2">Cancelled</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-emerald-950">
                {(report?.doctorStats || []).map((d) => (
                  <tr key={d.doctorName}>
                    <td className="py-2 font-medium">{d.doctorName}</td>
                    <td className="py-2">{d.totalAppointments}</td>
                    <td className="py-2 text-emerald-700 font-semibold">{d.completed}</td>
                    <td className="py-2 text-rose-600">{d.cancelled}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>

        <div className="card-surface p-5">
          <h2 className="text-sm font-semibold mb-3">Pending Payments Overview</h2>
          <div className="overflow-x-auto">
            <table className="w-full text-xs">
              <thead>
                <tr className="text-left text-slate-500 border-b border-slate-100 dark:border-emerald-950">
                  <th className="py-2">Invoice</th><th className="py-2">Patient</th><th className="py-2">Total</th><th className="py-2">Balance</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-emerald-950">
                {(report?.pendingInvoices || []).map((i) => (
                  <tr key={i.invoiceNumber}>
                    <td className="py-2 font-mono">{i.invoiceNumber}</td>
                    <td className="py-2">{i.patientName}</td>
                    <td className="py-2">{formatCurrency(i.totalAmount)}</td>
                    <td className="py-2 font-semibold text-amber-700">{formatCurrency(i.outstandingBalance)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      </div>
    </div>
  );
}
