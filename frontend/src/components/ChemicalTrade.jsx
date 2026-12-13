import React, { useState } from 'react';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { Boxes, FileText, PackageCheck, Plus, Sliders, Upload } from 'lucide-react';
import { chemTrackApi, getFriendlyError } from '../api/chemTrackApi';

export default function ChemicalTrade({ currentUser }) {
  const queryClient = useQueryClient();
  const isManagerOrAdmin = currentUser?.role === 'ADMIN' || currentUser?.role === 'MANAGER';
  const canRequestPurchase = ['EMPLOYEE', 'WORKER', 'MANAGER', 'ADMIN'].includes(currentUser?.role);

  const [subTab, setSubTab] = useState('inventory');
  const [chemPage, setChemPage] = useState(0);
  const [toast, setToast] = useState({ type: '', text: '' });

  const [selectedChemicalId, setSelectedChemicalId] = useState('CHM-001');
  const [volume, setVolume] = useState('100');
  const [supplierId, setSupplierId] = useState('');
  const [customerId, setCustomerId] = useState('');
  const [lotNumber, setLotNumber] = useState('');
  const [expiryDate, setExpiryDate] = useState('2027-12-31');
  const [gstType, setGstType] = useState('INTRA_STATE_CGST_SGST');

  const [reqChemId, setReqChemId] = useState('CHM-001');
  const [reqVolume, setReqVolume] = useState('150');
  const [reqReason, setReqReason] = useState('');
  const [reqUrgency, setReqUrgency] = useState('NORMAL');

  const [poChemicalId, setPoChemicalId] = useState('CHM-001');
  const [poSupplierId, setPoSupplierId] = useState('');
  const [poQty, setPoQty] = useState('250');
  const [receiveModalPo, setReceiveModalPo] = useState(null);
  const [grnLot, setGrnLot] = useState('');
  const [grnExpiry, setGrnExpiry] = useState('2027-12-31');

  const [lotsModalChem, setLotsModalChem] = useState(null);
  const [lotsList, setLotsList] = useState([]);
  const [showAddChem, setShowAddChem] = useState(false);
  const [newChem, setNewChem] = useState({
    chemicalId: '', name: '', casNumber: '', hsnCode: '2901',
    hazardClass: 'GENERAL', price: '', unit: 'kg', lowStockThreshold: '150',
  });
  const [showAdjustModal, setShowAdjustModal] = useState(false);
  const [adjForm, setAdjForm] = useState({
    chemicalId: 'CHM-001', adjustmentType: 'WASTAGE', quantity: '', lotNumber: '', reason: '',
  });

  const { data: chemPaged } = useQuery({
    queryKey: ['chemicalsPaged', chemPage],
    queryFn: () => chemTrackApi.getChemicalsPaged(chemPage, 10),
  });
  const { data: allChemicals = [] } = useQuery({ queryKey: ['chemicalsAll'], queryFn: chemTrackApi.getChemicals });
  const { data: suppliers = [] } = useQuery({ queryKey: ['suppliers'], queryFn: chemTrackApi.getSuppliers });
  const { data: customers = [] } = useQuery({ queryKey: ['customers'], queryFn: chemTrackApi.getCustomers });
  const { data: transactions = [] } = useQuery({ queryKey: ['transactions'], queryFn: chemTrackApi.getTransactions });
  const { data: requests = [] } = useQuery({ queryKey: ['purchaseRequests'], queryFn: chemTrackApi.getPurchaseRequests });
  const { data: purchaseOrders = [] } = useQuery({ queryKey: ['purchaseOrders'], queryFn: chemTrackApi.getPurchaseOrders });
  const { data: invoices = [] } = useQuery({
    queryKey: ['invoices'],
    queryFn: chemTrackApi.getInvoices,
    enabled: ['ADMIN', 'MANAGER', 'EMPLOYEE'].includes(currentUser?.role),
  });

  const chemicals = chemPaged?.content || [];
  const totalPages = chemPaged?.totalPages || 0;

  const refreshAll = () => {
    ['chemicalsPaged', 'chemicalsAll', 'transactions', 'purchaseRequests', 'purchaseOrders', 'invoices', 'alerts']
      .forEach((k) => queryClient.invalidateQueries({ queryKey: [k] }));
  };

  const openLotsModal = async (chem) => {
    setLotsModalChem(chem);
    try {
      const data = await chemTrackApi.getChemicalLots(chem.chemicalId);
      setLotsList(data || []);
    } catch (err) {
      setToast({ type: 'error', text: getFriendlyError(err) });
    }
  };

  const handleTrade = async (mode) => {
    setToast({ type: '', text: '' });
    try {
      const payload = {
        chemicalId: selectedChemicalId,
        requestedVolume: Number(volume),
        ...(mode === 'BUY'
          ? {
              supplierId: supplierId ? Number(supplierId) : null,
              lotNumber: lotNumber.trim() || undefined,
              expiryDate: expiryDate || undefined,
            }
          : {
              customerId: customerId ? Number(customerId) : null,
              gstType,
            }),
      };
      const res = mode === 'BUY' ? await chemTrackApi.buyChemical(payload) : await chemTrackApi.sellChemical(payload);
      setToast({
        type: 'success',
        text: `${res.message} — Ref: ${res.invoiceNumber} (Lot: ${res.lotNumber || 'FEFO'}) — ₹${Number(res.totalAmount).toLocaleString()}`,
      });
      setLotNumber('');
      refreshAll();
    } catch (err) {
      setToast({ type: 'error', text: getFriendlyError(err) });
    }
  };

  const handleCreateChemical = async (e) => {
    e.preventDefault();
    try {
      await chemTrackApi.createChemical({
        chemicalId: newChem.chemicalId.trim(),
        name: newChem.name.trim(),
        casNumber: newChem.casNumber.trim(),
        hsnCode: newChem.hsnCode.trim(),
        hazardClass: newChem.hazardClass,
        price: Number(newChem.price),
        unit: newChem.unit,
        lowStockThreshold: Number(newChem.lowStockThreshold),
      });
      setToast({ type: 'success', text: `Chemical ${newChem.chemicalId} added.` });
      setShowAddChem(false);
      setNewChem({ chemicalId: '', name: '', casNumber: '', hsnCode: '2901', hazardClass: 'GENERAL', price: '', unit: 'kg', lowStockThreshold: '150' });
      refreshAll();
    } catch (err) {
      setToast({ type: 'error', text: getFriendlyError(err) });
    }
  };

  const handleAdjustStock = async (e) => {
    e.preventDefault();
    try {
      const res = await chemTrackApi.adjustStock({
        chemicalId: adjForm.chemicalId,
        adjustmentType: adjForm.adjustmentType,
        quantity: Number(adjForm.quantity),
        lotNumber: adjForm.lotNumber.trim() || undefined,
        reason: adjForm.reason.trim(),
      });
      setToast({ type: 'success', text: `${res.message} (Ref: ${res.invoiceNumber})` });
      setShowAdjustModal(false);
      setAdjForm({ chemicalId: 'CH-101', adjustmentType: 'WASTAGE', quantity: '', lotNumber: '', reason: '' });
      refreshAll();
    } catch (err) {
      setToast({ type: 'error', text: getFriendlyError(err) });
    }
  };

  const handleSdsUpload = async (chemId, file) => {
    if (!file) return;
    try {
      await chemTrackApi.uploadSds(chemId, file);
      setToast({ type: 'success', text: `SDS PDF attached for ${chemId}.` });
      refreshAll();
    } catch (err) {
      setToast({ type: 'error', text: getFriendlyError(err) });
    }
  };

  const handleSubmitRequest = async (e) => {
    e.preventDefault();
    try {
      await chemTrackApi.submitPurchaseRequest({
        chemicalId: reqChemId,
        requestedVolume: Number(reqVolume),
        reason: reqReason,
        urgency: reqUrgency,
      });
      setToast({ type: 'success', text: 'Purchase requisition submitted to Manager/Admin.' });
      setReqReason('');
      refreshAll();
    } catch (err) {
      setToast({ type: 'error', text: getFriendlyError(err) });
    }
  };

  const handleCreatePo = async (e) => {
    e.preventDefault();
    try {
      await chemTrackApi.createPurchaseOrder({
        supplierId: poSupplierId ? Number(poSupplierId) : null,
        chemicalId: poChemicalId,
        orderedQuantity: Number(poQty),
      });
      setToast({ type: 'success', text: 'Purchase Order issued.' });
      refreshAll();
    } catch (err) {
      setToast({ type: 'error', text: getFriendlyError(err) });
    }
  };

  const handleReceivePo = async (e) => {
    e.preventDefault();
    try {
      await chemTrackApi.receivePurchaseOrder(receiveModalPo.id, {
        lotNumber: grnLot.trim(),
        expiryDate: grnExpiry,
      });
      setToast({ type: 'success', text: `Goods received for ${receiveModalPo.poNumber} into Stock Lot ${grnLot}.` });
      setReceiveModalPo(null);
      setGrnLot('');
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

      <div className="sub-tabs">
        <button type="button" className={`sub-tab ${subTab === 'inventory' ? 'active' : ''}`} onClick={() => setSubTab('inventory')}>
          <Boxes size={15} /> Chemical Inventory &amp; FEFO Lots
        </button>
        <button type="button" className={`sub-tab ${subTab === 'trade' ? 'active' : ''}`} onClick={() => setSubTab('trade')}>
          <FileText size={15} /> Direct Buy/Sell &amp; GST Invoices
        </button>
        <button type="button" className={`sub-tab ${subTab === 'procurement' ? 'active' : ''}`} onClick={() => setSubTab('procurement')}>
          <PackageCheck size={15} /> Requisitions &amp; Purchase Orders (GRN)
        </button>
      </div>

      {subTab === 'inventory' && (
        <div className="card">
          <div className="card-header">
            <div>
              <h2 className="card-title">Chemical Inventory &amp; Safety Data Sheets</h2>
              <p className="card-subtitle">Paginated catalog with HSN codes, hazard classification, FEFO lots, and SDS PDFs</p>
            </div>
            {isManagerOrAdmin && (
              <div style={{ display: 'flex', gap: 8 }}>
                <button type="button" className="btn btn-secondary btn-sm" onClick={() => setShowAdjustModal(true)}>
                  <Sliders size={14} /> Adjust / Wastage / Return
                </button>
                <button type="button" className="btn btn-primary btn-sm" onClick={() => setShowAddChem(true)}>
                  <Plus size={14} /> Add Chemical
                </button>
              </div>
            )}
          </div>

          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>ID &amp; HSN</th>
                  <th>Chemical &amp; CAS</th>
                  <th>Hazard</th>
                  <th>Stock / Threshold</th>
                  <th>Price</th>
                  <th>Status</th>
                  <th>Lots &amp; SDS</th>
                </tr>
              </thead>
              <tbody>
                {chemicals.map((c) => (
                  <tr key={c.id}>
                    <td>
                      <strong>{c.chemicalId}</strong>
                      <div style={{ fontSize: 11, color: 'var(--text-secondary)' }}>HSN: {c.hsnCode}</div>
                    </td>
                    <td>
                      <div>{c.name}</div>
                      <div style={{ fontSize: 11.5, color: 'var(--text-secondary)' }}>CAS: {c.casNumber}</div>
                    </td>
                    <td><span className="badge badge-gray">{c.hazardClass}</span></td>
                    <td>
                      <strong>{Number(c.stock).toFixed(3)} {c.unit}</strong>
                      <div style={{ fontSize: 11.5, color: 'var(--text-secondary)' }}>Min: {c.lowStockThreshold} {c.unit}</div>
                    </td>
                    <td>₹{Number(c.price).toFixed(2)}/{c.unit}</td>
                    <td>
                      <span className={`badge ${c.status === 'LOW_STOCK' ? 'badge-red' : 'badge-green'}`}>
                        {c.status.replace('_', ' ')}
                      </span>
                    </td>
                    <td>
                      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', alignItems: 'center' }}>
                        <button type="button" className="btn btn-secondary btn-sm" onClick={() => openLotsModal(c)}>
                          FEFO Lots
                        </button>
                        {c.sdsFileName ? (
                          <button type="button" className="btn btn-secondary btn-sm" onClick={() => chemTrackApi.downloadSds(c.chemicalId)}>
                            SDS PDF
                          </button>
                        ) : null}
                        {isManagerOrAdmin && (
                          <label className="btn btn-secondary btn-sm" style={{ cursor: 'pointer', margin: 0 }}>
                            <Upload size={12} /> {c.sdsFileName ? 'Replace SDS' : 'Upload SDS'}
                            <input
                              type="file"
                              accept="application/pdf"
                              style={{ display: 'none' }}
                              onChange={(e) => handleSdsUpload(c.chemicalId, e.target.files?.[0])}
                            />
                          </label>
                        )}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          {totalPages > 1 && (
            <div className="pagination-bar">
              <span>Page {chemPage + 1} of {totalPages}</span>
              <div className="pagination-controls">
                <button type="button" className="btn btn-secondary btn-sm" disabled={chemPage === 0} onClick={() => setChemPage((p) => p - 1)}>Prev</button>
                <button type="button" className="btn btn-secondary btn-sm" disabled={chemPage + 1 >= totalPages} onClick={() => setChemPage((p) => p + 1)}>Next</button>
              </div>
            </div>
          )}
        </div>
      )}

      {subTab === 'trade' && (
        <div>
          {isManagerOrAdmin && (
            <div className="card" style={{ marginBottom: 20 }}>
              <div className="card-header">
                <div>
                  <h2 className="card-title">Direct Buy (Creates Stock Lot) / Sell (Generates GST Invoice)</h2>
                  <p className="card-subtitle">All sales apply FEFO lot deduction, block expired stock, and generate sequential GST invoices</p>
                </div>
              </div>
              <div className="card-body">
                <div className="grid-3">
                  <div className="form-group">
                    <label className="form-label">Chemical</label>
                    <select className="form-select" value={selectedChemicalId} onChange={(e) => setSelectedChemicalId(e.target.value)}>
                      {allChemicals.map((c) => (
                        <option key={c.chemicalId} value={c.chemicalId}>{c.chemicalId} — {c.name} ({c.stock} {c.unit})</option>
                      ))}
                    </select>
                  </div>
                  <div className="form-group">
                    <label className="form-label">Volume</label>
                    <input type="number" step="0.001" min="0.001" className="form-input" value={volume} onChange={(e) => setVolume(e.target.value)} />
                  </div>
                  <div className="form-group">
                    <label className="form-label">Supplier (For Buy)</label>
                    <select className="form-select" value={supplierId} onChange={(e) => setSupplierId(e.target.value)}>
                      <option value="">Default / Walk-in</option>
                      {suppliers.map((s) => <option key={s.id} value={s.id}>{s.supplierCode} — {s.name}</option>)}
                    </select>
                  </div>
                </div>

                <div className="grid-3">
                  <div className="form-group">
                    <label className="form-label">Lot # &amp; Expiry Date (For Buy)</label>
                    <div style={{ display: 'flex', gap: 6 }}>
                      <input className="form-input" placeholder="Auto if blank" value={lotNumber} onChange={(e) => setLotNumber(e.target.value)} />
                      <input type="date" className="form-input" value={expiryDate} onChange={(e) => setExpiryDate(e.target.value)} />
                    </div>
                  </div>
                  <div className="form-group">
                    <label className="form-label">Customer (For Sell Invoice)</label>
                    <select className="form-select" value={customerId} onChange={(e) => setCustomerId(e.target.value)}>
                      <option value="">Walk-in Industrial Client</option>
                      {customers.map((c) => <option key={c.id} value={c.id}>{c.customerCode} — {c.name}</option>)}
                    </select>
                  </div>
                  <div className="form-group">
                    <label className="form-label">GST Mode (For Sell)</label>
                    <select className="form-select" value={gstType} onChange={(e) => setGstType(e.target.value)}>
                      <option value="INTRA_STATE_CGST_SGST">Intra-State (9% CGST + 9% SGST)</option>
                      <option value="INTER_STATE_IGST">Inter-State (18% IGST)</option>
                    </select>
                  </div>
                </div>

                <div style={{ display: 'flex', gap: 10 }}>
                  <button type="button" className="btn btn-primary" onClick={() => handleTrade('BUY')}>+ Buy Chemical &amp; Create Lot</button>
                  <button type="button" className="btn btn-success" onClick={() => handleTrade('SELL')}>Sell Stock &amp; Issue GST Invoice</button>
                </div>
              </div>
            </div>
          )}

          {invoices.length > 0 && (
            <div className="card" style={{ marginBottom: 20 }}>
              <div className="card-header">
                <h3 className="card-title">Sequential Tax Invoices (18% GST)</h3>
              </div>
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Invoice #</th>
                      <th>Customer</th>
                      <th>GST Type</th>
                      <th>Subtotal</th>
                      <th>Tax (CGST/SGST/IGST)</th>
                      <th>Grand Total</th>
                      <th>PDF</th>
                    </tr>
                  </thead>
                  <tbody>
                    {invoices.map((inv) => (
                      <tr key={inv.id}>
                        <td><strong>{inv.invoiceNumber}</strong></td>
                        <td>{inv.customerName}</td>
                        <td><span className="badge badge-blue">{inv.gstType}</span></td>
                        <td>₹{Number(inv.subtotal).toFixed(2)}</td>
                        <td>₹{(Number(inv.cgstAmount) + Number(inv.sgstAmount) + Number(inv.igstAmount)).toFixed(2)}</td>
                        <td><strong>₹{Number(inv.totalAmount).toFixed(2)}</strong></td>
                        <td>
                          <button
                            type="button"
                            className="btn btn-secondary btn-sm"
                            onClick={() => chemTrackApi.downloadInvoicePdf(inv.id, inv.invoiceNumber)}
                          >
                            <FileText size={13} /> Tax Invoice PDF
                          </button>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          )}

          <div className="card">
            <div className="card-header">
              <h3 className="card-title">Recent Trade &amp; Consumption Ledger</h3>
            </div>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Ref / Invoice #</th>
                    <th>Type</th>
                    <th>Chemical &amp; Lot</th>
                    <th>Volume</th>
                    <th>Amount (₹)</th>
                    <th>By / Batch</th>
                    <th>Timestamp</th>
                  </tr>
                </thead>
                <tbody>
                  {transactions.map((t) => (
                    <tr key={t.id}>
                      <td><strong>{t.invoiceNumber}</strong></td>
                      <td>
                        <span className={`badge ${t.transactionType === 'BUY' ? 'badge-blue' : t.transactionType === 'SELL' ? 'badge-green' : 'badge-purple'}`}>
                          {t.transactionType}
                        </span>
                      </td>
                      <td>{t.chemicalName} {t.lotNumber ? <span className="badge badge-gray">{t.lotNumber}</span> : null}</td>
                      <td>{Number(t.volume).toFixed(3)} {t.unit}</td>
                      <td>₹{Number(t.totalAmount).toLocaleString()}</td>
                      <td>{t.performedBy}{t.referenceBatchId ? ` • ${t.referenceBatchId}` : ''}</td>
                      <td>{new Date(t.createdAt).toLocaleString()}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </div>
      )}

      {subTab === 'procurement' && (
        <div>
          {isManagerOrAdmin && (
            <div className="card" style={{ marginBottom: 20 }}>
              <div className="card-header">
                <h3 className="card-title">Purchase Orders &amp; Goods Receipt (GRN)</h3>
              </div>
              <div className="card-body">
                <form onSubmit={handleCreatePo} style={{ display: 'grid', gridTemplateColumns: '1.5fr 1.5fr 1fr auto', gap: 10, alignItems: 'end', marginBottom: 16 }}>
                  <div className="form-group" style={{ marginBottom: 0 }}>
                    <label className="form-label">Supplier</label>
                    <select className="form-select" value={poSupplierId} onChange={(e) => setPoSupplierId(e.target.value)}>
                      <option value="">Select Supplier</option>
                      {suppliers.map((s) => <option key={s.id} value={s.id}>{s.name}</option>)}
                    </select>
                  </div>
                  <div className="form-group" style={{ marginBottom: 0 }}>
                    <label className="form-label">Chemical</label>
                    <select className="form-select" value={poChemicalId} onChange={(e) => setPoChemicalId(e.target.value)}>
                      {allChemicals.map((c) => <option key={c.chemicalId} value={c.chemicalId}>{c.chemicalId} — {c.name}</option>)}
                    </select>
                  </div>
                  <div className="form-group" style={{ marginBottom: 0 }}>
                    <label className="form-label">Ordered Qty</label>
                    <input type="number" step="0.001" min="0.001" className="form-input" value={poQty} onChange={(e) => setPoQty(e.target.value)} required />
                  </div>
                  <button type="submit" className="btn btn-primary">Issue PO</button>
                </form>

                <div className="table-wrap">
                  <table>
                    <thead>
                      <tr>
                        <th>PO Number</th>
                        <th>Supplier</th>
                        <th>Chemical</th>
                        <th>Qty &amp; Amount</th>
                        <th>Status / Lot</th>
                        <th>Action</th>
                      </tr>
                    </thead>
                    <tbody>
                      {purchaseOrders.map((po) => (
                        <tr key={po.id}>
                          <td><strong>{po.poNumber}</strong></td>
                          <td>{po.supplierName || '-'}</td>
                          <td>{po.chemicalId} — {po.chemicalName}</td>
                          <td>{Number(po.orderedQuantity).toFixed(3)} {po.unit} (₹{Number(po.totalAmount).toLocaleString()})</td>
                          <td>
                            <span className={`badge ${po.status === 'RECEIVED' ? 'badge-green' : 'badge-amber'}`}>{po.status}</span>
                            {po.receivedLotNumber && <div style={{ fontSize: 11 }}>Lot: {po.receivedLotNumber}</div>}
                          </td>
                          <td>
                            {po.status === 'ORDERED' && (
                              <button type="button" className="btn btn-success btn-sm" onClick={() => setReceiveModalPo(po)}>
                                Receive Goods (GRN)
                              </button>
                            )}
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            </div>
          )}

          {canRequestPurchase && (
            <div className="card" style={{ marginBottom: 20 }}>
              <div className="card-header">
                <div>
                  <h2 className="card-title">Purchase Requisitions (Employee / Worker -&gt; Manager Approval)</h2>
                </div>
              </div>
              <form onSubmit={handleSubmitRequest} style={{ padding: '16px 22px', display: 'grid', gridTemplateColumns: '1.5fr 1fr 1fr 2fr auto', gap: '10px', alignItems: 'end' }}>
                <div className="form-group" style={{ marginBottom: 0 }}>
                  <label className="form-label">Chemical</label>
                  <select className="form-select" value={reqChemId} onChange={(e) => setReqChemId(e.target.value)}>
                    {allChemicals.map((c) => <option key={c.chemicalId} value={c.chemicalId}>{c.chemicalId} — {c.name}</option>)}
                  </select>
                </div>
                <div className="form-group" style={{ marginBottom: 0 }}>
                  <label className="form-label">Qty Needed</label>
                  <input type="number" step="0.001" min="0.001" className="form-input" value={reqVolume} onChange={(e) => setReqVolume(e.target.value)} required />
                </div>
                <div className="form-group" style={{ marginBottom: 0 }}>
                  <label className="form-label">Urgency</label>
                  <select className="form-select" value={reqUrgency} onChange={(e) => setReqUrgency(e.target.value)}>
                    <option value="NORMAL">NORMAL</option>
                    <option value="HIGH">HIGH</option>
                    <option value="CRITICAL">CRITICAL</option>
                  </select>
                </div>
                <div className="form-group" style={{ marginBottom: 0 }}>
                  <label className="form-label">Reason / Batch Purpose</label>
                  <input className="form-input" placeholder="e.g., Needed for weekend batch" value={reqReason} onChange={(e) => setReqReason(e.target.value)} required />
                </div>
                <button type="submit" className="btn btn-primary">Send Request</button>
              </form>

              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Req Code</th>
                      <th>Chemical &amp; Qty</th>
                      <th>Requested By</th>
                      <th>Urgency</th>
                      <th>Status</th>
                      <th>Review Action</th>
                    </tr>
                  </thead>
                  <tbody>
                    {requests.map((r) => (
                      <tr key={r.id}>
                        <td><strong>{r.requestCode}</strong></td>
                        <td>{r.chemicalName} ({r.requestedVolume} {r.unit})<div style={{ fontSize: 11.5, color: 'var(--text-secondary)' }}>{r.reason}</div></td>
                        <td>{r.requestedByUsername} ({r.requestedByRole})</td>
                        <td><span className={`badge ${r.urgency === 'CRITICAL' ? 'badge-red' : 'badge-amber'}`}>{r.urgency}</span></td>
                        <td><span className={`badge ${r.status === 'APPROVED' ? 'badge-green' : r.status === 'REJECTED' ? 'badge-red' : 'badge-amber'}`}>{r.status}</span></td>
                        <td>
                          {isManagerOrAdmin && r.status === 'PENDING' ? (
                            <div style={{ display: 'flex', gap: 6 }}>
                              <button type="button" className="btn btn-success btn-sm" onClick={async () => { await chemTrackApi.approvePurchaseRequest(r.id, 'Approved -> PO Created'); refreshAll(); }}>Approve &amp; Issue PO</button>
                              <button type="button" className="btn btn-danger btn-sm" onClick={async () => { await chemTrackApi.rejectPurchaseRequest(r.id, 'Rejected'); refreshAll(); }}>Reject</button>
                            </div>
                          ) : (
                            <span style={{ fontSize: 12, color: 'var(--text-secondary)' }}>{r.reviewedByUsername ? `${r.reviewedByUsername}: ${r.reviewRemarks}` : 'Awaiting'}</span>
                          )}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          )}
        </div>
      )}

      {lotsModalChem && (
        <div className="modal-backdrop">
          <div className="modal-card wide">
            <h2 className="modal-title">FEFO Stock Lots — {lotsModalChem.chemicalId} ({lotsModalChem.name})</h2>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr><th>Lot Number</th><th>Supplier</th><th>Remaining / Initial</th><th>Received</th><th>Expiry Date</th><th>Status</th></tr>
                </thead>
                <tbody>
                  {lotsList.map((l) => (
                    <tr key={l.id}>
                      <td><strong>{l.lotNumber}</strong></td>
                      <td>{l.supplierName || '-'}</td>
                      <td>{l.remainingQuantity} / {l.initialQuantity} {l.unit}</td>
                      <td>{l.receivedDate}</td>
                      <td>{l.expiryDate}</td>
                      <td><span className={`badge ${l.status === 'ACTIVE' ? 'badge-green' : l.status === 'EXPIRED' ? 'badge-red' : 'badge-gray'}`}>{l.status}</span></td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <div className="modal-actions">
              <button type="button" className="btn btn-secondary" onClick={() => setLotsModalChem(null)}>Close</button>
            </div>
          </div>
        </div>
      )}

      {showAddChem && (
        <div className="modal-backdrop">
          <div className="modal-card">
            <h2 className="modal-title">Add New Chemical to Catalog</h2>
            <form onSubmit={handleCreateChemical}>
              <div className="grid-2">
                <div className="form-group">
                  <label className="form-label">Chemical ID</label>
                  <input className="form-input" placeholder="e.g., CH-109" value={newChem.chemicalId} onChange={(e) => setNewChem({ ...newChem, chemicalId: e.target.value })} required />
                </div>
                <div className="form-group">
                  <label className="form-label">HSN Code</label>
                  <input className="form-input" value={newChem.hsnCode} onChange={(e) => setNewChem({ ...newChem, hsnCode: e.target.value })} required />
                </div>
              </div>
              <div className="form-group">
                <label className="form-label">Chemical Name</label>
                <input className="form-input" value={newChem.name} onChange={(e) => setNewChem({ ...newChem, name: e.target.value })} required />
              </div>
              <div className="grid-2">
                <div className="form-group">
                  <label className="form-label">CAS Number</label>
                  <input className="form-input" placeholder="e.g., 67-64-1" value={newChem.casNumber} onChange={(e) => setNewChem({ ...newChem, casNumber: e.target.value })} required />
                </div>
                <div className="form-group">
                  <label className="form-label">Hazard Class</label>
                  <select className="form-select" value={newChem.hazardClass} onChange={(e) => setNewChem({ ...newChem, hazardClass: e.target.value })}>
                    <option value="GENERAL">GENERAL</option>
                    <option value="FLAMMABLE">FLAMMABLE</option>
                    <option value="CORROSIVE">CORROSIVE</option>
                    <option value="TOXIC">TOXIC</option>
                    <option value="OXIDIZER">OXIDIZER</option>
                  </select>
                </div>
              </div>
              <div className="grid-3">
                <div className="form-group">
                  <label className="form-label">Unit Price (₹)</label>
                  <input type="number" step="0.01" min="0.01" className="form-input" value={newChem.price} onChange={(e) => setNewChem({ ...newChem, price: e.target.value })} required />
                </div>
                <div className="form-group">
                  <label className="form-label">Unit</label>
                  <select className="form-select" value={newChem.unit} onChange={(e) => setNewChem({ ...newChem, unit: e.target.value })}>
                    <option value="kg">kg</option>
                    <option value="Liters">Liters</option>
                  </select>
                </div>
                <div className="form-group">
                  <label className="form-label">Low Threshold</label>
                  <input type="number" step="0.001" className="form-input" value={newChem.lowStockThreshold} onChange={(e) => setNewChem({ ...newChem, lowStockThreshold: e.target.value })} required />
                </div>
              </div>
              <div className="modal-actions">
                <button type="button" className="btn btn-secondary" onClick={() => setShowAddChem(false)}>Cancel</button>
                <button type="submit" className="btn btn-primary">Save Chemical</button>
              </div>
            </form>
          </div>
        </div>
      )}

      {showAdjustModal && (
        <div className="modal-backdrop">
          <div className="modal-card">
            <h2 className="modal-title">Stock Adjustment / Wastage / Return</h2>
            <form onSubmit={handleAdjustStock}>
              <div className="grid-2">
                <div className="form-group">
                  <label className="form-label">Chemical</label>
                  <select className="form-select" value={adjForm.chemicalId} onChange={(e) => setAdjForm({ ...adjForm, chemicalId: e.target.value })}>
                    {allChemicals.map((c) => <option key={c.chemicalId} value={c.chemicalId}>{c.chemicalId} — {c.name}</option>)}
                  </select>
                </div>
                <div className="form-group">
                  <label className="form-label">Adjustment Type</label>
                  <select className="form-select" value={adjForm.adjustmentType} onChange={(e) => setAdjForm({ ...adjForm, adjustmentType: e.target.value })}>
                    <option value="WASTAGE">WASTAGE (Deduct)</option>
                    <option value="ADJUSTMENT">ADJUSTMENT (Reconcile)</option>
                    <option value="RETURN">RETURN (Add Back)</option>
                  </select>
                </div>
              </div>
              <div className="grid-2">
                <div className="form-group">
                  <label className="form-label">Quantity</label>
                  <input type="number" step="0.001" min="0.001" className="form-input" value={adjForm.quantity} onChange={(e) => setAdjForm({ ...adjForm, quantity: e.target.value })} required />
                </div>
                <div className="form-group">
                  <label className="form-label">Lot Number (Optional)</label>
                  <input className="form-input" placeholder="e.g., LOT-AC-2026-01" value={adjForm.lotNumber} onChange={(e) => setAdjForm({ ...adjForm, lotNumber: e.target.value })} />
                </div>
              </div>
              <div className="form-group">
                <label className="form-label">Mandatory Reason (GMP Audit)</label>
                <input className="form-input" placeholder="Explain variance, spill, or customer return" value={adjForm.reason} onChange={(e) => setAdjForm({ ...adjForm, reason: e.target.value })} required />
              </div>
              <div className="modal-actions">
                <button type="button" className="btn btn-secondary" onClick={() => setShowAdjustModal(false)}>Cancel</button>
                <button type="submit" className="btn btn-primary">Record Adjustment</button>
              </div>
            </form>
          </div>
        </div>
      )}

      {receiveModalPo && (
        <div className="modal-backdrop">
          <div className="modal-card">
            <h2 className="modal-title">Receive Goods — {receiveModalPo.poNumber}</h2>
            <p style={{ fontSize: 13, color: 'var(--text-secondary)', marginBottom: 14 }}>
              Receiving {receiveModalPo.orderedQuantity} {receiveModalPo.unit} of <strong>{receiveModalPo.chemicalName}</strong>.
            </p>
            <form onSubmit={handleReceivePo}>
              <div className="form-group">
                <label className="form-label">Supplier Lot Number</label>
                <input className="form-input" placeholder="e.g., LOT-GRN-2026-09" value={grnLot} onChange={(e) => setGrnLot(e.target.value)} required />
              </div>
              <div className="form-group">
                <label className="form-label">Expiry Date</label>
                <input type="date" className="form-input" value={grnExpiry} onChange={(e) => setGrnExpiry(e.target.value)} required />
              </div>
              <div className="modal-actions">
                <button type="button" className="btn btn-secondary" onClick={() => setReceiveModalPo(null)}>Cancel</button>
                <button type="submit" className="btn btn-success">Confirm GRN &amp; Create Lot</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
