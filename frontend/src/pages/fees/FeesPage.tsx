import React, { useEffect, useState } from 'react';
import { Plus, Download, CreditCard } from 'lucide-react';
import api, { downloadBlob, extractErrorMessage } from '../../api/client';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { Badge, Button, Card, EmptyState, Modal, PageHeader, Tabs, statusBadgeVariant } from '../../components/ui';

const inr = (v: any) => '₹' + Number(v || 0).toLocaleString('en-IN', { maximumFractionDigits: 2 });

export const FeesPage: React.FC = () => {
  const { hasRole } = useAuth();
  const toast = useToast();
  const canManage = hasRole('SUPER_ADMIN', 'ADMIN');

  const [tab, setTab] = useState('ledger');
  const [ledger, setLedger] = useState<any[]>([]);
  const [payments, setPayments] = useState<any[]>([]);
  const [structures, setStructures] = useState<any[]>([]);
  const [scholarships, setScholarships] = useState<any[]>([]);
  const [payTarget, setPayTarget] = useState<any>(null);
  const [payForm, setPayForm] = useState({ amount: '', paymentMethod: 'UPI', transactionRef: '', remarks: '' });

  const load = () => {
    api.get('/fees/ledger').then((r) => setLedger(r.data.data || [])).catch(() => {});
    api.get('/fees/payments').then((r) => setPayments(r.data.data || [])).catch(() => {});
    api.get('/fees/structures').then((r) => setStructures(r.data.data || [])).catch(() => {});
    api.get('/fees/scholarships').then((r) => setScholarships(r.data.data || [])).catch(() => {});
  };

  useEffect(() => { load(); }, []);

  const recordPayment = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!payTarget) return;
    try {
      await api.post('/fees/payments', {
        studentFeeId: payTarget.id,
        amount: Number(payForm.amount),
        paymentMethod: payForm.paymentMethod,
        transactionRef: payForm.transactionRef,
        remarks: payForm.remarks,
      });
      toast.success('Payment verified and receipt issued.');
      setPayTarget(null);
      setPayForm({ amount: '', paymentMethod: 'UPI', transactionRef: '', remarks: '' });
      load();
    } catch (err) { toast.error(extractErrorMessage(err)); }
  };

  return (
    <div>
      <PageHeader title="Fees & Scholarships" description="Course fee structures, concessions, verified payment tracking, and downloadable PDF receipts." />

      <Tabs active={tab} onChange={setTab} tabs={[
        { id: 'ledger', label: 'Fee Ledger', count: ledger.length },
        { id: 'payments', label: 'Payments & Receipts', count: payments.length },
        ...(hasRole('SUPER_ADMIN', 'ADMIN', 'PRINCIPAL') ? [
          { id: 'structures', label: 'Fee Structures', count: structures.length },
          { id: 'scholarships', label: 'Scholarships', count: scholarships.length },
        ] : []),
      ]} />

      {tab === 'ledger' && (
        <Card padding={false} className="overflow-x-auto">
          {ledger.length === 0 ? <EmptyState title="No fee records found" /> : (
            <table className="w-full text-sm min-w-[760px]">
              <thead className="text-[11px] uppercase tracking-wider text-slate-500 border-b border-slate-200 dark:border-slate-800">
                <tr><th className="text-left p-3">Student</th><th className="text-left p-3">Fee Plan</th><th className="text-right p-3">Net</th><th className="text-right p-3">Paid</th><th className="text-right p-3">Pending</th><th className="text-left p-3 pl-4">Status</th>{canManage && <th className="text-right p-3">Action</th>}</tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                {ledger.map((f) => (
                  <tr key={f.id}>
                    <td className="p-3 font-semibold">{f.studentName}<div className="text-[10px] font-mono text-slate-400">{f.studentCode}</div></td>
                    <td className="p-3">{f.feeStructureName}{f.scholarshipName && <div className="text-[11px] text-tealaccent-700 dark:text-tealaccent-100">Scholarship: {f.scholarshipName}</div>}</td>
                    <td className="p-3 text-right tabular-nums">{inr(f.netAmount)}</td>
                    <td className="p-3 text-right tabular-nums text-emerald-700 dark:text-emerald-400 font-medium">{inr(f.paidAmount)}</td>
                    <td className="p-3 text-right tabular-nums font-bold">{inr(f.pendingAmount)}</td>
                    <td className="p-3 pl-4"><Badge variant={statusBadgeVariant(f.status)}>{f.status}</Badge></td>
                    {canManage && (
                      <td className="p-3 text-right">
                        {Number(f.pendingAmount) > 0 && (
                          <Button size="sm" variant="teal" icon={<CreditCard className="w-3.5 h-3.5" />} onClick={() => { setPayTarget(f); setPayForm({ ...payForm, amount: String(f.pendingAmount) }); }}>Record</Button>
                        )}
                      </td>
                    )}
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </Card>
      )}

      {tab === 'payments' && (
        <Card padding={false} className="overflow-x-auto">
          {payments.length === 0 ? <EmptyState title="No payments recorded yet" /> : (
            <table className="w-full text-sm">
              <thead className="text-[11px] uppercase tracking-wider text-slate-500 border-b border-slate-200 dark:border-slate-800">
                <tr><th className="text-left p-3">Receipt No</th><th className="text-left p-3">Student</th><th className="text-left p-3">Method</th><th className="text-right p-3">Amount</th><th className="text-left p-3 pl-4">Status</th><th className="text-right p-3">Receipt</th></tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                {payments.map((p) => (
                  <tr key={p.id}>
                    <td className="p-3 font-mono text-xs">{p.receiptNumber}</td>
                    <td className="p-3 font-medium">{p.studentName}<div className="text-[10px] text-slate-400">{p.feeName}</div></td>
                    <td className="p-3 text-xs">{p.paymentMethod}</td>
                    <td className="p-3 text-right font-bold tabular-nums">{inr(p.amount)}</td>
                    <td className="p-3 pl-4"><Badge variant={statusBadgeVariant(p.verificationStatus)}>{p.verificationStatus}</Badge></td>
                    <td className="p-3 text-right"><Button size="sm" variant="ghost" icon={<Download className="w-3.5 h-3.5" />} onClick={() => downloadBlob(`/fees/payments/${p.id}/receipt/pdf`, `${p.receiptNumber}.pdf`)}>PDF</Button></td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </Card>
      )}

      {tab === 'structures' && (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          {structures.map((s) => (
            <Card key={s.id}>
              <h3 className="font-bold">{s.name}</h3>
              <p className="text-xs text-slate-500 mt-0.5">{s.courseName} · {s.semesterName}</p>
              <div className="mt-4 grid grid-cols-2 gap-2 text-xs">
                <span>Tuition: <strong className="tabular-nums">{inr(s.tuitionFee)}</strong></span>
                <span>Exam: <strong className="tabular-nums">{inr(s.examFee)}</strong></span>
                <span>Lab: <strong className="tabular-nums">{inr(s.labFee)}</strong></span>
                <span>Other: <strong className="tabular-nums">{inr(s.otherFee)}</strong></span>
              </div>
              <div className="mt-3 pt-3 border-t border-slate-100 dark:border-slate-800 flex justify-between text-sm">
                <span>Total</span><strong className="tabular-nums text-navy-800 dark:text-tealaccent-100">{inr(s.totalFee)}</strong>
              </div>
            </Card>
          ))}
        </div>
      )}

      {tab === 'scholarships' && (
        <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
          {scholarships.map((sc) => (
            <Card key={sc.id}>
              <span className="font-mono text-xs text-tealaccent-700 dark:text-tealaccent-100">{sc.code}</span>
              <h3 className="font-bold mt-1">{sc.name}</h3>
              <p className="text-sm font-semibold mt-2 tabular-nums">{sc.discountType === 'PERCENTAGE' ? `${sc.discountValue}% off` : `${inr(sc.discountValue)} flat`}</p>
              <p className="text-xs text-slate-500 mt-1">{sc.eligibility}</p>
            </Card>
          ))}
        </div>
      )}

      <Modal open={!!payTarget} onClose={() => setPayTarget(null)} title="Record Fee Payment" subtitle={`${payTarget?.studentName} · Pending: ${inr(payTarget?.pendingAmount)}`} size="md">
        <form onSubmit={recordPayment} className="space-y-4">
          <div><label className="ssms-label">Amount (INR) *</label><input type="number" step="0.01" required className="ssms-input" value={payForm.amount} onChange={(e) => setPayForm({ ...payForm, amount: e.target.value })} /></div>
          <div><label className="ssms-label">Payment Method *</label>
            <select className="ssms-input" value={payForm.paymentMethod} onChange={(e) => setPayForm({ ...payForm, paymentMethod: e.target.value })}>
              <option value="UPI">UPI</option><option value="BANK_TRANSFER">Bank Transfer</option><option value="CARD">Card (Offline Terminal)</option><option value="CASH">Cash</option><option value="CHEQUE">Cheque</option>
            </select>
          </div>
          <div><label className="ssms-label">Transaction Reference</label><input className="ssms-input" value={payForm.transactionRef} onChange={(e) => setPayForm({ ...payForm, transactionRef: e.target.value })} /></div>
          <div className="flex justify-end gap-2"><Button variant="outline" type="button" onClick={() => setPayTarget(null)}>Cancel</Button><Button type="submit">Verify & Issue Receipt</Button></div>
        </form>
      </Modal>
    </div>
  );
};
