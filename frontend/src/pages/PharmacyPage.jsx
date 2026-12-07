import { useEffect, useState } from 'react';
import { AlertTriangle, Edit2, PackagePlus, Pill, Plus, ShoppingCart, Trash2 } from 'lucide-react';
import api from '../services/api';
import Modal from '../components/Modal';
import { extractErrorMessage, formatCurrency, formatDate, formatDateTime } from '../utils/format';

export default function PharmacyPage() {
  const [tab, setTab] = useState('inventory'); // inventory | batches | sales | alerts
  const [medicines, setMedicines] = useState([]);
  const [batches, setBatches] = useState([]);
  const [sales, setSales] = useState([]);
  const [alerts, setAlerts] = useState({ lowStockMedicines: [], expiringBatches: [] });
  const [patients, setPatients] = useState([]);
  const [search, setSearch] = useState('');

  const [medModal, setMedModal] = useState(false);
  const [editingMed, setEditingMed] = useState(null);
  const [medForm, setMedForm] = useState({
    name: '', genericName: '', category: 'Antibiotic', manufacturer: '', unit: 'Tablet', reorderLevel: 20, unitPrice: 10, description: '',
  });

  const [batchModal, setBatchModal] = useState(false);
  const [batchForm, setBatchForm] = useState({
    medicineId: '', batchNumber: '', expiryDate: '', quantityReceived: 100, purchasePrice: 5, sellingPrice: 10, supplierName: '',
  });

  const [saleModal, setSaleModal] = useState(false);
  const [saleForm, setSaleForm] = useState({
    patientId: '', customerName: '', discount: 0, tax: 0, paymentMethod: 'CASH',
    items: [{ medicineId: '', quantity: 1 }],
  });

  const [adjustModal, setAdjustModal] = useState(false);
  const [adjustForm, setAdjustForm] = useState({ batchId: '', adjustmentDelta: 0, reason: '' });

  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  const loadAll = () => {
    Promise.all([
      api.get('/pharmacy/medicines', { params: { search } }),
      api.get('/pharmacy/batches'),
      api.get('/pharmacy/sales'),
      api.get('/pharmacy/alerts'),
      api.get('/patients'),
    ]).then(([mRes, bRes, sRes, aRes, pRes]) => {
      setMedicines(mRes.data);
      setBatches(bRes.data);
      setSales(sRes.data);
      setAlerts(aRes.data);
      setPatients(pRes.data);
    });
  };

  useEffect(() => {
    loadAll();
  }, []);

  const handleSaveMed = async (e) => {
    e.preventDefault();
    setError('');
    try {
      const payload = { ...medForm, reorderLevel: Number(medForm.reorderLevel), unitPrice: Number(medForm.unitPrice) };
      if (editingMed) await api.put(`/pharmacy/medicines/${editingMed}`, payload);
      else await api.post('/pharmacy/medicines', payload);
      setMedModal(false);
      setMessage('Medicine saved.');
      loadAll();
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  const handleAddBatch = async (e) => {
    e.preventDefault();
    setError('');
    try {
      await api.post('/pharmacy/batches', {
        ...batchForm,
        medicineId: Number(batchForm.medicineId),
        quantityReceived: Number(batchForm.quantityReceived),
        purchasePrice: Number(batchForm.purchasePrice),
        sellingPrice: Number(batchForm.sellingPrice),
      });
      setBatchModal(false);
      setMessage('Batch stock added.');
      loadAll();
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  const handleCreateSale = async (e) => {
    e.preventDefault();
    setError('');
    try {
      await api.post('/pharmacy/sales', {
        patientId: saleForm.patientId ? Number(saleForm.patientId) : null,
        customerName: saleForm.customerName,
        discount: Number(saleForm.discount || 0),
        tax: Number(saleForm.tax || 0),
        paymentMethod: saleForm.paymentMethod,
        items: saleForm.items.map((i) => ({ medicineId: Number(i.medicineId), quantity: Number(i.quantity) })),
      });
      setSaleModal(false);
      setMessage('Pharmacy sale completed and inventory updated.');
      loadAll();
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  const handleAdjust = async (e) => {
    e.preventDefault();
    setError('');
    try {
      await api.post('/pharmacy/stock-adjust', {
        batchId: Number(adjustForm.batchId),
        adjustmentDelta: Number(adjustForm.adjustmentDelta),
        reason: adjustForm.reason,
      });
      setAdjustModal(false);
      setMessage('Stock adjusted.');
      loadAll();
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col md:flex-row md:items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold">Pharmacy & Inventory</h1>
          <p className="text-sm text-slate-500">Manage medicines, FEFO batches, expiry/low-stock alerts, and dispensing sales</p>
        </div>
        <div className="flex flex-wrap gap-2">
          <button type="button" onClick={() => { setError(''); setSaleModal(true); }} className="btn-primary">
            <ShoppingCart className="w-4 h-4" /> Dispense / POS Sale
          </button>
          <button type="button" onClick={() => { setError(''); setBatchForm({ ...batchForm, medicineId: medicines[0]?.id || '' }); setBatchModal(true); }} className="btn-secondary">
            <PackagePlus className="w-4 h-4" /> Receive Batch
          </button>
          <button type="button" onClick={() => { setEditingMed(null); setMedForm({ name: '', genericName: '', category: 'Antibiotic', manufacturer: '', unit: 'Tablet', reorderLevel: 20, unitPrice: 10, description: '' }); setError(''); setMedModal(true); }} className="btn-outline">
            <Plus className="w-4 h-4" /> Add Medicine
          </button>
        </div>
      </div>

      {message && <div className="p-3 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs">{message}</div>}
      {error && !medModal && !batchModal && !saleModal && !adjustModal && <div className="p-3 rounded-xl bg-rose-50 text-rose-700 text-xs">{error}</div>}

      <div className="flex flex-wrap gap-2">
        {[
          { id: 'inventory', label: `Medicines (${medicines.length})` },
          { id: 'batches', label: `Batches (${batches.length})` },
          { id: 'sales', label: `Sales History (${sales.length})` },
          { id: 'alerts', label: `Alerts (${(alerts.lowStockMedicines?.length || 0) + (alerts.expiringBatches?.length || 0)})` },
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

      {tab === 'inventory' && (
        <div className="card-surface overflow-hidden">
          <div className="p-4 border-b border-slate-100 dark:border-emerald-950 flex gap-2">
            <input className="input-field max-w-md" placeholder="Search medicine name, generic, code..." value={search} onChange={(e) => setSearch(e.target.value)} />
            <button type="button" onClick={loadAll} className="btn-secondary">Filter</button>
          </div>
          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <thead className="bg-emerald-50/60 dark:bg-emerald-950/40 text-left text-xs text-slate-500 uppercase">
                <tr>
                  <th className="px-4 py-3">Code</th><th className="px-4 py-3">Medicine</th><th className="px-4 py-3">Category</th><th className="px-4 py-3">Price</th><th className="px-4 py-3">Available Stock</th><th className="px-4 py-3 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-emerald-950">
                {medicines.map((m) => (
                  <tr key={m.id}>
                    <td className="px-4 py-3 font-mono text-xs">{m.medicineCode}</td>
                    <td className="px-4 py-3"><p className="font-medium">{m.name}</p><p className="text-xs text-slate-400">{m.genericName}</p></td>
                    <td className="px-4 py-3 text-xs">{m.category}</td>
                    <td className="px-4 py-3">{formatCurrency(m.unitPrice)} / {m.unit}</td>
                    <td className="px-4 py-3">
                      <span className={`px-2.5 py-0.5 rounded-full text-xs font-semibold ${m.lowStock ? 'bg-rose-50 text-rose-700' : 'bg-emerald-50 text-emerald-800'}`}>
                        {m.availableStock} {m.lowStock ? '(Low)' : ''}
                      </span>
                    </td>
                    <td className="px-4 py-3 text-right">
                      <button
                        type="button"
                        onClick={() => {
                          setEditingMed(m.id);
                          setMedForm({ name: m.name, genericName: m.genericName || '', category: m.category, manufacturer: m.manufacturer || '', unit: m.unit, reorderLevel: m.reorderLevel, unitPrice: m.unitPrice, description: m.description || '' });
                          setMedModal(true);
                        }}
                        className="btn-outline text-xs py-1"
                      >
                        <Edit2 className="w-3 h-3" /> Edit
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {tab === 'batches' && (
        <div className="card-surface overflow-x-auto">
          <table className="w-full text-sm">
            <thead className="bg-emerald-50/60 dark:bg-emerald-950/40 text-left text-xs text-slate-500 uppercase">
              <tr>
                <th className="px-4 py-3">Medicine</th><th className="px-4 py-3">Batch #</th><th className="px-4 py-3">Expiry</th><th className="px-4 py-3">Avail / Rec</th><th className="px-4 py-3">Selling Price</th><th className="px-4 py-3 text-right">Adjust</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-emerald-950">
              {batches.map((b) => (
                <tr key={b.id}>
                  <td className="px-4 py-3 font-medium">{b.medicineName}</td>
                  <td className="px-4 py-3 font-mono text-xs">{b.batchNumber}</td>
                  <td className="px-4 py-3 text-xs">
                    <span className={b.expired ? 'text-rose-700 font-semibold' : b.expiringSoon ? 'text-amber-700 font-semibold' : ''}>
                      {formatDate(b.expiryDate)} {b.expired ? '(EXPIRED)' : b.expiringSoon ? '(Expiring Soon)' : ''}
                    </span>
                  </td>
                  <td className="px-4 py-3 font-semibold">{b.quantityAvailable} / {b.quantityReceived}</td>
                  <td className="px-4 py-3">{formatCurrency(b.sellingPrice)}</td>
                  <td className="px-4 py-3 text-right">
                    <button
                      type="button"
                      onClick={() => {
                        setAdjustForm({ batchId: b.id, adjustmentDelta: 0, reason: '' });
                        setAdjustModal(true);
                      }}
                      className="btn-outline text-xs py-1"
                    >
                      Adjust Stock
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {tab === 'sales' && (
        <div className="card-surface overflow-x-auto">
          <table className="w-full text-sm">
            <thead className="bg-emerald-50/60 dark:bg-emerald-950/40 text-left text-xs text-slate-500 uppercase">
              <tr>
                <th className="px-4 py-3">Sale Code</th><th className="px-4 py-3">Customer / Patient</th><th className="px-4 py-3">Items</th><th className="px-4 py-3">Total</th><th className="px-4 py-3">Method</th><th className="px-4 py-3">Date</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-emerald-950">
              {sales.map((s) => (
                <tr key={s.id}>
                  <td className="px-4 py-3 font-mono text-xs font-semibold text-emerald-800">{s.saleCode}</td>
                  <td className="px-4 py-3">{s.patientName || s.customerName}</td>
                  <td className="px-4 py-3 text-xs">{s.items.map((i) => `${i.medicineName} x${i.quantity}`).join(', ')}</td>
                  <td className="px-4 py-3 font-semibold">{formatCurrency(s.totalAmount)}</td>
                  <td className="px-4 py-3 text-xs">{s.paymentMethod}</td>
                  <td className="px-4 py-3 text-xs text-slate-500">{formatDateTime(s.saleDate)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {tab === 'alerts' && (
        <div className="grid md:grid-cols-2 gap-6">
          <div className="card-surface p-5">
            <h2 className="text-sm font-semibold flex items-center gap-2 text-rose-700 mb-3">
              <AlertTriangle className="w-4 h-4" /> Low Stock Medicines
            </h2>
            {alerts.lowStockMedicines.map((m) => (
              <div key={m.id} className="p-3 rounded-xl bg-rose-50/70 dark:bg-rose-950/30 mb-2 flex justify-between text-xs">
                <span><strong>{m.name}</strong> ({m.medicineCode})</span>
                <span className="font-bold text-rose-700">{m.availableStock} left (Reorder &le; {m.reorderLevel})</span>
              </div>
            ))}
          </div>
          <div className="card-surface p-5">
            <h2 className="text-sm font-semibold flex items-center gap-2 text-amber-700 mb-3">
              <Pill className="w-4 h-4" /> Expiring Within 60 Days
            </h2>
            {alerts.expiringBatches.map((b) => (
              <div key={b.id} className="p-3 rounded-xl bg-amber-50/70 dark:bg-amber-950/30 mb-2 flex justify-between text-xs">
                <span><strong>{b.medicineName}</strong> · Batch {b.batchNumber}</span>
                <span className="font-bold text-amber-800">Exp: {formatDate(b.expiryDate)} ({b.quantityAvailable} units)</span>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* Medicine Modal */}
      <Modal open={medModal} onClose={() => setMedModal(false)} title={editingMed ? 'Edit Medicine' : 'Add New Medicine'}>
        {error && <div className="mb-3 p-3 rounded-xl bg-rose-50 text-rose-700 text-xs">{error}</div>}
        <form onSubmit={handleSaveMed} className="space-y-3">
          <div className="grid sm:grid-cols-2 gap-3">
            <div><label className="text-xs font-medium">Medicine Name *</label><input required className="input-field mt-1" value={medForm.name} onChange={(e) => setMedForm({ ...medForm, name: e.target.value })} /></div>
            <div><label className="text-xs font-medium">Generic Name</label><input className="input-field mt-1" value={medForm.genericName} onChange={(e) => setMedForm({ ...medForm, genericName: e.target.value })} /></div>
            <div><label className="text-xs font-medium">Category *</label><input required className="input-field mt-1" value={medForm.category} onChange={(e) => setMedForm({ ...medForm, category: e.target.value })} /></div>
            <div><label className="text-xs font-medium">Manufacturer</label><input className="input-field mt-1" value={medForm.manufacturer} onChange={(e) => setMedForm({ ...medForm, manufacturer: e.target.value })} /></div>
            <div><label className="text-xs font-medium">Unit *</label><input required className="input-field mt-1" value={medForm.unit} onChange={(e) => setMedForm({ ...medForm, unit: e.target.value })} /></div>
            <div><label className="text-xs font-medium">Unit Price *</label><input type="number" step="0.01" min={0} required className="input-field mt-1" value={medForm.unitPrice} onChange={(e) => setMedForm({ ...medForm, unitPrice: e.target.value })} /></div>
            <div><label className="text-xs font-medium">Reorder Level</label><input type="number" min={0} className="input-field mt-1" value={medForm.reorderLevel} onChange={(e) => setMedForm({ ...medForm, reorderLevel: e.target.value })} /></div>
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setMedModal(false)} className="btn-outline">Cancel</button>
            <button type="submit" className="btn-primary">Save Medicine</button>
          </div>
        </form>
      </Modal>

      {/* Batch Modal */}
      <Modal open={batchModal} onClose={() => setBatchModal(false)} title="Receive Medicine Batch">
        {error && <div className="mb-3 p-3 rounded-xl bg-rose-50 text-rose-700 text-xs">{error}</div>}
        <form onSubmit={handleAddBatch} className="space-y-3">
          <div>
            <label className="text-xs font-medium">Medicine *</label>
            <select required className="input-field mt-1" value={batchForm.medicineId} onChange={(e) => setBatchForm({ ...batchForm, medicineId: e.target.value })}>
              {medicines.map((m) => <option key={m.id} value={m.id}>{m.name}</option>)}
            </select>
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div><label className="text-xs font-medium">Batch Number *</label><input required className="input-field mt-1" value={batchForm.batchNumber} onChange={(e) => setBatchForm({ ...batchForm, batchNumber: e.target.value })} /></div>
            <div><label className="text-xs font-medium">Expiry Date *</label><input type="date" required className="input-field mt-1" value={batchForm.expiryDate} onChange={(e) => setBatchForm({ ...batchForm, expiryDate: e.target.value })} /></div>
            <div><label className="text-xs font-medium">Quantity *</label><input type="number" min={1} required className="input-field mt-1" value={batchForm.quantityReceived} onChange={(e) => setBatchForm({ ...batchForm, quantityReceived: e.target.value })} /></div>
            <div><label className="text-xs font-medium">Supplier</label><input className="input-field mt-1" value={batchForm.supplierName} onChange={(e) => setBatchForm({ ...batchForm, supplierName: e.target.value })} /></div>
            <div><label className="text-xs font-medium">Purchase Price *</label><input type="number" step="0.01" min={0} required className="input-field mt-1" value={batchForm.purchasePrice} onChange={(e) => setBatchForm({ ...batchForm, purchasePrice: e.target.value })} /></div>
            <div><label className="text-xs font-medium">Selling Price *</label><input type="number" step="0.01" min={0} required className="input-field mt-1" value={batchForm.sellingPrice} onChange={(e) => setBatchForm({ ...batchForm, sellingPrice: e.target.value })} /></div>
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setBatchModal(false)} className="btn-outline">Cancel</button>
            <button type="submit" className="btn-primary">Save Batch</button>
          </div>
        </form>
      </Modal>

      {/* POS Sale Modal */}
      <Modal open={saleModal} onClose={() => setSaleModal(false)} title="Dispense Medicine / Pharmacy Billing">
        {error && <div className="mb-3 p-3 rounded-xl bg-rose-50 text-rose-700 text-xs">{error}</div>}
        <form onSubmit={handleCreateSale} className="space-y-3">
          <div className="grid sm:grid-cols-2 gap-3">
            <div>
              <label className="text-xs font-medium">Patient (optional)</label>
              <select className="input-field mt-1" value={saleForm.patientId} onChange={(e) => setSaleForm({ ...saleForm, patientId: e.target.value })}>
                <option value="">Walk-in Customer</option>
                {patients.map((p) => <option key={p.id} value={p.id}>{p.patientCode} — {p.fullName}</option>)}
              </select>
            </div>
            <div>
              <label className="text-xs font-medium">Customer Name</label>
              <input className="input-field mt-1" value={saleForm.customerName} onChange={(e) => setSaleForm({ ...saleForm, customerName: e.target.value })} placeholder="If walk-in" />
            </div>
          </div>

          <div className="space-y-2">
            <div className="flex justify-between items-center">
              <span className="text-xs font-semibold">Medicines</span>
              <button type="button" onClick={() => setSaleForm({ ...saleForm, items: [...saleForm.items, { medicineId: '', quantity: 1 }] })} className="btn-secondary text-xs py-1">
                + Add Line
              </button>
            </div>
            {saleForm.items.map((it, idx) => (
              <div key={idx} className="flex gap-2 items-center">
                <select
                  required
                  className="input-field flex-1"
                  value={it.medicineId}
                  onChange={(e) => {
                    const copy = [...saleForm.items];
                    copy[idx].medicineId = e.target.value;
                    setSaleForm({ ...saleForm, items: copy });
                  }}
                >
                  <option value="">Select medicine</option>
                  {medicines.map((m) => <option key={m.id} value={m.id}>{m.name} (Avail: {m.availableStock})</option>)}
                </select>
                <input
                  type="number"
                  min={1}
                  required
                  className="input-field w-24"
                  value={it.quantity}
                  onChange={(e) => {
                    const copy = [...saleForm.items];
                    copy[idx].quantity = e.target.value;
                    setSaleForm({ ...saleForm, items: copy });
                  }}
                />
                {saleForm.items.length > 1 && (
                  <button type="button" onClick={() => setSaleForm({ ...saleForm, items: saleForm.items.filter((_, i) => i !== idx) })} className="text-rose-600 p-1">
                    <Trash2 className="w-4 h-4" />
                  </button>
                )}
              </div>
            ))}
          </div>

          <div className="grid grid-cols-3 gap-3">
            <div><label className="text-xs font-medium">Discount</label><input type="number" min={0} step="0.01" className="input-field mt-1" value={saleForm.discount} onChange={(e) => setSaleForm({ ...saleForm, discount: e.target.value })} /></div>
            <div><label className="text-xs font-medium">Tax</label><input type="number" min={0} step="0.01" className="input-field mt-1" value={saleForm.tax} onChange={(e) => setSaleForm({ ...saleForm, tax: e.target.value })} /></div>
            <div>
              <label className="text-xs font-medium">Payment Method</label>
              <select className="input-field mt-1" value={saleForm.paymentMethod} onChange={(e) => setSaleForm({ ...saleForm, paymentMethod: e.target.value })}>
                <option value="CASH">Cash</option><option value="CARD">Card</option><option value="UPI">UPI</option>
              </select>
            </div>
          </div>

          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setSaleModal(false)} className="btn-outline">Cancel</button>
            <button type="submit" className="btn-primary">Complete Sale & Deduct Stock</button>
          </div>
        </form>
      </Modal>

      {/* Stock Adjustment Modal */}
      <Modal open={adjustModal} onClose={() => setAdjustModal(false)} title="Adjust Batch Stock">
        {error && <div className="mb-3 p-3 rounded-xl bg-rose-50 text-rose-700 text-xs">{error}</div>}
        <form onSubmit={handleAdjust} className="space-y-3">
          <div><label className="text-xs font-medium">Delta (+ to add, - to deduct)</label><input type="number" required className="input-field mt-1" value={adjustForm.adjustmentDelta} onChange={(e) => setAdjustForm({ ...adjustForm, adjustmentDelta: e.target.value })} /></div>
          <div><label className="text-xs font-medium">Reason *</label><input required className="input-field mt-1" value={adjustForm.reason} onChange={(e) => setAdjustForm({ ...adjustForm, reason: e.target.value })} placeholder="Damaged, recount, return..." /></div>
          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setAdjustModal(false)} className="btn-outline">Cancel</button>
            <button type="submit" className="btn-primary">Apply Adjustment</button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
