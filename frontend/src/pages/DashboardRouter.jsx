import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Activity,
  AlertTriangle,
  Calendar,
  CheckCircle2,
  Clock,
  CreditCard,
  FlaskConical,
  Pill,
  Stethoscope,
  Users,
} from 'lucide-react';
import {
  Area,
  AreaChart,
  Bar,
  BarChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import { useAuth } from '../context/AuthContext';
import api from '../services/api';
import StatCard from '../components/StatCard';
import StatusBadge from '../components/StatusBadge';
import { formatCurrency, formatDate, formatDateTime, ROLE_LABELS } from '../utils/format';

export default function DashboardRouter() {
  const { user } = useAuth();
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    api
      .get('/dashboard')
      .then((res) => setData(res.data))
      .finally(() => setLoading(false));
  }, []);

  if (loading) {
    return <div className="p-8 text-center text-sm text-slate-500">Loading real-time dashboard metrics...</div>;
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-slate-900 dark:text-white tracking-tight">
            Welcome back, {user?.fullName}
          </h1>
          <p className="text-sm text-slate-500 dark:text-slate-400">
            {ROLE_LABELS[user?.role]} Dashboard — Live hospital database metrics
          </p>
        </div>
        <div className="flex flex-wrap gap-2">
          {['ADMIN', 'RECEPTIONIST', 'PATIENT'].includes(user?.role) && (
            <Link to="/appointments" className="btn-primary">
              <Calendar className="w-4 h-4" /> Book Appointment
            </Link>
          )}
          {user?.role === 'DOCTOR' && (
            <Link to="/consultation" className="btn-primary">
              <Stethoscope className="w-4 h-4" /> Start Consultation
            </Link>
          )}
          {user?.role === 'NURSE' && (
            <Link to="/nurse-station" className="btn-primary">
              <Activity className="w-4 h-4" /> Open Nurse Station
            </Link>
          )}
          {user?.role === 'PHARMACIST' && (
            <Link to="/pharmacy" className="btn-primary">
              <Pill className="w-4 h-4" /> Dispense Medicines
            </Link>
          )}
          {user?.role === 'LAB_TECH' && (
            <Link to="/laboratory" className="btn-primary">
              <FlaskConical className="w-4 h-4" /> Lab Worklist
            </Link>
          )}
        </div>
      </div>

      {user?.role === 'ADMIN' && <AdminDashboard data={data} />}
      {user?.role === 'DOCTOR' && <DoctorDashboard data={data} />}
      {user?.role === 'RECEPTIONIST' && <ReceptionistDashboard data={data} />}
      {user?.role === 'NURSE' && <NurseDashboard data={data} />}
      {user?.role === 'PHARMACIST' && <PharmacistDashboard data={data} />}
      {user?.role === 'LAB_TECH' && <LabTechDashboard data={data} />}
      {user?.role === 'PATIENT' && <PatientDashboard data={data} />}
    </div>
  );
}

