import { useEffect, useState } from 'react';
import { BellRing, CalendarPlus, Clock, RefreshCw } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import api from '../services/api';
import Modal from '../components/Modal';
import StatusBadge from '../components/StatusBadge';
import { extractErrorMessage, formatDate } from '../utils/format';

const STATUSES = ['SCHEDULED', 'CONFIRMED', 'CHECKED_IN', 'IN_CONSULTATION', 'COMPLETED', 'CANCELLED', 'NO_SHOW'];

export default function AppointmentsPage() {
  const { user } = useAuth();
  const isPatient = user?.role === 'PATIENT';
  const canBook = ['ADMIN', 'RECEPTIONIST', 'DOCTOR', 'PATIENT'].includes(user?.role);
  const canManageStatus = ['ADMIN', 'RECEPTIONIST', 'DOCTOR', 'NURSE'].includes(user?.role);

  const [appointments, setAppointments] = useState([]);
  const [patients, setPatients] = useState([]);
  const [doctors, setDoctors] = useState([]);
  const [departments, setDepartments] = useState([]);

  const [filters, setFilters] = useState({ date: '', doctorId: '', status: '', search: '' });
  const [loading, setLoading] = useState(true);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  // Book Modal
  const [bookModal, setBookModal] = useState(false);
  const [bookForm, setBookForm] = useState({
    patientId: user?.patientId || '',
    departmentId: '',
    doctorId: '',
    appointmentDate: new Date().toISOString().slice(0, 10),
    startTime: '',
    reason: '',
  });
  const [slots, setSlots] = useState([]);

  // Reschedule Modal
  const [reschedModal, setReschedModal] = useState(false);
  const [reschedApt, setReschedApt] = useState(null);
  const [reschedForm, setReschedForm] = useState({ appointmentDate: '', startTime: '', notes: '' });
  const [reschedSlots, setReschedSlots] = useState([]);

  const loadAppointments = () => {
    setLoading(true);
    const params = {};
    if (filters.date) params.date = filters.date;
    if (filters.doctorId) params.doctorId = filters.doctorId;
    if (filters.status) params.status = filters.status;
    if (filters.search) params.search = filters.search;

    api
      .get('/appointments', { params })
      .then((res) => setAppointments(res.data))
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    loadAppointments();
  }, [filters.date, filters.doctorId, filters.status]);

  useEffect(() => {
    api.get('/departments').then((res) => setDepartments(res.data));
    api.get('/doctors?availableOnly=true').then((res) => setDoctors(res.data));
    if (!isPatient) {
      api.get('/patients').then((res) => setPatients(res.data));
    }
  }, [isPatient]);

  useEffect(() => {
    if (bookForm.doctorId && bookForm.appointmentDate) {
      api
        .get(`/doctors/${bookForm.doctorId}/slots`, { params: { date: bookForm.appointmentDate } })
        .then((res) => setSlots(res.data));
    } else {
      setSlots([]);
    }
  }, [bookForm.doctorId, bookForm.appointmentDate]);

  useEffect(() => {
    if (reschedApt && reschedForm.appointmentDate) {
      api
        .get(`/doctors/${reschedApt.doctorId}/slots`, { params: { date: reschedForm.appointmentDate } })
        .then((res) => setReschedSlots(res.data));
    }
  }, [reschedApt, reschedForm.appointmentDate]);

  const handleBook = async (e) => {
    e.preventDefault();
    setError('');
    try {
      await api.post('/appointments', {
        patientId: Number(isPatient ? user.patientId : bookForm.patientId),
        doctorId: Number(bookForm.doctorId),
        departmentId: bookForm.departmentId ? Number(bookForm.departmentId) : null,
        appointmentDate: bookForm.appointmentDate,
        startTime: bookForm.startTime,
        reason: bookForm.reason,
      });
      setBookModal(false);
      setMessage('Appointment booked successfully.');
      loadAppointments();
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  const handleStatusChange = async (id, status) => {
    setError('');
    try {
      await api.patch(`/appointments/${id}/status`, { status });
      loadAppointments();
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  const handleReminder = async (id) => {
    await api.post(`/appointments/${id}/reminder`);
    setMessage('In-portal reminder dispatched to patient.');
    loadAppointments();
  };

  const openReschedule = (a) => {
    setReschedApt(a);
    setReschedForm({ appointmentDate: a.appointmentDate, startTime: a.startTime, notes: a.notes || '' });
    setError('');
    setReschedModal(true);
  };

  const handleReschedule = async (e) => {
    e.preventDefault();
    setError('');
    try {
      await api.put(`/appointments/${reschedApt.id}/reschedule`, reschedForm);
      setReschedModal(false);
      setMessage('Appointment rescheduled.');
      loadAppointments();
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  const filteredDoctors = bookForm.departmentId
    ? doctors.filter((d) => String(d.departmentId) === String(bookForm.departmentId))
    : doctors;

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold">Appointments</h1>
          <p className="text-sm text-slate-500">Schedule, track, reschedule, and confirm patient consultations</p>
        </div>
        {canBook && (
          <button
            type="button"
            onClick={() => {
              setError('');
              setBookForm({
                patientId: isPatient ? user.patientId : (patients[0]?.id || ''),
                departmentId: '',
                doctorId: doctors[0]?.id || '',
                appointmentDate: new Date().toISOString().slice(0, 10),
                startTime: '',
                reason: '',
              });
              setBookModal(true);
            }}
            className="btn-primary"
          >
            <CalendarPlus className="w-4 h-4" /> Book Appointment
          </button>
        )}
      </div>

      {message && <div className="p-3 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs">{message}</div>}
      {error && !bookModal && !reschedModal && <div className="p-3 rounded-xl bg-rose-50 text-rose-700 text-xs">{error}</div>}

      {/* Filters */}
      <div className="card-surface p-4 grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-3">
        <input
          type="text"
          placeholder="Search code, patient, doctor..."
          className="input-field"
          value={filters.search}
          onChange={(e) => setFilters({ ...filters, search: e.target.value })}
        />
        <input
          type="date"
          className="input-field"
          value={filters.date}
          onChange={(e) => setFilters({ ...filters, date: e.target.value })}
        />
        <select
          className="input-field"
          value={filters.doctorId}
          onChange={(e) => setFilters({ ...filters, doctorId: e.target.value })}
        >
          <option value="">All Doctors</option>
          {doctors.map((d) => <option key={d.id} value={d.id}>{d.fullName}</option>)}
        </select>
        <select
          className="input-field"
          value={filters.status}
          onChange={(e) => setFilters({ ...filters, status: e.target.value })}
        >
          <option value="">All Statuses</option>
          {STATUSES.map((s) => <option key={s} value={s}>{s.replace(/_/g, ' ')}</option>)}
        </select>
        <div className="flex gap-2">
          <button type="button" onClick={loadAppointments} className="btn-secondary flex-1">Apply</button>
          <button
            type="button"
            onClick={() => setFilters({ date: '', doctorId: '', status: '', search: '' })}
            className="btn-outline"
          >
            Reset
          </button>
        </div>
      </div>

      {/* Appointments Table */}
      <div className="card-surface overflow-hidden">
        <div className="overflow-x-auto">
          <table className="w-full text-sm">
            <thead className="bg-emerald-50/60 dark:bg-emerald-950/40 text-left text-xs text-slate-500 uppercase">
              <tr>
                <th className="px-4 py-3.5">Code</th>
                <th className="px-4 py-3.5">Patient</th>
                <th className="px-4 py-3.5">Doctor & Dept</th>
                <th className="px-4 py-3.5">Date & Slot</th>
                <th className="px-4 py-3.5">Status</th>
                <th className="px-4 py-3.5 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-emerald-950">
              {loading ? (
                <tr><td colSpan={6} className="px-4 py-8 text-center text-slate-500">Loading appointments...</td></tr>
              ) : appointments.length === 0 ? (
                <tr><td colSpan={6} className="px-4 py-8 text-center text-slate-500">No appointments found.</td></tr>
              ) : (
                appointments.map((a) => (
                  <tr key={a.id}>
                    <td className="px-4 py-3 font-mono text-xs font-semibold text-emerald-800 dark:text-emerald-300">{a.appointmentCode}</td>
                    <td className="px-4 py-3">
                      <p className="font-medium">{a.patientName}</p>
                      <p className="text-xs text-slate-400">{a.patientCode}</p>
                    </td>
                    <td className="px-4 py-3">
                      <p className="font-medium">{a.doctorName}</p>
                      <p className="text-xs text-slate-400">{a.departmentName}</p>
                    </td>
                    <td className="px-4 py-3 text-xs">
                      <p className="font-semibold">{formatDate(a.appointmentDate)}</p>
                      <p className="text-slate-500">{a.startTime?.slice(0, 5)} – {a.endTime?.slice(0, 5)}</p>
                    </td>
                    <td className="px-4 py-3"><StatusBadge status={a.status} /></td>
                    <td className="px-4 py-3 text-right">
                      <div className="flex flex-wrap justify-end gap-1.5">
                        {canManageStatus && (
                          <select
                            aria-label={`Change status for ${a.appointmentCode}`}
                            value={a.status}
                            onChange={(e) => handleStatusChange(a.id, e.target.value)}
                            className="rounded-lg border border-slate-200 dark:border-emerald-900 bg-white dark:bg-[#0F1B16] text-xs px-2 py-1"
                          >
                            {STATUSES.map((s) => <option key={s} value={s}>{s.replace(/_/g, ' ')}</option>)}
                          </select>
                        )}
                        {a.status !== 'CANCELLED' && a.status !== 'COMPLETED' && (
                          <button type="button" onClick={() => openReschedule(a)} className="btn-outline text-xs py-1 px-2">
                            <RefreshCw className="w-3 h-3" /> Reschedule
                          </button>
                        )}
                        {isPatient && a.status !== 'CANCELLED' && a.status !== 'COMPLETED' && (
                          <button type="button" onClick={() => handleStatusChange(a.id, 'CANCELLED')} className="btn-outline text-xs py-1 px-2 text-rose-700">
                            Cancel
                          </button>
                        )}
                        {['ADMIN', 'RECEPTIONIST'].includes(user?.role) && !a.reminderSent && a.status !== 'CANCELLED' && (
                          <button type="button" onClick={() => handleReminder(a.id)} className="btn-secondary text-xs py-1 px-2">
                            <BellRing className="w-3 h-3" /> Remind
                          </button>
                        )}
                      </div>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>

      {/* Book Appointment Modal */}
      <Modal open={bookModal} onClose={() => setBookModal(false)} title="Book Appointment">
        {error && <div className="mb-4 p-3 rounded-xl bg-rose-50 text-rose-700 text-xs">{error}</div>}
        <form onSubmit={handleBook} className="space-y-4">
          {!isPatient && (
            <div>
              <label className="block text-xs font-medium mb-1">Patient *</label>
              <select required className="input-field" value={bookForm.patientId} onChange={(e) => setBookForm({ ...bookForm, patientId: e.target.value })}>
                <option value="">Select patient</option>
                {patients.map((p) => <option key={p.id} value={p.id}>{p.patientCode} — {p.fullName}</option>)}
              </select>
            </div>
          )}

          <div className="grid sm:grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-medium mb-1">Department</label>
              <select className="input-field" value={bookForm.departmentId} onChange={(e) => setBookForm({ ...bookForm, departmentId: e.target.value, doctorId: '' })}>
                <option value="">All Departments</option>
                {departments.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}
              </select>
            </div>
            <div>
              <label className="block text-xs font-medium mb-1">Doctor *</label>
              <select required className="input-field" value={bookForm.doctorId} onChange={(e) => setBookForm({ ...bookForm, doctorId: e.target.value, startTime: '' })}>
                <option value="">Select doctor</option>
                {filteredDoctors.map((d) => <option key={d.id} value={d.id}>{d.fullName} ({d.specialization})</option>)}
              </select>
            </div>
          </div>

          <div>
            <label className="block text-xs font-medium mb-1">Appointment Date *</label>
            <input
              type="date"
              required
              min={new Date().toISOString().slice(0, 10)}
              className="input-field"
              value={bookForm.appointmentDate}
              onChange={(e) => setBookForm({ ...bookForm, appointmentDate: e.target.value, startTime: '' })}
            />
          </div>

          <div>
            <label className="block text-xs font-medium mb-1.5">Available Time Slots *</label>
            {slots.length === 0 ? (
              <p className="text-xs text-amber-700 bg-amber-50 p-3 rounded-xl">No configured schedule slots for this date. Select another weekday.</p>
            ) : (
              <div className="grid grid-cols-3 sm:grid-cols-4 gap-2 max-h-44 overflow-y-auto p-1">
                {slots.map((s) => (
                  <button
                    key={s.startTime}
                    type="button"
                    disabled={!s.available}
                    onClick={() => setBookForm({ ...bookForm, startTime: s.startTime })}
                    className={`px-2.5 py-2 rounded-xl text-xs font-medium border flex items-center justify-center gap-1 cursor-pointer ${
                      !s.available
                        ? 'bg-slate-100 text-slate-400 border-slate-200 cursor-not-allowed line-through'
                        : bookForm.startTime === s.startTime
                        ? 'bg-emerald-800 text-white border-emerald-800'
                        : 'bg-white dark:bg-[#0F1B16] border-emerald-200 text-emerald-900 dark:text-emerald-200 hover:bg-emerald-50'
                    }`}
                  >
                    <Clock className="w-3 h-3" /> {s.startTime.slice(0, 5)}
                  </button>
                ))}
              </div>
            )}
          </div>

          <div>
            <label className="block text-xs font-medium mb-1">Reason for Visit</label>
            <textarea rows={2} className="input-field" value={bookForm.reason} onChange={(e) => setBookForm({ ...bookForm, reason: e.target.value })} placeholder="Symptoms or visit purpose" />
          </div>

          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setBookModal(false)} className="btn-outline">Cancel</button>
            <button type="submit" disabled={!bookForm.startTime} className="btn-primary">Confirm Booking</button>
          </div>
        </form>
      </Modal>

      {/* Reschedule Modal */}
      <Modal open={reschedModal} onClose={() => setReschedModal(false)} title={`Reschedule ${reschedApt?.appointmentCode || ''}`}>
        {error && <div className="mb-4 p-3 rounded-xl bg-rose-50 text-rose-700 text-xs">{error}</div>}
        <form onSubmit={handleReschedule} className="space-y-4">
          <div>
            <label className="block text-xs font-medium mb-1">New Date *</label>
            <input
              type="date"
              required
              min={new Date().toISOString().slice(0, 10)}
              className="input-field"
              value={reschedForm.appointmentDate}
              onChange={(e) => setReschedForm({ ...reschedForm, appointmentDate: e.target.value, startTime: '' })}
            />
          </div>
          <div>
            <label className="block text-xs font-medium mb-1">Available Slots *</label>
            <div className="grid grid-cols-3 sm:grid-cols-4 gap-2 max-h-40 overflow-y-auto">
              {reschedSlots.map((s) => (
                <button
                  key={s.startTime}
                  type="button"
                  disabled={!s.available}
                  onClick={() => setReschedForm({ ...reschedForm, startTime: s.startTime })}
                  className={`px-2 py-2 rounded-xl text-xs font-medium border cursor-pointer ${
                    !s.available
                      ? 'bg-slate-100 text-slate-400 cursor-not-allowed'
                      : reschedForm.startTime === s.startTime
                      ? 'bg-emerald-800 text-white border-emerald-800'
                      : 'bg-white border-emerald-200 hover:bg-emerald-50'
                  }`}
                >
                  {s.startTime.slice(0, 5)}
                </button>
              ))}
            </div>
          </div>
          <div>
            <label className="block text-xs font-medium mb-1">Notes</label>
            <input className="input-field" value={reschedForm.notes} onChange={(e) => setReschedForm({ ...reschedForm, notes: e.target.value })} />
          </div>
          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setReschedModal(false)} className="btn-outline">Cancel</button>
            <button type="submit" disabled={!reschedForm.startTime} className="btn-primary">Update Schedule</button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
