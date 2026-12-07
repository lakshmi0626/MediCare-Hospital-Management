import { useEffect, useState } from 'react';
import { CalendarClock, Edit2, Plus, Stethoscope, Trash2 } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import api from '../services/api';
import Modal from '../components/Modal';
import StatusBadge from '../components/StatusBadge';
import { extractErrorMessage, formatCurrency } from '../utils/format';

const EMPTY_DOC = {
  fullName: '',
  departmentId: '',
  specialization: '',
  qualification: '',
  experienceYears: 5,
  phone: '',
  email: '',
  consultationFee: 600,
  bio: '',
  available: true,
  username: '',
  password: '',
};

const DAYS = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY'];

export default function DoctorsPage() {
  const { user } = useAuth();
  const isAdmin = user?.role === 'ADMIN';
  const canEditSchedule = ['ADMIN', 'DOCTOR'].includes(user?.role);

  const [doctors, setDoctors] = useState([]);
  const [departments, setDepartments] = useState([]);
  const [deptFilter, setDeptFilter] = useState('');
  const [loading, setLoading] = useState(true);

  const [docModal, setDocModal] = useState(false);
  const [editingId, setEditingId] = useState(null);
  const [form, setForm] = useState(EMPTY_DOC);
  const [error, setError] = useState('');

  const [schedModal, setSchedModal] = useState(false);
  const [schedDoctor, setSchedDoctor] = useState(null);
  const [availList, setAvailList] = useState([]);
  const [availForm, setAvailForm] = useState({
    dayOfWeek: 'MONDAY',
    startTime: '09:00',
    endTime: '17:00',
    slotDurationMinutes: 30,
  });

  const loadData = () => {
    setLoading(true);
    Promise.all([
      api.get('/doctors', { params: deptFilter ? { departmentId: deptFilter } : {} }),
      api.get('/departments'),
    ])
      .then(([docRes, deptRes]) => {
        setDoctors(docRes.data);
        setDepartments(deptRes.data);
      })
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    loadData();
  }, [deptFilter]);

  const openCreate = () => {
    setEditingId(null);
    setForm({ ...EMPTY_DOC, departmentId: departments[0]?.id || '' });
    setError('');
    setDocModal(true);
  };

  const openEdit = (d) => {
    setEditingId(d.id);
    setForm({
      fullName: d.fullName,
      departmentId: d.departmentId,
      specialization: d.specialization,
      qualification: d.qualification,
      experienceYears: d.experienceYears,
      phone: d.phone,
      email: d.email,
      consultationFee: d.consultationFee,
      bio: d.bio || '',
      available: d.available,
      username: '',
      password: '',
    });
    setError('');
    setDocModal(true);
  };

  const handleSaveDoctor = async (e) => {
    e.preventDefault();
    setError('');
    try {
      const payload = { ...form, departmentId: Number(form.departmentId), experienceYears: Number(form.experienceYears), consultationFee: Number(form.consultationFee) };
      if (editingId) {
        await api.put(`/doctors/${editingId}`, payload);
      } else {
        await api.post('/doctors', payload);
      }
      setDocModal(false);
      loadData();
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  const openSchedule = async (d) => {
    setSchedDoctor(d);
    const res = await api.get(`/doctors/${d.id}/availability`);
    setAvailList(res.data);
    setSchedModal(true);
  };

  const handleAddAvailability = async (e) => {
    e.preventDefault();
    await api.post(`/doctors/${schedDoctor.id}/availability`, {
      ...availForm,
      startTime: `${availForm.startTime}:00`.slice(0, 8),
      endTime: `${availForm.endTime}:00`.slice(0, 8),
      slotDurationMinutes: Number(availForm.slotDurationMinutes),
    });
    const res = await api.get(`/doctors/${schedDoctor.id}/availability`);
    setAvailList(res.data);
  };

  const handleDeleteAvail = async (availId) => {
    await api.delete(`/doctors/availability/${availId}`);
    const res = await api.get(`/doctors/${schedDoctor.id}/availability`);
    setAvailList(res.data);
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold">Doctors & Availability</h1>
          <p className="text-sm text-slate-500">Clinical directory, specializations, consultation fees, and weekly slot schedules</p>
        </div>
        <div className="flex gap-2">
          <select value={deptFilter} onChange={(e) => setDeptFilter(e.target.value)} className="input-field w-48">
            <option value="">All Departments</option>
            {departments.map((dept) => <option key={dept.id} value={dept.id}>{dept.name}</option>)}
          </select>
          {isAdmin && (
            <button type="button" onClick={openCreate} className="btn-primary whitespace-nowrap">
              <Plus className="w-4 h-4" /> Add Doctor
            </button>
          )}
        </div>
      </div>

      {loading ? (
        <div className="p-8 text-center text-sm text-slate-500">Loading doctors...</div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-5">
          {doctors.map((d) => (
            <div key={d.id} className="card-surface p-5 flex flex-col justify-between gap-4">
              <div>
                <div className="flex items-start justify-between gap-3">
                  <div className="flex items-center gap-3">
                    <div className="w-11 h-11 rounded-2xl bg-emerald-50 dark:bg-emerald-950 text-emerald-800 dark:text-emerald-300 flex items-center justify-center font-bold">
                      <Stethoscope className="w-5 h-5" />
                    </div>
                    <div>
                      <h3 className="font-semibold text-base">{d.fullName}</h3>
                      <p className="text-xs text-emerald-700 dark:text-emerald-400 font-medium">{d.specialization}</p>
                    </div>
                  </div>
                  <StatusBadge status={d.available ? 'ACTIVE' : 'INACTIVE'} />
                </div>

                <div className="mt-4 space-y-1.5 text-xs text-slate-600 dark:text-slate-300">
                  <p><strong>ID:</strong> {d.doctorCode} · <strong>Dept:</strong> {d.departmentName}</p>
                  <p><strong>Qualification:</strong> {d.qualification}</p>
                  <p><strong>Experience:</strong> {d.experienceYears} years · <strong>Fee:</strong> {formatCurrency(d.consultationFee)}</p>
                  <p><strong>Contact:</strong> {d.phone} · {d.email}</p>
                </div>
              </div>

              <div className="flex items-center justify-end gap-2 pt-3 border-t border-slate-100 dark:border-emerald-950">
                <button type="button" onClick={() => openSchedule(d)} className="btn-outline text-xs py-1.5">
                  <CalendarClock className="w-3.5 h-3.5" /> Schedule
                </button>
                {isAdmin && (
                  <button type="button" onClick={() => openEdit(d)} className="btn-secondary text-xs py-1.5">
                    <Edit2 className="w-3.5 h-3.5" /> Edit
                  </button>
                )}
              </div>
            </div>
          ))}
        </div>
      )}

      {/* Doctor Add/Edit Modal */}
      <Modal open={docModal} onClose={() => setDocModal(false)} title={editingId ? 'Edit Doctor Profile' : 'Add New Doctor'}>
        {error && <div className="mb-4 p-3 rounded-xl bg-rose-50 text-rose-700 text-xs">{error}</div>}
        <form onSubmit={handleSaveDoctor} className="space-y-3">
          <div className="grid sm:grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-medium mb-1">Full Name *</label>
              <input required className="input-field" value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} />
            </div>
            <div>
              <label className="block text-xs font-medium mb-1">Department *</label>
              <select required className="input-field" value={form.departmentId} onChange={(e) => setForm({ ...form, departmentId: e.target.value })}>
                <option value="">Select department</option>
                {departments.map((dept) => <option key={dept.id} value={dept.id}>{dept.name}</option>)}
              </select>
            </div>
            <div>
              <label className="block text-xs font-medium mb-1">Specialization *</label>
              <input required className="input-field" value={form.specialization} onChange={(e) => setForm({ ...form, specialization: e.target.value })} />
            </div>
            <div>
              <label className="block text-xs font-medium mb-1">Qualification *</label>
              <input required className="input-field" value={form.qualification} onChange={(e) => setForm({ ...form, qualification: e.target.value })} />
            </div>
            <div>
              <label className="block text-xs font-medium mb-1">Experience (Years)</label>
              <input type="number" min={0} className="input-field" value={form.experienceYears} onChange={(e) => setForm({ ...form, experienceYears: e.target.value })} />
            </div>
            <div>
              <label className="block text-xs font-medium mb-1">Consultation Fee (INR) *</label>
              <input type="number" min={0} step="0.01" required className="input-field" value={form.consultationFee} onChange={(e) => setForm({ ...form, consultationFee: e.target.value })} />
            </div>
            <div>
              <label className="block text-xs font-medium mb-1">Phone *</label>
              <input required className="input-field" value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} />
            </div>
            <div>
              <label className="block text-xs font-medium mb-1">Email *</label>
              <input type="email" required className="input-field" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} />
            </div>
          </div>
          {!editingId && (
            <div className="grid sm:grid-cols-2 gap-3 p-3 rounded-xl bg-emerald-50/50 dark:bg-emerald-950/30">
              <div>
                <label className="block text-xs font-medium mb-1">Portal Username (optional)</label>
                <input className="input-field" value={form.username} onChange={(e) => setForm({ ...form, username: e.target.value })} placeholder="dr.lastname" />
              </div>
              <div>
                <label className="block text-xs font-medium mb-1">Initial Password</label>
                <input type="password" className="input-field" value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} placeholder="Min 6 chars" />
              </div>
            </div>
          )}
          <div className="flex items-center gap-2">
            <input type="checkbox" id="docAvail" checked={form.available} onChange={(e) => setForm({ ...form, available: e.target.checked })} />
            <label htmlFor="docAvail" className="text-xs font-medium">Doctor available for booking</label>
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setDocModal(false)} className="btn-outline">Cancel</button>
            <button type="submit" className="btn-primary">Save Doctor</button>
          </div>
        </form>
      </Modal>

      {/* Availability Modal */}
      <Modal open={schedModal} onClose={() => setSchedModal(false)} title={`Weekly Schedule — ${schedDoctor?.fullName || ''}`}>
        <div className="space-y-4">
          {canEditSchedule && (
            <form onSubmit={handleAddAvailability} className="p-3.5 rounded-xl bg-emerald-50/50 dark:bg-emerald-950/30 grid sm:grid-cols-5 gap-2 items-end">
              <div>
                <label className="block text-xs font-medium mb-1">Day</label>
                <select className="input-field" value={availForm.dayOfWeek} onChange={(e) => setAvailForm({ ...availForm, dayOfWeek: e.target.value })}>
                  {DAYS.map((d) => <option key={d} value={d}>{d}</option>)}
                </select>
              </div>
              <div>
                <label className="block text-xs font-medium mb-1">Start</label>
                <input type="time" className="input-field" value={availForm.startTime} onChange={(e) => setAvailForm({ ...availForm, startTime: e.target.value })} />
              </div>
              <div>
                <label className="block text-xs font-medium mb-1">End</label>
                <input type="time" className="input-field" value={availForm.endTime} onChange={(e) => setAvailForm({ ...availForm, endTime: e.target.value })} />
              </div>
              <div>
                <label className="block text-xs font-medium mb-1">Slot (min)</label>
                <input type="number" min={10} max={120} className="input-field" value={availForm.slotDurationMinutes} onChange={(e) => setAvailForm({ ...availForm, slotDurationMinutes: e.target.value })} />
              </div>
              <button type="submit" className="btn-primary">Save</button>
            </form>
          )}

          <div className="space-y-2">
            {availList.length === 0 ? (
              <p className="text-sm text-slate-500 text-center py-4">No schedule slots configured.</p>
            ) : (
              availList.map((av) => (
                <div key={av.id} className="flex items-center justify-between p-3 rounded-xl border border-slate-100 dark:border-emerald-950 text-sm">
                  <div>
                    <span className="font-semibold text-emerald-800 dark:text-emerald-300">{av.dayOfWeek}</span>
                    <span className="ml-3 text-slate-600 dark:text-slate-300">{av.startTime?.slice(0, 5)} – {av.endTime?.slice(0, 5)}</span>
                    <span className="ml-2 text-xs text-slate-400">({av.slotDurationMinutes} min slots)</span>
                  </div>
                  {canEditSchedule && (
                    <button type="button" onClick={() => handleDeleteAvail(av.id)} className="text-rose-600 hover:bg-rose-50 p-1.5 rounded-lg cursor-pointer">
                      <Trash2 className="w-4 h-4" />
                    </button>
                  )}
                </div>
              ))
            )}
          </div>
        </div>
      </Modal>
    </div>
  );
}
