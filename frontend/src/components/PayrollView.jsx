import React, { useState } from 'react';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { IndianRupee, PlayCircle } from 'lucide-react';
import { chemTrackApi, getFriendlyError } from '../api/chemTrackApi';
import ConfirmDialog from './ConfirmDialog';

export default function PayrollView({ currentUser }) {
  const queryClient = useQueryClient();
  const isManagerOrAdmin = currentUser?.role === 'ADMIN' || currentUser?.role === 'MANAGER';
  const currentMonthDefault = new Date().toISOString().slice(0, 7);

  const [payrollMonth, setPayrollMonth] = useState(currentMonthDefault);
  const [confirmProcess, setConfirmProcess] = useState(false);
  const [toast, setToast] = useState({ type: '', text: '' });

  const { data: records = [], isLoading } = useQuery({
    queryKey: ['payroll'],
    queryFn: chemTrackApi.getPayroll,
  });

  const handleProcessPayroll = async () => {
    setConfirmProcess(false);
    try {
      const processed = await chemTrackApi.processPayroll(payrollMonth);
      setToast({
        type: 'success',
        text: `Processed payroll for ${payrollMonth} (${processed.length} employees): unused monthly extra leaves encashed and emergency leave deductions settled.`,
      });
      queryClient.invalidateQueries({ queryKey: ['payroll'] });
      queryClient.invalidateQueries({ queryKey: ['myLeaveBalance'] });
      queryClient.invalidateQueries({ queryKey: ['allLeaveBalances'] });
    } catch (err) {
      setToast({ type: 'error', text: getFriendlyError(err) });
    }
  };

  return (
    <div>
      {toast.text && (
        <div className={`toast ${toast.type === 'error' ? 'toast-error' : 'toast-success'}`}>
          <span>{toast.text}</span>
          <button type="button" className="link-btn" onClick={() => setToast({ type: '', text: '' })}>Dismiss</button>
        </div>
      )}

      <div className="toast toast-info">
        <span>
          <strong>RP Industries Payroll Policy:</strong> Monthly Base Salary ({currentUser?.baseSalaryInr ? `Your Base: ₹${Number(currentUser.baseSalaryInr).toLocaleString()}` : 'configured by Admin'}) +{' '}
          <strong>Encashment Bonus</strong> for unused monthly extra leaves (2 days/month) −{' '}
          <strong>Daily Pay Deduction</strong> (Base / 30) for each approved Emergency leave day.
        </span>
      </div>

      <div className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title"><IndianRupee size={16} style={{ verticalAlign: 'middle' }} /> Monthly Payroll &amp; Leave Settlement Ledger</h2>
            <p className="card-subtitle">Automated month-end encashment bonus &amp; emergency leave deductions</p>
          </div>
          {isManagerOrAdmin && (
            <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
              <input
                type="month"
                className="form-input"
                style={{ width: 170 }}
                value={payrollMonth}
                onChange={(e) => setPayrollMonth(e.target.value)}
              />
              <button type="button" className="btn btn-primary" onClick={() => setConfirmProcess(true)}>
                <PlayCircle size={15} /> Process Month-End Payroll
              </button>
            </div>
          )}
        </div>

        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Month</th>
                <th>Employee</th>
                <th>Base Salary (₹)</th>
                <th>Encashed Monthly Leaves</th>
                <th>Emergency Deductions</th>
                <th>Net Payable Salary (₹)</th>
                <th>Status</th>
              </tr>
            </thead>
            <tbody>
              {isLoading ? (
                <tr><td colSpan="7">Loading payroll records...</td></tr>
              ) : records.length === 0 ? (
                <tr><td colSpan="7" className="empty-state">No monthly payroll runs recorded yet.</td></tr>
              ) : (
                records.map((r) => (
                  <tr key={r.id}>
                    <td><strong>{r.payrollMonth}</strong></td>
                    <td>{r.fullName} ({r.username})</td>
                    <td>₹{Number(r.baseSalaryInr).toLocaleString()}</td>
                    <td style={{ color: '#15803d' }}>
                      {r.encashedDays} days (+₹{Number(r.encashmentBonusInr).toFixed(2)})
                    </td>
                    <td style={{ color: '#b91c1c' }}>
                      {r.emergencyDays} days (-₹{Number(r.emergencyDeductionInr).toFixed(2)})
                    </td>
                    <td><strong>₹{Number(r.netSalaryInr).toLocaleString()}</strong></td>
                    <td><span className="badge badge-green">{r.status}</span></td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>

      <ConfirmDialog
        open={confirmProcess}
        title={`Process Payroll for ${payrollMonth}?`}
        message={`This will calculate leave encashment bonuses for unused Monthly Extra leaves, deduct approved Emergency leave days, create processed payslip records for ${payrollMonth}, and reset the monthly extra quota cycle.`}
        confirmLabel="Confirm & Process Payroll"
        onConfirm={handleProcessPayroll}
        onCancel={() => setConfirmProcess(false)}
      />
    </div>
  );
}
