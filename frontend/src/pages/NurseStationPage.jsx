import { useEffect, useState } from 'react';
import { Activity, BedDouble, HeartPulse, Plus } from 'lucide-react';
import api from '../services/api';
import Modal from '../components/Modal';
import StatusBadge from '../components/StatusBadge';
import { extractErrorMessage, formatDateTime } from '../utils/format';

export default function NurseStationPage() {
  const [admissions, setAdmissions] = useState([]);
  const [patients, setPatients] = useState([]);
  const [doctors, setDoctors] = useState([]);
  const [selectedPatientId, setSelectedPatientId] = useState('');
  const [vitalsList, setVitalsList] = useState([]);
  const [instructions, setInstructions] = useState([]);

  const [vitalsForm, setVitalsForm] = useState({
    patientId: '',
    temperatureCelsius: '36.9',
    bloodPressureSystolic: '120',
    bloodPressureDiastolic: '80',
    pulseRate: '75',
    oxygenSaturation: '98',
    respiratoryRate: '16',
    careNotes: '',
  });

  const [admitModal, setAdmitModal] = useState(false);
  const [admitForm, setAdmitForm] = useState({ patientId: '', doctorId: '', wardName: 'General Ward', bedNumber: 'GW-105', reason: '', careNotes: '' });
  const [editingAdm, setEditingAdm] = useState(null);
  const [careNoteDraft, setCareNoteDraft] = useState('');
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  const loadData = () => {
    Promise.all([
      api.get('/admissions'),
      api.get('/patients'),
      api.get('/doctors'),
    ]).then(([admRes, patRes, docRes]) => {
      setAdmissions(admRes.data);
      setPatients(patRes.data);
      setDoctors(docRes.data);
      const firstId = patRes.data[0]?.id ? String(patRes.data[0].id) : '';
      if (!selectedPatientId && firstId) {
        setSelectedPatientId(firstId);
        setVitalsForm((v) => ({ ...v, patientId: firstId }));
      }
    });
  };

  useEffect(() => {
    loadData();
  }, []);

  useEffect(() => {
    if (!selectedPatientId) return;
    Promise.all([
      api.get(`/clinical/vitals/patient/${selectedPatientId}`),
      api.get(`/prescriptions?patientId=${selectedPatientId}`),
    ]).then(([vRes, rxRes]) => {
      setVitalsList(vRes.data);
      setInstructions(rxRes.data);
    });
  }, [selectedPatientId]);

  const handleSaveVitals = async (e) => {
    e.preventDefault();
    setError('');
    setMessage('');
    try {
      await api.post('/clinical/vitals', {
        patientId: Number(selectedPatientId),
        temperatureCelsius: Number(vitalsForm.temperatureCelsius),
        bloodPressureSystolic: Number(vitalsForm.bloodPressureSystolic),
        bloodPressureDiastolic: Number(vitalsForm.bloodPressureDiastolic),
        pulseRate: Number(vitalsForm.pulseRate),
        oxygenSaturation: Number(vitalsForm.oxygenSaturation),
        respiratoryRate: Number(vitalsForm.respiratoryRate),
        careNotes: vitalsForm.careNotes,
      });
      setMessage('Patient vital signs recorded.');
      const vRes = await api.get(`/clinical/vitals/patient/${selectedPatientId}`);
      setVitalsList(vRes.data);
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  const handleAdmit = async (e) => {
    e.preventDefault();
    setError('');
    try {
      await api.post('/admissions', {
        ...admitForm,
        patientId: Number(admitForm.patientId),
        doctorId: admitForm.doctorId ? Number(admitForm.doctorId) : null,
      });
      setAdmitModal(false);
      loadData();
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  const handleUpdateCare = async (admId, status) => {
    await api.patch(`/admissions/${admId}/care-notes`, { careNotes: careNoteDraft, status });
    setEditingAdm(null);
    loadData();
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold">Nurse Station & Inpatient Care</h1>
          <p className="text-sm text-slate-500">Record patient vital signs, review doctor instructions, and manage ward care notes</p>
        </div>
        <button type="button" onClick={() => setAdmitModal(true)} className="btn-primary">
          <Plus className="w-4 h-4" /> Admit Patient
        </button>
      </div>

      {message && <div className="p-3 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs">{message}</div>}
      {error && <div className="p-3 rounded-xl bg-rose-50 text-rose-700 text-xs">{error}</div>}

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* Vitals Recording */}
        <form onSubmit={handleSaveVitals} className="card-surface p-5 space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="text-sm font-semibold flex items-center gap-2">
              <HeartPulse className="w-4 h-4 text-emerald-700" /> Record Patient Vital Signs
            </h2>
            <select
              className="input-field w-56"
              value={selectedPatientId}
              onChange={(e) => setSelectedPatientId(e.target.value)}
            >
              {patients.map((p) => (
                <option key={p.id} value={p.id}>{p.patientCode} — {p.fullName}</option>
              ))}
            </select>
          </div>

          <div className="grid grid-cols-2 sm:grid-cols-3 gap-3">
            <div><label className="text-xs font-medium">Temperature (°C)</label><input type="number" step="0.1" className="input-field mt-1" value={vitalsForm.temperatureCelsius} onChange={(e) => setVitalsForm({ ...vitalsForm, temperatureCelsius: e.target.value })} /></div>
            <div><label className="text-xs font-medium">BP Systolic</label><input type="number" className="input-field mt-1" value={vitalsForm.bloodPressureSystolic} onChange={(e) => setVitalsForm({ ...vitalsForm, bloodPressureSystolic: e.target.value })} /></div>
            <div><label className="text-xs font-medium">BP Diastolic</label><input type="number" className="input-field mt-1" value={vitalsForm.bloodPressureDiastolic} onChange={(e) => setVitalsForm({ ...vitalsForm, bloodPressureDiastolic: e.target.value })} /></div>
            <div><label className="text-xs font-medium">Pulse Rate (bpm)</label><input type="number" className="input-field mt-1" value={vitalsForm.pulseRate} onChange={(e) => setVitalsForm({ ...vitalsForm, pulseRate: e.target.value })} /></div>
            <div><label className="text-xs font-medium">SpO2 (%)</label><input type="number" className="input-field mt-1" value={vitalsForm.oxygenSaturation} onChange={(e) => setVitalsForm({ ...vitalsForm, oxygenSaturation: e.target.value })} /></div>
            <div><label className="text-xs font-medium">Resp. Rate</label><input type="number" className="input-field mt-1" value={vitalsForm.respiratoryRate} onChange={(e) => setVitalsForm({ ...vitalsForm, respiratoryRate: e.target.value })} /></div>
          </div>
          <div>
            <label className="text-xs font-medium">Nursing Care Notes</label>
            <textarea rows={2} className="input-field mt-1" value={vitalsForm.careNotes} onChange={(e) => setVitalsForm({ ...vitalsForm, careNotes: e.target.value })} placeholder="Observations, comfort, pain scale..." />
          </div>
          <button type="submit" className="btn-primary w-full">Save Vital Signs</button>
        </form>

        {/* Doctor Instructions & Recent Vitals */}
        <div className="space-y-4">
          <div className="card-surface p-5">
            <h2 className="text-sm font-semibold mb-3 flex items-center gap-2">
              <Activity className="w-4 h-4 text-emerald-700" /> Doctor Medication Instructions
            </h2>
            {instructions.length === 0 ? (
              <p className="text-xs text-slate-500">No active prescriptions for selected patient.</p>
            ) : (
              <div className="space-y-2 max-h-44 overflow-y-auto">
                {instructions.map((rx) => (
                  <div key={rx.id} className="p-3 rounded-xl bg-emerald-50/40 dark:bg-emerald-950/30 text-xs">
                    <p className="font-semibold">{rx.prescriptionCode} ({rx.doctorName})</p>
                    {rx.items.map((it) => (
                      <p key={it.id} className="text-slate-600 dark:text-slate-300 mt-0.5">
                        • {it.medicineName} — {it.dosage}, {it.frequency} ({it.instructions || 'as directed'})
                      </p>
                    ))}
                  </div>
                ))}
              </div>
            )}
          </div>

          <div className="card-surface p-5">
            <h2 className="text-sm font-semibold mb-3">Recent Vitals Log</h2>
            <div className="space-y-2 max-h-48 overflow-y-auto">
              {vitalsList.map((v) => (
                <div key={v.id} className="p-2.5 rounded-xl border border-slate-100 dark:border-emerald-950 text-xs">
                  <div className="flex justify-between">
                    <span className="font-semibold">BP {v.bloodPressureSystolic}/{v.bloodPressureDiastolic} · HR {v.pulseRate} · SpO2 {v.oxygenSaturation}% · {v.temperatureCelsius}°C</span>
                    <span className="text-slate-400">{formatDateTime(v.recordedAt)}</span>
                  </div>
                  {v.careNotes && <p className="text-slate-500 mt-0.5">{v.careNotes}</p>}
                </div>
              ))}
            </div>
          </div>
        </div>
      </div>

      {/* Ward Admissions */}
      <div className="card-surface p-5">
        <h2 className="text-sm font-semibold mb-4 flex items-center gap-2">
          <BedDouble className="w-4 h-4 text-emerald-700" /> Ward & Bed Admissions
        </h2>
        <div className="space-y-3">
          {admissions.map((adm) => (
            <div key={adm.id} className="p-4 rounded-xl border border-slate-100 dark:border-emerald-950 flex flex-col md:flex-row md:items-center justify-between gap-3">
              <div>
                <div className="flex items-center gap-2">
                  <span className="font-mono text-xs font-semibold text-emerald-800">{adm.admissionCode}</span>
                  <span className="font-semibold text-sm">{adm.patientName}</span>
                  <StatusBadge status={adm.status} />
                </div>
                <p className="text-xs text-slate-500 mt-1">
                  Ward: <strong>{adm.wardName}</strong> · Bed: <strong>{adm.bedNumber}</strong> · Doctor: {adm.doctorName || '—'}
                </p>
                <p className="text-xs text-slate-600 dark:text-slate-300 mt-1">Care Notes: {adm.careNotes || '—'}</p>
              </div>
              <div className="flex gap-2">
                {editingAdm === adm.id ? (
                  <div className="flex gap-2 items-center">
                    <input className="input-field w-56" value={careNoteDraft} onChange={(e) => setCareNoteDraft(e.target.value)} />
                    <button type="button" onClick={() => handleUpdateCare(adm.id, adm.status)} className="btn-primary text-xs">Save</button>
                  </div>
                ) : (
                  <>
                    <button
                      type="button"
                      onClick={() => {
                        setEditingAdm(adm.id);
                        setCareNoteDraft(adm.careNotes || '');
                      }}
                      className="btn-secondary text-xs py-1.5"
                    >
                      Update Care Notes
                    </button>
                    {adm.status === 'ADMITTED' && (
                      <button
                        type="button"
                        onClick={() => handleUpdateCare(adm.id, 'DISCHARGED')}
                        className="btn-outline text-xs py-1.5"
                      >
                        Discharge
                      </button>
                    )}
                  </>
                )}
              </div>
            </div>
          ))}
        </div>
      </div>

      <Modal open={admitModal} onClose={() => setAdmitModal(false)} title="Admit Patient to Ward">
        <form onSubmit={handleAdmit} className="space-y-3">
          <div>
            <label className="block text-xs font-medium mb-1">Patient *</label>
            <select required className="input-field" value={admitForm.patientId} onChange={(e) => setAdmitForm({ ...admitForm, patientId: e.target.value })}>
              <option value="">Select patient</option>
              {patients.map((p) => <option key={p.id} value={p.id}>{p.patientCode} — {p.fullName}</option>)}
            </select>
          </div>
          <div>
            <label className="block text-xs font-medium mb-1">Attending Doctor</label>
            <select className="input-field" value={admitForm.doctorId} onChange={(e) => setAdmitForm({ ...admitForm, doctorId: e.target.value })}>
              <option value="">Select doctor</option>
              {doctors.map((d) => <option key={d.id} value={d.id}>{d.fullName}</option>)}
            </select>
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div><label className="block text-xs font-medium mb-1">Ward *</label><input required className="input-field" value={admitForm.wardName} onChange={(e) => setAdmitForm({ ...admitForm, wardName: e.target.value })} /></div>
            <div><label className="block text-xs font-medium mb-1">Bed # *</label><input required className="input-field" value={admitForm.bedNumber} onChange={(e) => setAdmitForm({ ...admitForm, bedNumber: e.target.value })} /></div>
          </div>
          <div><label className="block text-xs font-medium mb-1">Admission Reason</label><input className="input-field" value={admitForm.reason} onChange={(e) => setAdmitForm({ ...admitForm, reason: e.target.value })} /></div>
          <div><label className="block text-xs font-medium mb-1">Initial Care Notes</label><textarea rows={2} className="input-field" value={admitForm.careNotes} onChange={(e) => setAdmitForm({ ...admitForm, careNotes: e.target.value })} /></div>
          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setAdmitModal(false)} className="btn-outline">Cancel</button>
            <button type="submit" className="btn-primary">Confirm Admission</button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
