import { useEffect, useState } from 'react';
import { CreditCard, Download, Info, Plus, RotateCcw, Trash2 } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import api, { downloadProtectedFile } from '../services/api';
import Modal from '../components/Modal';
import StatusBadge from '../components/StatusBadge';
import { extractErrorMessage, formatCurrency, formatDate, formatDateTime } from '../utils/format';

export default function BillingPage() {
  const { user } = useAuth();
  const canCreate = ['ADMIN', 'RECEPTIONIST', 'PHARMACIST'].includes(user?.role);
  const isAdmin = user?.role === 'ADMIN';

  const [tab, setTab] = useState('invoices');
  const [invoices, setInvoices] = useState([]);
  const [payments, setPayments] = useState([]);
  const [patients, setPatients] = useState([]);
  const [services, setServices] = useState([]);
  const [gatewayStatus, setGatewayStatus] = useState(null);

  const [invModal, setInvModal] = useState(false);
  const [invForm, setInvForm] = useState({
    patientId: '',
    discountAmount: 0,
    taxRate: 5,
    notes: '',
    items: [{ itemType: 'CONSULTATION', description: 'Specialist Consultation', quantity: 1, unitPrice: 500 }],
  });

  const [payModal, setPayModal] = useState(false);
  const [activeInv, setActiveInv] = useState(null);
  const [payForm, setPayForm] = useState({ amount: 0, paymentMethod: 'CASH', transactionReference: '', notes: '' });

  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  const loadAll = () => {
    api.get('/billing/invoices').then((res) => setInvoices(res.data));
    api.get('/billing/payments').then((res) => setPayments(res.data));
    api.get('/billing/gateway-status').then((res) => setGatewayStatus(res.data));
    if (canCreate) {
      api.get('/patients').then((res) => setPatients(res.data));
      api.get('/hospital-services').then((res) => setServices(res.data));
    }
  };

  useEffect(() => {
    loadAll();
  }, []);

  const subtotal = invForm.items.reduce((acc, it) => acc + Number(it.quantity || 0) * Number(it.unitPrice || 0), 0);
  const taxable = Math.max(0, subtotal - Number(invForm.discountAmount || 0));
  const taxAmt = (taxable * Number(invForm.taxRate || 0)) / 100;
  const estTotal = taxable + taxAmt;

  const handleCreateInvoice = async (e) => {
    e.preventDefault();
    setError('');
    try {
      await api.post('/billing/invoices', {
        patientId: Number(invForm.patientId),
        discountAmount: Number(invForm.discountAmount || 0),
        taxRate: Number(invForm.taxRate || 0),
        notes: invForm.notes,
        items: invForm.items.map((it) => ({
          itemType: it.itemType,
          description: it.description,
          quantity: Number(it.quantity),
          unitPrice: Number(it.unitPrice),
        })),
      });
      setInvModal(false);
      setMessage('Invoice generated.');
      loadAll();
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  const handleRecordPayment = async (e) => {
    e.preventDefault();
    setError('');
    try {
      await api.post('/billing/payments', {
        invoiceId: activeInv.id,
        amount: Number(payForm.amount),
        paymentMethod: payForm.paymentMethod,
        transactionReference: payForm.transactionReference,
        notes: payForm.notes,
      });
      setPayModal(false);
      setMessage('Payment recorded successfully.');
      loadAll();
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  const handleRefund = async (invId) => {
    await api.post(`/billing/invoices/${invId}/refund`);
    setMessage('Invoice marked as refunded.');
    loadAll();
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold">Billing & Payments</h1>
          <p className="text-sm text-slate-500">Invoices, itemized hospital charges, payment tracking, and PDF statements</p>
        </div>
        {canCreate && (
          <button
            type="button"
            onClick={() => {
              setInvForm({ ...invForm, patientId: patients[0]?.id || '' });
              setError('');
              setInvModal(true);
            }}
            className="btn-primary"
          >
            <Plus className="w-4 h-4" /> Create Invoice
          </button>
        )}
      </div>

      {gatewayStatus && !gatewayStatus.onlineGatewayConfigured && (
        <div className="p-3.5 rounded-xl bg-emerald-50/80 dark:bg-emerald-950/40 border border-emerald-200 dark:border-emerald-800 text-xs text-emerald-900 dark:text-emerald-200 flex items-start gap-2.5">
          <Info className="w-4 h-4 shrink-0 mt-0.5 text-emerald-700" />
          <span>{gatewayStatus.message}</span>
        </div>
      )}

      {message && <div className="p-3 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs">{message}</div>}

      <div className="flex gap-2">
        <button type="button" onClick={() => setTab('invoices')} className={`px-3.5 py-2 rounded-xl text-xs font-semibold cursor-pointer ${tab === 'invoices' ? 'bg-emerald-800 text-white' : 'bg-white dark:bg-[#111E19] border border-slate-200 dark:border-emerald-950'}`}>
          Invoices ({invoices.length})
        </button>
        <button type="button" onClick={() => setTab('payments')} className={`px-3.5 py-2 rounded-xl text-xs font-semibold cursor-pointer ${tab === 'payments' ? 'bg-emerald-800 text-white' : 'bg-white dark:bg-[#111E19] border border-slate-200 dark:border-emerald-950'}`}>
          Payment History ({payments.length})
        </button>
      </div>

      {tab === 'invoices' ? (
        <div className="card-surface overflow-x-auto">
          <table className="w-full text-sm">
            <thead className="bg-emerald-50/60 dark:bg-emerald-950/40 text-left text-xs text-slate-500 uppercase">
              <tr>
                <th className="px-4 py-3">Invoice #</th><th className="px-4 py-3">Patient</th><th className="px-4 py-3">Issued</th><th className="px-4 py-3">Total</th><th className="px-4 py-3">Paid</th><th className="px-4 py-3">Balance</th><th className="px-4 py-3">Status</th><th className="px-4 py-3 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-emerald-950">
              {invoices.map((inv) => (
                <tr key={inv.id}>
                  <td className="px-4 py-3 font-mono text-xs font-semibold text-emerald-800">{inv.invoiceNumber}</td>
                  <td className="px-4 py-3"><p className="font-medium">{inv.patientName}</p><p className="text-xs text-slate-400">{inv.patientCode}</p></td>
                  <td className="px-4 py-3 text-xs">{formatDate(inv.issueDate)}</td>
                  <td className="px-4 py-3 font-semibold">{formatCurrency(inv.totalAmount)}</td>
                  <td className="px-4 py-3 text-emerald-700">{formatCurrency(inv.paidAmount)}</td>
                  <td className="px-4 py-3 font-semibold text-amber-700">{formatCurrency(inv.outstandingBalance)}</td>
                  <td className="px-4 py-3"><StatusBadge status={inv.status} /></td>
                  <td className="px-4 py-3 text-right">
                    <div className="flex flex-wrap justify-end gap-1.5">
                      {canCreate && inv.status !== 'PAID' && inv.status !== 'REFUNDED' && (
                        <button
                          type="button"
                          onClick={() => {
                            setActiveInv(inv);
                            setPayForm({ amount: inv.outstandingBalance, paymentMethod: 'CASH', transactionReference: '', notes: '' });
                            setError('');
                            setPayModal(true);
                          }}
                          className="btn-primary text-xs py-1 px-2.5"
                        >
                          <CreditCard className="w-3 h-3" /> Pay
                        </button>
                      )}
                      <button
                        type="button"
                        onClick={() => downloadProtectedFile(`/billing/invoices/${inv.id}/pdf`, `${inv.invoiceNumber}.pdf`)}
                        className="btn-secondary text-xs py-1 px-2.5"
                      >
                        <Download className="w-3 h-3" /> PDF
                      </button>
                      {isAdmin && inv.status !== 'REFUNDED' && Number(inv.paidAmount) > 0 && (
                        <button type="button" onClick={() => handleRefund(inv.id)} className="btn-outline text-xs py-1 px-2">
                          <RotateCcw className="w-3 h-3" /> Refund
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
                <th className="px-4 py-3">Payment Ref</th><th className="px-4 py-3">Invoice</th><th className="px-4 py-3">Patient</th><th className="px-4 py-3">Method</th><th className="px-4 py-3">Txn Ref</th><th className="px-4 py-3">Amount</th><th className="px-4 py-3">Status</th><th className="px-4 py-3">Paid At</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-emerald-950">
              {payments.map((p) => (
                <tr key={p.id}>
                  <td className="px-4 py-3 font-mono text-xs font-semibold">{p.paymentReference}</td>
                  <td className="px-4 py-3 font-mono text-xs text-emerald-800">{p.invoiceNumber}</td>
                  <td className="px-4 py-3">{p.patientName}</td>
                  <td className="px-4 py-3 text-xs font-semibold">{p.paymentMethod}</td>
                  <td className="px-4 py-3 text-xs text-slate-500">{p.transactionReference || '—'}</td>
                  <td className="px-4 py-3 font-semibold">{formatCurrency(p.amount)}</td>
                  <td className="px-4 py-3"><StatusBadge status={p.status} /></td>
                  <td className="px-4 py-3 text-xs text-slate-500">{formatDateTime(p.paidAt)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {/* Create Invoice Modal */}
      <Modal open={invModal} onClose={() => setInvModal(false)} title="Generate Patient Invoice" maxWidth="max-w-3xl">
        {error && <div className="mb-3 p-3 rounded-xl bg-rose-50 text-rose-700 text-xs">{error}</div>}
        <form onSubmit={handleCreateInvoice} className="space-y-4">
          <div className="grid sm:grid-cols-2 gap-3">
            <div>
              <label className="text-xs font-medium">Patient *</label>
              <select required className="input-field mt-1" value={invForm.patientId} onChange={(e) => setInvForm({ ...invForm, patientId: e.target.value })}>
                <option value="">Select patient</option>
                {patients.map((p) => <option key={p.id} value={p.id}>{p.patientCode} — {p.fullName}</option>)}
              </select>
            </div>
            <div>
              <label className="text-xs font-medium">Quick-Add Hospital Service</label>
              <select
                className="input-field mt-1"
                value=""
                onChange={(e) => {
                  const srv = services.find((s) => String(s.id) === e.target.value);
                  if (srv) {
                    setInvForm({
                      ...invForm,
                      items: [...invForm.items, { itemType: 'SERVICE', description: srv.name, quantity: 1, unitPrice: srv.unitPrice }],
                    });
                  }
                }}
              >
                <option value="">+ Append hospital service</option>
                {services.map((s) => <option key={s.id} value={s.id}>{s.name} ({formatCurrency(s.unitPrice)})</option>)}
              </select>
            </div>
          </div>

          <div className="space-y-2">
            <div className="flex justify-between items-center">
              <span className="text-xs font-semibold">Line Items</span>
              <button type="button" onClick={() => setInvForm({ ...invForm, items: [...invForm.items, { itemType: 'SERVICE', description: '', quantity: 1, unitPrice: 0 }] })} className="btn-secondary text-xs py-1">
                + Add Item
              </button>
            </div>
            {invForm.items.map((it, idx) => (
              <div key={idx} className="grid grid-cols-12 gap-2 items-center">
                <select className="input-field col-span-3" value={it.itemType} onChange={(e) => { const c = [...invForm.items]; c[idx].itemType = e.target.value; setInvForm({ ...invForm, items: c }); }}>
                  <option value="CONSULTATION">Consultation</option>
                  <option value="LAB">Laboratory</option>
                  <option value="PHARMACY">Pharmacy</option>
                  <option value="SERVICE">Service</option>
                </select>
                <input required placeholder="Description" className="input-field col-span-5" value={it.description} onChange={(e) => { const c = [...invForm.items]; c[idx].description = e.target.value; setInvForm({ ...invForm, items: c }); }} />
                <input type="number" min={1} required className="input-field col-span-1" value={it.quantity} onChange={(e) => { const c = [...invForm.items]; c[idx].quantity = e.target.value; setInvForm({ ...invForm, items: c }); }} />
                <input type="number" min={0} step="0.01" required className="input-field col-span-2" value={it.unitPrice} onChange={(e) => { const c = [...invForm.items]; c[idx].unitPrice = e.target.value; setInvForm({ ...invForm, items: c }); }} />
                <div className="col-span-1 text-right">
                  {invForm.items.length > 1 && (
                    <button type="button" onClick={() => setInvForm({ ...invForm, items: invForm.items.filter((_, i) => i !== idx) })} className="text-rose-600 p-1">
                      <Trash2 className="w-4 h-4" />
                    </button>
                  )}
                </div>
              </div>
            ))}
          </div>

          <div className="grid sm:grid-cols-3 gap-3 items-end">
            <div><label className="text-xs font-medium">Discount (INR)</label><input type="number" min={0} step="0.01" className="input-field mt-1" value={invForm.discountAmount} onChange={(e) => setInvForm({ ...invForm, discountAmount: e.target.value })} /></div>
            <div><label className="text-xs font-medium">Tax Rate (%)</label><input type="number" min={0} step="0.01" className="input-field mt-1" value={invForm.taxRate} onChange={(e) => setInvForm({ ...invForm, taxRate: e.target.value })} /></div>
            <div className="p-3 rounded-xl bg-emerald-50 dark:bg-emerald-950/50 text-right">
              <p className="text-[11px] text-slate-500">Estimated Total</p>
              <p className="text-lg font-bold text-emerald-900 dark:text-emerald-200">{formatCurrency(estTotal)}</p>
            </div>
          </div>

          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setInvModal(false)} className="btn-outline">Cancel</button>
            <button type="submit" className="btn-primary">Generate Invoice</button>
          </div>
        </form>
      </Modal>

      {/* Record Payment Modal */}
      <Modal open={payModal} onClose={() => setPayModal(false)} title={`Record Payment — ${activeInv?.invoiceNumber || ''}`}>
        {error && <div className="mb-3 p-3 rounded-xl bg-rose-50 text-rose-700 text-xs">{error}</div>}
        <form onSubmit={handleRecordPayment} className="space-y-3">
          <div className="p-3 rounded-xl bg-emerald-50/60 dark:bg-emerald-950/40 text-xs flex justify-between">
            <span>Outstanding Balance:</span>
            <strong className="text-emerald-900 dark:text-emerald-200">{formatCurrency(activeInv?.outstandingBalance)}</strong>
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="text-xs font-medium">Amount *</label>
              <input type="number" step="0.01" min="0.01" max={activeInv?.outstandingBalance} required className="input-field mt-1" value={payForm.amount} onChange={(e) => setPayForm({ ...payForm, amount: e.target.value })} />
            </div>
            <div>
              <label className="text-xs font-medium">Method *</label>
              <select className="input-field mt-1" value={payForm.paymentMethod} onChange={(e) => setPayForm({ ...payForm, paymentMethod: e.target.value })}>
                <option value="CASH">Cash (Desk)</option>
                <option value="CARD">Card (POS Terminal)</option>
                <option value="UPI">UPI (UTR Reference)</option>
                <option value="ONLINE">Online Payment Gateway</option>
              </select>
            </div>
          </div>
          <div>
            <label className="text-xs font-medium">Transaction / POS / UTR Reference</label>
            <input className="input-field mt-1" value={payForm.transactionReference} onChange={(e) => setPayForm({ ...payForm, transactionReference: e.target.value })} placeholder="Required for Online / UPI / Card" />
          </div>
          <div>
            <label className="text-xs font-medium">Notes</label>
            <input className="input-field mt-1" value={payForm.notes} onChange={(e) => setPayForm({ ...payForm, notes: e.target.value })} />
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setPayModal(false)} className="btn-outline">Cancel</button>
            <button type="submit" className="btn-primary">Record Payment</button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
