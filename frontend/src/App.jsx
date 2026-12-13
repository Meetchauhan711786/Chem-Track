import React, { useEffect, useState } from 'react';
import { Navigate, Route, Routes, useLocation } from 'react-router-dom';
import LoginPage from './components/LoginPage';
import ChangePasswordModal from './components/ChangePasswordModal';
import Sidebar from './components/Sidebar';
import TopBar from './components/TopBar';
import InventoryDashboard from './components/InventoryDashboard';
import ChemicalTrade from './components/ChemicalTrade';
import MasterDataView from './components/MasterDataView';
import BatchTesting from './components/BatchTesting';
import OperatorShifts from './components/OperatorShifts';
import LeaveManagement from './components/LeaveManagement';
import PayrollView from './components/PayrollView';
import UserManagement from './components/UserManagement';
import AuditTrail from './components/AuditTrail';
import SettingsView from './components/SettingsView';
import { chemTrackApi, clearAccessToken } from './api/chemTrackApi';

const ROUTE_TITLES = {
  '/inventory': 'Chemical Inventory & Production Dashboard',
  '/trade': 'Chemical Trade, Purchase Orders & GST Invoices',
  '/master-data': 'Master Data: Suppliers, Customers & Product BOM',
  '/testing': 'Batch Quality Testing & E-Signature Protocol',
  '/shifts': 'Operator Shift Roster, Attendance & Coverage',
  '/leaves': 'Leave Management & Yearly Quota Balances',
  '/payroll': 'Monthly Payroll & Leave Encashment Ledger',
  '/users': 'User, Role, Department & Reporting Management',
  '/audit': 'ALCOA+ Tamper-Evident Audit Trail',
  '/settings': 'Account & Plant Configuration',
};

function ProtectedRoute({ currentUser, allowedRoles, children }) {
  if (!allowedRoles.includes(currentUser?.role)) {
    return <Navigate to="/inventory" replace />;
  }
  return children;
}

export default function App() {
  const location = useLocation();
  const [currentUser, setCurrentUser] = useState(null);
  const [initializing, setInitializing] = useState(true);
  const [serverOnline, setServerOnline] = useState(false);
  const [settings, setSettings] = useState({
    operatorName: 'Plant Admin',
    operatorEmail: 'admin@rpindustries.com',
    appearanceTheme: 'Light Mode',
    stockLimitNotifications: true,
    defaultLowStockThreshold: 150.0,
    expiryAlertDays: 30,
    companyGstin: '24AAACR1234F1Z5',
  });

  useEffect(() => {
    let mounted = true;
    chemTrackApi
      .getHealth()
      .then(() => mounted && setServerOnline(true))
      .catch(() => mounted && setServerOnline(false));

    chemTrackApi
      .restoreSession()
      .then((user) => {
        if (mounted && user) {
          setCurrentUser(user);
        }
      })
      .finally(() => {
        if (mounted) setInitializing(false);
      });

    const handleUnauthorized = () => {
      clearAccessToken();
      setCurrentUser(null);
    };
    window.addEventListener('chemtrack:unauthorized', handleUnauthorized);
    return () => {
      mounted = false;
      window.removeEventListener('chemtrack:unauthorized', handleUnauthorized);
    };
  }, []);

  useEffect(() => {
    if (currentUser && !currentUser.mustChangePassword) {
      chemTrackApi
        .getSettings()
        .then((data) => setSettings(data))
        .catch(() => {});
    }
  }, [currentUser]);

  useEffect(() => {
    const theme = settings.appearanceTheme === 'Dark Mode' ? 'dark' : 'light';
    document.documentElement.setAttribute('data-theme', theme);
  }, [settings.appearanceTheme]);

  const handleLogout = async () => {
    await chemTrackApi.logout();
    setCurrentUser(null);
  };

  if (initializing) {
    return (
      <div className="login-page">
        <div className="login-card" style={{ textAlign: 'center', maxWidth: 360 }}>
          <div className="login-brand-title" style={{ marginBottom: 8 }}>RP INDUSTRIES</div>
          <p style={{ fontSize: 13.5, color: '#6b7280' }}>Initializing secure plant session...</p>
        </div>
      </div>
    );
  }

  if (!currentUser) {
    return <LoginPage onLoginSuccess={(authUser) => setCurrentUser(authUser)} />;
  }

  if (currentUser.mustChangePassword) {
    return (
      <ChangePasswordModal
        forced
        currentUser={currentUser}
        onSuccess={(updatedAuth) => setCurrentUser(updatedAuth)}
        onLogout={handleLogout}
      />
    );
  }

  const pageTitle = ROUTE_TITLES[location.pathname] || 'Chem-Track Enterprise ERP';

  return (
    <div className="app-shell">
      <Sidebar currentUser={currentUser} onLogout={handleLogout} />
      <div className="main-area">
        <TopBar title={pageTitle} serverOnline={serverOnline} currentUser={currentUser} />
        <main className="content-body">
          {currentUser.role === 'USER' && (
            <div className="toast toast-info">
              <span>
                Your account currently has standard <strong>USER</strong> access ({currentUser.department}).
                You can view inventory, check shifts/holidays, punch in/out, request leaves, and view your payroll.
                Contact an Administrator to assign an operational role and department.
              </span>
            </div>
          )}

          <Routes>
            <Route path="/" element={<Navigate to="/inventory" replace />} />
            <Route path="/inventory" element={<InventoryDashboard currentUser={currentUser} />} />
            <Route
              path="/trade"
              element={
                <ProtectedRoute currentUser={currentUser} allowedRoles={['ADMIN', 'MANAGER', 'EMPLOYEE', 'WORKER']}>
                  <ChemicalTrade currentUser={currentUser} />
                </ProtectedRoute>
              }
            />
            <Route
              path="/master-data"
              element={
                <ProtectedRoute currentUser={currentUser} allowedRoles={['ADMIN', 'MANAGER', 'EMPLOYEE']}>
                  <MasterDataView currentUser={currentUser} />
                </ProtectedRoute>
              }
            />
            <Route
              path="/testing"
              element={
                <ProtectedRoute currentUser={currentUser} allowedRoles={['ADMIN', 'MANAGER', 'EMPLOYEE', 'WORKER']}>
                  <BatchTesting currentUser={currentUser} />
                </ProtectedRoute>
              }
            />
            <Route path="/shifts" element={<OperatorShifts currentUser={currentUser} />} />
            <Route path="/leaves" element={<LeaveManagement currentUser={currentUser} />} />
            <Route path="/payroll" element={<PayrollView currentUser={currentUser} />} />
            <Route
              path="/users"
              element={
                <ProtectedRoute currentUser={currentUser} allowedRoles={['ADMIN']}>
                  <UserManagement currentUser={currentUser} />
                </ProtectedRoute>
              }
            />
            <Route
              path="/audit"
              element={
                <ProtectedRoute currentUser={currentUser} allowedRoles={['ADMIN', 'MANAGER']}>
                  <AuditTrail currentUser={currentUser} />
                </ProtectedRoute>
              }
            />
            <Route
              path="/settings"
              element={
                <SettingsView
                  currentUser={currentUser}
                  settings={settings}
                  onSettingsUpdated={(updated) => setSettings(updated)}
                  onUserUpdated={(updatedUser) => setCurrentUser(updatedUser)}
                />
              }
            />
            <Route path="*" element={<Navigate to="/inventory" replace />} />
          </Routes>
        </main>
      </div>
    </div>
  );
}
