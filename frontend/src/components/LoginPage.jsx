import React, { useState } from 'react';
import { ShieldCheck, Lock, UserPlus, Eye, EyeOff, KeyRound } from 'lucide-react';
import { chemTrackApi, getFriendlyError } from '../api/chemTrackApi';

export default function LoginPage({ onLoginSuccess }) {
  const [mode, setMode] = useState('signin');
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);

  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');

  const [employeeCode, setEmployeeCode] = useState('');
  const [newPassword, setNewPassword] = useState('');

  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [infoMsg, setInfoMsg] = useState('');

  const switchMode = (nextMode) => {
    setMode(nextMode);
    setError('');
    setInfoMsg('');
  };

  const handleSignIn = async (e) => {
    e.preventDefault();
    setError('');
    setInfoMsg('');
    setLoading(true);
    try {
      const authData = await chemTrackApi.login(username.trim(), password);
      onLoginSuccess(authData);
    } catch (err) {
      setError(getFriendlyError(err));
    } finally {
      setLoading(false);
    }
  };

  const handleSignUp = async (e) => {
    e.preventDefault();
    setError('');
    setInfoMsg('');
    setLoading(true);
    try {

      const authData = await chemTrackApi.signup({
        username: username.trim(),
        fullName: fullName.trim(),
        email: email.trim(),
        password,
      });
      onLoginSuccess(authData);
    } catch (err) {
      setError(getFriendlyError(err));
    } finally {
      setLoading(false);
    }
  };

  const handleForgotPassword = async (e) => {
    e.preventDefault();
    setError('');
    setInfoMsg('');
    setLoading(true);
    try {
      const res = await chemTrackApi.forgotPasswordReset({
        username: username.trim(),
        email: email.trim(),
        employeeCode: employeeCode.trim(),
        newPassword,
      });
      setInfoMsg(res?.message || 'Password updated. You can now sign in with your new password.');
      setPassword('');
      setNewPassword('');
      setMode('signin');
    } catch (err) {
      setError(getFriendlyError(err));
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="login-page">
      <div className="login-card">
        <div className="login-brand">
          <div>
            <div className="login-brand-title">RP INDUSTRIES</div>
            <div style={{ fontSize: '12.5px', color: '#6b7280' }}>
              Chem-Track ERP • Panoli GIDC Unit
            </div>
          </div>
          <span className="badge badge-blue">
            <ShieldCheck size={12} style={{ verticalAlign: 'middle', marginRight: 4 }} />
            GMP JWT RBAC
          </span>
        </div>

        <div className="auth-tabs">
          <button
            type="button"
            className={`auth-tab ${mode === 'signin' ? 'active' : ''}`}
            onClick={() => switchMode('signin')}
          >
            Sign In
          </button>
          <button
            type="button"
            className={`auth-tab ${mode === 'signup' ? 'active' : ''}`}
            onClick={() => switchMode('signup')}
          >
            Sign Up (New User)
          </button>
        </div>

        {error && <div className="toast toast-error">{error}</div>}
        {infoMsg && <div className="toast toast-success">{infoMsg}</div>}

        {mode === 'signin' && (
          <form onSubmit={handleSignIn}>
            <h2 style={{ fontSize: '19px', fontWeight: 700, marginBottom: '4px' }}>
              Sign in to Plant Portal
            </h2>
            <p style={{ fontSize: '13px', color: '#6b7280', marginBottom: '16px' }}>
              Enter your registered username and password. Accounts lock for 15 minutes after 5 failed attempts.
            </p>

            <div className="form-group">
              <label className="form-label" htmlFor="login-username">Username</label>
              <input
                id="login-username"
                className="form-input"
                placeholder="Enter username"
                value={username}
                onChange={(e) => setUsername(e.target.value)}
                required
              />
            </div>

            <div className="form-group">
              <label className="form-label" htmlFor="login-password">Password</label>
              <div className="password-input-wrap">
                <input
                  id="login-password"
                  type={showPassword ? 'text' : 'password'}
                  className="form-input"
                  placeholder="Enter password"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  required
                />
                <button
                  type="button"
                  className="password-toggle-btn"
                  aria-label={showPassword ? 'Hide password' : 'Show password'}
                  onClick={() => setShowPassword((prev) => !prev)}
                >
                  {showPassword ? <EyeOff size={17} /> : <Eye size={17} />}
                </button>
              </div>
            </div>

            <button
              type="submit"
              className="btn btn-primary"
              style={{ width: '100%', justifyContent: 'center', padding: '11px' }}
              disabled={loading}
            >
              <Lock size={15} />
              {loading ? 'Authenticating...' : 'Sign In'}
            </button>

            <div style={{ marginTop: 12, textAlign: 'center' }}>
              <button
                type="button"
                className="link-btn"
                onClick={() => switchMode('forgot')}
              >
                Forgot / Reset Password?
              </button>
            </div>
          </form>
        )}

        {mode === 'signup' && (
          <form onSubmit={handleSignUp}>
            <h2 style={{ fontSize: '19px', fontWeight: 700, marginBottom: '4px' }}>
              Create Employee Account
            </h2>
            <p style={{ fontSize: '12.5px', color: '#6b7280', marginBottom: '14px' }}>
              New registrations start with standard <strong>USER</strong> access. An Administrator
              assigns your Role, Department, Job Title, Shift, and Supervisor after verification.
            </p>

            <div className="form-group">
              <label className="form-label" htmlFor="signup-fullname">Full Name</label>
              <input
                id="signup-fullname"
                className="form-input"
                placeholder="e.g., Rohan Patel"
                value={fullName}
                onChange={(e) => setFullName(e.target.value)}
                required
              />
            </div>

            <div className="form-group">
              <label className="form-label" htmlFor="signup-username">Username</label>
              <input
                id="signup-username"
                className="form-input"
                placeholder="Min 3 chars (no spaces)"
                minLength={3}
                value={username}
                onChange={(e) => setUsername(e.target.value)}
                required
              />
            </div>

            <div className="form-group">
              <label className="form-label" htmlFor="signup-email">Email Address</label>
              <input
                id="signup-email"
                type="email"
                className="form-input"
                placeholder="name@rpindustries.com"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                required
              />
            </div>

            <div className="form-group">
              <label className="form-label" htmlFor="signup-password">Password (min 8 characters)</label>
              <div className="password-input-wrap">
                <input
                  id="signup-password"
                  type={showPassword ? 'text' : 'password'}
                  minLength={8}
                  className="form-input"
                  placeholder="Create a strong password"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  required
                />
                <button
                  type="button"
                  className="password-toggle-btn"
                  aria-label={showPassword ? 'Hide password' : 'Show password'}
                  onClick={() => setShowPassword((prev) => !prev)}
                >
                  {showPassword ? <EyeOff size={17} /> : <Eye size={17} />}
                </button>
              </div>
            </div>

            <button
              type="submit"
              className="btn btn-primary"
              style={{ width: '100%', justifyContent: 'center', padding: '11px' }}
              disabled={loading}
            >
              <UserPlus size={15} />
              {loading ? 'Creating Account...' : 'Sign Up'}
            </button>
          </form>
        )}

        {mode === 'forgot' && (
          <form onSubmit={handleForgotPassword}>
            <h2 style={{ fontSize: '19px', fontWeight: 700, marginBottom: '4px' }}>
              Verify Identity & Reset Password
            </h2>
            <p style={{ fontSize: '12.5px', color: '#6b7280', marginBottom: '14px' }}>
              Confirm your Username, registered Email, and Employee Code to set a new password.
            </p>

            <div className="grid-2">
              <div className="form-group">
                <label className="form-label">Username</label>
                <input
                  className="form-input"
                  value={username}
                  onChange={(e) => setUsername(e.target.value)}
                  required
                />
              </div>
              <div className="form-group">
                <label className="form-label">Employee Code</label>
                <input
                  className="form-input"
                  placeholder="e.g., EMP-002"
                  value={employeeCode}
                  onChange={(e) => setEmployeeCode(e.target.value)}
                  required
                />
              </div>
            </div>

            <div className="form-group">
              <label className="form-label">Registered Email</label>
              <input
                type="email"
                className="form-input"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                required
              />
            </div>

            <div className="form-group">
              <label className="form-label">New Password (min 8 chars)</label>
              <div className="password-input-wrap">
                <input
                  type={showPassword ? 'text' : 'password'}
                  minLength={8}
                  className="form-input"
                  value={newPassword}
                  onChange={(e) => setNewPassword(e.target.value)}
                  required
                />
                <button
                  type="button"
                  className="password-toggle-btn"
                  aria-label={showPassword ? 'Hide password' : 'Show password'}
                  onClick={() => setShowPassword((prev) => !prev)}
                >
                  {showPassword ? <EyeOff size={17} /> : <Eye size={17} />}
                </button>
              </div>
            </div>

            <div className="modal-actions">
              <button type="button" className="btn btn-secondary" onClick={() => switchMode('signin')}>
                Back to Sign In
              </button>
              <button type="submit" className="btn btn-primary" disabled={loading}>
                <KeyRound size={15} />
                {loading ? 'Resetting...' : 'Reset Password'}
              </button>
            </div>
          </form>
        )}
      </div>
    </div>
  );
}
