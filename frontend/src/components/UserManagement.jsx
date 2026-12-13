import React, { useState } from 'react';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { Eye, EyeOff, UserPlus } from 'lucide-react';
import { chemTrackApi, getFriendlyError } from '../api/chemTrackApi';
import ConfirmDialog from './ConfirmDialog';

export default function UserManagement({ currentUser }) {
  const queryClient = useQueryClient();
  const [toast, setToast] = useState({ type: '', text: '' });
  const [showCreateModal, setShowCreateModal] = useState(false);
  const [showTempPassword, setShowTempPassword] = useState(false);
  const [editingRow, setEditingRow] = useState(null);
  const [confirmSaveRow, setConfirmSaveRow] = useState(null);

  const [newUser, setNewUser] = useState({
    employeeCode: '',
    username: '',
    fullName: '',
    email: '',
    password: '',
    role: 'EMPLOYEE',
    department: 'PRODUCTION',
    jobTitle: 'CHEMICAL_ENGINEER',
    assignedShiftName: 'MORNING SHIFT',
    reportingToUserId: '',
    baseSalaryInr: '35000',
  });

  const { data: users = [], isLoading } = useQuery({ queryKey: ['adminUsers'], queryFn: chemTrackApi.getUsers });
  const { data: supervisors = [] } = useQuery({ queryKey: ['supervisors'], queryFn: chemTrackApi.getSupervisors });
  const { data: enums = { roles: [], departments: [], jobTitles: [] } } = useQuery({
    queryKey: ['orgEnums'],
    queryFn: chemTrackApi.getOrgEnums,
  });

  const assignableRoles = (enums.roles || ['MANAGER', 'EMPLOYEE', 'WORKER', 'USER']).filter((r) => r !== 'ADMIN');

  const refreshUsers = () => {
    queryClient.invalidateQueries({ queryKey: ['adminUsers'] });
    queryClient.invalidateQueries({ queryKey: ['supervisors'] });
    queryClient.invalidateQueries({ queryKey: ['shiftRoster'] });
  };

  const handleCreateUser = async (e) => {
    e.preventDefault();
    try {
      await chemTrackApi.createUser({
        ...newUser,
        reportingToUserId: newUser.reportingToUserId ? Number(newUser.reportingToUserId) : null,
        baseSalaryInr: Number(newUser.baseSalaryInr || 30000),
      });
      setToast({
        type: 'success',
        text: `Employee ${newUser.username} created with role ${newUser.role}. User will be forced to change password at first sign-in.`,
      });
      setShowCreateModal(false);
      setNewUser({
        employeeCode: '', username: '', fullName: '', email: '', password: '',
        role: 'EMPLOYEE', department: 'PRODUCTION', jobTitle: 'CHEMICAL_ENGINEER',
        assignedShiftName: 'MORNING SHIFT', reportingToUserId: '', baseSalaryInr: '35000',
      });
      refreshUsers();
    } catch (err) {
      setToast({ type: 'error', text: getFriendlyError(err) });
    }
  };

  const handleSaveRoleUpdate = async () => {
    if (!confirmSaveRow) return;
    const row = confirmSaveRow;
    setConfirmSaveRow(null);
    try {
      await chemTrackApi.updateUserRole(row.id, {
        role: row.role,
        department: row.department,
        jobTitle: row.jobTitle,
        assignedShiftName: row.assignedShiftName || null,
        reportingToUserId: row.reportingToUserId ? Number(row.reportingToUserId) : null,
        baseSalaryInr: Number(row.baseSalaryInr || 0),
        active: row.active,
      });
      setToast({ type: 'success', text: `Updated role, department, shift & salary for ${row.fullName}.` });
      setEditingRow(null);
      refreshUsers();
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
          <strong>Admin Governance Policy:</strong> New registrations start as <strong>USER</strong> with{' '}
          <strong>UNASSIGNED</strong> department &amp; job title. Only the single Plant <strong>ADMIN</strong> ({currentUser?.username})
          assigns operational Roles, Departments, Job Titles, Shifts, Supervisors, and Monthly Base Salaries.
        </span>
      </div>

      <div className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">Plant Staff Directory &amp; Role Assignment</h2>
            <p className="card-subtitle">Enum-enforced Departments &amp; Job Titles, Reporting Hierarchy, and Salary Configuration</p>
          </div>
          <button type="button" className="btn btn-primary" onClick={() => setShowCreateModal(true)}>
            <UserPlus size={15} /> Provision Employee
          </button>
        </div>

        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Code &amp; Name</th>
                <th>Role</th>
                <th>Department &amp; Job Title</th>
                <th>Shift</th>
                <th>Reports To</th>
                <th>Base Salary (₹)</th>
                <th>Action</th>
              </tr>
            </thead>
            <tbody>
              {isLoading ? (
                <tr><td colSpan="7">Loading user directory...</td></tr>
              ) : (
                users.map((u) => {
                  const isEditing = editingRow?.id === u.id;
                  const isAdminRow = u.role === 'ADMIN';
                  return (
                    <tr key={u.id}>
                      <td>
                        <strong>{u.employeeCode}</strong> — {u.fullName}
                        <div style={{ fontSize: 11.5, color: 'var(--text-secondary)' }}>@{u.username} • {u.email}</div>
                      </td>
                      <td>
                        {isEditing && !isAdminRow ? (
                          <select className="form-select" value={editingRow.role} onChange={(e) => setEditingRow({ ...editingRow, role: e.target.value })}>
                            {assignableRoles.map((r) => <option key={r} value={r}>{r}</option>)}
                          </select>
                        ) : (
                          <span className={`badge ${isAdminRow ? 'badge-purple' : u.role === 'MANAGER' ? 'badge-blue' : u.role === 'EMPLOYEE' ? 'badge-green' : 'badge-amber'}`}>
                            {u.role}
                          </span>
                        )}
                      </td>
                      <td>
                        {isEditing ? (
                          <div style={{ display: 'flex', flexDirection: 'column', gap: 4 }}>
                            <select className="form-select" value={editingRow.department || 'UNASSIGNED'} onChange={(e) => setEditingRow({ ...editingRow, department: e.target.value })}>
                              {(enums.departments || []).map((d) => <option key={d} value={d}>{d}</option>)}
                            </select>
                            <select className="form-select" value={editingRow.jobTitle || 'UNASSIGNED'} onChange={(e) => setEditingRow({ ...editingRow, jobTitle: e.target.value })}>
                              {(enums.jobTitles || []).map((j) => <option key={j} value={j}>{j.replace(/_/g, ' ')}</option>)}
                            </select>
                          </div>
                        ) : (
                          <div>
                            <strong>{u.department}</strong>
                            <div style={{ fontSize: 11.5, color: 'var(--text-secondary)' }}>{(u.jobTitle || 'UNASSIGNED').replace(/_/g, ' ')}</div>
                          </div>
                        )}
                      </td>
                      <td>
                        {isEditing ? (
                          <select className="form-select" value={editingRow.assignedShiftName || ''} onChange={(e) => setEditingRow({ ...editingRow, assignedShiftName: e.target.value })}>
                            <option value="">Unassigned</option>
                            <option value="MORNING SHIFT">MORNING SHIFT</option>
                            <option value="EVENING SHIFT">EVENING SHIFT</option>
                            <option value="NIGHT SHIFT">NIGHT SHIFT</option>
                          </select>
                        ) : (
                          u.assignedShiftName || '-'
                        )}
                      </td>
                      <td>
                        {isEditing && !isAdminRow ? (
                          <select className="form-select" value={editingRow.reportingToUserId || ''} onChange={(e) => setEditingRow({ ...editingRow, reportingToUserId: e.target.value })}>
                            <option value="">Plant Manager / None</option>
                            {supervisors.filter((s) => s.id !== u.id).map((s) => (
                              <option key={s.id} value={s.id}>{s.fullName} ({s.role})</option>
                            ))}
                          </select>
                        ) : (
                          u.reportingToName || '-'
                        )}
                      </td>
                      <td>
                        {isEditing ? (
                          <input type="number" className="form-input" style={{ width: 110 }} value={editingRow.baseSalaryInr ?? 30000} onChange={(e) => setEditingRow({ ...editingRow, baseSalaryInr: e.target.value })} />
                        ) : (
                          `₹${Number(u.baseSalaryInr || 0).toLocaleString()}`
                        )}
                      </td>
                      <td>
                        {isAdminRow ? (
                          <span className="badge badge-gray">Single Admin Protected</span>
                        ) : isEditing ? (
                          <div style={{ display: 'flex', gap: 6 }}>
                            <button type="button" className="btn btn-success btn-sm" onClick={() => setConfirmSaveRow(editingRow)}>Save</button>
                            <button type="button" className="btn btn-secondary btn-sm" onClick={() => setEditingRow(null)}>Cancel</button>
                          </div>
                        ) : (
                          <button type="button" className="btn btn-secondary btn-sm" onClick={() => setEditingRow({ ...u })}>
                            Assign Role / Dept
                          </button>
                        )}
                      </td>
                    </tr>
                  );
                })
              )}
            </tbody>
          </table>
        </div>
      </div>

      {showCreateModal && (
        <div className="modal-backdrop">
          <div className="modal-card wide">
            <h2 className="modal-title">Provision Employee Account (Must Change Password on First Login)</h2>
            <form onSubmit={handleCreateUser}>
              <div className="grid-3">
                <div className="form-group"><label className="form-label">Employee Code</label><input className="form-input" placeholder="EMP-012" value={newUser.employeeCode} onChange={(e) => setNewUser({ ...newUser, employeeCode: e.target.value })} required /></div>
                <div className="form-group"><label className="form-label">Username</label><input className="form-input" value={newUser.username} onChange={(e) => setNewUser({ ...newUser, username: e.target.value })} required /></div>
                <div className="form-group"><label className="form-label">Full Name</label><input className="form-input" value={newUser.fullName} onChange={(e) => setNewUser({ ...newUser, fullName: e.target.value })} required /></div>
              </div>
              <div className="grid-2">
                <div className="form-group"><label className="form-label">Email</label><input type="email" className="form-input" value={newUser.email} onChange={(e) => setNewUser({ ...newUser, email: e.target.value })} required /></div>
                <div className="form-group">
                  <label className="form-label">Temporary Initial Password</label>
                  <div className="password-input-wrap">
                    <input type={showTempPassword ? 'text' : 'password'} minLength={8} className="form-input" value={newUser.password} onChange={(e) => setNewUser({ ...newUser, password: e.target.value })} required />
                    <button type="button" className="password-toggle-btn" onClick={() => setShowTempPassword((p) => !p)}>{showTempPassword ? <EyeOff size={16} /> : <Eye size={16} />}</button>
                  </div>
                </div>
              </div>
              <div className="grid-3">
                <div className="form-group"><label className="form-label">Role</label><select className="form-select" value={newUser.role} onChange={(e) => setNewUser({ ...newUser, role: e.target.value })}>{assignableRoles.map((r) => <option key={r} value={r}>{r}</option>)}</select></div>
                <div className="form-group"><label className="form-label">Department (Enum)</label><select className="form-select" value={newUser.department} onChange={(e) => setNewUser({ ...newUser, department: e.target.value })}>{(enums.departments || []).map((d) => <option key={d} value={d}>{d}</option>)}</select></div>
                <div className="form-group"><label className="form-label">Job Title (Enum)</label><select className="form-select" value={newUser.jobTitle} onChange={(e) => setNewUser({ ...newUser, jobTitle: e.target.value })}>{(enums.jobTitles || []).map((j) => <option key={j} value={j}>{j.replace(/_/g, ' ')}</option>)}</select></div>
              </div>
              <div className="grid-3">
                <div className="form-group"><label className="form-label">Shift</label><select className="form-select" value={newUser.assignedShiftName} onChange={(e) => setNewUser({ ...newUser, assignedShiftName: e.target.value })}><option value="MORNING SHIFT">MORNING SHIFT</option><option value="EVENING SHIFT">EVENING SHIFT</option><option value="NIGHT SHIFT">NIGHT SHIFT</option></select></div>
                <div className="form-group"><label className="form-label">Reports To</label><select className="form-select" value={newUser.reportingToUserId} onChange={(e) => setNewUser({ ...newUser, reportingToUserId: e.target.value })}><option value="">None / Top Level</option>{supervisors.map((s) => <option key={s.id} value={s.id}>{s.fullName} ({s.role})</option>)}</select></div>
                <div className="form-group"><label className="form-label">Base Salary (₹)</label><input type="number" className="form-input" value={newUser.baseSalaryInr} onChange={(e) => setNewUser({ ...newUser, baseSalaryInr: e.target.value })} /></div>
              </div>
              <div className="modal-actions">
                <button type="button" className="btn btn-secondary" onClick={() => setShowCreateModal(false)}>Cancel</button>
                <button type="submit" className="btn btn-primary">Create Employee</button>
              </div>
            </form>
          </div>
        </div>
      )}

      <ConfirmDialog
        open={Boolean(confirmSaveRow)}
        title="Confirm Role & Org Update"
        message={confirmSaveRow ? `Update ${confirmSaveRow.fullName} to Role=${confirmSaveRow.role}, Dept=${confirmSaveRow.department}, Base Salary=₹${confirmSaveRow.baseSalaryInr}? This action is permanently recorded in the SHA-256 audit log.` : ''}
        confirmLabel="Apply Role Assignment"
        onConfirm={handleSaveRoleUpdate}
        onCancel={() => setConfirmSaveRow(null)}
      />
    </div>
  );
}
