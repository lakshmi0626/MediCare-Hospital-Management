import { useEffect, useState } from 'react';
import { useParams } from 'react-router-dom';
import { Download, FileUp } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import api, { downloadProtectedFile } from '../services/api';
import StatusBadge from '../components/StatusBadge';
import { extractErrorMessage, formatCurrency, formatDate, formatDateTime } from '../utils/format';

export default function PatientProfilePage() {
  const { id } = useParams();
  const { user } = useAuth();
  const targetPatientId = id || user?.patientId;

  const [history, setHistory] = useState(null);
  const [tab, setTab] = useState('medical');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [docFile, setDocFile] = useState(null);
  const [docTitle, setDocTitle] = useState('');
  const [docType, setDocType] = useState('MEDICAL_RECORD');
  const [uploading, setUploading] = useState(false);

  const loadHistory = () => {
    if (!targetPatientId) {
      setLoading(false);
      return;
    }
    setLoading(true);
    api
      .get(`/patients/${targetPatientId}/history`)
      .then((res) => setHistory(res.data))
      .catch((err) => setError(extractErrorMessage(err)))
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    loadHistory();
  }, [targetPatientId]);

  const handleUpload = async (e) => {
    e.preventDefault();
    if (!docFile) return;
    setUploading(true);
    setError('');
    try {
      const formData = new FormData();
      formData.append('file', docFile);
      formData.append('title', docTitle || docFile.name);
      formData.append('documentType', docType);
      await api.post(`/patients/${targetPatientId}/documents`, formData, {
        headers: { 'Content-Type': 'multipart/form-data' },
      });
      setDocFile(null);
      setDocTitle('');
      loadHistory();
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setUploading(false);
    }
  };

  if (loading) return <div className="p-8 text-center text-sm text-slate-500">Loading patient record...</div>;
  if (!history) return <div className="card-surface p-6 text-sm text-rose-600">{error || 'Patient profile not found.'}</div>;

  const { patient, appointments, medicalRecords, vitalSigns, prescriptions, labTests, invoices, documents } = history;

  const tabs = [
    { id: 'medical', label: `Medical History (${medicalRecords.length})` },
    { id: 'vitals', label: `Vital Signs (${vitalSigns.length})` },
    { id: 'appointments', label: `Appointments (${appointments.length})` },
    { id: 'prescriptions', label: `Prescriptions (${prescriptions.length})` },
    { id: 'labs', label: `Lab Reports (${labTests.length})` },
    { id: 'invoices', label: `Invoices (${invoices.length})` },
    { id: 'documents', label: `Documents (${documents.length})` },
  ];

  return (
    <div className="space-y-6">
      {error && <div className="p-3 rounded-xl bg-rose-50 text-rose-700 text-xs">{error}</div>}

      <div className="card-surface p-6">
        <div className="flex flex-col md:flex-row md:items-center justify-between gap-4">
          <div>
            <span className="font-mono text-xs font-semibold px-2.5 py-1 rounded-lg bg-emerald-50 text-emerald-800 dark:bg-emerald-950 dark:text-emerald-300">
              {patient.patientCode}
            </span>
            <h1 className="text-2xl font-bold mt-2">{patient.fullName}</h1>
            <p className="text-sm text-slate-500">
              {patient.gender} · DOB: {formatDate(patient.dateOfBirth)} · Blood Group: <strong className="text-emerald-800 dark:text-emerald-300">{patient.bloodGroup || 'N/A'}</strong>
            </p>
          </div>
          <div className="text-sm text-slate-600 dark:text-slate-300 space-y-1">
            <p><strong>Phone:</strong> {patient.phone}</p>
            <p><strong>Email:</strong> {patient.email || '—'}</p>
            <p><strong>Emergency:</strong> {patient.emergencyContactName || '—'} ({patient.emergencyContactPhone || '—'})</p>
          </div>
        </div>
        {(patient.allergies || patient.chronicConditions) && (
          <div className="mt-4 pt-4 border-t border-slate-100 dark:border-emerald-950 grid sm:grid-cols-2 gap-3 text-xs">
            <div className="p-3 rounded-xl bg-amber-50/70 dark:bg-amber-950/30">
              <span className="font-semibold text-amber-900 dark:text-amber-300">Allergies:</span> {patient.allergies || 'None reported'}
            </div>
            <div className="p-3 rounded-xl bg-emerald-50/70 dark:bg-emerald-950/30">
              <span className="font-semibold text-emerald-900 dark:text-emerald-300">Chronic Conditions:</span> {patient.chronicConditions || 'None reported'}
            </div>
          </div>
        )}
      </div>

      <div className="flex flex-wrap gap-2">
        {tabs.map((t) => (
          <button
            key={t.id}
            type="button"
            onClick={() => setTab(t.id)}
            className={`px-3.5 py-2 rounded-xl text-xs font-semibold transition-colors cursor-pointer ${
              tab === t.id
                ? 'bg-emerald-800 text-white'
                : 'bg-white dark:bg-[#111E19] border border-slate-200 dark:border-emerald-950 text-slate-600 dark:text-slate-300 hover:bg-emerald-50'
            }`}
          >
            {t.label}
          </button>
        ))}
      </div>

      <div className="card-surface p-5">
        {tab === 'medical' && (
          <div className="space-y-3">
            {medicalRecords.length === 0 ? <p className="text-sm text-slate-500">No medical consultation records yet.</p> : medicalRecords.map((m) => (
              <div key={m.id} className="p-4 rounded-xl border border-slate-100 dark:border-emerald-950 space-y-1.5">
                <div className="flex justify-between items-center">
                  <span className="font-semibold text-sm text-emerald-800 dark:text-emerald-300">{m.diagnosis}</span>
                  <span className="text-xs text-slate-500">{formatDateTime(m.visitDate)} · {m.doctorName}</span>
                </div>
                <p className="text-xs text-slate-600 dark:text-slate-300"><strong>Symptoms:</strong> {m.symptoms || '—'}</p>
                <p className="text-xs text-slate-600 dark:text-slate-300"><strong>Treatment:</strong> {m.treatmentNotes || '—'}</p>
                {m.followUpDate && <p className="text-xs text-emerald-700 font-medium">Follow-up: {formatDate(m.followUpDate)}</p>}
              </div>
            ))}
          </div>
        )}

        {tab === 'vitals' && (
          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <thead>
                <tr className="text-left text-xs text-slate-500 border-b border-slate-100 dark:border-emerald-950">
                  <th className="pb-2">Recorded</th><th className="pb-2">Temp</th><th className="pb-2">BP</th><th className="pb-2">Pulse</th><th className="pb-2">SpO2</th><th className="pb-2">Notes</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-emerald-950">
                {vitalSigns.map((v) => (
                  <tr key={v.id}>
                    <td className="py-2.5 text-xs">{formatDateTime(v.recordedAt)}</td>
                    <td className="py-2.5">{v.temperatureCelsius ? `${v.temperatureCelsius} °C` : '—'}</td>
                    <td className="py-2.5">{v.bloodPressureSystolic ? `${v.bloodPressureSystolic}/${v.bloodPressureDiastolic}` : '—'}</td>
                    <td className="py-2.5">{v.pulseRate ? `${v.pulseRate} bpm` : '—'}</td>
                    <td className="py-2.5">{v.oxygenSaturation ? `${v.oxygenSaturation}%` : '—'}</td>
                    <td className="py-2.5 text-xs text-slate-500">{v.careNotes || '—'}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        {tab === 'appointments' && (
          <div className="space-y-2.5">
            {appointments.map((a) => (
              <div key={a.id} className="flex flex-wrap justify-between items-center p-3 rounded-xl border border-slate-100 dark:border-emerald-950">
                <div>
                  <p className="text-sm font-semibold">{a.doctorName} ({a.departmentName})</p>
                  <p className="text-xs text-slate-500">{a.appointmentCode} · {formatDate(a.appointmentDate)} {a.startTime?.slice(0, 5)}</p>
                </div>
                <StatusBadge status={a.status} />
              </div>
            ))}
          </div>
        )}

        {tab === 'prescriptions' && (
          <div className="space-y-3">
            {prescriptions.map((rx) => (
              <div key={rx.id} className="flex flex-wrap justify-between items-center p-3.5 rounded-xl border border-slate-100 dark:border-emerald-950 gap-3">
                <div>
                  <p className="text-sm font-semibold">{rx.prescriptionCode} — {rx.doctorName}</p>
                  <p className="text-xs text-slate-500">{formatDate(rx.prescriptionDate)} · {rx.items.length} medicines</p>
                </div>
                <button
                  type="button"
                  onClick={() => downloadProtectedFile(`/prescriptions/${rx.id}/pdf`, `${rx.prescriptionCode}.pdf`)}
                  className="btn-secondary text-xs py-1.5"
                >
                  <Download className="w-3.5 h-3.5" /> Prescription PDF
                </button>
              </div>
            ))}
          </div>
        )}

        {tab === 'labs' && (
          <div className="space-y-3">
            {labTests.map((lt) => (
              <div key={lt.id} className="flex flex-wrap justify-between items-center p-3.5 rounded-xl border border-slate-100 dark:border-emerald-950 gap-3">
                <div>
                  <p className="text-sm font-semibold">{lt.testName} ({lt.requestCode})</p>
                  <p className="text-xs text-slate-500">Result: {lt.result ? lt.result.resultValue : 'Pending'}</p>
                </div>
                <div className="flex items-center gap-2">
                  <StatusBadge status={lt.status} />
                  <button
                    type="button"
                    onClick={() => downloadProtectedFile(`/lab/requests/${lt.id}/pdf`, `${lt.requestCode}.pdf`)}
                    className="btn-secondary text-xs py-1.5"
                  >
                    <Download className="w-3.5 h-3.5" /> Report PDF
                  </button>
                </div>
              </div>
            ))}
          </div>
        )}

        {tab === 'invoices' && (
          <div className="space-y-3">
            {invoices.map((inv) => (
              <div key={inv.id} className="flex flex-wrap justify-between items-center p-3.5 rounded-xl border border-slate-100 dark:border-emerald-950 gap-3">
                <div>
                  <p className="text-sm font-semibold">{inv.invoiceNumber} — Total: {formatCurrency(inv.totalAmount)}</p>
                  <p className="text-xs text-slate-500">Outstanding: {formatCurrency(inv.outstandingBalance)} · Issued {formatDate(inv.issueDate)}</p>
                </div>
                <div className="flex items-center gap-2">
                  <StatusBadge status={inv.status} />
                  <button
                    type="button"
                    onClick={() => downloadProtectedFile(`/billing/invoices/${inv.id}/pdf`, `${inv.invoiceNumber}.pdf`)}
                    className="btn-secondary text-xs py-1.5"
                  >
                    <Download className="w-3.5 h-3.5" /> Invoice PDF
                  </button>
                </div>
              </div>
            ))}
          </div>
        )}

        {tab === 'documents' && (
          <div className="space-y-5">
            <form onSubmit={handleUpload} className="p-4 rounded-xl bg-emerald-50/50 dark:bg-emerald-950/30 grid sm:grid-cols-4 gap-3 items-end">
              <div>
                <label className="block text-xs font-medium mb-1">Document Title</label>
                <input className="input-field" placeholder="e.g. ECG Scan" value={docTitle} onChange={(e) => setDocTitle(e.target.value)} />
              </div>
              <div>
                <label className="block text-xs font-medium mb-1">Type</label>
                <select className="input-field" value={docType} onChange={(e) => setDocType(e.target.value)}>
                  <option value="MEDICAL_RECORD">Medical Record</option>
                  <option value="LAB_EXTERNAL">External Lab Report</option>
                  <option value="IMAGING">Imaging / Scan</option>
                  <option value="INSURANCE">Insurance / ID</option>
                </select>
              </div>
              <div>
                <label className="block text-xs font-medium mb-1">File (PDF/Image, max 10MB)</label>
                <input type="file" required accept=".pdf,.png,.jpg,.jpeg,.webp" onChange={(e) => setDocFile(e.target.files?.[0] || null)} className="text-xs w-full" />
              </div>
              <button type="submit" disabled={uploading} className="btn-primary">
                <FileUp className="w-4 h-4" /> {uploading ? 'Uploading...' : 'Upload'}
              </button>
            </form>

            <div className="space-y-2.5">
              {documents.map((d) => (
                <div key={d.id} className="flex justify-between items-center p-3 rounded-xl border border-slate-100 dark:border-emerald-950">
                  <div>
                    <p className="text-sm font-medium">{d.title}</p>
                    <p className="text-xs text-slate-500">{d.documentType} · {d.fileName} · Uploaded by {d.uploadedByName}</p>
                  </div>
                  <button
                    type="button"
                    onClick={() => downloadProtectedFile(`/patients/documents/${d.id}/download`, d.fileName)}
                    className="btn-outline text-xs py-1.5"
                  >
                    <Download className="w-3.5 h-3.5" /> Download
                  </button>
                </div>
              ))}
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
