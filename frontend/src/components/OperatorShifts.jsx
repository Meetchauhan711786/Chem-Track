import React, { useState } from 'react';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { Calendar, Clock, Download, Hand, Lock, Plus, Trash2, Users } from 'lucide-react';
import { chemTrackApi, getFriendlyError } from '../api/chemTrackApi';

export default function OperatorShifts({ currentUser }) {
  const queryClient = useQueryClient();
  const isManagerOrAdmin = currentUser?.role === 'ADMIN' || currentUser?.role === 'MANAGER';
  const canExportAttendance = ['ADMIN', 'MANAGER', 'EMPLOYEE'].includes(currentUser?.role);

  const [selectedShift, setSelectedShift] = useState(currentUser?.assignedShiftName || 'MORNING SHIFT');
  const [punchNotes, setPunchNotes] = useState('');
  const [toast, setToast] = useState({ type: '', text: '' });

  const [absenceForm, setAbsenceForm] = useState({
    shiftName: currentUser?.assignedShiftName || 'MORNING SHIFT',
    absenceDate: new Date().toISOString().split('T')[0],
    reason: '',
  });
  const [replacementSelections, setReplacementSelections] = useState({});

  const [handoverForm, setHandoverForm] = useState({
    shiftName: currentUser?.assignedShiftName || 'MORNING SHIFT',
    shiftType: 'MORNING',
    supervisorName: currentUser?.reportingToName || '',
    batchesProcessed: '',
    workSummary: '',
    handoverNotes: '',
  });

  const [showAddShift, setShowAddShift] = useState(false);
  const [shiftForm, setShiftForm] = useState({
    shiftType: 'NIGHT', shiftName: '', timeRange: '22:00 – 06:00', accentColor: 'purple', supervisorName: '', assignedOperatorsCount: 6,
  });
  const [showAddHoliday, setShowAddHoliday] = useState(false);
  const [holidayForm, setHolidayForm] = useState({
    holidayDate: new Date().toISOString().split('T')[0], title: '', holidayType: 'PUBLIC_HOLIDAY', description: '',
  });

  const { data: roster = [] } = useQuery({ queryKey: ['shiftRoster'], queryFn: chemTrackApi.getShiftRoster });
  const { data: attendance = [] } = useQuery({ queryKey: ['attendance'], queryFn: chemTrackApi.getAttendance });
  const { data: coverages = [] } = useQuery({ queryKey: ['shiftCoverages'], queryFn: chemTrackApi.getShiftCoverages });
  const { data: coverageStaff = [] } = useQuery({ queryKey: ['coverageStaff'], queryFn: chemTrackApi.getCoverageStaff });
  const { data: handovers = [] } = useQuery({ queryKey: ['handovers'], queryFn: chemTrackApi.getShiftHandovers });
  const { data: holidays = [] } = useQuery({ queryKey: ['holidays'], queryFn: chemTrackApi.getHolidays });

  const invalidateShifts = () => {
    ['shiftRoster', 'attendance', 'shiftCoverages', 'handovers', 'holidays'].forEach((k) =>
      queryClient.invalidateQueries({ queryKey: [k] })
    );
  };

  const handlePunchIn = async () => {
    try {
      await chemTrackApi.punchIn({ shiftName: selectedShift, notes: punchNotes });
      setToast({ type: 'success', text: `Punched in for ${selectedShift}.` });
      setPunchNotes('');
      invalidateShifts();
    } catch (err) {
      setToast({ type: 'error', text: getFriendlyError(err) });
    }
  };

  const handlePunchOut = async () => {
    try {
      await chemTrackApi.punchOut({ notes: punchNotes });
      setToast({ type: 'success', text: 'Punched out and worked duration calculated.' });
      setPunchNotes('');
      invalidateShifts();
    } catch (err) {
      setToast({ type: 'error', text: getFriendlyError(err) });
    }
  };

  const handleReportAbsence = async (e) => {
    e.preventDefault();
    try {
      await chemTrackApi.reportShiftAbsence(absenceForm);
      setToast({ type: 'success', text: 'Absence alert sent cleanly. Your private reason is restricted to Supervisor/Manager.' });
      setAbsenceForm({ ...absenceForm, reason: '' });
      invalidateShifts();
    } catch (err) {
      setToast({ type: 'error', text: getFriendlyError(err) });
    }
  };

  const handleCoverShift = async (covId) => {
    try {
      const replacementId = replacementSelections[covId] ? Number(replacementSelections[covId]) : null;
      await chemTrackApi.coverShift(covId, replacementId);
      setToast({ type: 'success', text: 'Shift coverage assigned cleanly.' });
      invalidateShifts();
    } catch (err) {
      setToast({ type: 'error', text: getFriendlyError(err) });
    }
  };

  const handleLogHandover = async (e) => {
    e.preventDefault();
    try {
      await chemTrackApi.logShiftHandover(handoverForm);
      setToast({ type: 'success', text: 'Shift handover entry saved.' });
      setHandoverForm({ ...handoverForm, batchesProcessed: '', workSummary: '', handoverNotes: '' });
      invalidateShifts();
    } catch (err) {
      setToast({ type: 'error', text: getFriendlyError(err) });
    }
  };

  const handleCreateShift = async (e) => {
    e.preventDefault();
    try {
      await chemTrackApi.createShift({
        ...shiftForm,
        assignedOperatorsCount: Number(shiftForm.assignedOperatorsCount),
      });
      setToast({ type: 'success', text: `Shift ${shiftForm.shiftName} created.` });
      setShowAddShift(false);
      invalidateShifts();
    } catch (err) {
      setToast({ type: 'error', text: getFriendlyError(err) });
    }
  };

  const handleCreateHoliday = async (e) => {
    e.preventDefault();
    try {
      await chemTrackApi.createHoliday(holidayForm);
      setToast({ type: 'success', text: `Holiday "${holidayForm.title}" added.` });
      setShowAddHoliday(false);
      invalidateShifts();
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

      <div className="card" style={{ marginBottom: 20 }}>
        <div className="card-header">
          <div>
            <h2 className="card-title">Daily Biometric Punch In / Punch Out</h2>
            <p className="card-subtitle">Track operator arrival, shift assignment, and active floor hours</p>
          </div>
          {canExportAttendance && (
            <button type="button" className="btn btn-secondary btn-sm" onClick={() => chemTrackApi.exportCsvReport('attendance')}>
              <Download size={14} /> Attendance CSV
            </button>
          )}
        </div>
        <div className="card-body">
          <div style={{ display: 'grid', gridTemplateColumns: '1.5fr 2fr auto auto', gap: 10, alignItems: 'end', marginBottom: 16 }}>
            <div className="form-group" style={{ marginBottom: 0 }}>
              <label className="form-label">Select Shift</label>
              <select className="form-select" value={selectedShift} onChange={(e) => setSelectedShift(e.target.value)}>
                {roster.length > 0
                  ? roster.map((s) => <option key={s.id} value={s.shiftName}>{s.shiftName} ({s.timeRange})</option>)
                  : ['MORNING SHIFT', 'EVENING SHIFT', 'NIGHT SHIFT'].map((n) => <option key={n} value={n}>{n}</option>)}
              </select>
            </div>
            <div className="form-group" style={{ marginBottom: 0 }}>
              <label className="form-label">Shift / Handover Note (Optional)</label>
              <input className="form-input" placeholder="Station / reactor assigned..." value={punchNotes} onChange={(e) => setPunchNotes(e.target.value)} />
            </div>
            <button type="button" className="btn btn-success" onClick={handlePunchIn}><Clock size={15} /> Punch In</button>
            <button type="button" className="btn btn-danger" onClick={handlePunchOut}><Clock size={15} /> Punch Out</button>
          </div>

          <div className="table-wrap">
            <table>
              <thead>
                <tr><th>Date</th><th>Staff &amp; Role</th><th>Shift</th><th>Punch In</th><th>Punch Out</th><th>Worked</th><th>Status</th></tr>
              </thead>
              <tbody>
                {attendance.slice(0, 12).map((a) => (
                  <tr key={a.id}>
                    <td>{a.workDate}</td>
                    <td><strong>{a.fullName}</strong> ({a.role})</td>
                    <td>{a.shiftName}</td>
                    <td>{a.punchInTime ? new Date(a.punchInTime).toLocaleTimeString() : '-'}</td>
                    <td>{a.punchOutTime ? new Date(a.punchOutTime).toLocaleTimeString() : 'Active'}</td>
                    <td>{a.workedMinutes != null ? `${a.workedMinutes} mins` : '-'}</td>
                    <td><span className={`badge ${a.status === 'COMPLETED' ? 'badge-green' : 'badge-amber'}`}>{a.status}</span></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      </div>

      <div className="card" style={{ marginBottom: 20 }}>
        <div className="card-header">
          <div>
            <h2 className="card-title">Plant Shift Roster &amp; Reporting Hierarchy</h2>
            <p className="card-subtitle">Includes Morning, Evening, and Night Shifts showing who reports under whom</p>
          </div>
          {isManagerOrAdmin && (
            <button type="button" className="btn btn-primary btn-sm" onClick={() => setShowAddShift(true)}>
              <Plus size={14} /> Add Shift Schedule
            </button>
          )}
        </div>
        <div className="card-body">
          <div className="shift-grid">
            {roster.map((s) => (
              <div className="shift-card" key={s.id}>
                <div className={s.accentColor === 'orange' ? 'shift-title-orange' : s.accentColor === 'purple' ? 'shift-title-purple' : 'shift-title-blue'}>
                  {s.shiftName} ({s.timeRange})
                </div>
                <div style={{ fontSize: 13, fontWeight: 600, marginBottom: 4 }}>
                  Supervisor: {s.supervisorName}
                </div>
                <div style={{ fontSize: 12, color: 'var(--text-secondary)', marginBottom: 8 }}>
                  Allocated Capacity: {s.assignedOperatorsCount} operators
                </div>
                {s.assignedStaff?.length > 0 ? (
                  s.assignedStaff.map((u) => (
                    <div className="staff-pill" key={u.userId}>
                      <strong>{u.fullName}</strong> ({u.role})
                      <div style={{ fontSize: 11, color: 'var(--text-secondary)' }}>
                        Dept: {u.department} • Reports to: {u.reportingToName}
                      </div>
                    </div>
                  ))
                ) : (
                  <div style={{ fontSize: 12, color: 'var(--text-secondary)' }}>No individual staff linked yet.</div>
                )}
              </div>
            ))}
          </div>
        </div>
      </div>

      <div className="card" style={{ marginBottom: 20 }}>
        <div className="card-header">
          <div>
            <h2 className="card-title">Shift Absence Alerts &amp; Replacement Coverage</h2>
            <p className="card-subtitle">Notify floor team if unavailable so a standby operator can step in; personal reasons remain private</p>
          </div>
        </div>
        <div className="card-body">
          <form onSubmit={handleReportAbsence} style={{ display: 'grid', gridTemplateColumns: '1fr 1fr 2fr auto', gap: 10, alignItems: 'end', marginBottom: 16 }}>
            <div className="form-group" style={{ marginBottom: 0 }}>
              <label className="form-label">Shift</label>
              <select className="form-select" value={absenceForm.shiftName} onChange={(e) => setAbsenceForm({ ...absenceForm, shiftName: e.target.value })}>
                {['MORNING SHIFT', 'EVENING SHIFT', 'NIGHT SHIFT'].map((n) => <option key={n} value={n}>{n}</option>)}
              </select>
            </div>
            <div className="form-group" style={{ marginBottom: 0 }}>
              <label className="form-label">Date</label>
              <input type="date" className="form-input" value={absenceForm.absenceDate} onChange={(e) => setAbsenceForm({ ...absenceForm, absenceDate: e.target.value })} required />
            </div>
            <div className="form-group" style={{ marginBottom: 0 }}>
              <label className="form-label">Private Reason (Visible Only to Supervisor/Manager)</label>
              <input className="form-input" placeholder="Medical / urgent personal matter..." value={absenceForm.reason} onChange={(e) => setAbsenceForm({ ...absenceForm, reason: e.target.value })} required />
            </div>
            <button type="submit" className="btn btn-warning"><Hand size={14} /> Alert Team</button>
          </form>

          <div className="table-wrap">
            <table>
              <thead>
                <tr><th>Notice #</th><th>Absent Staff</th><th>Shift &amp; Date</th><th>Reason Visibility</th><th>Status / Covering Staff</th><th>Cover Action</th></tr>
              </thead>
              <tbody>
                {coverages.map((c) => (
                  <tr key={c.id}>
                    <td><strong>{c.noticeCode}</strong></td>
                    <td>{c.absentFullName} ({c.absentUserRole})</td>
                    <td>{c.shiftName} • {c.absenceDate}</td>
                    <td>
                      {c.reasonVisible ? (
                        <span>{c.reason}</span>
                      ) : (
                        <span style={{ color: 'var(--text-secondary)', fontSize: 12 }}><Lock size={12} /> {c.reason}</span>
                      )}
                    </td>
                    <td>
                      <span className={`badge ${c.status === 'COVERED' ? 'badge-green' : 'badge-red'}`}>{c.status}</span>
                      {c.coveringFullName && <div style={{ fontSize: 11.5 }}>By: {c.coveringFullName}</div>}
                    </td>
                    <td>
                      {c.status === 'OPEN' && (
                        <div style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                          {isManagerOrAdmin && (
                            <select
                              className="form-select"
                              style={{ width: 140, padding: '4px 8px', fontSize: 12 }}
                              value={replacementSelections[c.id] || ''}
                              onChange={(e) => setReplacementSelections({ ...replacementSelections, [c.id]: e.target.value })}
                            >
                              <option value="">Self-Volunteer</option>
                              {coverageStaff.map((st) => <option key={st.userId} value={st.userId}>{st.fullName}</option>)}
                            </select>
                          )}
                          <button type="button" className="btn btn-primary btn-sm" onClick={() => handleCoverShift(c.id)}>
                            {isManagerOrAdmin && replacementSelections[c.id] ? 'Assign Standby' : 'Take Shift'}
                          </button>
                        </div>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      </div>

      <div className="grid-2">
        <div className="card">
          <div className="card-header"><h3 className="card-title"><Users size={16} style={{ verticalAlign: 'middle' }} /> Shift Handover Log</h3></div>
          <div className="card-body">
            <form onSubmit={handleLogHandover} style={{ marginBottom: 14 }}>
              <div className="grid-2">
                <input className="form-input" placeholder="Batches Processed (e.g. ETH-2026-01)" value={handoverForm.batchesProcessed} onChange={(e) => setHandoverForm({ ...handoverForm, batchesProcessed: e.target.value })} />
                <select className="form-select" value={handoverForm.shiftName} onChange={(e) => setHandoverForm({ ...handoverForm, shiftName: e.target.value })}>
                  {['MORNING SHIFT', 'EVENING SHIFT', 'NIGHT SHIFT'].map((n) => <option key={n} value={n}>{n}</option>)}
                </select>
              </div>
              <input className="form-input" style={{ marginTop: 8 }} placeholder="Work summary completed during shift..." value={handoverForm.workSummary} onChange={(e) => setHandoverForm({ ...handoverForm, workSummary: e.target.value })} required />
              <div style={{ display: 'flex', gap: 8, marginTop: 8 }}>
                <input className="form-input" placeholder="Next-shift handover notes..." value={handoverForm.handoverNotes} onChange={(e) => setHandoverForm({ ...handoverForm, handoverNotes: e.target.value })} />
                <button type="submit" className="btn btn-primary btn-sm">Log</button>
              </div>
            </form>
            {handovers.slice(0, 6).map((h) => (
              <div className="staff-pill" key={h.id}>
                <strong>{h.shiftName}</strong> — {h.loggedByUsername} ({new Date(h.loggedAt).toLocaleString()})
                <div>{h.workSummary} {h.batchesProcessed ? `[${h.batchesProcessed}]` : ''}</div>
              </div>
            ))}
          </div>
        </div>

        <div className="card">
          <div className="card-header">
            <h3 className="card-title"><Calendar size={16} style={{ verticalAlign: 'middle' }} /> Plant Holiday Calendar</h3>
            {isManagerOrAdmin && (
              <button type="button" className="btn btn-secondary btn-sm" onClick={() => setShowAddHoliday(true)}>+ Add Holiday</button>
            )}
          </div>
          <div className="table-wrap">
            <table>
              <thead><tr><th>Date</th><th>Occasion</th><th>Type</th>{isManagerOrAdmin && <th />}</tr></thead>
              <tbody>
                {holidays.map((h) => (
                  <tr key={h.id}>
                    <td>{h.holidayDate}</td>
                    <td><strong>{h.title}</strong><div style={{ fontSize: 11.5, color: 'var(--text-secondary)' }}>{h.description}</div></td>
                    <td><span className="badge badge-blue">{h.holidayType.replace(/_/g, ' ')}</span></td>
                    {isManagerOrAdmin && (
                      <td><button type="button" className="btn btn-danger btn-sm" onClick={async () => { await chemTrackApi.deleteHoliday(h.id); invalidateShifts(); }}><Trash2 size={12} /></button></td>
                    )}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      </div>

      {showAddShift && (
        <div className="modal-backdrop">
          <div className="modal-card">
            <h2 className="modal-title">Add Shift Schedule</h2>
            <form onSubmit={handleCreateShift}>
              <div className="form-group"><label className="form-label">Shift Name</label><input className="form-input" placeholder="WEEKEND NIGHT SHIFT" value={shiftForm.shiftName} onChange={(e) => setShiftForm({ ...shiftForm, shiftName: e.target.value })} required /></div>
              <div className="grid-2">
                <div className="form-group"><label className="form-label">Shift Type</label><select className="form-select" value={shiftForm.shiftType} onChange={(e) => setShiftForm({ ...shiftForm, shiftType: e.target.value })}><option value="MORNING">MORNING</option><option value="EVENING">EVENING</option><option value="NIGHT">NIGHT</option></select></div>
                <div className="form-group"><label className="form-label">Time Range</label><input className="form-input" value={shiftForm.timeRange} onChange={(e) => setShiftForm({ ...shiftForm, timeRange: e.target.value })} required /></div>
              </div>
              <div className="grid-2">
                <div className="form-group"><label className="form-label">Supervisor</label><input className="form-input" value={shiftForm.supervisorName} onChange={(e) => setShiftForm({ ...shiftForm, supervisorName: e.target.value })} required /></div>
                <div className="form-group"><label className="form-label">Operators Count</label><input type="number" className="form-input" value={shiftForm.assignedOperatorsCount} onChange={(e) => setShiftForm({ ...shiftForm, assignedOperatorsCount: e.target.value })} required /></div>
              </div>
              <div className="modal-actions">
                <button type="button" className="btn btn-secondary" onClick={() => setShowAddShift(false)}>Cancel</button>
                <button type="submit" className="btn btn-primary">Save Shift</button>
              </div>
            </form>
          </div>
        </div>
      )}

      {showAddHoliday && (
        <div className="modal-backdrop">
          <div className="modal-card">
            <h2 className="modal-title">Add Plant Holiday / Shutdown</h2>
            <form onSubmit={handleCreateHoliday}>
              <div className="grid-2">
                <div className="form-group"><label className="form-label">Date</label><input type="date" className="form-input" value={holidayForm.holidayDate} onChange={(e) => setHolidayForm({ ...holidayForm, holidayDate: e.target.value })} required /></div>
                <div className="form-group"><label className="form-label">Type</label><select className="form-select" value={holidayForm.holidayType} onChange={(e) => setHolidayForm({ ...holidayForm, holidayType: e.target.value })}><option value="PUBLIC_HOLIDAY">PUBLIC HOLIDAY</option><option value="PLANT_SHUTDOWN">PLANT SHUTDOWN</option><option value="MAINTENANCE">MAINTENANCE</option><option value="SAFETY_AUDIT">SAFETY AUDIT</option></select></div>
              </div>
              <div className="form-group"><label className="form-label">Title</label><input className="form-input" value={holidayForm.title} onChange={(e) => setHolidayForm({ ...holidayForm, title: e.target.value })} required /></div>
              <div className="form-group"><label className="form-label">Description</label><input className="form-input" value={holidayForm.description} onChange={(e) => setHolidayForm({ ...holidayForm, description: e.target.value })} /></div>
              <div className="modal-actions">
                <button type="button" className="btn btn-secondary" onClick={() => setShowAddHoliday(false)}>Cancel</button>
                <button type="submit" className="btn btn-primary">Save Holiday</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
