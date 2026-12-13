import React, { useState } from 'react';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { AlertTriangle, Eye, EyeOff, FileText, ShieldCheck } from 'lucide-react';
import { chemTrackApi, getFriendlyError } from '../api/chemTrackApi';

function getQcBadge(status) {
  if (status === 'PASSED') return 'badge badge-green';
  if (status === 'FAILED') return 'badge badge-red';
  if (status === 'SUBMITTED_TO_MANAGER') return 'badge badge-blue';
  return 'badge badge-amber';
}

export default function BatchTesting({ currentUser }) {
  const queryClient = useQueryClient();
  const isManagerOrAdmin = currentUser?.role === 'ADMIN' || currentUser?.role === 'MANAGER';
  const canSubmitTest = ['WORKER', 'EMPLOYEE', 'MANAGER', 'ADMIN'].includes(currentUser?.role);

  const [submitModalItem, setSubmitModalItem] = useState(null);
  const [readings, setReadings] = useState({
    purityPercent: '99.2',
    moisturePercent: '0.25',
    phLevel: '6.9',
    appearanceResult: 'Clear Crystalline',
    testRemarks: '',
  });

  const [verifyModalItem, setVerifyModalItem] = useState(null);
  const [decision, setDecision] = useState('PASSED');
  const [signaturePassword, setSignaturePassword] = useState('');
  const [showSigPassword, setShowSigPassword] = useState(false);
  const [signatureMeaning, setSignatureMeaning] = useState('QC Batch Release Approval');
  const [outOfSpecJustification, setOutOfSpecJustification] = useState('');
  const [failureReason, setFailureReason] = useState('');
  const [managerRemarks, setManagerRemarks] = useState('');
  const [toast, setToast] = useState({ type: '', text: '' });

  const { data: queue = [], isLoading } = useQuery({
    queryKey: ['qcQueue'],
    queryFn: chemTrackApi.getQcQueue,
  });

  const refreshQueue = () => {
    queryClient.invalidateQueries({ queryKey: ['qcQueue'] });
    queryClient.invalidateQueries({ queryKey: ['batchesPaged'] });
    queryClient.invalidateQueries({ queryKey: ['dashboardSummary'] });
  };

  const handleOpenSubmit = (item) => {
    setSubmitModalItem(item);
    setReadings({
      purityPercent: item.purityPercent ?? '99.2',
      moisturePercent: item.moisturePercent ?? '0.25',
      phLevel: item.phLevel ?? '6.9',
      appearanceResult: item.appearanceResult || 'Clear Crystalline',
      testRemarks: item.testRemarks || '',
    });
  };

  const handleSubmitTest = async (e) => {
    e.preventDefault();
    try {
      const updated = await chemTrackApi.submitQcResults(submitModalItem.id, {
        purityPercent: Number(readings.purityPercent),
        moisturePercent: Number(readings.moisturePercent),
        phLevel: Number(readings.phLevel),
        appearanceResult: readings.appearanceResult,
        testRemarks: readings.testRemarks,
      });
      setToast({
        type: updated.outOfSpec ? 'error' : 'success',
        text: updated.outOfSpec
          ? `Readings submitted with OUT-OF-SPEC alert: ${updated.outOfSpecDetails}`
          : `Test readings for ${submitModalItem.batchId} submitted cleanly to Manager/Admin.`,
      });
      setSubmitModalItem(null);
      refreshQueue();
    } catch (err) {
      setToast({ type: 'error', text: getFriendlyError(err) });
    }
  };

  const handleOpenVerify = (item, targetDecision) => {
    setVerifyModalItem(item);
    setDecision(targetDecision);
    setSignaturePassword('');
    setShowSigPassword(false);
    setSignatureMeaning(targetDecision === 'PASSED' ? 'QC Batch Release Approval' : 'QC Batch Rejection Sign-Off');
    setOutOfSpecJustification('');
    setFailureReason('');
    setManagerRemarks('');
  };

  const handleConfirmVerify = async (e) => {
    e.preventDefault();
    try {
      await chemTrackApi.verifyQcInspection(verifyModalItem.id, {
        decision,
        signaturePassword,
        signatureMeaning,
        outOfSpecJustification: decision === 'PASSED' && verifyModalItem.outOfSpec ? outOfSpecJustification : null,
        failureReason: decision === 'FAILED' ? failureReason : null,
        managerRemarks,
      });
      setToast({
        type: 'success',
        text: `Batch ${verifyModalItem.batchId} electronically signed as ${decision} by ${currentUser.fullName}.`,
      });
      setVerifyModalItem(null);
      refreshQueue();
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

      <div className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">Quality Testing Protocol &amp; 21 CFR Part 11 E-Signature</h2>
            <p className="card-subtitle">
              Analysts submit test readings (auto-checked against Product specs); Managers review &amp; password e-sign final release
            </p>
          </div>
        </div>

        <div className="card-body">
          {isLoading ? (
            <p>Loading QC queue...</p>
          ) : queue.length === 0 ? (
            <div className="empty-state">No QC inspections found.</div>
          ) : (
            <div className="qc-list">
              {queue.map((item) => (
                <div className="qc-item" key={item.id}>
                  <div style={{ flex: 1, minWidth: '280px' }}>
                    <div className="qc-title">
                      {item.batchId} — {item.chemicalName}{' '}
                      <span className={getQcBadge(item.status)} style={{ marginLeft: '8px' }}>
                        {item.status.replace(/_/g, ' ')}
                      </span>
                    </div>
                    <div className="qc-meta">
                      Protocol: {item.testProtocol} • Scheduled: {item.scheduledDate}
                    </div>

                    {item.purityPercent != null && (
                      <div className="readings-box">
                        <strong>Lab Readings:</strong> Purity: <strong>{item.purityPercent}%</strong> | Moisture:{' '}
                        <strong>{item.moisturePercent}%</strong> | pH: <strong>{item.phLevel}</strong> | Appearance:{' '}
                        <strong>{item.appearanceResult}</strong>
                        <div style={{ marginTop: '3px', color: 'var(--text-secondary)' }}>
                          Submitted by {item.testedByUsername} ({item.testedByRole})
                          {item.testRemarks ? ` — "${item.testRemarks}"` : ''}
                        </div>
                      </div>
                    )}

                    {item.outOfSpec && (
                      <div className="oos-box">
                        <AlertTriangle size={14} style={{ verticalAlign: 'middle', marginRight: 6 }} />
                        <strong>OUT OF SPEC:</strong> {item.outOfSpecDetails}
                        {item.outOfSpecJustification && (
                          <div style={{ marginTop: 4 }}><strong>Manager Justification:</strong> {item.outOfSpecJustification}</div>
                        )}
                      </div>
                    )}

                    {item.status === 'FAILED' && item.failureReason && (
                      <div className="failure-box">
                        <strong>Rejection Reason:</strong> {item.failureReason} (E-signed by {item.signedByFullName || item.reviewedByManager})
                      </div>
                    )}

                    {item.status === 'PASSED' && (item.signedByFullName || item.managerRemarks) && (
                      <div style={{ marginTop: '8px', fontSize: '12.5px', color: '#15803d', fontWeight: 500 }}>
                        <ShieldCheck size={14} style={{ verticalAlign: 'middle', marginRight: 4 }} />
                        E-Signed: {item.signedByFullName} ({item.signatureMeaning}) • {item.managerRemarks}
                      </div>
                    )}
                  </div>

                  <div style={{ display: 'flex', flexDirection: 'column', gap: '8px', alignItems: 'flex-end' }}>
                    <button type="button" className="btn btn-secondary btn-sm" onClick={() => chemTrackApi.downloadCoaPdf(item.batchId)}>
                      <FileText size={13} /> CoA PDF
                    </button>

                    {canSubmitTest && (item.status === 'PENDING_SAMPLING' || item.status === 'SUBMITTED_TO_MANAGER' || item.status === 'IN_PROGRESS') && (
                      <button type="button" className="btn btn-primary btn-sm" onClick={() => handleOpenSubmit(item)}>
                        {item.purityPercent != null ? 'Update Lab Readings' : 'Submit Test Results'}
                      </button>
                    )}

                    {isManagerOrAdmin && item.status !== 'PASSED' && item.status !== 'FAILED' && (
                      <div style={{ display: 'flex', gap: '8px' }}>
                        <button
                          type="button"
                          className="btn btn-success btn-sm"
                          onClick={() => handleOpenVerify(item, 'PASSED')}
                        >
                          E-Sign Pass
                        </button>
                        <button
                          type="button"
                          className="btn btn-danger btn-sm"
                          onClick={() => handleOpenVerify(item, 'FAILED')}
                        >
                          E-Sign Fail
                        </button>
                      </div>
                    )}
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>

      {submitModalItem && (
        <div className="modal-backdrop">
          <div className="modal-card">
            <h2 className="modal-title">Submit Lab Test Results: {submitModalItem.batchId}</h2>
            <form onSubmit={handleSubmitTest}>
              <div className="grid-2">
                <div className="form-group">
                  <label className="form-label">Purity Assay (%)</label>
                  <input type="number" step="0.01" className="form-input" value={readings.purityPercent} onChange={(e) => setReadings({ ...readings, purityPercent: e.target.value })} required />
                </div>
                <div className="form-group">
                  <label className="form-label">Moisture Content (%)</label>
                  <input type="number" step="0.01" className="form-input" value={readings.moisturePercent} onChange={(e) => setReadings({ ...readings, moisturePercent: e.target.value })} required />
                </div>
              </div>
              <div className="grid-2">
                <div className="form-group">
                  <label className="form-label">pH Level</label>
                  <input type="number" step="0.01" className="form-input" value={readings.phLevel} onChange={(e) => setReadings({ ...readings, phLevel: e.target.value })} required />
                </div>
                <div className="form-group">
                  <label className="form-label">Appearance</label>
                  <input className="form-input" value={readings.appearanceResult} onChange={(e) => setReadings({ ...readings, appearanceResult: e.target.value })} required />
                </div>
              </div>
              <div className="form-group">
                <label className="form-label">Analyst Observations</label>
                <textarea className="form-textarea" rows="2" value={readings.testRemarks} onChange={(e) => setReadings({ ...readings, testRemarks: e.target.value })} />
              </div>
              <div className="modal-actions">
                <button type="button" className="btn btn-secondary" onClick={() => setSubmitModalItem(null)}>Cancel</button>
                <button type="submit" className="btn btn-primary">Send to Manager for Review</button>
              </div>
            </form>
          </div>
        </div>
      )}

      {verifyModalItem && (
        <div className="modal-backdrop">
          <div className="modal-card">
            <h2 className="modal-title">
              Electronic Signature: {decision === 'PASSED' ? 'Approve & Release' : 'Reject Batch'} ({verifyModalItem.batchId})
            </h2>

            {verifyModalItem.outOfSpec && (
              <div className="oos-box" style={{ marginBottom: 14 }}>
                <strong>Out-of-Spec Alert:</strong> {verifyModalItem.outOfSpecDetails}
              </div>
            )}

            <form onSubmit={handleConfirmVerify}>
              <div className="form-group">
                <label className="form-label">Signature Meaning</label>
                <input
                  className="form-input"
                  value={signatureMeaning}
                  onChange={(e) => setSignatureMeaning(e.target.value)}
                  required
                />
              </div>

              {decision === 'PASSED' && verifyModalItem.outOfSpec && (
                <div className="form-group">
                  <label className="form-label" style={{ color: '#b91c1c' }}>
                    Mandatory Out-of-Spec Pass Justification
                  </label>
                  <textarea
                    className="form-textarea"
                    rows="2"
                    placeholder="Document deviation investigation and engineering justification..."
                    value={outOfSpecJustification}
                    onChange={(e) => setOutOfSpecJustification(e.target.value)}
                    required
                  />
                </div>
              )}

              {decision === 'FAILED' ? (
                <div className="form-group">
                  <label className="form-label">Mandatory Failure / Rejection Reason</label>
                  <textarea
                    className="form-textarea"
                    rows="2"
                    placeholder="Explain failure root cause (stored permanently in BMR & Audit Trail)"
                    value={failureReason}
                    onChange={(e) => setFailureReason(e.target.value)}
                    required
                  />
                </div>
              ) : (
                <div className="form-group">
                  <label className="form-label">Release Remarks</label>
                  <input
                    className="form-input"
                    placeholder="Approved per USP protocol"
                    value={managerRemarks}
                    onChange={(e) => setManagerRemarks(e.target.value)}
                  />
                </div>
              )}

              <div className="form-group">
                <label className="form-label">Re-Enter Account Password (E-Signature Verification)</label>
                <div className="password-input-wrap">
                  <input
                    type={showSigPassword ? 'text' : 'password'}
                    className="form-input"
                    placeholder="Enter your login password to sign"
                    value={signaturePassword}
                    onChange={(e) => setSignaturePassword(e.target.value)}
                    required
                  />
                  <button
                    type="button"
                    className="password-toggle-btn"
                    onClick={() => setShowSigPassword((prev) => !prev)}
                  >
                    {showSigPassword ? <EyeOff size={17} /> : <Eye size={17} />}
                  </button>
                </div>
              </div>

              <div className="modal-actions">
                <button type="button" className="btn btn-secondary" onClick={() => setVerifyModalItem(null)}>Cancel</button>
                <button type="submit" className={`btn ${decision === 'PASSED' ? 'btn-success' : 'btn-danger'}`}>
                  Sign &amp; Confirm {decision}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
