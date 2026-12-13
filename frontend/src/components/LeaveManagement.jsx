import React, { useState } from 'react';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { CalendarPlus, Lock } from 'lucide-react';
import { chemTrackApi, getFriendlyError } from '../api/chemTrackApi';

export default function LeaveManagement({ currentUser }) {
  const queryClient = useQueryClient();
  const isAdmin = currentUser?.role === 'ADMIN';
  const canApprove = ['ADMIN', 'MANAGER', 'EMPLOYEE'].includes(currentUser?.role);

  const [form, setForm] = useState({
    leaveType: 'SICK',
    startDate: new Date().toISOString().split('T')[0],
    endDate: new Date().toISOString().split('T')[0],
    reason: '',
  });
  const [editingBalance, setEditingBalance] = useState(null);
  const [toast, setToast] = useState({ type: '', text: '' });

  const { data: myBalance } = useQuery({ queryKey: ['myLeaveBalance'], queryFn: () => chemTrackApi.getMyLeaveBalance() });
  const { data: requests = [] } = useQuery({ queryKey: ['leaveRequests'], queryFn: chemTrackApi.getLeaveRequests });
  const { data: allBalances = [] } = useQuery({
    queryKey: ['allLeaveBalances'],
    queryFn: () => chemTrackApi.getAllLeaveBalances(),
    enabled: ['ADMIN', 'MANAGER'].includes(currentUser?.role),
  });

  const refreshAll = () => {
    ['myLeaveBalance', 'leaveRequests', 'allLeaveBalances'].forEach((k) =>
      queryClient.invalidateQueries({ queryKey: [k] })
    );
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setToast({ type: '', text: '' });
    try {
      await chemTrackApi.submitLeaveRequest(form);
      setToast({
        type: 'success',
        text: 'Leave request routed to your designated Supervisor/Manager. Used balances update strictly upon approval.',
      });
      setForm({ ...form, reason: '' });
      refreshAll();
    } catch (err) {
      setToast({ type: 'error', text: getFriendlyError(err) });
    }
  };

  const handleSaveQuota = async (e) => {
    e.preventDefault();
    try {
      await chemTrackApi.adminSetLeaveBalance(editingBalance.userId, {
        leaveYear: editingBalance.leaveYear,
        cycleType: editingBalance.cycleType,
        sickAllocated: Number(editingBalance.sickAllocated),
        personalAllocated: Number(editingBalance.personalAllocated),
        assignedAllocated: Number(editingBalance.assignedAllocated),
        paidAllocated: Number(editingBalance.paidAllocated),
      });
      setToast({ type: 'success', text: `Annual leave quota saved for ${editingBalance.fullName}.` });
      setEditingBalance(null);
      refreshAll();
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

      {myBalance && (
        <div className="kpi-grid-5">
          <div className="kpi-card">
            <div className="kpi-label">Annual Paid Remaining</div>
            <div className="kpi-value blue">{myBalance.totalRemaining} / {myBalance.totalAllocated}</div>
            <div style={{ fontSize: 11.5, color: 'var(--text-secondary)' }}>30-day yearly paid policy</div>
          </div>
          <div className="kpi-card">
            <div className="kpi-label">Sick / Personal / Assigned</div>
            <div style={{ fontSize: 13.5, fontWeight: 700, marginTop: 6 }}>
              Sick: {myBalance.sickAllocated - myBalance.sickUsed}/{myBalance.sickAllocated} •{' '}
              Pers: {myBalance.personalAllocated - myBalance.personalUsed}/{myBalance.personalAllocated} •{' '}
              Asgn: {myBalance.assignedAllocated - myBalance.assignedUsed}/{myBalance.assignedAllocated}
            </div>
          </div>
          <div className="kpi-card">
            <div className="kpi-label">Annual General Paid</div>
            <div className="kpi-value green">{myBalance.paidAllocated - myBalance.paidUsed} / {myBalance.paidAllocated}</div>
          </div>
          <div className="kpi-card">
            <div className="kpi-label">Monthly Extra Quota</div>
            <div className="kpi-value orange">{myBalance.monthlyExtraRemaining} / {myBalance.monthlyExtraAllocated}</div>
            <div style={{ fontSize: 11, color: 'var(--text-secondary)' }}>Unused auto-encashes at month-end</div>
          </div>
          <div className="kpi-card">
            <div className="kpi-label">Emergency Leave Used</div>
            <div className="kpi-value red">{myBalance.emergencyUsed} days</div>
            <div style={{ fontSize: 11, color: 'var(--text-secondary)' }}>Deducts daily salary @ payroll</div>
          </div>
        </div>
      )}

      <div className="card" style={{ marginBottom: 20 }}>
        <div className="card-header">
          <div>
            <h2 className="card-title"><CalendarPlus size={16} style={{ verticalAlign: 'middle' }} /> Apply for Leave</h2>
            <p className="card-subtitle">
              Used leave counters update automatically when approved — never manually edited. Reasons remain private to Supervisor/Manager.
            </p>
          </div>
        </div>
        <form className="card-body" onSubmit={handleSubmit}>
          <div style={{ display: 'grid', gridTemplateColumns: '1.3fr 1fr 1fr 2fr auto', gap: 10, alignItems: 'end' }}>
            <div className="form-group" style={{ marginBottom: 0 }}>
              <label className="form-label">Leave Type</label>
              <select className="form-select" value={form.leaveType} onChange={(e) => setForm({ ...form, leaveType: e.target.value })}>
                <option value="SICK">SICK LEAVE (Paid Quota)</option>
                <option value="PERSONAL">PERSONAL LEAVE (Paid Quota)</option>
                <option value="ASSIGNED">ASSIGNED LEAVE (Paid Quota)</option>
                <option value="PAID">GENERAL PAID LEAVE</option>
                <option value="MONTHLY_EXTRA">MONTHLY EXTRA (2/mo)</option>
                <option value="EMERGENCY">EMERGENCY (Salary Deduction)</option>
              </select>
            </div>
            <div className="form-group" style={{ marginBottom: 0 }}>
              <label className="form-label">Start Date</label>
              <input type="date" className="form-input" value={form.startDate} onChange={(e) => setForm({ ...form, startDate: e.target.value })} required />
            </div>
            <div className="form-group" style={{ marginBottom: 0 }}>
              <label className="form-label">End Date</label>
              <input type="date" className="form-input" value={form.endDate} onChange={(e) => setForm({ ...form, endDate: e.target.value })} required />
            </div>
            <div className="form-group" style={{ marginBottom: 0 }}>
              <label className="form-label">Reason (Private)</label>
              <input className="form-input" placeholder="Describe reason..." value={form.reason} onChange={(e) => setForm({ ...form, reason: e.target.value })} required />
            </div>
            <button type="submit" className="btn btn-primary">Submit Request</button>
          </div>
        </form>
      </div>

      <div className="card" style={{ marginBottom: 20 }}>
        <div className="card-header"><h3 className="card-title">Leave Approval Queue &amp; History</h3></div>
        <div className="table-wrap">
          <table>
            <thead>
              <tr><th>Code</th><th>Applicant</th><th>Type &amp; Dates</th><th>Approver</th><th>Private Reason</th><th>Status</th><th>Action</th></tr>
            </thead>
            <tbody>
              {requests.map((r) => (
                <tr key={r.id}>
                  <td><strong>{r.requestCode}</strong></td>
                  <td>{r.fullName} ({r.userRole})</td>
                  <td>
                    <span className="badge badge-blue">{r.leaveType}</span> ({r.daysCount}d)
                    <div style={{ fontSize: 11.5 }}>{r.startDate} → {r.endDate}</div>
                  </td>
                  <td>{r.approverName || 'Manager'}</td>
                  <td>
                    {r.reasonVisible ? r.reason : (
                      <span style={{ color: 'var(--text-secondary)', fontSize: 12 }}><Lock size={12} /> {r.reason}</span>
                    )}
                  </td>
                  <td>
                    <span className={`badge ${r.status === 'APPROVED' ? 'badge-green' : r.status === 'REJECTED' || r.status === 'CANCELLED' ? 'badge-red' : 'badge-amber'}`}>
                      {r.status}
                    </span>
                  </td>
                  <td>
                    {r.status === 'PENDING' && (
                      <div style={{ display: 'flex', gap: 6 }}>
                        {canApprove && r.username !== currentUser.username && (
                          <>
                            <button type="button" className="btn btn-success btn-sm" onClick={async () => { await chemTrackApi.approveLeaveRequest(r.id, 'Approved'); refreshAll(); }}>Approve</button>
                            <button type="button" className="btn btn-danger btn-sm" onClick={async () => { await chemTrackApi.rejectLeaveRequest(r.id, 'Shift conflict'); refreshAll(); }}>Reject</button>
                          </>
                        )}
                        {r.username === currentUser.username && (
                          <button type="button" className="btn btn-secondary btn-sm" onClick={async () => { await chemTrackApi.cancelLeaveRequest(r.id); refreshAll(); }}>Cancel</button>
                        )}
                      </div>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      {isAdmin && (
        <div className="card">
          <div className="card-header"><h3 className="card-title">Admin: Yearly Leave Quota Policy (Used Counts Are System-Managed Only)</h3></div>
          <div className="table-wrap">
            <table>
              <thead><tr><th>Employee</th><th>Cycle</th><th>Sick (Used/Alloc)</th><th>Personal</th><th>Assigned</th><th>Paid</th><th>Monthly Extra</th><th>Emergency Used</th><th>Policy</th></tr></thead>
              <tbody>
                {allBalances.map((b) => (
                  <tr key={b.id}>
                    <td><strong>{b.fullName}</strong> ({b.username})</td>
                    <td>{b.cycleType} ({b.leaveYear})</td>
                    <td>{b.sickUsed}/{b.sickAllocated}</td>
                    <td>{b.personalUsed}/{b.personalAllocated}</td>
                    <td>{b.assignedUsed}/{b.assignedAllocated}</td>
                    <td>{b.paidUsed}/{b.paidAllocated}</td>
                    <td>{b.monthlyExtraUsed}/{b.monthlyExtraAllocated}</td>
                    <td>{b.emergencyUsed}</td>
                    <td>
                      <button type="button" className="btn btn-secondary btn-sm" onClick={() => setEditingBalance({ ...b })}>
                        Set Quotas
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {editingBalance && (
        <div className="modal-backdrop">
          <div className="modal-card">
            <h2 className="modal-title">Configure Yearly Quota — {editingBalance.fullName}</h2>
            <form onSubmit={handleSaveQuota}>
              <div className="grid-2">
                <div className="form-group"><label className="form-label">Cycle Type</label><select className="form-select" value={editingBalance.cycleType} onChange={(e) => setEditingBalance({ ...editingBalance, cycleType: e.target.value })}><option value="YEARLY">YEARLY</option><option value="HALF_YEARLY">HALF_YEARLY</option></select></div>
                <div className="form-group"><label className="form-label">Paid General Allocation</label><input type="number" min="0" className="form-input" value={editingBalance.paidAllocated} onChange={(e) => setEditingBalance({ ...editingBalance, paidAllocated: e.target.value })} /></div>
              </div>
              <div className="grid-3">
                <div className="form-group"><label className="form-label">Sick</label><input type="number" min="0" className="form-input" value={editingBalance.sickAllocated} onChange={(e) => setEditingBalance({ ...editingBalance, sickAllocated: e.target.value })} /></div>
                <div className="form-group"><label className="form-label">Personal</label><input type="number" min="0" className="form-input" value={editingBalance.personalAllocated} onChange={(e) => setEditingBalance({ ...editingBalance, personalAllocated: e.target.value })} /></div>
                <div className="form-group"><label className="form-label">Assigned</label><input type="number" min="0" className="form-input" value={editingBalance.assignedAllocated} onChange={(e) => setEditingBalance({ ...editingBalance, assignedAllocated: e.target.value })} /></div>
              </div>
              <div className="modal-actions">
                <button type="button" className="btn btn-secondary" onClick={() => setEditingBalance(null)}>Cancel</button>
                <button type="submit" className="btn btn-primary">Update Quota</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
