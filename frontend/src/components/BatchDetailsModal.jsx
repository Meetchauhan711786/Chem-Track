import React, { useEffect, useState } from 'react';
import { FileText, Lock } from 'lucide-react';
import { chemTrackApi, getFriendlyError } from '../api/chemTrackApi';

export default function BatchDetailsModal({ batchId, userRole, onClose, onUpdated }) {
  const canLogUsage = userRole !== 'USER';

  const [detail, setDetail] = useState(null);
  const [chemicals, setChemicals] = useState([]);
  const [selectedChemId, setSelectedChemId] = useState('');
  const [qtyUsed, setQtyUsed] = useState('');
  const [error, setError] = useState('');
  const [successMsg, setSuccessMsg] = useState('');

  const loadDetails = async () => {
    try {
      const [d, chems] = await Promise.all([
        chemTrackApi.getBatchDetails(batchId),
        chemTrackApi.getChemicals(),
      ]);
      setDetail(d);
      setChemicals(chems);
      if (!selectedChemId && chems.length > 0) {
        setSelectedChemId(chems[0].chemicalId);
      }
    } catch (err) {
      setError(getFriendlyError(err));
    }
  };

  useEffect(() => {
    loadDetails();
  }, [batchId]);

  const handleLogUsage = async (e) => {
    e.preventDefault();
    setError('');
    setSuccessMsg('');
    try {
      await chemTrackApi.logBatchChemicalUsage(batchId, {
        chemicalId: selectedChemId,
        quantityUsed: Number(qtyUsed),
      });
      setQtyUsed('');
      setSuccessMsg('FEFO lot consumption logged, yield recalculated, and stock updated.');
      await loadDetails();
      onUpdated?.();
    } catch (err) {
      setError(getFriendlyError(err));
    }
  };

  if (!detail) {
    return (
      <div className="modal-backdrop">
        <div className="modal-card">
          {error ? <div className="toast toast-error">{error}</div> : 'Loading batch traceability details...'}
          {error && (
            <div className="modal-actions">
              <button type="button" className="btn btn-secondary" onClick={onClose}>Close</button>
            </div>
          )}
        </div>
      </div>
    );
  }

  const { batch, chemicalUsages, qcInspection } = detail;
  const isFinalized = batch.qcStatus === 'APPROVED' || batch.qcStatus === 'REJECTED';

  return (
    <div className="modal-backdrop">
      <div className="modal-card wide">
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', marginBottom: '14px', gap: 10 }}>
          <div>
            <h2 className="modal-title" style={{ marginBottom: '2px' }}>
              Batch Traceability: {batch.batchId}
            </h2>
            <div style={{ fontSize: '13px', color: 'var(--text-secondary)' }}>
              {batch.chemicalName} {batch.productCode ? `(${batch.productCode})` : ''} • Output: {batch.quantity} {batch.unit}
              {batch.yieldPercentage != null ? ` • Auto Yield: ${Number(batch.yieldPercentage).toFixed(2)}%` : ''}
            </div>
          </div>
          <div style={{ display: 'flex', gap: 6, alignItems: 'center', flexWrap: 'wrap' }}>
            <button type="button" className="btn btn-secondary btn-sm" onClick={() => chemTrackApi.downloadBmrPdf(batch.batchId)}>
              <FileText size={13} /> BMR PDF
            </button>
            <button type="button" className="btn btn-secondary btn-sm" onClick={() => chemTrackApi.downloadCoaPdf(batch.batchId)}>
              <FileText size={13} /> CoA PDF
            </button>
            <span
              className={`badge ${
                batch.qcStatus === 'APPROVED'
                  ? 'badge-green'
                  : batch.qcStatus === 'REJECTED'
                  ? 'badge-red'
                  : 'badge-amber'
              }`}
            >
              {batch.qcStatus.replace(/_/g, ' ')}
            </span>
          </div>
        </div>

        {batch.failureReason && (
          <div className="failure-box" style={{ marginBottom: '14px' }}>
            <strong>Failure / Rejection Reason:</strong> {batch.failureReason}
            {batch.approvedByManager && <div>Signed off by Manager: {batch.approvedByManager}</div>}
          </div>
        )}

        {batch.qcStatus === 'APPROVED' && (batch.approvalNotes || batch.approvedByManager) && (
          <div className="toast toast-success" style={{ marginBottom: '14px' }}>
            <span>
              <strong>Passed &amp; Released</strong>
              {batch.approvedByManager ? ` by ${batch.approvedByManager}` : ''}
              {batch.approvalNotes ? ` — ${batch.approvalNotes}` : ''}
            </span>
          </div>
        )}

        {qcInspection && (
          <div className="readings-box" style={{ marginBottom: '14px' }}>
            <strong>QC Analytical Results:</strong>{' '}
            {qcInspection.purityPercent != null ? (
              <span>
                Purity: <strong>{qcInspection.purityPercent}%</strong> | Moisture: <strong>{qcInspection.moisturePercent}%</strong> | pH:{' '}
                <strong>{qcInspection.phLevel}</strong> | Appearance: <strong>{qcInspection.appearanceResult}</strong>
                {qcInspection.testedByUsername && ` (Tested by ${qcInspection.testedByUsername})`}
                {qcInspection.signedByFullName && ` • E-Signed: ${qcInspection.signedByFullName}`}
              </span>
            ) : (
              <span>Lab results not yet submitted ({qcInspection.status.replace(/_/g, ' ')}).</span>
            )}
            {qcInspection.outOfSpec && (
              <div style={{ color: '#9a3412', marginTop: 4 }}>
                <strong>Out-of-Spec Alert:</strong> {qcInspection.outOfSpecDetails}
              </div>
            )}
          </div>
        )}

        <h3 style={{ fontSize: '14.5px', fontWeight: 700, marginBottom: '8px' }}>
          Raw Chemicals &amp; FEFO Stock Lots Consumed ({chemicalUsages.length})
        </h3>
        <div className="table-wrap" style={{ border: '1px solid var(--border-color)', borderRadius: '8px', marginBottom: '14px' }}>
          <table>
            <thead>
              <tr>
                <th>Chemical</th>
                <th>Consumed Lot #</th>
                <th>Qty Used</th>
                <th>Logged By</th>
                <th>Timestamp</th>
              </tr>
            </thead>
            <tbody>
              {chemicalUsages.length === 0 ? (
                <tr>
                  <td colSpan="5">No raw chemical consumption recorded for this batch yet.</td>
                </tr>
              ) : (
                chemicalUsages.map((u) => (
                  <tr key={u.id}>
                    <td>{u.chemicalId} — {u.chemicalName}</td>
                    <td><span className="badge badge-blue">{u.lotNumber || 'LEGACY'}</span></td>
                    <td><strong>{Number(u.quantityUsed).toFixed(3)} {u.unit}</strong></td>
                    <td>{u.loggedByUsername}</td>
                    <td>{new Date(u.usedAt).toLocaleString()}</td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>

        {error && <div className="toast toast-error">{error}</div>}
        {successMsg && <div className="toast toast-success">{successMsg}</div>}

        {isFinalized ? (
          <div className="toast toast-info" style={{ marginBottom: 0 }}>
            <span style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
              <Lock size={14} /> Finalized batches ({batch.qcStatus}) are locked against further raw material additions under GMP controls.
            </span>
          </div>
        ) : (
          canLogUsage && (
            <form onSubmit={handleLogUsage} style={{ borderTop: '1px solid var(--border-color)', paddingTop: '12px' }}>
              <div style={{ fontSize: '13px', fontWeight: 700, marginBottom: '8px' }}>
                Log Additional Raw Chemical Used (Auto-Deducts Active FEFO Lots)
              </div>
              <div style={{ display: 'grid', gridTemplateColumns: '2fr 1fr auto', gap: '8px' }}>
                <select
                  className="form-select"
                  value={selectedChemId}
                  onChange={(e) => setSelectedChemId(e.target.value)}
                >
                  {chemicals.map((c) => (
                    <option key={c.chemicalId} value={c.chemicalId}>
                      {c.chemicalId} — {c.name} (Stock: {c.stock} {c.unit})
                    </option>
                  ))}
                </select>
                <input
                  type="number"
                  step="0.001"
                  min="0.001"
                  className="form-input"
                  placeholder="Qty used"
                  value={qtyUsed}
                  onChange={(e) => setQtyUsed(e.target.value)}
                  required
                />
                <button type="submit" className="btn btn-primary btn-sm">
                  Log Usage
                </button>
              </div>
            </form>
          )
        )}

        <div className="modal-actions">
          <button type="button" className="btn btn-secondary" onClick={onClose}>
            Close
          </button>
        </div>
      </div>
    </div>
  );
}
