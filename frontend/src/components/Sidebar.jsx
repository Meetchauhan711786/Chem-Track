import React from 'react';
import { NavLink } from 'react-router-dom';
import {
  Boxes,
  FlaskConical,
  Users,
  CalendarClock,
  Settings,
  ArrowLeftRight,
  UserCog,
  FileText,
  LogOut,
  Database,
  Wallet,
} from 'lucide-react';

const NAV_ITEMS = [
  { path: '/inventory', label: 'Inventory System', icon: Boxes, roles: ['ADMIN', 'MANAGER', 'EMPLOYEE', 'WORKER', 'USER'] },
  { path: '/trade', label: 'Trade, POs & GST Invoices', icon: ArrowLeftRight, roles: ['ADMIN', 'MANAGER', 'EMPLOYEE', 'WORKER'] },
  { path: '/master-data', label: 'Master Data & BOM', icon: Database, roles: ['ADMIN', 'MANAGER', 'EMPLOYEE'] },
  { path: '/testing', label: 'Batch Testing & QC', icon: FlaskConical, roles: ['ADMIN', 'MANAGER', 'EMPLOYEE', 'WORKER'] },
  { path: '/shifts', label: 'Operator Shifts & Punch', icon: Users, roles: ['ADMIN', 'MANAGER', 'EMPLOYEE', 'WORKER', 'USER'] },
  { path: '/leaves', label: 'Leave Management', icon: CalendarClock, roles: ['ADMIN', 'MANAGER', 'EMPLOYEE', 'WORKER', 'USER'] },
  { path: '/payroll', label: 'Payroll & Encashment', icon: Wallet, roles: ['ADMIN', 'MANAGER', 'EMPLOYEE', 'WORKER', 'USER'] },
  { path: '/users', label: 'User & Role Management', icon: UserCog, roles: ['ADMIN'] },
  { path: '/audit', label: 'ALCOA+ Audit Trail', icon: FileText, roles: ['ADMIN', 'MANAGER'] },
  { path: '/settings', label: 'Settings', icon: Settings, roles: ['ADMIN', 'MANAGER', 'EMPLOYEE', 'WORKER', 'USER'] },
];

export default function Sidebar({ currentUser, onLogout }) {
  const role = currentUser?.role || 'USER';
  const visibleItems = NAV_ITEMS.filter((item) => item.roles.includes(role));

  return (
    <aside className="sidebar">
      <div>
        <div className="sidebar-brand">RP INDUSTRIES</div>
        <nav className="sidebar-nav">
          {visibleItems.map((item) => {
            const Icon = item.icon;
            return (
              <NavLink
                key={item.path}
                to={item.path}
                className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`}
              >
                <Icon size={17} />
                <span>{item.label}</span>
              </NavLink>
            );
          })}
        </nav>
      </div>

      <div className="sidebar-footer">
        <div style={{ marginBottom: '10px', color: '#e2e8f0', fontWeight: 600 }}>
          {currentUser?.fullName}
          <div style={{ fontSize: '11px', color: '#94a3b8', fontWeight: 400 }}>
            {role} • {currentUser?.department || 'UNASSIGNED'} • {currentUser?.employeeCode}
          </div>
        </div>
        <button
          type="button"
          className="btn btn-secondary btn-sm"
          style={{
            width: '100%',
            justifyContent: 'center',
            color: '#fca5a5',
            borderColor: 'rgba(255,255,255,0.15)',
            marginBottom: '10px',
          }}
          onClick={onLogout}
        >
          <LogOut size={14} />
          Sign Out
        </button>
        <div>System: Chem-Track API v3.0</div>
      </div>
    </aside>
  );
}
