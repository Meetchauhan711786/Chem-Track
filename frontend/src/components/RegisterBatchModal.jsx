import React, { useEffect, useState } from 'react';
import { chemTrackApi, getFriendlyError } from '../api/chemTrackApi';

export default function RegisterBatchModal({ onClose, onSave, userRole }) {
  const [batchId, setBatchId] = useState('');
  const [productId, setProductId] = useState('');
  const [chemicalName, setChemicalName] = useState('');
  const [quantity, setQuantity] = useState('500');
  const [unit, setUnit] = useState('kg');
  const [initialStatus, setInitialStatus] = useState('IN_TESTING');
  const [useProductBom, setUseProductBom] = useState(true);

  const [products, setProducts] = useState([]);
  const [chemicals, setChemicals] = useState([]);
  const [usages, setUsages] = useState([]);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    Promise.all([chemTrackApi.getProducts(), chemTrackApi.getChemicals()])
      .then(([prods, chems]) => {
        setProducts(prods || []);
        setChemicals(chems || []);
        if (prods?.length > 0) {
          setProductId(String(prods[0].id));
          setUnit(prods[0].unit || 'kg');
          setQuantity(String(prods[0].standardBatchSize || 500));
        } else {
          setUseProductBom(false);
        }
      })
      .catch(() => {});
  }, []);

  const selectedProduct = products.find((p) => String(p.id) === String(productId));

  const addUsageRow = () => {
    if (chemicals.length === 0) return;
    setUsages([...usages, { chemicalId: chemicals[0].chemicalId, quantityUsed: '' }]);
  };

  const updateUsageRow = (idx, field, val) => {
    const next = [...usages];
    next[idx] = { ...next[idx], [field]: val };
    setUsages(next);
  };

  const removeUsageRow = (idx) => {
    setUsages(usages.filter((_, i) => i !== idx));
  };

  const handleProductChange = (nextProdId) => {
    setProductId(nextProdId);
    const prod = products.find((p) => String(p.id) === String(nextProdId));
    if (prod) {
      setUnit(prod.unit || 'kg');
      setQuantity(String(prod.standardBatchSize || 500));
      setChemicalName(prod.name);
    }
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      const cleanedUsages = usages
        .filter((u) => u.chemicalId && Number(u.quantityUsed) > 0)
        .map((u) => ({
          chemicalId: u.chemicalId,
          quantityUsed: Number(u.quantityUsed),
        }));

      await onSave({
        batchId: batchId.trim(),
        productId: productId ? Number(productId) : null,
        chemicalName: selectedProduct && !chemicalName ? selectedProduct.name : chemicalName.trim(),
        quantity: Number(quantity),
        unit,
        initialStatus,
        useProductBom: Boolean(productId && useProductBom),
        chemicalUsages: cleanedUsages,
      });
      onClose();
    } catch (err) {
      setError(getFriendlyError(err));
    } finally {
      setSubmitting(false);
    }
  };

  const canDirectlyApprove = userRole === 'ADMIN' || userRole === 'MANAGER';
  const bomScale = selectedProduct && Number(selectedProduct.standardBatchSize) > 0
    ? Number(quantity || 0) / Number(selectedProduct.standardBatchSize)
    : 1;

  return (
    <div className="modal-backdrop">
      <div className="modal-card wide">
        <h2 className="modal-title">Register Production Batch (FEFO &amp; BOM Linked)</h2>
        {error && <div className="toast toast-error">{error}</div>}
        <form onSubmit={handleSubmit}>
          <div className="grid-2">
            <div className="form-group">
              <label className="form-label">Batch ID</label>
              <input
                className="form-input"
                placeholder="e.g., ETH-2026-08"
                value={batchId}
                onChange={(e) => setBatchId(e.target.value)}
                required
              />
            </div>

            <div className="form-group">
              <label className="form-label">Product / Master Formula</label>
              <select
                className="form-select"
                value={productId}
                onChange={(e) => handleProductChange(e.target.value)}
              >
                <option value="">-- Custom / Unlinked Formula --</option>
                {products.map((p) => (
                  <option key={p.id} value={p.id}>
                    {p.productCode} — {p.name} (Std: {p.standardBatchSize} {p.unit})
                  </option>
                ))}
              </select>
            </div>
          </div>

          {!productId && (
            <div className="form-group">
              <label className="form-label">Custom Chemical / Intermediate Name</label>
              <input
                className="form-input"
                placeholder="e.g., Omeprazole (Intermediate)"
                value={chemicalName}
                onChange={(e) => setChemicalName(e.target.value)}
                required={!productId}
              />
            </div>
          )}

          <div className="grid-3">
            <div className="form-group">
              <label className="form-label">Target Output Quantity</label>
              <input
                type="number"
                step="0.001"
                min="0.001"
                className="form-input"
                value={quantity}
                onChange={(e) => setQuantity(e.target.value)}
                required
              />
            </div>

            <div className="form-group">
              <label className="form-label">Unit</label>
              <select className="form-select" value={unit} onChange={(e) => setUnit(e.target.value)}>
                <option value="kg">kg</option>
                <option value="Liters">Liters</option>
                <option value="Tonnes">Tonnes</option>
              </select>
            </div>

            <div className="form-group">
              <label className="form-label">Initial QC State</label>
              <select
                className="form-select"
                value={initialStatus}
                onChange={(e) => setInitialStatus(e.target.value)}
              >
                <option value="IN_TESTING">IN TESTING</option>
                <option value="PENDING_MANAGER_REVIEW">PENDING MANAGER REVIEW</option>
                {canDirectlyApprove && <option value="APPROVED">APPROVED (Manager)</option>}
              </select>
            </div>
          </div>

          {selectedProduct && selectedProduct.bomItems?.length > 0 && (
            <div
              style={{
                border: '1px solid var(--border-color)',
                borderRadius: 8,
                padding: 12,
                marginBottom: 14,
                background: 'rgba(37,99,235,0.04)',
              }}
            >
              <label style={{ display: 'flex', alignItems: 'center', gap: 8, fontSize: 13, fontWeight: 600, marginBottom: 8 }}>
                <input
                  type="checkbox"
                  checked={useProductBom}
                  onChange={(e) => setUseProductBom(e.target.checked)}
                />
                Auto-consume Bill of Materials (BOM) raw chemicals using FEFO active lots
              </label>
              {useProductBom && (
                <div style={{ fontSize: 12.5, color: 'var(--text-secondary)' }}>
                  Scaled BOM Inputs ({bomScale.toFixed(2)}x):{' '}
                  {selectedProduct.bomItems.map((b) => (
                    <span key={b.id} className="badge badge-blue" style={{ marginRight: 6, marginTop: 4 }}>
                      {b.chemicalId}: {(Number(b.standardQuantity) * bomScale).toFixed(3)} {b.unit}
                    </span>
                  ))}
                </div>
              )}
            </div>
          )}

          <div
            style={{
              border: '1px solid var(--border-color)',
              borderRadius: '8px',
              padding: '12px',
              marginBottom: '12px',
            }}
          >
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '8px' }}>
              <div>
                <div style={{ fontSize: '13.5px', fontWeight: 700 }}>
                  Additional Raw Chemical Inputs (FEFO Lot Deduction)
                </div>
                <div style={{ fontSize: '12px', color: 'var(--text-secondary)' }}>
                  Yield % is automatically computed from total chemical inputs vs output quantity.
                </div>
              </div>
              <button type="button" className="btn btn-secondary btn-sm" onClick={addUsageRow}>
                + Add Raw Chemical
              </button>
            </div>

            {usages.length === 0 ? (
              <div style={{ fontSize: '12.5px', color: 'var(--text-secondary)' }}>
                No extra raw chemical overrides added.
              </div>
            ) : (
              usages.map((u, idx) => (
                <div
                  key={idx}
                  style={{ display: 'grid', gridTemplateColumns: '2fr 1fr auto', gap: '8px', marginBottom: '8px' }}
                >
                  <select
                    className="form-select"
                    value={u.chemicalId}
                    onChange={(e) => updateUsageRow(idx, 'chemicalId', e.target.value)}
                  >
                    {chemicals.map((c) => (
                      <option key={c.chemicalId} value={c.chemicalId}>
                        {c.chemicalId} — {c.name} (Avail: {c.stock} {c.unit})
                      </option>
                    ))}
                  </select>
                  <input
                    type="number"
                    step="0.001"
                    min="0.001"
                    className="form-input"
                    placeholder="Qty used"
                    value={u.quantityUsed}
                    onChange={(e) => updateUsageRow(idx, 'quantityUsed', e.target.value)}
                  />
                  <button
                    type="button"
                    className="btn btn-danger btn-sm"
                    onClick={() => removeUsageRow(idx)}
                  >
                    Remove
                  </button>
                </div>
              ))
            )}
          </div>

          <div className="modal-actions">
            <button type="button" className="btn btn-secondary" onClick={onClose}>
              Cancel
            </button>
            <button type="submit" className="btn btn-primary" disabled={submitting}>
              {submitting ? 'Registering...' : 'Save Batch & Deduct FEFO Lots'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
