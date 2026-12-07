import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Edit2, Eye, Plus, Search, UserPlus } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import api from '../services/api';
import Modal from '../components/Modal';
import { extractErrorMessage, formatDate } from '../utils/format';

const EMPTY_FORM = {
  fullName: '',
  dateOfBirth: '1990-01-01',
  gender: 'Male',
  phone: '',
  email: '',
  address: '',
  emergencyContactName: '',
  emergencyContactPhone: '',
  bloodGroup: 'O+',
  allergies: '',
  chronicConditions: '',
};

export default function PatientsPage() {
  const { user } = useAuth();
  const canEdit = ['ADMIN', 'RECEPTIONIST'].includes(user?.role);

  const [patients, setPatients] = useState([]);
  const [search, setSearch] = useState('');
  const [bloodGroup, setBloodGroup] = useState('');
  const [gender, setGender] = useState('');
  const [loading, setLoading] = useState(true);

  const [modalOpen, setModalOpen] = useState(false);
  const [editingId, setEditingId] = useState(null);
  const [form, setForm] = useState(EMPTY_FORM);
  const [error, setError] = useState('');
  const [saving, setSaving] = useState(false);

  const loadPatients = () => {
    setLoading(true);
    api
      .get('/patients', { params: { search, bloodGroup, gender } })
      .then((res) => setPatients(res.data))
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    loadPatients();
  }, [bloodGroup, gender]);

  const openCreate = () => {
    setEditingId(null);
    setForm(EMPTY_FORM);
    setError('');
    setModalOpen(true);
  };

  const openEdit = (p) => {
    setEditingId(p.id);
    setForm({
      fullName: p.fullName || '',
      dateOfBirth: p.dateOfBirth || '1990-01-01',
      gender: p.gender || 'Male',
      phone: p.phone || '',
      email: p.email || '',
      address: p.address || '',
      emergencyContactName: p.emergencyContactName || '',
      emergencyContactPhone: p.emergencyContactPhone || '',
      bloodGroup: p.bloodGroup || 'O+',
      allergies: p.allergies || '',
      chronicConditions: p.chronicConditions || '',
    });
    setError('');
    setModalOpen(true);
  };

  const handleSave = async (e) => {
    e.preventDefault();
    setError('');
    setSaving(true);
    try {
      if (editingId) {
        await api.put(`/patients/${editingId}`, form);
      } else {
        await api.post('/patients', form);
      }
      setModalOpen(false);
      loadPatients();
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-slate-900 dark:text-white">Patient Management</h1>
          <p className="text-sm text-slate-500">Register, search, and manage patient demographics and clinical records</p>
        </div>
        {canEdit && (
          <button type="button" onClick={openCreate} className="btn-primary">
            <UserPlus className="w-4 h-4" /> Register Patient
          </button>
        )}
      </div>

      {/* Filters */}
      <div className="card-surface p-4 flex flex-col md:flex-row gap-3">
        <form
          onSubmit={(e) => {
            e.preventDefault();
            loadPatients();
          }}
          className="flex-1 flex gap-2"
        >
          <div className="relative flex-1">
            <Search className="w-4 h-4 text-slate-400 absolute left-3 top-2.5" />
            <input
              type="text"
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              placeholder="Search by name, patient ID (PAT-...), phone, or email"
              className="input-field pl-9"
            />
          </div>
          <button type="submit" className="btn-secondary">Search</button>
        </form>
        <select value={bloodGroup} onChange={(e) => setBloodGroup(e.target.value)} className="input-field md:w-40">
          <option value="">All Blood Groups</option>
          {['O+', 'O-', 'A+', 'A-', 'B+', 'B-', 'AB+', 'AB-'].map((bg) => <option key={bg}>{bg}</option>)}
        </select>
        <select value={gender} onChange={(e) => setGender(e.target.value)} className="input-field md:w-36">
          <option value="">All Genders</option>
          <option>Male</option>
          <option>Female</option>
          <option>Other</option>
        </select>
      </div>

      {/* Table */}
      <div className="card-surface overflow-hidden">
        <div className="overflow-x-auto">
          <table className="w-full text-sm">
            <thead className="bg-emerald-50/60 dark:bg-emerald-950/40 text-left text-xs text-slate-500 uppercase">
              <tr>
                <th className="px-5 py-3.5 font-semibold">Patient ID</th>
                <th className="px-5 py-3.5 font-semibold">Full Name</th>
                <th className="px-5 py-3.5 font-semibold">Gender / DOB</th>
                <th className="px-5 py-3.5 font-semibold">Blood</th>
                <th className="px-5 py-3.5 font-semibold">Contact</th>
                <th className="px-5 py-3.5 font-semibold">Registered</th>
                <th className="px-5 py-3.5 font-semibold text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-emerald-950">
              {loading ? (
                <tr><td colSpan={7} className="px-5 py-8 text-center text-slate-500">Loading patients...</td></tr>
              ) : patients.length === 0 ? (
                <tr><td colSpan={7} className="px-5 py-8 text-center text-slate-500">No patients match your search criteria.</td></tr>
              ) : (
                patients.map((p) => (
                  <tr key={p.id} className="hover:bg-emerald-50/30 dark:hover:bg-emerald-950/20">
                    <td className="px-5 py-3.5 font-mono text-xs font-semibold text-emerald-800 dark:text-emerald-300">{p.patientCode}</td>
                    <td className="px-5 py-3.5 font-medium">{p.fullName}</td>
                    <td className="px-5 py-3.5 text-slate-600 dark:text-slate-300">{p.gender} · {formatDate(p.dateOfBirth)}</td>
                    <td className="px-5 py-3.5"><span className="px-2 py-0.5 rounded-md bg-emerald-50 dark:bg-emerald-950 text-emerald-800 dark:text-emerald-300 text-xs font-semibold">{p.bloodGroup || '—'}</span></td>
                    <td className="px-5 py-3.5 text-xs">
                      <div>{p.phone}</div>
                      <div className="text-slate-400">{p.email || '—'}</div>
                    </td>
                    <td className="px-5 py-3.5 text-slate-500 text-xs">{formatDate(p.registrationDate)}</td>
                    <td className="px-5 py-3.5 text-right space-x-2">
                      <Link to={`/patients/${p.id}`} className="btn-outline text-xs py-1.5 px-2.5">
                        <Eye className="w-3.5 h-3.5" /> Profile
                      </Link>
                      {canEdit && (
                        <button type="button" onClick={() => openEdit(p)} className="btn-secondary text-xs py-1.5 px-2.5">
                          <Edit2 className="w-3.5 h-3.5" /> Edit
                        </button>
                      )}
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>

      <Modal open={modalOpen} onClose={() => setModalOpen(false)} title={editingId ? 'Edit Patient Profile' : 'Register New Patient'}>
        {error && <div className="mb-4 p-3 rounded-xl bg-rose-50 text-rose-700 text-xs">{error}</div>}
        <form onSubmit={handleSave} className="space-y-4">
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-medium mb-1">Full Name *</label>
              <input required className="input-field" value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} />
            </div>
            <div>
              <label className="block text-xs font-medium mb-1">Date of Birth *</label>
              <input type="date" required className="input-field" value={form.dateOfBirth} onChange={(e) => setForm({ ...form, dateOfBirth: e.target.value })} />
            </div>
            <div>
              <label className="block text-xs font-medium mb-1">Gender *</label>
              <select className="input-field" value={form.gender} onChange={(e) => setForm({ ...form, gender: e.target.value })}>
                <option>Male</option><option>Female</option><option>Other</option>
              </select>
            </div>
            <div>
              <label className="block text-xs font-medium mb-1">Blood Group</label>
              <select className="input-field" value={form.bloodGroup} onChange={(e) => setForm({ ...form, bloodGroup: e.target.value })}>
                {['O+', 'O-', 'A+', 'A-', 'B+', 'B-', 'AB+', 'AB-'].map((b) => <option key={b}>{b}</option>)}
              </select>
            </div>
            <div>
              <label className="block text-xs font-medium mb-1">Phone Number *</label>
              <input required className="input-field" value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} />
            </div>
            <div>
              <label className="block text-xs font-medium mb-1">Email</label>
              <input type="email" className="input-field" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} />
            </div>
            <div>
              <label className="block text-xs font-medium mb-1">Emergency Contact Name</label>
              <input className="input-field" value={form.emergencyContactName} onChange={(e) => setForm({ ...form, emergencyContactName: e.target.value })} />
            </div>
            <div>
              <label className="block text-xs font-medium mb-1">Emergency Contact Phone</label>
              <input className="input-field" value={form.emergencyContactPhone} onChange={(e) => setForm({ ...form, emergencyContactPhone: e.target.value })} />
            </div>
          </div>
          <div>
            <label className="block text-xs font-medium mb-1">Address</label>
            <input className="input-field" value={form.address} onChange={(e) => setForm({ ...form, address: e.target.value })} />
          </div>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-medium mb-1">Allergies</label>
              <input className="input-field" value={form.allergies} onChange={(e) => setForm({ ...form, allergies: e.target.value })} />
            </div>
            <div>
              <label className="block text-xs font-medium mb-1">Chronic Conditions</label>
              <input className="input-field" value={form.chronicConditions} onChange={(e) => setForm({ ...form, chronicConditions: e.target.value })} />
            </div>
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setModalOpen(false)} className="btn-outline">Cancel</button>
            <button type="submit" disabled={saving} className="btn-primary">
              <Plus className="w-4 h-4" /> {saving ? 'Saving...' : editingId ? 'Save Changes' : 'Register Patient'}
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