function AdminDashboard({ data }) {
  return (
    <div className="space-y-6">
      <div className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-4 gap-4">
        <StatCard title="Total Patients" value={data.totalPatients ?? 0} subtitle="Registered records" icon={Users} />
        <StatCard title="Doctors & Staff" value={`${data.totalDoctors ?? 0} / ${data.totalStaff ?? 0}`} subtitle="Active clinicians & staff" icon={Stethoscope} />
        <StatCard title="Today's Appointments" value={data.todayAppointments ?? 0} subtitle={`${data.pendingAppointments ?? 0} pending | ${data.completedAppointments ?? 0} completed`} icon={Calendar} />
        <StatCard title="Total Revenue" value={formatCurrency(data.totalRevenue)} subtitle={`Pending: ${formatCurrency(data.pendingPayments)}`} icon={CreditCard} tone="emerald" />
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div className="card-surface p-5">
          <div className="flex items-center justify-between mb-4">
            <h2 className="text-sm font-semibold text-slate-900 dark:text-white">Monthly Revenue vs Billed</h2>
            <Link to="/reports" className="text-xs font-medium text-emerald-800 dark:text-emerald-300 hover:underline">
              View Reports →
            </Link>
          </div>
          <div className="h-64">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={data.monthlyRevenueChart || []}>
                <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                <XAxis dataKey="month" tick={{ fontSize: 12 }} />
                <YAxis tick={{ fontSize: 12 }} />
                <Tooltip />
                <Bar dataKey="revenue" name="Collected" fill="#065f46" radius={[6, 6, 0, 0]} />
                <Bar dataKey="billed" name="Billed" fill="#a7f3d0" radius={[6, 6, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>

        <div className="card-surface p-5">
          <h2 className="text-sm font-semibold text-slate-900 dark:text-white mb-4">Patient Registrations (6 Months)</h2>
          <div className="h-64">
            <ResponsiveContainer width="100%" height="100%">
              <AreaChart data={data.patientRegistrationChart || []}>
                <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                <XAxis dataKey="month" tick={{ fontSize: 12 }} />
                <YAxis allowDecimals={false} tick={{ fontSize: 12 }} />
                <Tooltip />
                <Area type="monotone" dataKey="registrations" stroke="#047857" fill="#d1fae5" strokeWidth={2} />
              </AreaChart>
            </ResponsiveContainer>
          </div>
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <div className="card-surface p-5 lg:col-span-2">
          <div className="flex items-center justify-between mb-4">
            <h2 className="text-sm font-semibold">Recent Appointments</h2>
            <Link to="/appointments" className="text-xs font-medium text-emerald-800 dark:text-emerald-300 hover:underline">All Appointments</Link>
          </div>
          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <thead>
                <tr className="text-left text-xs text-slate-500 border-b border-slate-100 dark:border-emerald-950">
                  <th className="pb-2.5 font-medium">Code</th>
                  <th className="pb-2.5 font-medium">Patient</th>
                  <th className="pb-2.5 font-medium">Doctor</th>
                  <th className="pb-2.5 font-medium">Date</th>
                  <th className="pb-2.5 font-medium">Status</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-emerald-950">
                {(data.recentAppointments || []).map((a) => (
                  <tr key={a.id}>
                    <td className="py-2.5 font-mono text-xs text-emerald-800 dark:text-emerald-300">{a.appointmentCode}</td>
                    <td className="py-2.5 font-medium">{a.patientName}</td>
                    <td className="py-2.5 text-slate-600 dark:text-slate-300">{a.doctorName}</td>
                    <td className="py-2.5 text-slate-500">{formatDate(a.appointmentDate)} {a.startTime?.slice(0, 5)}</td>
                    <td className="py-2.5"><StatusBadge status={a.status} /></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>

        <div className="card-surface p-5 space-y-5">
          <div>
            <h2 className="text-sm font-semibold mb-3">Department Statistics</h2>
            <div className="space-y-2.5">
              {(data.departmentStats || []).map((d) => (
                <div key={d.code} className="flex items-center justify-between p-2.5 rounded-xl bg-emerald-50/50 dark:bg-emerald-950/30">
                  <div>
                    <p className="text-xs font-semibold">{d.department}</p>
                    <p className="text-[11px] text-slate-500">{d.doctors} doctors</p>
                  </div>
                  <span className="text-xs font-bold text-emerald-800 dark:text-emerald-300">{d.appointments} appts</span>
                </div>
              ))}
            </div>
          </div>

          <div>
            <h2 className="text-sm font-semibold mb-3">Recent Audit Activity</h2>
            <div className="space-y-2 max-h-56 overflow-y-auto pr-1">
              {(data.recentActivities || []).map((act) => (
                <div key={act.id} className="text-xs border-l-2 border-emerald-700 pl-2.5 py-0.5">
                  <p className="font-medium text-slate-800 dark:text-slate-200">{act.action.replace(/_/g, ' ')}</p>
                  <p className="text-slate-500 truncate">{act.username} — {act.details}</p>
                </div>
              ))}
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}

function DoctorDashboard({ data }) {
  return (
    <div className="space-y-6">
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <StatCard title="Today's Appointments" value={data.todayAppointments ?? 0} icon={Calendar} />
        <StatCard title="Assigned Patients" value={data.totalAssignedPatients ?? 0} icon={Users} />
        <StatCard title="Pending Queue" value={data.pendingConsultations ?? 0} icon={Clock} tone="amber" />
        <StatCard title="Completed Visits" value={data.completedConsultations ?? 0} icon={CheckCircle2} />
      </div>
      <div className="card-surface p-5">
        <h2 className="text-sm font-semibold mb-4">Upcoming & Recent Consultations</h2>
        <div className="overflow-x-auto">
          <table className="w-full text-sm">
            <thead>
              <tr className="text-left text-xs text-slate-500 border-b border-slate-100 dark:border-emerald-950">
                <th className="pb-2">Code</th>
                <th className="pb-2">Patient</th>
                <th className="pb-2">Date & Time</th>
                <th className="pb-2">Reason</th>
                <th className="pb-2">Status</th>
                <th className="pb-2 text-right">Action</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-emerald-950">
              {(data.upcomingAppointments || []).map((a) => (
                <tr key={a.id}>
                  <td className="py-2.5 font-mono text-xs">{a.appointmentCode}</td>
                  <td className="py-2.5 font-medium">{a.patientName}</td>
                  <td className="py-2.5">{formatDate(a.appointmentDate)} {a.startTime?.slice(0, 5)}</td>
                  <td className="py-2.5 text-slate-500">{a.reason || '—'}</td>
                  <td className="py-2.5"><StatusBadge status={a.status} /></td>
                  <td className="py-2.5 text-right">
                    <Link to={`/consultation?patientId=${a.patientId}&appointmentId=${a.id}`} className="text-xs font-semibold text-emerald-800 dark:text-emerald-300 hover:underline">
                      Open Consultation →
                    </Link>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}

function ReceptionistDashboard({ data }) {
  return (
    <div className="space-y-6">
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <StatCard title="Total Patients" value={data.totalPatients ?? 0} icon={Users} />
        <StatCard title="Today's Registrations" value={data.todayRegistrations ?? 0} icon={Users} />
        <StatCard title="Today's Appointments" value={data.todayAppointments ?? 0} icon={Calendar} />
        <StatCard title="Pending Balances" value={formatCurrency(data.pendingPayments)} icon={CreditCard} tone="amber" />
      </div>
      <div className="card-surface p-5">
        <div className="flex items-center justify-between mb-4">
          <h2 className="text-sm font-semibold">Today's Front-Desk Schedule</h2>
          <Link to="/patients" className="btn-secondary text-xs">Register Patient</Link>
        </div>
        {(data.recentAppointments || []).length === 0 ? (
          <p className="text-sm text-slate-500 py-6 text-center">No appointments scheduled for today yet.</p>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <thead>
                <tr className="text-left text-xs text-slate-500 border-b border-slate-100 dark:border-emerald-950">
                  <th className="pb-2">Time</th>
                  <th className="pb-2">Patient</th>
                  <th className="pb-2">Doctor</th>
                  <th className="pb-2">Department</th>
                  <th className="pb-2">Status</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-emerald-950">
                {(data.recentAppointments || []).map((a) => (
                  <tr key={a.id}>
                    <td className="py-2.5 font-medium">{a.startTime?.slice(0, 5)}</td>
                    <td className="py-2.5">{a.patientName}</td>
                    <td className="py-2.5">{a.doctorName}</td>
                    <td className="py-2.5 text-slate-500">{a.departmentName}</td>
                    <td className="py-2.5"><StatusBadge status={a.status} /></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}

function NurseDashboard({ data }) {
  return (
    <div className="space-y-6">
      <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
        <StatCard title="Admitted Patients" value={data.activeAdmissions ?? 0} icon={Activity} />
        <StatCard title="Checked-In Queue" value={data.checkedInPatients ?? 0} icon={Users} tone="amber" />
        <StatCard title="Today's Appointments" value={data.todayAppointments ?? 0} icon={Calendar} />
      </div>
      <div className="card-surface p-5">
        <h2 className="text-sm font-semibold mb-3">Quick Nursing Actions</h2>
        <p className="text-sm text-slate-600 dark:text-slate-300 mb-4">
          Record vital signs (BP, Temperature, SpO2, Pulse), update ward care notes, and review doctor instructions.
        </p>
        <Link to="/nurse-station" className="btn-primary">Go to Nurse Station</Link>
      </div>
    </div>
  );
}

function PharmacistDashboard({ data }) {
  return (
    <div className="space-y-6">
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <StatCard title="Medicine Catalog" value={data.totalMedicines ?? 0} icon={Pill} />
        <StatCard title="Low Stock Alerts" value={data.lowStockCount ?? 0} icon={AlertTriangle} tone="rose" />
        <StatCard title="Expiring Within 60d" value={data.expiringBatchesCount ?? 0} icon={Clock} tone="amber" />
        <StatCard title="Pharmacy Revenue" value={formatCurrency(data.totalPharmacyRevenue)} subtitle={`${data.totalSalesCount ?? 0} sales`} icon={CreditCard} />
      </div>
      <div className="card-surface p-5 flex items-center justify-between">
        <div>
          <h2 className="text-sm font-semibold">Dispensing & Batch Control</h2>
          <p className="text-xs text-slate-500 mt-1">Manage FEFO stock batches, verify prescriptions, and process pharmacy bills.</p>
        </div>
        <Link to="/pharmacy" className="btn-primary">Open Pharmacy</Link>
      </div>
    </div>
  );
}

function LabTechDashboard({ data }) {
  return (
    <div className="space-y-6">
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <StatCard title="Requested Tests" value={data.requestedCount ?? 0} icon={FlaskConical} tone="amber" />
        <StatCard title="Samples Collected" value={data.sampleCollectedCount ?? 0} icon={Activity} />
        <StatCard title="Processing" value={data.processingCount ?? 0} icon={Clock} />
        <StatCard title="Completed / Delivered" value={data.completedCount ?? 0} icon={CheckCircle2} />
      </div>
      <div className="card-surface p-5 flex items-center justify-between">
        <div>
          <h2 className="text-sm font-semibold">Diagnostic Queue</h2>
          <p className="text-xs text-slate-500 mt-1">Record sample collection, enter test parameters, upload PDF reports.</p>
        </div>
        <Link to="/laboratory" className="btn-primary">Manage Lab Requests</Link>
      </div>
    </div>
  );
}

function PatientDashboard({ data }) {
  return (
    <div className="space-y-6">
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <StatCard title="Patient ID" value={data.patientCode || '—'} icon={Users} />
        <StatCard title="Total Appointments" value={data.appointmentsCount ?? 0} icon={Calendar} />
        <StatCard title="Lab Reports" value={data.labReportsCount ?? 0} icon={FlaskConical} />
        <StatCard title="Outstanding Balance" value={formatCurrency(data.outstandingBalance)} icon={CreditCard} tone={Number(data.outstandingBalance) > 0 ? 'amber' : 'emerald'} />
      </div>
      <div className="card-surface p-5">
        <div className="flex items-center justify-between mb-4">
          <h2 className="text-sm font-semibold">Upcoming Appointments</h2>
          <Link to="/appointments" className="btn-secondary text-xs">Book New Visit</Link>
        </div>
        {(data.upcomingAppointments || []).length === 0 ? (
          <p className="text-sm text-slate-500 py-4">No upcoming appointments scheduled.</p>
        ) : (
          <div className="space-y-3">
            {data.upcomingAppointments.map((a) => (
              <div key={a.id} className="flex flex-wrap items-center justify-between gap-3 p-3.5 rounded-xl border border-slate-100 dark:border-emerald-950">
                <div>
                  <p className="font-semibold text-sm">{a.doctorName} — <span className="text-emerald-700 dark:text-emerald-300">{a.departmentName}</span></p>
                  <p className="text-xs text-slate-500">{formatDate(a.appointmentDate)} at {a.startTime?.slice(0, 5)} | {a.appointmentCode}</p>
                </div>
                <StatusBadge status={a.status} />
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
