import { useEffect, useState } from 'react';
import { ClipboardList, Download } from 'lucide-react';
import api, { downloadProtectedFile } from '../services/api';
import StatusBadge from '../components/StatusBadge';
import { formatDate } from '../utils/format';

export default function PrescriptionsPage() {
  const [prescriptions, setPrescriptions] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    api
      .get('/prescriptions')
      .then((res) => setPrescriptions(res.data))
      .finally(() => setLoading(false));
  }, []);

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold">Prescriptions</h1>
        <p className="text-sm text-slate-500">Digital medication orders and downloadable prescription PDFs</p>
      </div>

      {loading ? (
        <div className="p-8 text-center text-sm text-slate-500">Loading prescriptions...</div>
      ) : prescriptions.length === 0 ? (
        <div className="card-surface p-8 text-center text-sm text-slate-500">No prescriptions recorded yet.</div>
      ) : (
        <div className="space-y-4">
          {prescriptions.map((rx) => (
            <div key={rx.id} className="card-surface p-5">
              <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-100 dark:border-emerald-950 pb-3">
                <div className="flex items-center gap-3">
                  <div className="p-2.5 rounded-xl bg-emerald-50 dark:bg-emerald-950 text-emerald-800 dark:text-emerald-300">
                    <ClipboardList className="w-5 h-5" />
                  </div>
                  <div>
                    <h3 className="font-semibold text-base">
                      {rx.prescriptionCode} · <span className="text-emerald-800 dark:text-emerald-300">{rx.patientName}</span>
                    </h3>
                    <p className="text-xs text-slate-500">
                      Prescribed by {rx.doctorName} ({rx.doctorSpecialization}) on {formatDate(rx.prescriptionDate)}
                    </p>
                  </div>
                </div>
                <div className="flex items-center gap-2">
                  <StatusBadge status={rx.dispensed ? 'COMPLETED' : 'PENDING'} />
                  <button
                    type="button"
                    onClick={() => downloadProtectedFile(`/prescriptions/${rx.id}/pdf`, `${rx.prescriptionCode}.pdf`)}
                    className="btn-secondary text-xs py-1.5"
                  >
                    <Download className="w-3.5 h-3.5" /> Download PDF
                  </button>
                </div>
              </div>

              <div className="mt-3 overflow-x-auto">
                <table className="w-full text-xs">
                  <thead>
                    <tr className="text-left text-slate-500">
                      <th className="py-1.5">Medicine</th>
                      <th className="py-1.5">Dosage</th>
                      <th className="py-1.5">Frequency</th>
                      <th className="py-1.5">Duration</th>
                      <th className="py-1.5">Qty</th>
                      <th className="py-1.5">Instructions</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100 dark:divide-emerald-950">
                    {rx.items.map((it) => (
                      <tr key={it.id}>
                        <td className="py-2 font-medium">{it.medicineName}</td>
                        <td className="py-2">{it.dosage}</td>
                        <td className="py-2">{it.frequency}</td>
                        <td className="py-2">{it.duration}</td>
                        <td className="py-2">{it.quantity}</td>
                        <td className="py-2 text-slate-500">{it.instructions || '—'}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
              {rx.notes && <p className="text-xs text-slate-500 mt-2">Notes: {rx.notes}</p>}
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
