import React, { useState } from 'react';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import {
  BarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  ResponsiveContainer,
  PieChart,
  Pie,
  Cell,
  Legend,
} from 'recharts';
import { Download, FileSpreadsheet, FileText, Plus } from 'lucide-react';
import { chemTrackApi, getFriendlyError } from '../api/chemTrackApi';
import RegisterBatchModal from './RegisterBatchModal';
import BatchDetailsModal from './BatchDetailsModal';

function getStatusBadgeClass(status) {
  const s = (status || '').toUpperCase();
  if (s === 'APPROVED') return 'badge badge-green';
  if (s === 'IN_TESTING' || s === 'PENDING_MANAGER_REVIEW') return 'badge badge-amber';
  if (s === 'LOW_STOCK' || s === 'REJECTED') return 'badge badge-red';
  return 'badge badge-blue';
}

function formatEnumLabel(val) {
  return (val || '').replace(/_/g, ' ');
}

function formatTimestamp(ts) {
  if (!ts) return '-';
  const date = new Date(ts);
  if (Number.isNaN(date.getTime())) return ts;
  return date.toLocaleString('en-IN', {
    month: 'short',
    day: '2-digit',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  });
}

const PIE_COLORS = ['#16a34a', '#d97706', '#2563eb', '#dc2626'];

