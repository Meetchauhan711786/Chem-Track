import React, { useState } from 'react';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { FlaskConical, Plus, Trash2, Truck, Users } from 'lucide-react';
import { chemTrackApi, getFriendlyError } from '../api/chemTrackApi';

export default function MasterDataView({ currentUser }) {
  const queryClient = useQueryClient();
  const isManagerOrAdmin = currentUser?.role === 'ADMIN' || currentUser?.role === 'MANAGER';
  const [subTab, setSubTab] = useState('products');
  const [toast, setToast] = useState({ type: '', text: '' });

  const { data: suppliers = [] } = useQuery({ queryKey: ['suppliers'], queryFn: chemTrackApi.getSuppliers });
  const { data: customers = [] } = useQuery({ queryKey: ['customers'], queryFn: chemTrackApi.getCustomers });
  const { data: products = [] } = useQuery({ queryKey: ['products'], queryFn: chemTrackApi.getProducts });
  const { data: chemicals = [] } = useQuery({ queryKey: ['chemicalsAll'], queryFn: chemTrackApi.getChemicals });

  const [supForm, setSupForm] = useState({ supplierCode: '', name: '', gstin: '', contactPerson: '', email: '', phone: '', address: '' });
  const [custForm, setCustForm] = useState({ customerCode: '', name: '', gstin: '', stateCode: '24', contactPerson: '', email: '', phone: '', address: '' });
  const [prodForm, setProdForm] = useState({
    productCode: '', name: '', unit: 'kg', standardBatchSize: '500', hsnCode: '2933', unitPrice: '1200',
    purityMin: '98.5', purityMax: '100', moistureMin: '0', moistureMax: '1.0', phMin: '6.5', phMax: '7.5',
    bomItems: [{ chemicalId: 'CHM-001', standardQuantity: '100' }],
  });

  const handleCreateSupplier = async (e) => {
    e.preventDefault();
    try {
      await chemTrackApi.createSupplier(supForm);
      setToast({ type: 'success', text: `Supplier ${supForm.name} added.` });
      setSupForm({ supplierCode: '', name: '', gstin: '', contactPerson: '', email: '', phone: '', address: '' });
      queryClient.invalidateQueries({ queryKey: ['suppliers'] });
    } catch (err) {
      setToast({ type: 'error', text: getFriendlyError(err) });
    }
  };

  const handleCreateCustomer = async (e) => {
    e.preventDefault();
    try {
      await chemTrackApi.createCustomer(custForm);
      setToast({ type: 'success', text: `Customer ${custForm.name} added.` });
      setCustForm({ customerCode: '', name: '', gstin: '', stateCode: '24', contactPerson: '', email: '', phone: '', address: '' });
      queryClient.invalidateQueries({ queryKey: ['customers'] });
    } catch (err) {
      setToast({ type: 'error', text: getFriendlyError(err) });
    }
  };

  const handleCreateProduct = async (e) => {
    e.preventDefault();
    try {
      await chemTrackApi.createProduct({
        productCode: prodForm.productCode.trim(),
        name: prodForm.name.trim(),
        unit: prodForm.unit,
        standardBatchSize: Number(prodForm.standardBatchSize),
        hsnCode: prodForm.hsnCode,
        unitPrice: Number(prodForm.unitPrice),
        purityMin: Number(prodForm.purityMin),
        purityMax: Number(prodForm.purityMax),
        moistureMin: Number(prodForm.moistureMin),
        moistureMax: Number(prodForm.moistureMax),
        phMin: Number(prodForm.phMin),
        phMax: Number(prodForm.phMax),
        bomItems: prodForm.bomItems
          .filter((b) => b.chemicalId && Number(b.standardQuantity) > 0)
          .map((b) => ({ chemicalId: b.chemicalId, standardQuantity: Number(b.standardQuantity) })),
      });
      setToast({ type: 'success', text: `Product ${prodForm.name} & BOM registered.` });
      queryClient.invalidateQueries({ queryKey: ['products'] });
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
        <button type="button" className={`sub-tab ${subTab === 'products' ? 'active' : ''}`} onClick={() => setSubTab('products')}>
          <FlaskConical size={15} /> Finished Products, BOM &amp; QC Specs ({products.length})
        </button>
        <button type="button" className={`sub-tab ${subTab === 'suppliers' ? 'active' : ''}`} onClick={() => setSubTab('suppliers')}>
          <Truck size={15} /> Approved Suppliers ({suppliers.length})
        </button>
        <button type="button" className={`sub-tab ${subTab === 'customers' ? 'active' : ''}`} onClick={() => setSubTab('customers')}>
          <Users size={15} /> B2B Customers ({customers.length})
        </button>
      </div>

      {subTab === 'products' && (
        <div>
          {isManagerOrAdmin && (
            <div className="card" style={{ marginBottom: 20 }}>
              <div className="card-header"><h2 className="card-title">Define Product Formula, BOM &amp; QC Specifications</h2></div>
              <form className="card-body" onSubmit={handleCreateProduct}>
                <div className="grid-3">
                  <div className="form-group"><label className="form-label">Product Code</label><input className="form-input" placeholder="PRD-OMP-02" value={prodForm.productCode} onChange={(e) => setProdForm({ ...prodForm, productCode: e.target.value })} required /></div>
                  <div className="form-group"><label className="form-label">Product Name</label><input className="form-input" placeholder="Omeprazole USP" value={prodForm.name} onChange={(e) => setProdForm({ ...prodForm, name: e.target.value })} required /></div>
                  <div className="form-group"><label className="form-label">Std Batch Size</label><input type="number" step="0.001" className="form-input" value={prodForm.standardBatchSize} onChange={(e) => setProdForm({ ...prodForm, standardBatchSize: e.target.value })} required /></div>
                </div>
                <div className="grid-3">
                  <div className="form-group"><label className="form-label">Purity Min–Max (%)</label><div style={{ display: 'flex', gap: 6 }}><input type="number" step="0.01" className="form-input" value={prodForm.purityMin} onChange={(e) => setProdForm({ ...prodForm, purityMin: e.target.value })} /><input type="number" step="0.01" className="form-input" value={prodForm.purityMax} onChange={(e) => setProdForm({ ...prodForm, purityMax: e.target.value })} /></div></div>
                  <div className="form-group"><label className="form-label">Moisture Min–Max (%)</label><div style={{ display: 'flex', gap: 6 }}><input type="number" step="0.01" className="form-input" value={prodForm.moistureMin} onChange={(e) => setProdForm({ ...prodForm, moistureMin: e.target.value })} /><input type="number" step="0.01" className="form-input" value={prodForm.moistureMax} onChange={(e) => setProdForm({ ...prodForm, moistureMax: e.target.value })} /></div></div>
                  <div className="form-group"><label className="form-label">pH Min–Max</label><div style={{ display: 'flex', gap: 6 }}><input type="number" step="0.01" className="form-input" value={prodForm.phMin} onChange={(e) => setProdForm({ ...prodForm, phMin: e.target.value })} /><input type="number" step="0.01" className="form-input" value={prodForm.phMax} onChange={(e) => setProdForm({ ...prodForm, phMax: e.target.value })} /></div></div>
                </div>
                <div style={{ marginBottom: 12 }}>
                  <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 6 }}>
                    <strong style={{ fontSize: 13 }}>Bill of Materials (BOM) Recipe Inputs</strong>
                    <button type="button" className="btn btn-secondary btn-sm" onClick={() => setProdForm({ ...prodForm, bomItems: [...prodForm.bomItems, { chemicalId: chemicals[0]?.chemicalId || 'CH-101', standardQuantity: '50' }] })}><Plus size={12} /> Add BOM Ingredient</button>
                  </div>
                  {prodForm.bomItems.map((b, idx) => (
                    <div key={idx} style={{ display: 'grid', gridTemplateColumns: '2fr 1fr auto', gap: 8, marginBottom: 6 }}>
                      <select className="form-select" value={b.chemicalId} onChange={(e) => { const next = [...prodForm.bomItems]; next[idx].chemicalId = e.target.value; setProdForm({ ...prodForm, bomItems: next }); }}>
                        {chemicals.map((c) => <option key={c.chemicalId} value={c.chemicalId}>{c.chemicalId} — {c.name}</option>)}
                      </select>
                      <input type="number" step="0.001" className="form-input" value={b.standardQuantity} onChange={(e) => { const next = [...prodForm.bomItems]; next[idx].standardQuantity = e.target.value; setProdForm({ ...prodForm, bomItems: next }); }} />
                      <button type="button" className="btn btn-danger btn-sm" onClick={() => setProdForm({ ...prodForm, bomItems: prodForm.bomItems.filter((_, i) => i !== idx) })}><Trash2 size={12} /></button>
                    </div>
                  ))}
                </div>
                <button type="submit" className="btn btn-primary">Save Product &amp; QC Specs</button>
              </form>
            </div>
          )}

          <div className="card">
            <div className="card-header"><h3 className="card-title">Registered Finished Products</h3></div>
            <div className="table-wrap">
              <table>
                <thead><tr><th>Code</th><th>Name</th><th>Std Batch</th><th>Purity Spec</th><th>Moisture / pH Spec</th><th>BOM Ingredients</th></tr></thead>
                <tbody>
                  {products.map((p) => (
                    <tr key={p.id}>
                      <td><strong>{p.productCode}</strong></td>
                      <td>{p.name}</td>
                      <td>{p.standardBatchSize} {p.unit}</td>
                      <td>{p.purityMin}% – {p.purityMax}%</td>
                      <td>Moisture {p.moistureMin}–{p.moistureMax}% | pH {p.phMin}–{p.phMax}</td>
                      <td>{p.bomItems?.map((b) => <span key={b.id} className="badge badge-blue" style={{ marginRight: 4 }}>{b.chemicalId}: {b.standardQuantity}</span>)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </div>
      )}

      {subTab === 'suppliers' && (
        <div className="card">
          <div className="card-header"><h2 className="card-title">Approved Chemical Suppliers</h2></div>
          {isManagerOrAdmin && (
            <form onSubmit={handleCreateSupplier} style={{ padding: '16px 22px', borderBottom: '1px solid var(--border-color)' }}>
              <div className="grid-3">
                <input className="form-input" placeholder="Code (SUP-003)" value={supForm.supplierCode} onChange={(e) => setSupForm({ ...supForm, supplierCode: e.target.value })} required />
                <input className="form-input" placeholder="Supplier Name" value={supForm.name} onChange={(e) => setSupForm({ ...supForm, name: e.target.value })} required />
                <input className="form-input" placeholder="GSTIN" value={supForm.gstin} onChange={(e) => setSupForm({ ...supForm, gstin: e.target.value })} />
              </div>
              <div className="grid-3" style={{ marginTop: 8 }}>
                <input className="form-input" placeholder="Contact Person" value={supForm.contactPerson} onChange={(e) => setSupForm({ ...supForm, contactPerson: e.target.value })} />
                <input className="form-input" placeholder="Email" value={supForm.email} onChange={(e) => setSupForm({ ...supForm, email: e.target.value })} />
                <button type="submit" className="btn btn-primary">Add Supplier</button>
              </div>
            </form>
          )}
          <div className="table-wrap">
            <table>
              <thead><tr><th>Code</th><th>Supplier Name</th><th>GSTIN</th><th>Contact</th><th>Email / Phone</th></tr></thead>
              <tbody>
                {suppliers.map((s) => (
                  <tr key={s.id}><td><strong>{s.supplierCode}</strong></td><td>{s.name}</td><td>{s.gstin || '-'}</td><td>{s.contactPerson || '-'}</td><td>{s.email || '-'} {s.phone || ''}</td></tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {subTab === 'customers' && (
        <div className="card">
          <div className="card-header"><h2 className="card-title">B2B Industrial Customers</h2></div>
          {isManagerOrAdmin && (
            <form onSubmit={handleCreateCustomer} style={{ padding: '16px 22px', borderBottom: '1px solid var(--border-color)' }}>
              <div className="grid-3">
                <input className="form-input" placeholder="Code (CUST-003)" value={custForm.customerCode} onChange={(e) => setCustForm({ ...custForm, customerCode: e.target.value })} required />
                <input className="form-input" placeholder="Customer Name" value={custForm.name} onChange={(e) => setCustForm({ ...custForm, name: e.target.value })} required />
                <input className="form-input" placeholder="GSTIN" value={custForm.gstin} onChange={(e) => setCustForm({ ...custForm, gstin: e.target.value })} />
              </div>
              <div className="grid-3" style={{ marginTop: 8 }}>
                <input className="form-input" placeholder="State Code (24 = Gujarat)" value={custForm.stateCode} onChange={(e) => setCustForm({ ...custForm, stateCode: e.target.value })} required />
                <input className="form-input" placeholder="Contact Email" value={custForm.email} onChange={(e) => setCustForm({ ...custForm, email: e.target.value })} />
                <button type="submit" className="btn btn-primary">Add Customer</button>
              </div>
            </form>
          )}
          <div className="table-wrap">
            <table>
              <thead><tr><th>Code</th><th>Customer Name</th><th>GSTIN</th><th>State Code</th><th>Contact</th></tr></thead>
              <tbody>
                {customers.map((c) => (
                  <tr key={c.id}><td><strong>{c.customerCode}</strong></td><td>{c.name}</td><td>{c.gstin || '-'}</td><td>{c.stateCode}</td><td>{c.contactPerson || '-'} {c.email || ''}</td></tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}
    </div>
  );
}
