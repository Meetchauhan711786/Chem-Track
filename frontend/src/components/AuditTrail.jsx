import React, { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { Download, Search, ShieldAlert, ShieldCheck } from 'lucide-react';
import { chemTrackApi, getFriendlyError } from '../api/chemTrackApi';

const AUDIT_ACTIONS = [
  'USER_LOGIN', 'LOGIN_FAILED', 'ACCOUNT_LOCKED', 'USER_SIGNUP', 'USER_LOGOUT',
  'PASSWORD_CHANGED', 'PASSWORD_RESET', 'ACCESS_DENIED', 'UPDATE_USER_ROLE',
  'CREATE_USER', 'CREATE_CHEMICAL', 'UPLOAD_SDS', 'PROCUREMENT_BUY',
  'DISTRIBUTION_SELL', 'STOCK_ADJUSTMENT', 'CREATE_PO', 'RECEIVE_GOODS',
  'ISSUE_INVOICE', 'CREATE_PRODUCT', 'CREATE_BATCH', 'LOG_BATCH_CHEMICAL_USAGE',
  'SUBMIT_QC_RESULTS', 'MANAGER_QC_PASSED', 'MANAGER_QC_FAILED',
  'SUBMIT_LEAVE_REQUEST', 'APPROVE_LEAVE_REQUEST', 'REJECT_LEAVE_REQUEST',
  'RUN_PAYROLL', 'TRIGGER_ALERT', 'UPDATE_SETTINGS',
];

export default function AuditTrail() {
  const [filters, setFilters] = useState({ actor: '', action: '', entityType: '', fromDate: '', toDate: '' });
  const [appliedFilters, setAppliedFilters] = useState({});
  const [page, setPage] = useState(0);
  const [verifyResult, setVerifyResult] = useState(null);
  const [error, setError] = useState('');

  const { data: auditPage, isLoading } = useQuery({
    queryKey: ['auditLogs', appliedFilters, page],
    queryFn: () => chemTrackApi.searchAuditLogs({ ...appliedFilters, page, size: 20 }),
  });

  const logs = auditPage?.content || [];
  const totalPages = auditPage?.totalPages || 0;

  const handleApplyFilters = (e) => {
    e.preventDefault();
    setPage(0);
    setAppliedFilters({ ...filters });
  };

  const handleVerifyChain = async () => {
    setError('');
    try {
      const res = await chemTrackApi.verifyAuditChain();
      setVerifyResult(res);
    } catch (err) {
      setError(getFriendlyError(err));
    }
  };

  const handleExportCsv = async () => {
    try {
      await chemTrackApi.exportAuditCsv(appliedFilters);
    } catch (err) {
      setError(getFriendlyError(err));
    }
  };

  return (
    <div>
      {error && <div className="toast toast-error">{error}</div>}

      {verifyResult && (
        <div className={`toast ${verifyResult.valid ? 'toast-success' : 'toast-error'}`}>
          <span style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
            {verifyResult.valid ? <ShieldCheck size={18} /> : <ShieldAlert size={18} />}
            <strong>{verifyResult.valid ? 'SHA-256 Chain Verified:' : 'Tampering Detected:'}</strong>{' '}
            {verifyResult.message} ({verifyResult.verifiedRecords}/{verifyResult.totalRecords} records verified)
          </span>
          <button type="button" className="link-btn" onClick={() => setVerifyResult(null)}>Dismiss</button>
        </div>
      )}

      <div className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">ALCOA+ Tamper-Evident Audit Trail</h2>
            <p className="card-subtitle">Append-only, immutable SHA-256 hash-chained log of all plant operations</p>
          </div>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            <button type="button" className="btn btn-primary btn-sm" onClick={handleVerifyChain}>
              <ShieldCheck size={14} /> Verify Chain Integrity
            </button>
            <button type="button" className="btn btn-secondary btn-sm" onClick={handleExportCsv}>
              <Download size={14} /> Export Filtered CSV
            </button>
          </div>
        </div>

        <form onSubmit={handleApplyFilters} style={{ padding: '14px 22px', borderBottom: '1px solid var(--border-color)', display: 'grid', gridTemplateColumns: '1fr 1.2fr 1fr 1fr 1fr auto', gap: 8, alignItems: 'end' }}>
          <div><label className="form-label">Actor</label><input className="form-input" placeholder="username" value={filters.actor} onChange={(e) => setFilters({ ...filters, actor: e.target.value })} /></div>
          <div>
            <label className="form-label">Action</label>
            <select className="form-select" value={filters.action} onChange={(e) => setFilters({ ...filters, action: e.target.value })}>
              <option value="">All Actions</option>
              {AUDIT_ACTIONS.map((a) => <option key={a} value={a}>{a}</option>)}
            </select>
          </div>
          <div><label className="form-label">Entity Type</label><input className="form-input" placeholder="Chemical / Batch" value={filters.entityType} onChange={(e) => setFilters({ ...filters, entityType: e.target.value })} /></div>
          <div><label className="form-label">From</label><input type="date" className="form-input" value={filters.fromDate} onChange={(e) => setFilters({ ...filters, fromDate: e.target.value })} /></div>
          <div><label className="form-label">To</label><input type="date" className="form-input" value={filters.toDate} onChange={(e) => setFilters({ ...filters, toDate: e.target.value })} /></div>
          <button type="submit" className="btn btn-secondary"><Search size={14} /> Filter</button>
        </form>

        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>ID &amp; Timestamp</th>
                <th>Actor (Role)</th>
                <th>Action</th>
                <th>Entity</th>
                <th>Details</th>
                <th>SHA-256 Hash</th>
              </tr>
            </thead>
            <tbody>
              {isLoading ? (
                <tr><td colSpan="6">Loading audit trail...</td></tr>
              ) : logs.length === 0 ? (
                <tr><td colSpan="6" className="empty-state">No audit logs match the selected filters.</td></tr>
              ) : (
                logs.map((l) => (
                  <tr key={l.id}>
                    <td>
                      <strong>#{l.id}</strong>
                      <div style={{ fontSize: 11.5, color: 'var(--text-secondary)' }}>{new Date(l.createdAt).toLocaleString()}</div>
                    </td>
                    <td><strong>{l.actorUsername}</strong> ({l.actorRole})</td>
                    <td><span className="badge badge-blue">{l.action}</span></td>
                    <td>{l.entityType} {l.entityId ? `#${l.entityId}` : ''}</td>
                    <td style={{ maxWidth: 320, fontSize: 12.5 }}>{l.details}</td>
                    <td>
                      <code title={`Prev: ${l.previousHash}\nHash: ${l.entryHash}`} style={{ fontSize: 11, color: 'var(--text-secondary)' }}>
                        {l.entryHash?.slice(0, 14)}…
                      </code>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>

        {totalPages > 1 && (
          <div className="pagination-bar">
            <span>Page {page + 1} of {totalPages} ({auditPage?.totalElements || 0} entries)</span>
            <div className="pagination-controls">
              <button type="button" className="btn btn-secondary btn-sm" disabled={page === 0} onClick={() => setPage((p) => p - 1)}>Prev</button>
              <button type="button" className="btn btn-secondary btn-sm" disabled={page + 1 >= totalPages} onClick={() => setPage((p) => p + 1)}>Next</button>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