export default function InventoryDashboard({ currentUser }) {
  const queryClient = useQueryClient();
  const canCreateBatch = currentUser?.role !== 'USER';
  const canExport = ['ADMIN', 'MANAGER', 'EMPLOYEE'].includes(currentUser?.role);

  const [page, setPage] = useState(0);
  const [showModal, setShowModal] = useState(false);
  const [selectedBatchId, setSelectedBatchId] = useState(null);
  const [toast, setToast] = useState({ type: '', text: '' });

  const { data: summary = { totalApiBatches: 0, pendingQcApprovals: 0, criticalStockAlerts: 0 } } = useQuery({
    queryKey: ['dashboardSummary'],
    queryFn: chemTrackApi.getDashboardSummary,
  });

  const { data: batchPage, isLoading: loadingBatches, error: batchError } = useQuery({
    queryKey: ['batchesPaged', page],
    queryFn: () => chemTrackApi.getBatchesPaged(page, 8),
  });

  const { data: chemicals = [] } = useQuery({
    queryKey: ['chemicalsAll'],
    queryFn: chemTrackApi.getChemicals,
  });

  const { data: allBatches = [] } = useQuery({
    queryKey: ['batchesAll'],
    queryFn: chemTrackApi.getBatches,
  });

  const batches = batchPage?.content || [];
  const totalPages = batchPage?.totalPages || 0;

  const stockChartData = chemicals.slice(0, 8).map((c) => ({
    name: c.chemicalId,
    stock: Number(c.stock || 0),
    threshold: Number(c.lowStockThreshold || 0),
  }));

  const statusCounts = ['APPROVED', 'IN_TESTING', 'PENDING_MANAGER_REVIEW', 'REJECTED'].map((st) => ({
    name: st.replace(/_/g, ' '),
    value: allBatches.filter((b) => b.qcStatus === st).length,
  })).filter((d) => d.value > 0);

  const handleSaveBatch = async (payload) => {
    await chemTrackApi.createBatch(payload);
    setToast({ type: 'success', text: `Production batch ${payload.batchId} registered with FEFO lot traceability.` });
    await Promise.all([
      queryClient.invalidateQueries({ queryKey: ['dashboardSummary'] }),
      queryClient.invalidateQueries({ queryKey: ['batchesPaged'] }),
      queryClient.invalidateQueries({ queryKey: ['batchesAll'] }),
      queryClient.invalidateQueries({ queryKey: ['chemicalsAll'] }),
    ]);
  };

  const handleExport = async (type) => {
    try {
      await chemTrackApi.exportCsvReport(type);
    } catch (err) {
      setToast({ type: 'error', text: getFriendlyError(err) });
    }
  };

  const handleDownloadPdf = async (type, bId) => {
    try {
      if (type === 'coa') await chemTrackApi.downloadCoaPdf(bId);
      else await chemTrackApi.downloadBmrPdf(bId);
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

      {batchError && <div className="toast toast-error">{getFriendlyError(batchError)}</div>}

      <div className="kpi-grid">
        <div className="kpi-card">
          <div className="kpi-label">Total API Batches</div>
          <div className="kpi-value">{Number(summary.totalApiBatches || 0).toLocaleString()}</div>
        </div>
        <div className="kpi-card">
          <div className="kpi-label">Pending QC Approvals</div>
          <div className="kpi-value orange">{summary.pendingQcApprovals}</div>
        </div>
        <div className="kpi-card">
          <div className="kpi-label">Critical Stock Alerts</div>
          <div className="kpi-value red">{summary.criticalStockAlerts}</div>
        </div>
      </div>

      <div className="charts-grid">
        <div className="card">
          <div className="card-header">
            <div>
              <h3 className="card-title">Raw Chemical Stock vs Threshold</h3>
              <p className="card-subtitle">Live stock levels compared with safety thresholds</p>
            </div>
          </div>
          <div className="card-body" style={{ height: 240 }}>
            {stockChartData.length === 0 ? (
              <div className="empty-state">No chemical inventory data available for chart.</div>
            ) : (
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={stockChartData}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#e5e7eb" />
                  <XAxis dataKey="name" fontSize={11} />
                  <YAxis fontSize={11} />
                  <Tooltip />
                  <Legend />
                  <Bar dataKey="stock" name="Available Stock" fill="#2563eb" radius={[4, 4, 0, 0]} />
                  <Bar dataKey="threshold" name="Min Threshold" fill="#d97706" radius={[4, 4, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            )}
          </div>
        </div>

        <div className="card">
          <div className="card-header">
            <div>
              <h3 className="card-title">Batch QC Status Distribution</h3>
              <p className="card-subtitle">Real-time breakdown across Approved, Testing, Review &amp; Rejected</p>
            </div>
          </div>
          <div className="card-body" style={{ height: 240 }}>
            {statusCounts.length === 0 ? (
              <div className="empty-state">No production batch status data available yet.</div>
            ) : (
              <ResponsiveContainer width="100%" height="100%">
                <PieChart>
                  <Pie
                    data={statusCounts}
                    dataKey="value"
                    nameKey="name"
                    cx="50%"
                    cy="50%"
                    innerRadius={45}
                    outerRadius={78}
                    paddingAngle={3}
                  >
                    {statusCounts.map((_, idx) => (
                      <Cell key={idx} fill={PIE_COLORS[idx % PIE_COLORS.length]} />
                    ))}
                  </Pie>
                  <Tooltip />
                  <Legend />
                </PieChart>
              </ResponsiveContainer>
            )}
          </div>
        </div>
      </div>

      <div className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">Production Batches &amp; Traceability</h2>
            <p className="card-subtitle">
              Click any Batch ID to inspect FEFO lot consumption, QC results, and download GMP PDFs
            </p>
          </div>
          <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
            {canExport && (
              <>
                <button type="button" className="btn btn-secondary btn-sm" onClick={() => handleExport('stock')}>
                  <FileSpreadsheet size={14} /> Stock CSV
                </button>
                <button type="button" className="btn btn-secondary btn-sm" onClick={() => handleExport('transactions')}>
                  <Download size={14} /> Ledger CSV
                </button>
                <button type="button" className="btn btn-secondary btn-sm" onClick={() => handleExport('expiry')}>
                  <Download size={14} /> Expiry CSV
                </button>
              </>
            )}
            {canCreateBatch && (
              <button type="button" className="btn btn-primary" onClick={() => setShowModal(true)}>
                <Plus size={15} /> Add New Batch
              </button>
            )}
          </div>
        </div>

        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Batch ID</th>
                <th>Product / API Name</th>
                <th>Quantity</th>
                <th>Yield %</th>
                <th>QC Status</th>
                <th>Timestamp</th>
                <th>Documents &amp; Traceability</th>
              </tr>
            </thead>
            <tbody>
              {loadingBatches ? (
                <tr>
                  <td colSpan="7">Loading production batches...</td>
                </tr>
              ) : batches.length === 0 ? (
                <tr>
                  <td colSpan="7" className="empty-state">No production batches registered yet.</td>
                </tr>
              ) : (
                batches.map((b) => (
                  <tr key={b.id}>
                    <td>
                      <button
                        type="button"
                        className="batch-link"
                        onClick={() => setSelectedBatchId(b.batchId)}
                      >
                        {b.batchId}
                      </button>
                      {b.productCode && (
                        <div style={{ fontSize: 11, color: 'var(--text-secondary)' }}>{b.productCode}</div>
                      )}
                    </td>
                    <td>
                      <div>{b.chemicalName}</div>
                      {b.failureReason && (
                        <div style={{ fontSize: '11.5px', color: 'var(--accent-red)', marginTop: '2px' }}>
                          Failed: {b.failureReason}
                        </div>
                      )}
                    </td>
                    <td>
                      {Number(b.quantity).toFixed(3)} {b.unit}
                    </td>
                    <td>
                      {b.yieldPercentage != null ? `${Number(b.yieldPercentage).toFixed(2)}%` : '-'}
                    </td>
                    <td>
                      <span className={getStatusBadgeClass(b.qcStatus)}>
                        {formatEnumLabel(b.qcStatus)}
                      </span>
                    </td>
                    <td style={{ color: 'var(--text-secondary)' }}>{formatTimestamp(b.createdAt)}</td>
                    <td>
                      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                        <button
                          type="button"
                          className="btn btn-secondary btn-sm"
                          onClick={() => setSelectedBatchId(b.batchId)}
                        >
                          Usage &amp; Lots
                        </button>
                        <button
                          type="button"
                          className="btn btn-secondary btn-sm"
                          title="Download Batch Manufacturing Record PDF"
                          onClick={() => handleDownloadPdf('bmr', b.batchId)}
                        >
                          <FileText size={13} /> BMR
                        </button>
                        <button
                          type="button"
                          className="btn btn-secondary btn-sm"
                          title="Download Certificate of Analysis PDF"
                          onClick={() => handleDownloadPdf('coa', b.batchId)}
                        >
                          <FileText size={13} /> CoA
                        </button>
                      </div>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>

        {totalPages > 1 && (
          <div className="pagination-bar">
            <span>
              Page {page + 1} of {totalPages} ({batchPage?.totalElements || 0} total batches)
            </span>
            <div className="pagination-controls">
              <button
                type="button"
                className="btn btn-secondary btn-sm"
                disabled={page === 0}
                onClick={() => setPage((p) => Math.max(0, p - 1))}
              >
                Previous
              </button>
              <button
                type="button"
                className="btn btn-secondary btn-sm"
                disabled={page + 1 >= totalPages}
                onClick={() => setPage((p) => p + 1)}
              >
                Next
              </button>
            </div>
          </div>
        )}
      </div>

      {showModal && (
        <RegisterBatchModal
          userRole={currentUser?.role}
          onClose={() => setShowModal(false)}
          onSave={handleSaveBatch}
        />
      )}

      {selectedBatchId && (
        <BatchDetailsModal
          batchId={selectedBatchId}
          userRole={currentUser?.role}
          onClose={() => setSelectedBatchId(null)}
          onUpdated={() => {
            queryClient.invalidateQueries({ queryKey: ['batchesPaged'] });
            queryClient.invalidateQueries({ queryKey: ['dashboardSummary'] });
            queryClient.invalidateQueries({ queryKey: ['chemicalsAll'] });
          }}
        />
      )}
    </div>
  );
}
