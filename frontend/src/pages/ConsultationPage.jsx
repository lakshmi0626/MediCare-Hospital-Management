import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { ClipboardPlus, FlaskConical, HeartPulse, Plus, Trash2 } from 'lucide-react';
import api from '../services/api';
import StatusBadge from '../components/StatusBadge';
import { extractErrorMessage, formatDate, formatDateTime } from '../utils/format';

export default function ConsultationPage() {
  const [searchParams] = useSearchParams();
  const [appointments, setAppointments] = useState([]);
  const [patients, setPatients] = useState([]);
  const [medicines, setMedicines] = useState([]);
  const [labCatalog, setLabCatalog] = useState([]);

  const [selectedPatientId, setSelectedPatientId] = useState(searchParams.get('patientId') || '');
  const [selectedAppointmentId, setSelectedAppointmentId] = useState(searchParams.get('appointmentId') || '');
  const [patientHistory, setPatientHistory] = useState(null);

  const [vitalsForm, setVitalsForm] = useState({
    temperatureCelsius: '37.0',
    bloodPressureSystolic: '120',
    bloodPressureDiastolic: '80',
    pulseRate: '76',
    oxygenSaturation: '98',
    weightKg: '70',
    careNotes: '',
  });

  const [recordForm, setRecordForm] = useState({
    chiefComplaint: '',
    symptoms: '',
    diagnosis: '',
    treatmentNotes: '',
    followUpDate: '',
    careInstructions: '',
  });

  const [rxNotes, setRxNotes] = useState('');
  const [rxItems, setRxItems] = useState([
    { medicineId: '', medicineName: '', dosage: '500mg', frequency: 'Twice daily (BD)', duration: '5 days', quantity: 10, instructions: 'After food' },
  ]);

  const [labTestId, setLabTestId] = useState('');
  const [labPriority, setLabPriority] = useState('ROUTINE');
  const [labNotes, setLabNotes] = useState('');

  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  useEffect(() => {
    Promise.all([
      api.get('/appointments'),
      api.get('/patients'),
      api.get('/pharmacy/medicines'),
      api.get('/lab/catalog'),
    ]).then(([aptsRes, patRes, medRes, labRes]) => {
      setAppointments(aptsRes.data);
      setPatients(patRes.data);
      setMedicines(medRes.data);
      setLabCatalog(labRes.data);
      if (!selectedPatientId && patRes.data[0]) {
        setSelectedPatientId(String(patRes.data[0].id));
      }
      if (labRes.data[0]) setLabTestId(String(labRes.data[0].id));
    });
  }, []);

  const loadHistory = (pid) => {
    if (!pid) return;
    api.get(`/patients/${pid}/history`).then((res) => setPatientHistory(res.data));
  };

  useEffect(() => {
    loadHistory(selectedPatientId);
  }, [selectedPatientId]);

  const handleRecordVitals = async (e) => {
    e.preventDefault();
    setError('');
    setMessage('');
    try {
      await api.post('/clinical/vitals', {
        patientId: Number(selectedPatientId),
        appointmentId: selectedAppointmentId ? Number(selectedAppointmentId) : null,
        temperatureCelsius: Number(vitalsForm.temperatureCelsius),
        bloodPressureSystolic: Number(vitalsForm.bloodPressureSystolic),
        bloodPressureDiastolic: Number(vitalsForm.bloodPressureDiastolic),
        pulseRate: Number(vitalsForm.pulseRate),
        oxygenSaturation: Number(vitalsForm.oxygenSaturation),
        weightKg: Number(vitalsForm.weightKg),
        careNotes: vitalsForm.careNotes,
      });
      setMessage('Vital signs recorded.');
      loadHistory(selectedPatientId);
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  const handleSaveConsultation = async (e) => {
    e.preventDefault();
    setError('');
    setMessage('');
    try {
      await api.post('/clinical/medical-records', {
        patientId: Number(selectedPatientId),
        appointmentId: selectedAppointmentId ? Number(selectedAppointmentId) : null,
        ...recordForm,
        followUpDate: recordForm.followUpDate || null,
      });
      setMessage('Consultation medical record saved and appointment marked completed.');
      setRecordForm({ chiefComplaint: '', symptoms: '', diagnosis: '', treatmentNotes: '', followUpDate: '', careInstructions: '' });
      loadHistory(selectedPatientId);
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  const handleCreatePrescription = async (e) => {
    e.preventDefault();
    setError('');
    setMessage('');
    try {
      const items = rxItems.map((it) => ({
        medicineId: it.medicineId ? Number(it.medicineId) : null,
        medicineName: it.medicineName,
        dosage: it.dosage,
        frequency: it.frequency,
        duration: it.duration,
        quantity: Number(it.quantity),
        instructions: it.instructions,
      }));
      await api.post('/prescriptions', {
        patientId: Number(selectedPatientId),
        appointmentId: selectedAppointmentId ? Number(selectedAppointmentId) : null,
        notes: rxNotes,
        items,
      });
      setMessage('Prescription issued successfully.');
      setRxNotes('');
      loadHistory(selectedPatientId);
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  const handleRequestLab = async (e) => {
    e.preventDefault();
    setError('');
    setMessage('');
    try {
      await api.post('/lab/requests', {
        patientId: Number(selectedPatientId),
        appointmentId: selectedAppointmentId ? Number(selectedAppointmentId) : null,
        catalogTestId: Number(labTestId),
        priority: labPriority,
        clinicalNotes: labNotes,
      });
      setMessage('Laboratory test requested.');
      setLabNotes('');
      loadHistory(selectedPatientId);
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col md:flex-row md:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold">Doctor Consultation Workspace</h1>
          <p className="text-sm text-slate-500">Review patient history, record vitals, diagnose, prescribe, and order diagnostics</p>
        </div>
        <div className="flex flex-wrap gap-2">
          <select
            className="input-field w-64"
            value={selectedPatientId}
            onChange={(e) => {
              setSelectedPatientId(e.target.value);
              setSelectedAppointmentId('');
            }}
          >
            <option value="">Select Patient</option>
            {patients.map((p) => (
              <option key={p.id} value={p.id}>{p.patientCode} — {p.fullName}</option>
            ))}
          </select>
          <select
            className="input-field w-64"
            value={selectedAppointmentId}
            onChange={(e) => {
              setSelectedAppointmentId(e.target.value);
              const apt = appointments.find((a) => String(a.id) === e.target.value);
              if (apt) setSelectedPatientId(String(apt.patientId));
            }}
          >
            <option value="">Link Appointment (optional)</option>
            {appointments.filter((a) => a.status !== 'CANCELLED').map((a) => (
              <option key={a.id} value={a.id}>{a.appointmentCode} · {a.patientName} ({formatDate(a.appointmentDate)})</option>
            ))}
          </select>
        </div>
      </div>

      {message && <div className="p-3 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs font-medium">{message}</div>}
      {error && <div className="p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs">{error}</div>}

      {patientHistory && (
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
          {/* Left column: Patient clinical summary & history */}
          <div className="space-y-4">
            <div className="card-surface p-5">
              <div className="flex items-center justify-between">
                <h2 className="font-semibold text-base">{patientHistory.patient.fullName}</h2>
                <span className="text-xs font-mono bg-emerald-50 text-emerald-800 px-2 py-0.5 rounded-md">
                  {patientHistory.patient.bloodGroup || 'N/A'}
                </span>
              </div>
              <p className="text-xs text-slate-500 mt-1">
                {patientHistory.patient.patientCode} · {patientHistory.patient.gender} · DOB {formatDate(patientHistory.patient.dateOfBirth)}
              </p>
              <div className="mt-3 text-xs space-y-1 text-slate-600 dark:text-slate-300">
                <p><strong>Allergies:</strong> {patientHistory.patient.allergies || 'None'}</p>
                <p><strong>Chronic:</strong> {patientHistory.patient.chronicConditions || 'None'}</p>
              </div>
            </div>

            <div className="card-surface p-5">
              <h3 className="text-sm font-semibold mb-3">Recent Vital Signs</h3>
              <div className="space-y-2 max-h-52 overflow-y-auto">
                {patientHistory.vitalSigns.slice(0, 4).map((v) => (
                  <div key={v.id} className="p-2.5 rounded-xl bg-emerald-50/40 dark:bg-emerald-950/30 text-xs">
                    <p className="font-semibold">{formatDateTime(v.recordedAt)}</p>
                    <p className="text-slate-600 dark:text-slate-300 mt-0.5">
                      BP: {v.bloodPressureSystolic}/{v.bloodPressureDiastolic} · Temp: {v.temperatureCelsius}°C · Pulse: {v.pulseRate} · SpO2: {v.oxygenSaturation}%
                    </p>
                  </div>
                ))}
              </div>
            </div>

            <div className="card-surface p-5">
              <h3 className="text-sm font-semibold mb-3">Prior Diagnoses</h3>
              <div className="space-y-2 max-h-56 overflow-y-auto">
                {patientHistory.medicalRecords.map((m) => (
                  <div key={m.id} className="p-2.5 rounded-xl border border-slate-100 dark:border-emerald-950 text-xs">
                    <p className="font-semibold text-emerald-800 dark:text-emerald-300">{m.diagnosis}</p>
                    <p className="text-slate-500">{formatDate(m.visitDate)} · {m.doctorName}</p>
                  </div>
                ))}
              </div>
            </div>
          </div>

          {/* Right 2 columns: Active Clinical Actions */}
          <div className="lg:col-span-2 space-y-6">
            {/* Record Vitals */}
            <form onSubmit={handleRecordVitals} className="card-surface p-5 space-y-3">
              <h2 className="text-sm font-semibold flex items-center gap-2 text-emerald-900 dark:text-emerald-300">
                <HeartPulse className="w-4 h-4" /> Record Consultation Vitals
              </h2>
              <div className="grid grid-cols-2 sm:grid-cols-6 gap-2.5">
                <div><label className="text-[11px] text-slate-500">Temp (°C)</label><input type="number" step="0.1" className="input-field" value={vitalsForm.temperatureCelsius} onChange={(e) => setVitalsForm({ ...vitalsForm, temperatureCelsius: e.target.value })} /></div>
                <div><label className="text-[11px] text-slate-500">BP Sys</label><input type="number" className="input-field" value={vitalsForm.bloodPressureSystolic} onChange={(e) => setVitalsForm({ ...vitalsForm, bloodPressureSystolic: e.target.value })} /></div>
                <div><label className="text-[11px] text-slate-500">BP Dia</label><input type="number" className="input-field" value={vitalsForm.bloodPressureDiastolic} onChange={(e) => setVitalsForm({ ...vitalsForm, bloodPressureDiastolic: e.target.value })} /></div>
                <div><label className="text-[11px] text-slate-500">Pulse</label><input type="number" className="input-field" value={vitalsForm.pulseRate} onChange={(e) => setVitalsForm({ ...vitalsForm, pulseRate: e.target.value })} /></div>
                <div><label className="text-[11px] text-slate-500">SpO2 %</label><input type="number" className="input-field" value={vitalsForm.oxygenSaturation} onChange={(e) => setVitalsForm({ ...vitalsForm, oxygenSaturation: e.target.value })} /></div>
                <div><label className="text-[11px] text-slate-500">Weight (kg)</label><input type="number" step="0.1" className="input-field" value={vitalsForm.weightKg} onChange={(e) => setVitalsForm({ ...vitalsForm, weightKg: e.target.value })} /></div>
              </div>
              <div className="flex justify-end">
                <button type="submit" className="btn-secondary text-xs">Save Vitals</button>
              </div>
            </form>

            {/* Consultation Diagnosis & Notes */}
            <form onSubmit={handleSaveConsultation} className="card-surface p-5 space-y-3">
              <h2 className="text-sm font-semibold">Clinical Assessment & Diagnosis</h2>
              <div className="grid sm:grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-medium mb-1">Chief Complaint</label>
                  <input className="input-field" value={recordForm.chiefComplaint} onChange={(e) => setRecordForm({ ...recordForm, chiefComplaint: e.target.value })} />
                </div>
                <div>
                  <label className="block text-xs font-medium mb-1">Diagnosis *</label>
                  <input required className="input-field" value={recordForm.diagnosis} onChange={(e) => setRecordForm({ ...recordForm, diagnosis: e.target.value })} placeholder="Primary clinical diagnosis" />
                </div>
              </div>
              <div className="grid sm:grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-medium mb-1">Symptoms</label>
                  <textarea rows={2} className="input-field" value={recordForm.symptoms} onChange={(e) => setRecordForm({ ...recordForm, symptoms: e.target.value })} />
                </div>
                <div>
                  <label className="block text-xs font-medium mb-1">Treatment Notes</label>
                  <textarea rows={2} className="input-field" value={recordForm.treatmentNotes} onChange={(e) => setRecordForm({ ...recordForm, treatmentNotes: e.target.value })} />
                </div>
              </div>
              <div className="grid sm:grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-medium mb-1">Follow-up Visit Date</label>
                  <input type="date" className="input-field" value={recordForm.followUpDate} onChange={(e) => setRecordForm({ ...recordForm, followUpDate: e.target.value })} />
                </div>
                <div>
                  <label className="block text-xs font-medium mb-1">Patient Care Instructions</label>
                  <input className="input-field" value={recordForm.careInstructions} onChange={(e) => setRecordForm({ ...recordForm, careInstructions: e.target.value })} />
                </div>
              </div>
              <div className="flex justify-end">
                <button type="submit" className="btn-primary">Save Medical Record</button>
              </div>
            </form>

            {/* Create Prescription */}
            <form onSubmit={handleCreatePrescription} className="card-surface p-5 space-y-3">
              <div className="flex items-center justify-between">
                <h2 className="text-sm font-semibold flex items-center gap-2">
                  <ClipboardPlus className="w-4 h-4 text-emerald-700" /> Create Prescription
                </h2>
                <button
                  type="button"
                  onClick={() => setRxItems([...rxItems, { medicineId: '', medicineName: '', dosage: '500mg', frequency: 'OD', duration: '5 days', quantity: 5, instructions: '' }])}
                  className="btn-secondary text-xs py-1"
                >
                  <Plus className="w-3.5 h-3.5" /> Add Medicine
                </button>
              </div>

              <div className="space-y-2.5">
                {rxItems.map((item, idx) => (
                  <div key={idx} className="p-3 rounded-xl bg-emerald-50/40 dark:bg-emerald-950/30 grid sm:grid-cols-6 gap-2 items-end">
                    <div className="sm:col-span-2">
                      <label className="text-[11px] font-medium">Medicine *</label>
                      <select
                        required
                        className="input-field"
                        value={item.medicineId}
                        onChange={(e) => {
                          const med = medicines.find((m) => String(m.id) === e.target.value);
                          const copy = [...rxItems];
                          copy[idx] = { ...copy[idx], medicineId: e.target.value, medicineName: med ? med.name : '' };
                          setRxItems(copy);
                        }}
                      >
                        <option value="">Select medicine</option>
                        {medicines.map((m) => <option key={m.id} value={m.id}>{m.name} (Stock: {m.availableStock})</option>)}
                      </select>
                    </div>
                    <div>
                      <label className="text-[11px] font-medium">Dosage</label>
                      <input required className="input-field" value={item.dosage} onChange={(e) => { const c = [...rxItems]; c[idx].dosage = e.target.value; setRxItems(c); }} />
                    </div>
                    <div>
                      <label className="text-[11px] font-medium">Frequency</label>
                      <input required className="input-field" value={item.frequency} onChange={(e) => { const c = [...rxItems]; c[idx].frequency = e.target.value; setRxItems(c); }} />
                    </div>
                    <div>
                      <label className="text-[11px] font-medium">Duration / Qty</label>
                      <div className="flex gap-1">
                        <input required className="input-field" value={item.duration} onChange={(e) => { const c = [...rxItems]; c[idx].duration = e.target.value; setRxItems(c); }} />
                        <input type="number" min={1} className="input-field w-16" value={item.quantity} onChange={(e) => { const c = [...rxItems]; c[idx].quantity = e.target.value; setRxItems(c); }} />
                      </div>
                    </div>
                    <div className="flex gap-1">
                      <input placeholder="Instructions" className="input-field" value={item.instructions} onChange={(e) => { const c = [...rxItems]; c[idx].instructions = e.target.value; setRxItems(c); }} />
                      {rxItems.length > 1 && (
                        <button type="button" onClick={() => setRxItems(rxItems.filter((_, i) => i !== idx))} className="p-2 text-rose-600 cursor-pointer">
                          <Trash2 className="w-4 h-4" />
                        </button>
                      )}
                    </div>
                  </div>
                ))}
              </div>
              <div className="flex gap-3 items-center">
                <input className="input-field flex-1" placeholder="Prescription notes..." value={rxNotes} onChange={(e) => setRxNotes(e.target.value)} />
                <button type="submit" className="btn-primary whitespace-nowrap">Issue Prescription</button>
              </div>
            </form>

            {/* Request Lab Test */}
            <form onSubmit={handleRequestLab} className="card-surface p-5 space-y-3">
              <h2 className="text-sm font-semibold flex items-center gap-2">
                <FlaskConical className="w-4 h-4 text-emerald-700" /> Order Laboratory Investigation
              </h2>
              <div className="grid sm:grid-cols-3 gap-3">
                <select required className="input-field" value={labTestId} onChange={(e) => setLabTestId(e.target.value)}>
                  {labCatalog.map((c) => <option key={c.id} value={c.id}>{c.name} ({c.category})</option>)}
                </select>
                <select className="input-field" value={labPriority} onChange={(e) => setLabPriority(e.target.value)}>
                  <option value="ROUTINE">Routine</option>
                  <option value="URGENT">Urgent</option>
                  <option value="STAT">STAT</option>
                </select>
                <input className="input-field" placeholder="Clinical notes for lab..." value={labNotes} onChange={(e) => setLabNotes(e.target.value)} />
              </div>
              <div className="flex justify-between items-center pt-1">
                <div className="flex gap-2">
                  {patientHistory.labTests.slice(0, 2).map((l) => (
                    <span key={l.id} className="text-xs text-slate-500 flex items-center gap-1">
                      {l.testName}: <StatusBadge status={l.status} />
                    </span>
                  ))}
                </div>
                <button type="submit" className="btn-secondary">Request Lab Test</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
