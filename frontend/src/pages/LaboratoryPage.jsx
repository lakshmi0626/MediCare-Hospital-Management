import { useEffect, useState } from 'react';
import { Download, FileCheck2, FileUp, FlaskConical, Plus } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import api, { downloadProtectedFile } from '../services/api';
import Modal from '../components/Modal';
import StatusBadge from '../components/StatusBadge';
import { extractErrorMessage, formatCurrency, formatDateTime } from '../utils/format';

const LAB_STATUSES = ['REQUESTED', 'SAMPLE_COLLECTED', 'PROCESSING', 'COMPLETED', 'DELIVERED'];

export default function LaboratoryPage() {
  const { user } = useAuth();
  const isLabTechOrAdmin = ['ADMIN', 'LAB_TECH'].includes(user?.role);
  const canRequest = ['ADMIN', 'DOCTOR', 'RECEPTIONIST', 'LAB_TECH'].includes(user?.role);

  const [requests, setRequests] = useState([]);
  const [catalog, setCatalog] = useState([]);
  const [patients, setPatients] = useState([]);
  const [statusFilter, setStatusFilter] = useState('');
  const [tab, setTab] = useState('requests');

  const [reqModal, setReqModal] = useState(false);
  const [reqForm, setReqForm] = useState({ patientId: '', catalogTestId: '', priority: 'ROUTINE', clinicalNotes: '' });

  const [catModal, setCatModal] = useState(false);
  const [catForm, setCatForm] = useState({ testCode: '', name: '', category: 'Biochemistry', sampleType: 'Serum', normalRange: '', unit: '', fee: 500, turnaroundHours: 12 });

  const [resultModal, setResultModal] = useState(false);
  const [activeLab, setActiveLab] = useState(null);
  const [resultForm, setResultForm] = useState({ resultValue: '', referenceRange: '', unit: '', interpretation: 'NORMAL', remarks: '' });
  const [reportFile, setReportFile] = useState(null);

  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  const loadAll = () => {
    api.get('/lab/requests', { params: statusFilter ? { status: statusFilter } : {} }).then((res) => setRequests(res.data));
    api.get('/lab/catalog?activeOnly=false').then((res) => setCatalog(res.data));
    if (canRequest) {
      api.get('/patients').then((res) => setPatients(res.data));
    }
  };

  useEffect(() => {
    loadAll();
  }, [statusFilter]);

  const handleCreateRequest = async (e) => {
    e.preventDefault();
    setError('');
    try {
      await api.post('/lab/requests', {
        patientId: Number(reqForm.patientId),
        catalogTestId: Number(reqForm.catalogTestId),
        priority: reqForm.priority,
        clinicalNotes: reqForm.clinicalNotes,
      });
      setReqModal(false);
      setMessage('Lab test requested.');
      loadAll();
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  const handleCreateCatalog = async (e) => {
    e.preventDefault();
    setError('');
    try {
      await api.post('/lab/catalog', { ...catForm, fee: Number(catForm.fee), turnaroundHours: Number(catForm.turnaroundHours) });
      setCatModal(false);
      setMessage('Test added to catalog.');
      loadAll();
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  const handleStatusUpdate = async (id, status) => {
    await api.patch(`/lab/requests/${id}/status`, { status });
    loadAll();
  };

  const openResultModal = (lt) => {
    setActiveLab(lt);
    setResultForm({
      resultValue: lt.result?.resultValue || '',
      referenceRange: lt.result?.referenceRange || '',
      unit: lt.result?.unit || '',
      interpretation: lt.result?.interpretation || 'NORMAL',
      remarks: lt.result?.remarks || '',
    });
    setReportFile(null);
    setError('');
    setResultModal(true);
  };

  const handleSaveResult = async (e) => {
    e.preventDefault();
    setError('');
    try {
      await api.post(`/lab/requests/${activeLab.id}/results`, resultForm);
      if (reportFile) {
        const fd = new FormData();
        fd.append('file', reportFile);
        await api.post(`/lab/requests/${activeLab.id}/report-file`, fd, { headers: { 'Content-Type': 'multipart/form-data' } });
      }
      setResultModal(false);
      setMessage('Lab result saved and patient notified.');
      loadAll();
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold">Laboratory Management</h1>
          <p className="text-sm text-slate-500">Diagnostic requests, sample tracking, test results, and PDF lab reports</p>
        </div>
        <div className="flex flex-wrap gap-2">
          {canRequest && (
            <button type="button" onClick={() => { setReqForm({ patientId: patients[0]?.id || '', catalogTestId: catalog[0]?.id || '', priority: 'ROUTINE', clinicalNotes: '' }); setError(''); setReqModal(true); }} className="btn-primary">
              <Plus className="w-4 h-4" /> New Lab Request
            </button>
          )}
          {isLabTechOrAdmin && (
            <button type="button" onClick={() => { setError(''); setCatModal(true); }} className="btn-secondary">
              <FlaskConical className="w-4 h-4" /> Add Test Catalog
            </button>
          )}
        </div>
      </div>

      {message && <div className="p-3 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs">{message}</div>}

      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex gap-2">
          <button type="button" onClick={() => setTab('requests')} className={`px-3.5 py-2 rounded-xl text-xs font-semibold cursor-pointer ${tab === 'requests' ? 'bg-emerald-800 text-white' : 'bg-white dark:bg-[#111E19] border border-slate-200 dark:border-emerald-950'}`}>
            Lab Requests ({requests.length})
          </button>
          <button type="button" onClick={() => setTab('catalog')} className={`px-3.5 py-2 rounded-xl text-xs font-semibold cursor-pointer ${tab === 'catalog' ? 'bg-emerald-800 text-white' : 'bg-white dark:bg-[#111E19] border border-slate-200 dark:border-emerald-950'}`}>
            Test Catalog ({catalog.length})
          </button>
        </div>
        {tab === 'requests' && (
          <select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)} className="input-field w-48">
            <option value="">All Statuses</option>
            {LAB_STATUSES.map((s) => <option key={s} value={s}>{s.replace(/_/g, ' ')}</option>)}
          </select>
        )}
      </div>

      {tab === 'requests' ? (
        <div className="card-surface overflow-x-auto">
          <table className="w-full text-sm">
            <thead className="bg-emerald-50/60 dark:bg-emerald-950/40 text-left text-xs text-slate-500 uppercase">
              <tr>
                <th className="px-4 py-3">Request #</th><th className="px-4 py-3">Patient</th><th className="px-4 py-3">Test</th><th className="px-4 py-3">Priority</th><th className="px-4 py-3">Status</th><th className="px-4 py-3">Result</th><th className="px-4 py-3 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-emerald-950">
              {requests.map((lt) => (
                <tr key={lt.id}>
                  <td className="px-4 py-3 font-mono text-xs font-semibold text-emerald-800">{lt.requestCode}</td>
                  <td className="px-4 py-3"><p className="font-medium">{lt.patientName}</p><p className="text-xs text-slate-400">{lt.patientCode}</p></td>
                  <td className="px-4 py-3"><p className="font-medium">{lt.testName}</p><p className="text-xs text-slate-400">{lt.category} · {formatDateTime(lt.requestedAt)}</p></td>
                  <td className="px-4 py-3 text-xs font-semibold">{lt.priority}</td>
                  <td className="px-4 py-3"><StatusBadge status={lt.status} /></td>
                  <td className="px-4 py-3 text-xs">{lt.result ? `${lt.result.resultValue} (${lt.result.interpretation || 'Done'})` : 'Pending'}</td>
                  <td className="px-4 py-3 text-right">
                    <div className="flex flex-wrap justify-end gap-1.5">
                      {isLabTechOrAdmin && (
                        <>
                          <select
                            value={lt.status}
                            onChange={(e) => handleStatusUpdate(lt.id, e.target.value)}
                            className="rounded-lg border border-slate-200 dark:border-emerald-900 bg-white dark:bg-[#0F1B16] text-xs px-2 py-1"
                          >
                            {LAB_STATUSES.map((s) => <option key={s} value={s}>{s.replace(/_/g, ' ')}</option>)}
                          </select>
                          <button type="button" onClick={() => openResultModal(lt)} className="btn-secondary text-xs py-1 px-2">
                            <FileCheck2 className="w-3 h-3" /> Results
                          </button>
                        </>
                      )}
                      <button
                        type="button"
                        onClick={() => downloadProtectedFile(`/lab/requests/${lt.id}/pdf`, `${lt.requestCode}.pdf`)}
                        className="btn-outline text-xs py-1 px-2"
                      >
                        <Download className="w-3 h-3" /> PDF
                      </button>
                      {lt.result?.reportFileName && (
                        <button
                          type="button"
                          onClick={() => downloadProtectedFile(`/lab/requests/${lt.id}/report-file`, lt.result.reportFileName)}
                          className="btn-outline text-xs py-1 px-2"
                        >
                          <FileUp className="w-3 h-3" /> Attachment
                        </button>
                      )}
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      ) : (
        <div className="card-surface overflow-x-auto">
          <table className="w-full text-sm">
            <thead className="bg-emerald-50/60 dark:bg-emerald-950/40 text-left text-xs text-slate-500 uppercase">
              <tr>
                <th className="px-4 py-3">Code</th><th className="px-4 py-3">Test Name</th><th className="px-4 py-3">Category</th><th className="px-4 py-3">Sample</th><th className="px-4 py-3">Normal Range</th><th className="px-4 py-3">Fee</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-emerald-950">
              {catalog.map((c) => (
                <tr key={c.id}>
                  <td className="px-4 py-3 font-mono text-xs">{c.testCode}</td>
                  <td className="px-4 py-3 font-medium">{c.name}</td>
                  <td className="px-4 py-3 text-xs">{c.category}</td>
                  <td className="px-4 py-3 text-xs">{c.sampleType}</td>
                  <td className="px-4 py-3 text-xs">{c.normalRange} {c.unit}</td>
                  <td className="px-4 py-3 font-semibold">{formatCurrency(c.fee)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {/* Request Modal */}
      <Modal open={reqModal} onClose={() => setReqModal(false)} title="Create Lab Test Request">
        {error && <div className="mb-3 p-3 rounded-xl bg-rose-50 text-rose-700 text-xs">{error}</div>}
        <form onSubmit={handleCreateRequest} className="space-y-3">
          <div>
            <label className="text-xs font-medium">Patient *</label>
            <select required className="input-field mt-1" value={reqForm.patientId} onChange={(e) => setReqForm({ ...reqForm, patientId: e.target.value })}>
              <option value="">Select patient</option>
              {patients.map((p) => <option key={p.id} value={p.id}>{p.patientCode} — {p.fullName}</option>)}
            </select>
          </div>
          <div>
            <label className="text-xs font-medium">Diagnostic Test *</label>
            <select required className="input-field mt-1" value={reqForm.catalogTestId} onChange={(e) => setReqForm({ ...reqForm, catalogTestId: e.target.value })}>
              <option value="">Select test</option>
              {catalog.map((c) => <option key={c.id} value={c.id}>{c.name} ({formatCurrency(c.fee)})</option>)}
            </select>
          </div>
          <div>
            <label className="text-xs font-medium">Priority</label>
            <select className="input-field mt-1" value={reqForm.priority} onChange={(e) => setReqForm({ ...reqForm, priority: e.target.value })}>
              <option value="ROUTINE">Routine</option><option value="URGENT">Urgent</option><option value="STAT">STAT</option>
            </select>
          </div>
          <div>
            <label className="text-xs font-medium">Clinical Notes</label>
            <textarea rows={2} className="input-field mt-1" value={reqForm.clinicalNotes} onChange={(e) => setReqForm({ ...reqForm, clinicalNotes: e.target.value })} />
          </div>
          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setReqModal(false)} className="btn-outline">Cancel</button>
            <button type="submit" className="btn-primary">Submit Request</button>
          </div>
        </form>
      </Modal>

      {/* Catalog Modal */}
      <Modal open={catModal} onClose={() => setCatModal(false)} title="Add Lab Test to Catalog">
        {error && <div className="mb-3 p-3 rounded-xl bg-rose-50 text-rose-700 text-xs">{error}</div>}
        <form onSubmit={handleCreateCatalog} className="space-y-3">
          <div className="grid grid-cols-2 gap-3">
            <div><label className="text-xs font-medium">Test Code *</label><input required className="input-field mt-1" value={catForm.testCode} onChange={(e) => setCatForm({ ...catForm, testCode: e.target.value })} placeholder="LAB-TSH" /></div>
            <div><label className="text-xs font-medium">Test Name *</label><input required className="input-field mt-1" value={catForm.name} onChange={(e) => setCatForm({ ...catForm, name: e.target.value })} /></div>
            <div><label className="text-xs font-medium">Category *</label><input required className="input-field mt-1" value={catForm.category} onChange={(e) => setCatForm({ ...catForm, category: e.target.value })} /></div>
            <div><label className="text-xs font-medium">Sample Type *</label><input required className="input-field mt-1" value={catForm.sampleType} onChange={(e) => setCatForm({ ...catForm, sampleType: e.target.value })} /></div>
            <div><label className="text-xs font-medium">Normal Range</label><input className="input-field mt-1" value={catForm.normalRange} onChange={(e) => setCatForm({ ...catForm, normalRange: e.target.value })} /></div>
            <div><label className="text-xs font-medium">Unit</label><input className="input-field mt-1" value={catForm.unit} onChange={(e) => setCatForm({ ...catForm, unit: e.target.value })} /></div>
            <div><label className="text-xs font-medium">Fee *</label><input type="number" min={0} step="0.01" required className="input-field mt-1" value={catForm.fee} onChange={(e) => setCatForm({ ...catForm, fee: e.target.value })} /></div>
            <div><label className="text-xs font-medium">Turnaround (hrs)</label><input type="number" min={1} className="input-field mt-1" value={catForm.turnaroundHours} onChange={(e) => setCatForm({ ...catForm, turnaroundHours: e.target.value })} /></div>
          </div>
          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setCatModal(false)} className="btn-outline">Cancel</button>
            <button type="submit" className="btn-primary">Save Test</button>
          </div>
        </form>
      </Modal>

      {/* Enter Lab Results Modal */}
      <Modal open={resultModal} onClose={() => setResultModal(false)} title={`Enter Lab Results — ${activeLab?.requestCode || ''}`}>
        {error && <div className="mb-3 p-3 rounded-xl bg-rose-50 text-rose-700 text-xs">{error}</div>}
        <form onSubmit={handleSaveResult} className="space-y-3">
          <div><label className="text-xs font-medium">Observed Result Value *</label><input required className="input-field mt-1" value={resultForm.resultValue} onChange={(e) => setResultForm({ ...resultForm, resultValue: e.target.value })} /></div>
          <div className="grid grid-cols-3 gap-3">
            <div><label className="text-xs font-medium">Reference Range</label><input className="input-field mt-1" value={resultForm.referenceRange} onChange={(e) => setResultForm({ ...resultForm, referenceRange: e.target.value })} /></div>
            <div><label className="text-xs font-medium">Unit</label><input className="input-field mt-1" value={resultForm.unit} onChange={(e) => setResultForm({ ...resultForm, unit: e.target.value })} /></div>
            <div>
              <label className="text-xs font-medium">Interpretation</label>
              <select className="input-field mt-1" value={resultForm.interpretation} onChange={(e) => setResultForm({ ...resultForm, interpretation: e.target.value })}>
                <option value="NORMAL">Normal</option><option value="ABNORMAL">Abnormal</option><option value="CRITICAL">Critical</option>
              </select>
            </div>
          </div>
          <div><label className="text-xs font-medium">Remarks</label><textarea rows={2} className="input-field mt-1" value={resultForm.remarks} onChange={(e) => setResultForm({ ...resultForm, remarks: e.target.value })} /></div>
          <div>
            <label className="text-xs font-medium">Attach Scanned Report (PDF/Image, optional)</label>
            <input type="file" accept=".pdf,.png,.jpg,.jpeg" className="text-xs mt-1 block" onChange={(e) => setReportFile(e.target.files?.[0] || null)} />
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setResultModal(false)} className="btn-outline">Cancel</button>
            <button type="submit" className="btn-primary">Save & Mark Completed</button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
