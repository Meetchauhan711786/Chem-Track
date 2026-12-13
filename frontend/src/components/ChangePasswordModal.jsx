import React, { useState } from 'react';
import { Eye, EyeOff, KeyRound, ShieldAlert } from 'lucide-react';
import { chemTrackApi, getFriendlyError } from '../api/chemTrackApi';

export default function ChangePasswordModal({ forced = false, currentUser, onSuccess, onClose, onLogout }) {
  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [showCurrent, setShowCurrent] = useState(false);
  const [showNew, setShowNew] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    if (newPassword.length < 8) {
      setError('New password must be at least 8 characters long.');
      return;
    }
    if (newPassword !== confirmPassword) {
      setError('New password and confirmation do not match.');
      return;
    }
    setLoading(true);
    try {
      await chemTrackApi.changePassword({ currentPassword, newPassword });
      const freshProfile = await chemTrackApi.me();
      onSuccess({ ...freshProfile, mustChangePassword: false });
    } catch (err) {
      setError(getFriendlyError(err));
    } finally {
      setLoading(false);
    }
  };

  const formCard = (
    <div className={forced ? 'login-card' : 'modal-card'} style={{ maxWidth: 460 }}>
      <div style={{ display: 'flex', alignItems: 'center', gap: 10, marginBottom: 10 }}>
        {forced ? <ShieldAlert size={22} color="#d97706" /> : <KeyRound size={20} color="#2563eb" />}
        <h2 style={{ fontSize: '18px', fontWeight: 700, margin: 0 }}>
          {forced ? 'Password Update Required' : 'Change Account Password'}
        </h2>
      </div>

      <p style={{ fontSize: '13px', color: 'var(--text-secondary)', marginBottom: 16 }}>
        {forced
          ? `Hello ${currentUser?.fullName || currentUser?.username}, security policy requires changing your initial or administrator-set password before entering the plant portal.`
          : 'Enter your current password and set a strong new password (minimum 8 characters).'}
      </p>

      {error && <div className="toast toast-error">{error}</div>}

      <form onSubmit={handleSubmit}>
        <div className="form-group">
          <label className="form-label">Current Password</label>
          <div className="password-input-wrap">
            <input
              type={showCurrent ? 'text' : 'password'}
              className="form-input"
              value={currentPassword}
              onChange={(e) => setCurrentPassword(e.target.value)}
              placeholder="Enter current password"
              required
            />
            <button
              type="button"
              className="password-toggle-btn"
              aria-label={showCurrent ? 'Hide current password' : 'Show current password'}
              onClick={() => setShowCurrent((prev) => !prev)}
            >
              {showCurrent ? <EyeOff size={17} /> : <Eye size={17} />}
            </button>
          </div>
        </div>

        <div className="form-group">
          <label className="form-label">New Password (min 8 chars)</label>
          <div className="password-input-wrap">
            <input
              type={showNew ? 'text' : 'password'}
              className="form-input"
              value={newPassword}
              onChange={(e) => setNewPassword(e.target.value)}
              placeholder="Enter new strong password"
              minLength={8}
              required
            />
            <button
              type="button"
              className="password-toggle-btn"
              aria-label={showNew ? 'Hide new password' : 'Show new password'}
              onClick={() => setShowNew((prev) => !prev)}
            >
              {showNew ? <EyeOff size={17} /> : <Eye size={17} />}
            </button>
          </div>
        </div>

        <div className="form-group">
          <label className="form-label">Confirm New Password</label>
          <input
            type={showNew ? 'text' : 'password'}
            className="form-input"
            value={confirmPassword}
            onChange={(e) => setConfirmPassword(e.target.value)}
            placeholder="Re-enter new password"
            minLength={8}
            required
          />
        </div>

        <div className="modal-actions">
          {forced ? (
            <button type="button" className="btn btn-secondary" onClick={onLogout}>
              Sign Out
            </button>
          ) : (
            <button type="button" className="btn btn-secondary" onClick={onClose}>
              Cancel
            </button>
          )}
          <button type="submit" className="btn btn-primary" disabled={loading}>
            {loading ? 'Updating...' : 'Update Password'}
          </button>
        </div>
      </form>
    </div>
  );

  if (forced) {
    return <div className="login-page">{formCard}</div>;
  }

  return <div className="modal-backdrop">{formCard}</div>;
}
