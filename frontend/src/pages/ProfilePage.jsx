import { useState } from 'react';
import { KeyRound, UserCheck } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import api from '../services/api';
import { extractErrorMessage, ROLE_LABELS } from '../utils/format';

export default function ProfilePage() {
  const { user, refreshUser } = useAuth();
  const [profileForm, setProfileForm] = useState({
    fullName: user?.fullName || '',
    email: user?.email || '',
    phone: user?.phone || '',
    profilePhotoUrl: user?.profilePhotoUrl || '',
  });
  const [passForm, setPassForm] = useState({ currentPassword: '', newPassword: '' });
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  const handleProfileSave = async (e) => {
    e.preventDefault();
    setMessage('');
    setError('');
    try {
      await api.put('/profile', profileForm);
      await refreshUser();
      setMessage('Profile updated successfully.');
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  const handlePasswordChange = async (e) => {
    e.preventDefault();
    setMessage('');
    setError('');
    try {
      const res = await api.put('/profile/password', passForm);
      setMessage(res.data.message);
      setPassForm({ currentPassword: '', newPassword: '' });
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  return (
    <div className="space-y-6 max-w-4xl">
      <div>
        <h1 className="text-2xl font-bold">My Account & Security</h1>
        <p className="text-sm text-slate-500">Manage your personal details and password</p>
      </div>

      {message && <div className="p-3 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs">{message}</div>}
      {error && <div className="p-3 rounded-xl bg-rose-50 text-rose-700 text-xs">{error}</div>}

      <div className="grid md:grid-cols-2 gap-6">
        <form onSubmit={handleProfileSave} className="card-surface p-6 space-y-4">
          <div className="flex items-center gap-2 text-sm font-semibold">
            <UserCheck className="w-4 h-4 text-emerald-700" /> Profile Information
          </div>
          <div className="text-xs text-slate-500">
            Username: <strong>@{user?.username}</strong> · Role: <strong className="text-emerald-800 dark:text-emerald-300">{ROLE_LABELS[user?.role]}</strong>
          </div>
          <div>
            <label className="text-xs font-medium">Full Name *</label>
            <input required className="input-field mt-1" value={profileForm.fullName} onChange={(e) => setProfileForm({ ...profileForm, fullName: e.target.value })} />
          </div>
          <div>
            <label className="text-xs font-medium">Email *</label>
            <input type="email" required className="input-field mt-1" value={profileForm.email} onChange={(e) => setProfileForm({ ...profileForm, email: e.target.value })} />
          </div>
          <div>
            <label className="text-xs font-medium">Phone</label>
            <input className="input-field mt-1" value={profileForm.phone} onChange={(e) => setProfileForm({ ...profileForm, phone: e.target.value })} />
          </div>
          <button type="submit" className="btn-primary">Save Profile</button>
        </form>

        <form onSubmit={handlePasswordChange} className="card-surface p-6 space-y-4">
          <div className="flex items-center gap-2 text-sm font-semibold">
            <KeyRound className="w-4 h-4 text-emerald-700" /> Change Password
          </div>
          <div>
            <label className="text-xs font-medium">Current Password *</label>
            <input type="password" required className="input-field mt-1" value={passForm.currentPassword} onChange={(e) => setPassForm({ ...passForm, currentPassword: e.target.value })} />
          </div>
          <div>
            <label className="text-xs font-medium">New Password (min 6 chars) *</label>
            <input type="password" required minLength={6} className="input-field mt-1" value={passForm.newPassword} onChange={(e) => setPassForm({ ...passForm, newPassword: e.target.value })} />
          </div>
          <button type="submit" className="btn-secondary">Update Password</button>
        </form>
      </div>
    </div>
  );
}
