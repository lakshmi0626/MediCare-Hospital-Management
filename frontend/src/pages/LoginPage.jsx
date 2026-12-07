import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Eye, EyeOff, KeyRound, ShieldCheck, Stethoscope, UserPlus } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import api from '../services/api';
import { extractErrorMessage } from '../utils/format';

const DEMO_ACCOUNTS = [
  { label: 'Admin', username: 'admin', pass: 'Admin@123' },
  { label: 'Receptionist', username: 'receptionist', pass: 'Reception@123' },
  { label: 'Doctor', username: 'dr.sharma', pass: 'Doctor@123' },
  { label: 'Nurse', username: 'nurse.anita', pass: 'Nurse@123' },
  { label: 'Pharmacist', username: 'pharmacist', pass: 'Pharma@123' },
  { label: 'Lab Tech', username: 'labtech', pass: 'LabTech@123' },
  { label: 'Patient', username: 'patient.rahul', pass: 'Patient@123' },
];

export default function LoginPage() {
  const { login, registerPatient } = useAuth();
  const navigate = useNavigate();

  const [mode, setMode] = useState('login'); // login | register | forgot | reset
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [showPass, setShowPass] = useState(false);

  const [regForm, setRegForm] = useState({
    username: '',
    email: '',
    password: '',
    fullName: '',
    phone: '',
    dateOfBirth: '1995-01-01',
    gender: 'Male',
    bloodGroup: 'O+',
    address: '',
  });

  const [forgotEmail, setForgotEmail] = useState('');
  const [resetForm, setResetForm] = useState({ token: '', newPassword: '' });
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [busy, setBusy] = useState(false);

  const handleLogin = async (e) => {
    e.preventDefault();
    setError('');
    setBusy(true);
    try {
      await login(username, password);
      navigate('/dashboard');
    } catch (err) {
      setError(extractErrorMessage(err, 'Invalid username or password'));
    } finally {
      setBusy(false);
    }
  };

  const handleRegister = async (e) => {
    e.preventDefault();
    setError('');
    setBusy(true);
    try {
      await registerPatient(regForm);
      navigate('/dashboard');
    } catch (err) {
      setError(extractErrorMessage(err, 'Registration failed'));
    } finally {
      setBusy(false);
    }
  };

  const handleForgot = async (e) => {
    e.preventDefault();
    setError('');
    setSuccess('');
    setBusy(true);
    try {
      const res = await api.post('/auth/forgot-password', { email: forgotEmail });
      setSuccess(res.data.message);
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  const handleReset = async (e) => {
    e.preventDefault();
    setError('');
    setSuccess('');
    setBusy(true);
    try {
      const res = await api.post('/auth/reset-password', resetForm);
      setSuccess(res.data.message);
      setMode('login');
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="min-h-screen flex flex-col lg:flex-row bg-[#F5F7F6] dark:bg-[#0B1411]">
      {/* Brand Side Panel */}
      <div className="lg:w-[44%] bg-emerald-900 text-white p-8 lg:p-14 flex flex-col justify-between">
        <div>
          <div className="flex items-center gap-3">
            <div className="w-11 h-11 rounded-2xl bg-white/15 border border-white/20 flex items-center justify-center font-bold text-lg">
              M+
            </div>
            <div>
              <h1 className="text-xl font-bold tracking-tight">MediCare</h1>
              <p className="text-xs text-emerald-200">Hospital Management Platform</p>
            </div>
          </div>

          <div className="mt-14 max-w-md">
            <span className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-emerald-800/80 border border-emerald-700 text-xs font-medium text-emerald-100">
              <ShieldCheck className="w-3.5 h-3.5" /> Role-Based Clinical & Operations Suite
            </span>
            <h2 className="text-3xl lg:text-4xl font-bold mt-5 leading-tight">
              Unified hospital operations built for modern clinical teams.
            </h2>
            <p className="text-emerald-100/85 mt-4 text-sm leading-relaxed">
              Manage patient intake, doctor schedules, consultations, e-prescriptions, pharmacy inventory, diagnostics, billing, and analytics from one secure platform.
            </p>
          </div>
        </div>

        <div className="mt-10 grid grid-cols-2 gap-4 text-xs text-emerald-100/90 border-t border-emerald-800 pt-6">
          <div className="flex items-center gap-2.5">
            <Stethoscope className="w-4 h-4 text-emerald-300 shrink-0" />
            <span>7 Role-Specific Portals</span>
          </div>
          <div className="flex items-center gap-2.5">
            <KeyRound className="w-4 h-4 text-emerald-300 shrink-0" />
            <span>JWT + BCrypt Security</span>
          </div>
        </div>
      </div>

      {/* Form Area */}
      <div className="flex-1 flex items-center justify-center p-6 lg:p-12">
        <div className="w-full max-w-md card-surface p-7 sm:p-8 shadow-sm">
          <div className="flex items-center gap-2 border-b border-slate-100 dark:border-emerald-950 pb-4 mb-6">
            <button
              type="button"
              onClick={() => { setMode('login'); setError(''); setSuccess(''); }}
              className={`px-3.5 py-1.5 rounded-xl text-xs font-semibold transition-colors cursor-pointer ${
                mode === 'login' ? 'bg-emerald-800 text-white' : 'text-slate-600 dark:text-slate-300 hover:bg-emerald-50 dark:hover:bg-emerald-950'
              }`}
            >
              Sign In
            </button>
            <button
              type="button"
              onClick={() => { setMode('register'); setError(''); setSuccess(''); }}
              className={`px-3.5 py-1.5 rounded-xl text-xs font-semibold transition-colors cursor-pointer flex items-center gap-1.5 ${
                mode === 'register' ? 'bg-emerald-800 text-white' : 'text-slate-600 dark:text-slate-300 hover:bg-emerald-50 dark:hover:bg-emerald-950'
              }`}
            >
              <UserPlus className="w-3.5 h-3.5" /> Patient Sign Up
            </button>
            <button
              type="button"
              onClick={() => { setMode('forgot'); setError(''); setSuccess(''); }}
              className={`px-3.5 py-1.5 rounded-xl text-xs font-semibold transition-colors cursor-pointer ${
                mode === 'forgot' || mode === 'reset' ? 'bg-emerald-800 text-white' : 'text-slate-600 dark:text-slate-300 hover:bg-emerald-50 dark:hover:bg-emerald-950'
              }`}
            >
              Reset Password
            </button>
          </div>

          {error && (
            <div className="mb-4 p-3 rounded-xl bg-rose-50 dark:bg-rose-950/50 border border-rose-200 dark:border-rose-800 text-xs text-rose-700 dark:text-rose-300">
              {error}
            </div>
          )}
          {success && (
            <div className="mb-4 p-3 rounded-xl bg-emerald-50 dark:bg-emerald-950/50 border border-emerald-200 dark:border-emerald-800 text-xs text-emerald-800 dark:text-emerald-200">
              {success}
            </div>
          )}

          {mode === 'login' && (
            <>
              <form onSubmit={handleLogin} className="space-y-4">
                <div>
                  <label className="block text-xs font-medium text-slate-600 dark:text-slate-300 mb-1.5">
                    Username or Email
                  </label>
                  <input
                    type="text"
                    required
                    value={username}
                    onChange={(e) => setUsername(e.target.value)}
                    placeholder="Enter username or email"
                    className="input-field"
                  />
                </div>
                <div>
                  <label className="block text-xs font-medium text-slate-600 dark:text-slate-300 mb-1.5">
                    Password
                  </label>
                  <div className="relative">
                    <input
                      type={showPass ? 'text' : 'password'}
                      required
                      value={password}
                      onChange={(e) => setPassword(e.target.value)}
                      placeholder="Enter password"
                      className="input-field pr-10"
                    />
                    <button
                      type="button"
                      onClick={() => setShowPass((s) => !s)}
                      className="absolute right-3 top-2.5 text-slate-400 hover:text-slate-600 cursor-pointer"
                      aria-label="Toggle password visibility"
                    >
                      {showPass ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
                    </button>
                  </div>
                </div>
                <button type="submit" disabled={busy} className="btn-primary w-full py-2.5">
                  {busy ? 'Signing in...' : 'Sign In to MediCare'}
                </button>
              </form>

              <div className="mt-6 pt-5 border-t border-slate-100 dark:border-emerald-950">
                <p className="text-[11px] font-semibold uppercase tracking-wider text-slate-400 mb-2.5">
                  Demo Role Quick-Fill (Fictional Accounts)
                </p>
                <div className="flex flex-wrap gap-1.5">
                  {DEMO_ACCOUNTS.map((acc) => (
                    <button
                      key={acc.username}
                      type="button"
                      onClick={() => {
                        setUsername(acc.username);
                        setPassword(acc.pass);
                      }}
                      className="px-2.5 py-1 rounded-lg text-xs font-medium bg-emerald-50 hover:bg-emerald-100 text-emerald-900 dark:bg-emerald-950/70 dark:text-emerald-200 border border-emerald-200/80 dark:border-emerald-800 cursor-pointer"
                    >
                      {acc.label}
                    </button>
                  ))}
                </div>
              </div>
            </>
          )}

          {mode === 'register' && (
            <form onSubmit={handleRegister} className="space-y-3">
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-medium mb-1">Full Name</label>
                  <input required className="input-field" value={regForm.fullName} onChange={(e) => setRegForm({ ...regForm, fullName: e.target.value })} />
                </div>
                <div>
                  <label className="block text-xs font-medium mb-1">Username</label>
                  <input required className="input-field" value={regForm.username} onChange={(e) => setRegForm({ ...regForm, username: e.target.value })} />
                </div>
              </div>
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-medium mb-1">Email</label>
                  <input type="email" required className="input-field" value={regForm.email} onChange={(e) => setRegForm({ ...regForm, email: e.target.value })} />
                </div>
                <div>
                  <label className="block text-xs font-medium mb-1">Phone</label>
                  <input required className="input-field" value={regForm.phone} onChange={(e) => setRegForm({ ...regForm, phone: e.target.value })} />
                </div>
              </div>
              <div className="grid grid-cols-3 gap-3">
                <div>
                  <label className="block text-xs font-medium mb-1">Date of Birth</label>
                  <input type="date" required className="input-field" value={regForm.dateOfBirth} onChange={(e) => setRegForm({ ...regForm, dateOfBirth: e.target.value })} />
                </div>
                <div>
                  <label className="block text-xs font-medium mb-1">Gender</label>
                  <select className="input-field" value={regForm.gender} onChange={(e) => setRegForm({ ...regForm, gender: e.target.value })}>
                    <option>Male</option>
                    <option>Female</option>
                    <option>Other</option>
                  </select>
                </div>
                <div>
                  <label className="block text-xs font-medium mb-1">Blood Group</label>
                  <select className="input-field" value={regForm.bloodGroup} onChange={(e) => setRegForm({ ...regForm, bloodGroup: e.target.value })}>
                    {['O+', 'O-', 'A+', 'A-', 'B+', 'B-', 'AB+', 'AB-'].map((b) => <option key={b}>{b}</option>)}
                  </select>
                </div>
              </div>
              <div>
                <label className="block text-xs font-medium mb-1">Password (min 6 chars)</label>
                <input type="password" required minLength={6} className="input-field" value={regForm.password} onChange={(e) => setRegForm({ ...regForm, password: e.target.value })} />
              </div>
              <button type="submit" disabled={busy} className="btn-primary w-full py-2.5">
                {busy ? 'Creating Account...' : 'Register Patient Portal Account'}
              </button>
            </form>
          )}

          {mode === 'forgot' && (
            <div className="space-y-4">
              <form onSubmit={handleForgot} className="space-y-3">
                <div>
                  <label className="block text-xs font-medium mb-1">Registered Email Address</label>
                  <input type="email" required className="input-field" value={forgotEmail} onChange={(e) => setForgotEmail(e.target.value)} placeholder="you@example.com" />
                </div>
                <button type="submit" disabled={busy} className="btn-primary w-full">
                  Generate Reset Token
                </button>
              </form>
              <button type="button" onClick={() => setMode('reset')} className="text-xs text-emerald-800 dark:text-emerald-300 font-medium hover:underline cursor-pointer">
                Already have a reset token? Enter it here →
              </button>
            </div>
          )}

          {mode === 'reset' && (
            <form onSubmit={handleReset} className="space-y-3">
              <div>
                <label className="block text-xs font-medium mb-1">Reset Token</label>
                <input required className="input-field" value={resetForm.token} onChange={(e) => setResetForm({ ...resetForm, token: e.target.value })} />
              </div>
              <div>
                <label className="block text-xs font-medium mb-1">New Password</label>
                <input type="password" required minLength={6} className="input-field" value={resetForm.newPassword} onChange={(e) => setResetForm({ ...resetForm, newPassword: e.target.value })} />
              </div>
              <button type="submit" disabled={busy} className="btn-primary w-full">
                Confirm Password Reset
              </button>
            </form>
          )}
        </div>
      </div>
    </div>
  );
}
