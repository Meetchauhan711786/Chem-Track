import React, { useState } from 'react';
import { Bell, Check, RefreshCw } from 'lucide-react';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { chemTrackApi } from '../api/chemTrackApi';

function getRoleBadge(role) {
  if (role === 'ADMIN') return 'badge badge-purple';
  if (role === 'MANAGER') return 'badge badge-blue';
  if (role === 'EMPLOYEE') return 'badge badge-green';
  if (role === 'WORKER') return 'badge badge-amber';
  return 'badge badge-gray';
}

export default function TopBar({ title, serverOnline, currentUser }) {
  const queryClient = useQueryClient();
  const [openAlerts, setOpenAlerts] = useState(false);
  const canViewAlerts = ['ADMIN', 'MANAGER', 'EMPLOYEE'].includes(currentUser?.role);
  const canEvaluateAlerts = ['ADMIN', 'MANAGER'].includes(currentUser?.role);

  const { data: alerts = [] } = useQuery({
    queryKey: ['alerts'],
    queryFn: chemTrackApi.getAlerts,
    enabled: Boolean(currentUser && canViewAlerts),
    refetchInterval: 60_000,
  });

  const handleAcknowledge = async (id) => {
    try {
      await chemTrackApi.acknowledgeAlert(id);
      queryClient.invalidateQueries({ queryKey: ['alerts'] });
    } catch {

    }
  };

  const handleEvaluate = async () => {
    try {
      await chemTrackApi.triggerAlerts();
      queryClient.invalidateQueries({ queryKey: ['alerts'] });
    } catch {

    }
  };

  const initial = (currentUser?.fullName || 'A').trim().charAt(0).toUpperCase();

  return (
    <header className="topbar">
      <h1 className="topbar-title">{title}</h1>
      <div className="topbar-right">
        {canViewAlerts && (
          <div style={{ position: 'relative' }}>
            <button
              type="button"
              className="alert-bell-btn"
              aria-label="Plant Alerts"
              onClick={() => setOpenAlerts((prev) => !prev)}
            >
              <Bell size={17} />
              {alerts.length > 0 && <span className="alert-count-badge">{alerts.length}</span>}
            </button>

            {openAlerts && (
              <div className="alert-popover">
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
                  <strong style={{ fontSize: 13.5 }}>Active Plant Alerts ({alerts.length})</strong>
                  {canEvaluateAlerts && (
                    <button type="button" className="btn btn-secondary btn-sm" onClick={handleEvaluate}>
                      <RefreshCw size={12} /> Scan Now
                    </button>
                  )}
                </div>

                {alerts.length === 0 ? (
                  <div style={{ fontSize: 12.5, color: 'var(--text-secondary)', padding: '10px 0' }}>
                    No active low-stock or near-expiry alerts.
                  </div>
                ) : (
                  <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
                    {alerts.map((al) => (
                      <div
                        key={al.id}
                        style={{
                          padding: '9px 10px',
                          borderRadius: 8,
                          border: '1px solid var(--border-color)',
                          fontSize: 12,
                        }}
                      >
                        <div style={{ display: 'flex', justifyContent: 'space-between', gap: 6, marginBottom: 4 }}>
                          <span className={`badge ${al.alertType === 'LOW_STOCK' ? 'badge-red' : 'badge-amber'}`}>
                            {al.alertType}
                          </span>
                          <button
                            type="button"
                            className="btn btn-secondary btn-sm"
                            style={{ padding: '2px 7px', fontSize: 11 }}
                            onClick={() => handleAcknowledge(al.id)}
                          >
                            <Check size={11} /> Ack
                          </button>
                        </div>
                        <div>{al.message}</div>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            )}
          </div>
        )}

        <span className={getRoleBadge(currentUser?.role)}>{currentUser?.role}</span>
        {currentUser?.jobTitle && currentUser.jobTitle !== 'UNASSIGNED' && (
          <span className="badge badge-gray">{currentUser.jobTitle.replaceAll('_', ' ')}</span>
        )}
        <span className={`server-pill ${serverOnline ? 'online' : 'offline'}`}>
          Server: {serverOnline ? 'Online' : 'Offline'}
        </span>
        <div className="avatar-circle" title={`${currentUser?.fullName} (${currentUser?.role})`}>
          {initial}
        </div>
      </div>
    </header>
  );
}
