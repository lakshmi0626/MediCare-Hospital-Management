import { useEffect, useState } from 'react';
import { Plus, ShieldAlert } from 'lucide-react';
import api from '../services/api';
import Modal from '../components/Modal';
import StatusBadge from '../components/StatusBadge';
import { extractErrorMessage, formatCurrency, formatDateTime } from '../utils/format';

const ROLES = ['ADMIN', 'RECEPTIONIST', 'DOCTOR', 'NURSE', 'PHARMACIST', 'LAB_TECH', 'PATIENT'];

export default function AdminSetupPage() {
  const [tab, setTab] = useState('users'); // users | staff | departments | services | settings | audit
  const [users, setUsers] = useState([]);
  const [staff, setStaff] = useState([]);
  const [departments, setDepartments] = useState([]);
  const [services, setServices] = useState([]);
  const [auditLogs, setAuditLogs] = useState([]);
  const [settings, setSettings] = useState({
    hospitalName: '', tagline: '', address: '', phone: '', email: '', website: '', registrationNumber: '', gstNumber: '', defaultTaxRate: 5, currencySymbol: 'INR',
  });

  const [userModal, setUserModal] = useState(false);
  const [userForm, setUserForm] = useState({ username: '', email: '', password: '', fullName: '', phone: '', role: 'RECEPTIONIST' });

  const [deptModal, setDeptModal] = useState(false);
  const [deptForm, setDeptForm] = useState({ name: '', code: '', description: '', headDoctorName: '', location: '', phone: '' });

  const [srvModal, setSrvModal] = useState(false);
  const [srvForm, setSrvForm] = useState({ code: '', name: '', category: 'Diagnostics', departmentId: '', unitPrice: 500, description: '' });

  const [staffModal, setStaffModal] = useState(false);
  const [staffForm, setStaffForm] = useState({ fullName: '', designation: '', staffRole: 'NURSE', departmentId: '', phone: '', email: '', shift: 'DAY', username: '', password: '' });

  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  const loadAll = () => {
    Promise.all([
      api.get('/admin/users'),
      api.get('/staff'),
      api.get('/departments'),
      api.get('/hospital-services'),
      api.get('/hospital-settings'),
      api.get('/admin/audit-logs'),
    ]).then(([u, st, d, sr, setRes, al]) => {
      setUsers(u.data);
      setStaff(st.data);
      setDepartments(d.data);
      setServices(sr.data);
      setSettings(setRes.data);
      setAuditLogs(al.data);
    });
  };

  useEffect(() => {
    loadAll();
  }, []);

  const handleCreateUser = async (e) => {
    e.preventDefault();
    setError('');
    try {
      await api.post('/admin/users', userForm);
      setUserModal(false);
      setMessage('User created.');
      loadAll();
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  const handleToggleUser = async (u) => {
    await api.patch(`/admin/users/${u.id}/status`, { active: !u.active });
    loadAll();
  };

  const handleRoleChange = async (uId, role) => {
    await api.patch(`/admin/users/${uId}/role`, { role });
    loadAll();
  };

  const handleCreateDept = async (e) => {
    e.preventDefault();
    setError('');
    try {
      await api.post('/departments', deptForm);
      setDeptModal(false);
      setMessage('Department created.');
      loadAll();
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  const handleCreateService = async (e) => {
    e.preventDefault();
    setError('');
    try {
      await api.post('/hospital-services', {
        ...srvForm,
        departmentId: srvForm.departmentId ? Number(srvForm.departmentId) : null,
        unitPrice: Number(srvForm.unitPrice),
      });
      setSrvModal(false);
      setMessage('Service added.');
      loadAll();
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  const handleCreateStaff = async (e) => {
    e.preventDefault();
    setError('');
    try {
      await api.post('/staff', {
        ...staffForm,
        departmentId: staffForm.departmentId ? Number(staffForm.departmentId) : null,
      });
      setStaffModal(false);
      setMessage('Staff member added.');
      loadAll();
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  const handleSaveSettings = async (e) => {
    e.preventDefault();
    setError('');
    try {
      await api.put('/hospital-settings', { ...settings, defaultTaxRate: Number(settings.defaultTaxRate) });
      setMessage('Hospital settings saved.');
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold">Hospital Administration & Governance</h1>
        <p className="text-sm text-slate-500">Manage users, roles, staff, departments, services, hospital config, and security audit logs</p>
      </div>

      {message && <div className="p-3 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs">{message}</div>}
      {error && !userModal && !deptModal && !srvModal && !staffModal && <div className="p-3 rounded-xl bg-rose-50 text-rose-700 text-xs">{error}</div>}

      <div className="flex flex-wrap gap-2">
        {[
          { id: 'users', label: `Users & Roles (${users.length})` },
          { id: 'staff', label: `Staff (${staff.length})` },
          { id: 'departments', label: `Departments (${departments.length})` },
          { id: 'services', label: `Services (${services.length})` },
          { id: 'settings', label: 'Hospital Info' },
          { id: 'audit', label: `Audit Logs (${auditLogs.length})` },
        ].map((t) => (
          <button
            key={t.id}
            type="button"
            onClick={() => setTab(t.id)}
            className={`px-3.5 py-2 rounded-xl text-xs font-semibold cursor-pointer ${
              tab === t.id ? 'bg-emerald-800 text-white' : 'bg-white dark:bg-[#111E19] border border-slate-200 dark:border-emerald-950'
            }`}
          >
            {t.label}
          </button>
        ))}
      </div>

      {tab === 'users' && (
        <div className="space-y-4">
          <div className="flex justify-end">
            <button type="button" onClick={() => { setError(''); setUserModal(true); }} className="btn-primary">
              <Plus className="w-4 h-4" /> Create User
            </button>
          </div>
          <div className="card-surface overflow-x-auto">
            <table className="w-full text-sm">
              <thead className="bg-emerald-50/60 dark:bg-emerald-950/40 text-left text-xs text-slate-500 uppercase">
                <tr><th className="px-4 py-3">User</th><th className="px-4 py-3">Email</th><th className="px-4 py-3">Role</th><th className="px-4 py-3">Status</th><th className="px-4 py-3 text-right">Action</th></tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-emerald-950">
                {users.map((u) => (
                  <tr key={u.id}>
                    <td className="px-4 py-3"><p className="font-medium">{u.fullName}</p><p className="text-xs text-slate-400">@{u.username}</p></td>
                    <td className="px-4 py-3 text-xs">{u.email}</td>
                    <td className="px-4 py-3">
                      <select value={u.role} onChange={(e) => handleRoleChange(u.id, e.target.value)} className="rounded-lg border border-slate-200 dark:border-emerald-900 bg-white dark:bg-[#0F1B16] text-xs px-2 py-1">
                        {ROLES.map((r) => <option key={r} value={r}>{r}</option>)}
                      </select>
                    </td>
                    <td className="px-4 py-3"><StatusBadge status={u.active ? 'ACTIVE' : 'INACTIVE'} /></td>
                    <td className="px-4 py-3 text-right">
                      <button type="button" onClick={() => handleToggleUser(u)} className="btn-outline text-xs py-1">
                        {u.active ? 'Deactivate' : 'Activate'}
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {tab === 'staff' && (
        <div className="space-y-4">
          <div className="flex justify-end">
            <button type="button" onClick={() => { setError(''); setStaffModal(true); }} className="btn-primary">
              <Plus className="w-4 h-4" /> Add Staff Member
            </button>
          </div>
          <div className="card-surface overflow-x-auto">
            <table className="w-full text-sm">
              <thead className="bg-emerald-50/60 dark:bg-emerald-950/40 text-left text-xs text-slate-500 uppercase">
                <tr><th className="px-4 py-3">Code</th><th className="px-4 py-3">Name</th><th className="px-4 py-3">Designation</th><th className="px-4 py-3">Role</th><th className="px-4 py-3">Shift</th><th className="px-4 py-3">Phone</th></tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-emerald-950">
                {staff.map((s) => (
                  <tr key={s.id}>
                    <td className="px-4 py-3 font-mono text-xs">{s.staffCode}</td>
                    <td className="px-4 py-3 font-medium">{s.fullName}</td>
                    <td className="px-4 py-3 text-xs">{s.designation}</td>
                    <td className="px-4 py-3 text-xs">{s.staffRole}</td>
                    <td className="px-4 py-3 text-xs">{s.shift}</td>
                    <td className="px-4 py-3 text-xs">{s.phone}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {tab === 'departments' && (
        <div className="space-y-4">
          <div className="flex justify-end">
            <button type="button" onClick={() => { setError(''); setDeptModal(true); }} className="btn-primary">
              <Plus className="w-4 h-4" /> Add Department
            </button>
          </div>
          <div className="grid sm:grid-cols-2 lg:grid-cols-3 gap-4">
            {departments.map((d) => (
              <div key={d.id} className="card-surface p-5">
                <div className="flex justify-between items-center">
                  <span className="font-mono text-xs px-2 py-0.5 rounded-md bg-emerald-50 text-emerald-800 font-semibold">{d.code}</span>
                  <StatusBadge status={d.active ? 'ACTIVE' : 'INACTIVE'} />
                </div>
                <h3 className="font-semibold text-base mt-2">{d.name}</h3>
                <p className="text-xs text-slate-500 mt-1">{d.description}</p>
                <p className="text-xs text-slate-600 dark:text-slate-300 mt-3">Head: {d.headDoctorName || '—'} · {d.location || '—'}</p>
              </div>
            ))}
          </div>
        </div>
      )}

      {tab === 'services' && (
        <div className="space-y-4">
          <div className="flex justify-end">
            <button type="button" onClick={() => { setError(''); setSrvModal(true); }} className="btn-primary">
              <Plus className="w-4 h-4" /> Add Service
            </button>
          </div>
          <div className="card-surface overflow-x-auto">
            <table className="w-full text-sm">
              <thead className="bg-emerald-50/60 dark:bg-emerald-950/40 text-left text-xs text-slate-500 uppercase">
                <tr><th className="px-4 py-3">Code</th><th className="px-4 py-3">Service Name</th><th className="px-4 py-3">Category</th><th className="px-4 py-3">Department</th><th className="px-4 py-3">Price</th></tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-emerald-950">
                {services.map((s) => (
                  <tr key={s.id}>
                    <td className="px-4 py-3 font-mono text-xs">{s.code}</td>
                    <td className="px-4 py-3 font-medium">{s.name}</td>
                    <td className="px-4 py-3 text-xs">{s.category}</td>
                    <td className="px-4 py-3 text-xs">{s.departmentName || 'General'}</td>
                    <td className="px-4 py-3 font-semibold">{formatCurrency(s.unitPrice)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {tab === 'settings' && (
        <form onSubmit={handleSaveSettings} className="card-surface p-6 max-w-2xl space-y-4">
          <h2 className="text-base font-semibold">Hospital Profile & Billing Configuration</h2>
          <div className="grid sm:grid-cols-2 gap-3">
            <div><label className="text-xs font-medium">Hospital Name *</label><input required className="input-field mt-1" value={settings.hospitalName} onChange={(e) => setSettings({ ...settings, hospitalName: e.target.value })} /></div>
            <div><label className="text-xs font-medium">Tagline</label><input className="input-field mt-1" value={settings.tagline || ''} onChange={(e) => setSettings({ ...settings, tagline: e.target.value })} /></div>
            <div><label className="text-xs font-medium">Phone</label><input className="input-field mt-1" value={settings.phone || ''} onChange={(e) => setSettings({ ...settings, phone: e.target.value })} /></div>
            <div><label className="text-xs font-medium">Email</label><input className="input-field mt-1" value={settings.email || ''} onChange={(e) => setSettings({ ...settings, email: e.target.value })} /></div>
            <div><label className="text-xs font-medium">Registration #</label><input className="input-field mt-1" value={settings.registrationNumber || ''} onChange={(e) => setSettings({ ...settings, registrationNumber: e.target.value })} /></div>
            <div><label className="text-xs font-medium">GST Number</label><input className="input-field mt-1" value={settings.gstNumber || ''} onChange={(e) => setSettings({ ...settings, gstNumber: e.target.value })} /></div>
            <div><label className="text-xs font-medium">Default Tax Rate (%)</label><input type="number" step="0.01" className="input-field mt-1" value={settings.defaultTaxRate} onChange={(e) => setSettings({ ...settings, defaultTaxRate: e.target.value })} /></div>
            <div><label className="text-xs font-medium">Currency</label><input required className="input-field mt-1" value={settings.currencySymbol} onChange={(e) => setSettings({ ...settings, currencySymbol: e.target.value })} /></div>
          </div>
          <div><label className="text-xs font-medium">Address</label><textarea rows={2} className="input-field mt-1" value={settings.address || ''} onChange={(e) => setSettings({ ...settings, address: e.target.value })} /></div>
          <button type="submit" className="btn-primary">Save Hospital Settings</button>
        </form>
      )}

      {tab === 'audit' && (
        <div className="card-surface overflow-x-auto">
          <div className="p-4 border-b border-slate-100 dark:border-emerald-950 flex items-center gap-2 text-xs text-slate-500">
            <ShieldAlert className="w-4 h-4 text-emerald-700" /> Latest 100 security and clinical audit events
          </div>
          <table className="w-full text-xs">
            <thead className="bg-emerald-50/60 dark:bg-emerald-950/40 text-left text-slate-500 uppercase">
              <tr><th className="px-4 py-3">Timestamp</th><th className="px-4 py-3">Actor</th><th className="px-4 py-3">Action</th><th className="px-4 py-3">Entity</th><th className="px-4 py-3">Details</th></tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-emerald-950">
              {auditLogs.map((l) => (
                <tr key={l.id}>
                  <td className="px-4 py-2.5 text-slate-500">{formatDateTime(l.createdAt)}</td>
                  <td className="px-4 py-2.5 font-medium">{l.username} ({l.userRole})</td>
                  <td className="px-4 py-2.5 font-mono text-emerald-800 dark:text-emerald-300">{l.action}</td>
                  <td className="px-4 py-2.5">{l.entityType} {l.entityId}</td>
                  <td className="px-4 py-2.5 text-slate-600 dark:text-slate-300">{l.details}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {/* Modals */}
      <Modal open={userModal} onClose={() => setUserModal(false)} title="Create System User">
        {error && <div className="mb-3 p-3 rounded-xl bg-rose-50 text-rose-700 text-xs">{error}</div>}
        <form onSubmit={handleCreateUser} className="space-y-3">
          <div className="grid grid-cols-2 gap-3">
            <div><label className="text-xs font-medium">Full Name *</label><input required className="input-field mt-1" value={userForm.fullName} onChange={(e) => setUserForm({ ...userForm, fullName: e.target.value })} /></div>
            <div><label className="text-xs font-medium">Username *</label><input required className="input-field mt-1" value={userForm.username} onChange={(e) => setUserForm({ ...userForm, username: e.target.value })} /></div>
            <div><label className="text-xs font-medium">Email *</label><input type="email" required className="input-field mt-1" value={userForm.email} onChange={(e) => setUserForm({ ...userForm, email: e.target.value })} /></div>
            <div><label className="text-xs font-medium">Phone</label><input className="input-field mt-1" value={userForm.phone} onChange={(e) => setUserForm({ ...userForm, phone: e.target.value })} /></div>
            <div><label className="text-xs font-medium">Role *</label><select className="input-field mt-1" value={userForm.role} onChange={(e) => setUserForm({ ...userForm, role: e.target.value })}>{ROLES.map((r) => <option key={r}>{r}</option>)}</select></div>
            <div><label className="text-xs font-medium">Password *</label><input type="password" minLength={6} required className="input-field mt-1" value={userForm.password} onChange={(e) => setUserForm({ ...userForm, password: e.target.value })} /></div>
          </div>
          <div className="flex justify-end gap-2"><button type="button" onClick={() => setUserModal(false)} className="btn-outline">Cancel</button><button type="submit" className="btn-primary">Create User</button></div>
        </form>
      </Modal>

      <Modal open={deptModal} onClose={() => setDeptModal(false)} title="Create Department">
        {error && <div className="mb-3 p-3 rounded-xl bg-rose-50 text-rose-700 text-xs">{error}</div>}
        <form onSubmit={handleCreateDept} className="space-y-3">
          <div className="grid grid-cols-2 gap-3">
            <div><label className="text-xs font-medium">Name *</label><input required className="input-field mt-1" value={deptForm.name} onChange={(e) => setDeptForm({ ...deptForm, name: e.target.value })} /></div>
            <div><label className="text-xs font-medium">Code *</label><input required className="input-field mt-1" value={deptForm.code} onChange={(e) => setDeptForm({ ...deptForm, code: e.target.value })} /></div>
            <div><label className="text-xs font-medium">Head Doctor</label><input className="input-field mt-1" value={deptForm.headDoctorName} onChange={(e) => setDeptForm({ ...deptForm, headDoctorName: e.target.value })} /></div>
            <div><label className="text-xs font-medium">Location</label><input className="input-field mt-1" value={deptForm.location} onChange={(e) => setDeptForm({ ...deptForm, location: e.target.value })} /></div>
          </div>
          <div><label className="text-xs font-medium">Description</label><textarea rows={2} className="input-field mt-1" value={deptForm.description} onChange={(e) => setDeptForm({ ...deptForm, description: e.target.value })} /></div>
          <div className="flex justify-end gap-2"><button type="button" onClick={() => setDeptModal(false)} className="btn-outline">Cancel</button><button type="submit" className="btn-primary">Save</button></div>
        </form>
      </Modal>

      <Modal open={srvModal} onClose={() => setSrvModal(false)} title="Add Hospital Service">
        {error && <div className="mb-3 p-3 rounded-xl bg-rose-50 text-rose-700 text-xs">{error}</div>}
        <form onSubmit={handleCreateService} className="space-y-3">
          <div className="grid grid-cols-2 gap-3">
            <div><label className="text-xs font-medium">Code *</label><input required className="input-field mt-1" value={srvForm.code} onChange={(e) => setSrvForm({ ...srvForm, code: e.target.value })} /></div>
            <div><label className="text-xs font-medium">Name *</label><input required className="input-field mt-1" value={srvForm.name} onChange={(e) => setSrvForm({ ...srvForm, name: e.target.value })} /></div>
            <div><label className="text-xs font-medium">Category *</label><input required className="input-field mt-1" value={srvForm.category} onChange={(e) => setSrvForm({ ...srvForm, category: e.target.value })} /></div>
            <div><label className="text-xs font-medium">Unit Price *</label><input type="number" step="0.01" min={0} required className="input-field mt-1" value={srvForm.unitPrice} onChange={(e) => setSrvForm({ ...srvForm, unitPrice: e.target.value })} /></div>
          </div>
          <div className="flex justify-end gap-2"><button type="button" onClick={() => setSrvModal(false)} className="btn-outline">Cancel</button><button type="submit" className="btn-primary">Save</button></div>
        </form>
      </Modal>

      <Modal open={staffModal} onClose={() => setStaffModal(false)} title="Add Staff Member">
        {error && <div className="mb-3 p-3 rounded-xl bg-rose-50 text-rose-700 text-xs">{error}</div>}
        <form onSubmit={handleCreateStaff} className="space-y-3">
          <div className="grid grid-cols-2 gap-3">
            <div><label className="text-xs font-medium">Full Name *</label><input required className="input-field mt-1" value={staffForm.fullName} onChange={(e) => setStaffForm({ ...staffForm, fullName: e.target.value })} /></div>
            <div><label className="text-xs font-medium">Designation *</label><input required className="input-field mt-1" value={staffForm.designation} onChange={(e) => setStaffForm({ ...staffForm, designation: e.target.value })} /></div>
            <div><label className="text-xs font-medium">Role *</label><select className="input-field mt-1" value={staffForm.staffRole} onChange={(e) => setStaffForm({ ...staffForm, staffRole: e.target.value })}><option value="NURSE">Nurse</option><option value="RECEPTIONIST">Receptionist</option><option value="PHARMACIST">Pharmacist</option><option value="LAB_TECH">Lab Tech</option></select></div>
            <div><label className="text-xs font-medium">Phone *</label><input required className="input-field mt-1" value={staffForm.phone} onChange={(e) => setStaffForm({ ...staffForm, phone: e.target.value })} /></div>
            <div><label className="text-xs font-medium">Email</label><input type="email" className="input-field mt-1" value={staffForm.email} onChange={(e) => setStaffForm({ ...staffForm, email: e.target.value })} /></div>
            <div><label className="text-xs font-medium">Shift</label><select className="input-field mt-1" value={staffForm.shift} onChange={(e) => setStaffForm({ ...staffForm, shift: e.target.value })}><option value="MORNING">Morning</option><option value="DAY">Day</option><option value="NIGHT">Night</option></select></div>
            <div><label className="text-xs font-medium">Portal Username (optional)</label><input className="input-field mt-1" value={staffForm.username} onChange={(e) => setStaffForm({ ...staffForm, username: e.target.value })} /></div>
            <div><label className="text-xs font-medium">Initial Password</label><input type="password" className="input-field mt-1" value={staffForm.password} onChange={(e) => setStaffForm({ ...staffForm, password: e.target.value })} /></div>
          </div>
          <div className="flex justify-end gap-2"><button type="button" onClick={() => setStaffModal(false)} className="btn-outline">Cancel</button><button type="submit" className="btn-primary">Save</button></div>
        </form>
      </Modal>
    </div>
  );
}
