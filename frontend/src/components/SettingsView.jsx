import React, { useEffect, useState } from 'react';
import { KeyRound, Shield } from 'lucide-react';
import { chemTrackApi, getFriendlyError } from '../api/chemTrackApi';
import ChangePasswordModal from './ChangePasswordModal';

export default function SettingsView({ currentUser, settings, onSettingsUpdated, onUserUpdated }) {
  const canEditPlantSettings = currentUser?.role === 'ADMIN' || currentUser?.role === 'MANAGER';

  const [form, setForm] = useState({
    operatorName: settings?.operatorName || '',
    operatorEmail: settings?.operatorEmail || '',
    appearanceTheme: settings?.appearanceTheme || 'Light Mode',
    stockLimitNotifications: settings?.stockLimitNotifications ?? true,
    defaultLowStockThreshold: settings?.defaultLowStockThreshold ?? 150,
    expiryAlertDays: settings?.expiryAlertDays ?? 30,
    companyGstin: settings?.companyGstin || '24AAACR1234F1Z5',
    alertRecipientEmail: settings?.alertRecipientEmail || '',
  });
  const [showChangePassword, setShowChangePassword] = useState(false);
  const [toast, setToast] = useState({ type: '', text: '' });

  useEffect(() => {
    if (settings) {
      setForm({
        operatorName: settings.operatorName || '',
        operatorEmail: settings.operatorEmail || '',
        appearanceTheme: settings.appearanceTheme || 'Light Mode',
        stockLimitNotifications: settings.stockLimitNotifications ?? true,
        defaultLowStockThreshold: settings.defaultLowStockThreshold ?? 150,
        expiryAlertDays: settings.expiryAlertDays ?? 30,
        companyGstin: settings.companyGstin || '24AAACR1234F1Z5',
        alertRecipientEmail: settings.alertRecipientEmail || '',
      });
    }
  }, [settings]);

  const handleSavePlantSettings = async (e) => {
    e.preventDefault();
    setToast({ type: '', text: '' });
    try {
      const updated = await chemTrackApi.updateSettings({
        ...form,
        defaultLowStockThreshold: Number(form.defaultLowStockThreshold),
        expiryAlertDays: Number(form.expiryAlertDays),
      });
      onSettingsUpdated(updated);
      setToast({ type: 'success', text: 'Plant settings saved to database.' });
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
            <h2 className="card-title"><Shield size={16} style={{ verticalAlign: 'middle' }} /> Manage Account &amp; Security</h2>
            <p className="card-subtitle">Verified identity profile, assigned hierarchy, and password controls</p>
          </div>
          <button type="button" className="btn btn-primary btn-sm" onClick={() => setShowChangePassword(true)}>
            <KeyRound size={14} /> Change Password
          </button>
        </div>
        <div className="card-body">
          <div className="settings-row">
            <div>
              <strong>Account Holder</strong>
              <div style={{ fontSize: 12.5, color: 'var(--text-secondary)' }}>
                {currentUser?.fullName} (@{currentUser?.username}) • {currentUser?.email}
              </div>
            </div>
            <span className="badge badge-blue">{currentUser?.employeeCode}</span>
          </div>

          <div className="settings-row">
            <div>
              <strong>Assigned Role, Department &amp; Job Title</strong>
              <div style={{ fontSize: 12.5, color: 'var(--text-secondary)' }}>
                Managed strictly by the single Plant Administrator
              </div>
            </div>
            <div style={{ display: 'flex', gap: 6 }}>
              <span className="badge badge-purple">{currentUser?.role}</span>
              <span className="badge badge-gray">{currentUser?.department || 'UNASSIGNED'}</span>
              <span className="badge badge-gray">{(currentUser?.jobTitle || 'UNASSIGNED').replace(/_/g, ' ')}</span>
            </div>
          </div>

          <div className="settings-row">
            <div>
              <strong>Shift &amp; Reporting Hierarchy</strong>
              <div style={{ fontSize: 12.5, color: 'var(--text-secondary)' }}>
                Shift: {currentUser?.assignedShiftName || 'Unassigned'} • Reports To: {currentUser?.reportingToName || 'Top Level'}
              </div>
            </div>
            <strong>Base Salary: ₹{Number(currentUser?.baseSalaryInr || 0).toLocaleString()}</strong>
          </div>

          <div className="settings-row">
            <div>
              <strong>Privacy &amp; Session Security</strong>
              <div style={{ fontSize: 12.5, color: 'var(--text-secondary)' }}>
                Access tokens reside in memory only with httpOnly refresh cookies; leave/absence reasons remain visible only to supervisors and managers.
              </div>
            </div>
            <span className="badge badge-green">Protected</span>
          </div>
        </div>
      </div>

      <div className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">Plant Configuration, GST &amp; Alert Thresholds</h2>
            <p className="card-subtitle">
              {canEditPlantSettings ? 'Update GSTIN, expiry alert windows, email alerts, and portal theme' : 'View active plant-wide operational settings'}
            </p>
          </div>
        </div>

        <form className="card-body" onSubmit={handleSavePlantSettings}>
          <div className="grid-2">
            <div className="form-group">
              <label className="form-label">Plant In-Charge Name</label>
              <input className="form-input" value={form.operatorName} disabled={!canEditPlantSettings} onChange={(e) => setForm({ ...form, operatorName: e.target.value })} />
            </div>
            <div className="form-group">
              <label className="form-label">Contact / Ops Email</label>
              <input className="form-input" value={form.operatorEmail} disabled={!canEditPlantSettings} onChange={(e) => setForm({ ...form, operatorEmail: e.target.value })} />
            </div>
          </div>

          <div className="grid-3">
            <div className="form-group">
              <label className="form-label">Company GSTIN</label>
              <input className="form-input" value={form.companyGstin} disabled={!canEditPlantSettings} onChange={(e) => setForm({ ...form, companyGstin: e.target.value })} />
            </div>
            <div className="form-group">
              <label className="form-label">Near-Expiry Alert Window (Days)</label>
              <input type="number" min="1" className="form-input" value={form.expiryAlertDays} disabled={!canEditPlantSettings} onChange={(e) => setForm({ ...form, expiryAlertDays: e.target.value })} />
            </div>
            <div className="form-group">
              <label className="form-label">Default Low Stock Threshold</label>
              <input type="number" step="0.001" className="form-input" value={form.defaultLowStockThreshold} disabled={!canEditPlantSettings} onChange={(e) => setForm({ ...form, defaultLowStockThreshold: e.target.value })} />
            </div>
          </div>

          <div className="grid-2">
            <div className="form-group">
              <label className="form-label">Alert Recipient Email (SMTP)</label>
              <input className="form-input" placeholder="qa-alerts@rpindustries.com" value={form.alertRecipientEmail} disabled={!canEditPlantSettings} onChange={(e) => setForm({ ...form, alertRecipientEmail: e.target.value })} />
            </div>
            <div className="form-group">
              <label className="form-label">Portal Appearance Theme</label>
              <select className="form-select" value={form.appearanceTheme} disabled={!canEditPlantSettings} onChange={(e) => setForm({ ...form, appearanceTheme: e.target.value })}>
                <option value="Light Mode">Light Mode</option>
                <option value="Dark Mode">Dark Mode</option>
              </select>
            </div>
          </div>

          <div className="form-group">
            <label style={{ display: 'flex', alignItems: 'center', gap: 8, fontSize: 13.5 }}>
              <input type="checkbox" checked={Boolean(form.stockLimitNotifications)} disabled={!canEditPlantSettings} onChange={(e) => setForm({ ...form, stockLimitNotifications: e.target.checked })} />
              Enable automated Low-Stock &amp; Near-Expiry scheduled notifications
            </label>
          </div>

          {canEditPlantSettings && (
            <button type="submit" className="btn btn-primary">Save Plant Settings</button>
          )}
        </form>
      </div>

      {showChangePassword && (
        <ChangePasswordModal
          currentUser={currentUser}
          onClose={() => setShowChangePassword(false)}
          onSuccess={(updatedAuth) => {
            onUserUpdated?.(updatedAuth);
            setShowChangePassword(false);
            setToast({ type: 'success', text: 'Your password has been updated cleanly.' });
          }}
        />
      )}
    </div>
  );
}
