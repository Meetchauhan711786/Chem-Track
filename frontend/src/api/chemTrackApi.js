const API_BASE = '/api/v1';

let inMemoryAccessToken = null;
let refreshPromise = null;

export function setAccessToken(token) {
  inMemoryAccessToken = token;
}

export function getAccessToken() {
  return inMemoryAccessToken;
}

export function clearAccessToken() {
  inMemoryAccessToken = null;
}

export function getFriendlyError(err) {
  if (!err) return 'Something went wrong. Please try again.';
  if (err.status === 401) return err.message || 'Your session has expired. Please sign in again.';
  if (err.status === 403) return 'Permission denied: your assigned role does not permit this action.';
  if (err.status === 409) return err.message || 'This record was already updated by someone else. Refresh and retry.';
  if (err.status === 423) return err.message || 'Account temporarily locked after repeated failed login attempts.';
  return err.message || 'Unable to complete the request. Please verify your inputs and try again.';
}

async function tryRefreshAccessToken() {
  if (refreshPromise) return refreshPromise;
  refreshPromise = fetch(`${API_BASE}/auth/refresh`, {
    method: 'POST',
    credentials: 'include',
  })
    .then(async (res) => {
      if (!res.ok) {
        clearAccessToken();
        return null;
      }
      const data = await res.json();
      setAccessToken(data.token);
      return data;
    })
    .catch(() => {
      clearAccessToken();
      return null;
    })
    .finally(() => {
      refreshPromise = null;
    });
  return refreshPromise;
}

async function request(path, options = {}, allowRetry = true) {
  const headers = {
    ...(options.body instanceof FormData ? {} : { 'Content-Type': 'application/json' }),
    ...(inMemoryAccessToken ? { Authorization: `Bearer ${inMemoryAccessToken}` } : {}),
    ...(options.headers || {}),
  };

  const response = await fetch(`${API_BASE}${path}`, {
    ...options,
    headers,
    credentials: 'include',
  });

  if (response.status === 401 && allowRetry && !path.startsWith('/auth/')) {
    const refreshed = await tryRefreshAccessToken();
    if (refreshed?.token) {
      return request(path, options, false);
    }
    window.dispatchEvent(new Event('chemtrack:unauthorized'));
  }

  if (response.status === 204) {
    return null;
  }

  const data = await response.json().catch(() => ({}));
  if (!response.ok) {
    const err = new Error(data.message || 'Request failed');
    err.status = response.status;
    err.payload = data;
    throw err;
  }
  return data;
}

async function downloadFile(path, filename) {
  const headers = inMemoryAccessToken ? { Authorization: `Bearer ${inMemoryAccessToken}` } : {};
  let response = await fetch(`${API_BASE}${path}`, { headers, credentials: 'include' });
  if (response.status === 401) {
    const refreshed = await tryRefreshAccessToken();
    if (refreshed?.token) {
      response = await fetch(`${API_BASE}${path}`, {
        headers: { Authorization: `Bearer ${refreshed.token}` },
        credentials: 'include',
      });
    }
  }
  if (!response.ok) {
    const errJson = await response.json().catch(() => ({}));
    throw new Error(errJson.message || 'Unable to download file.');
  }
  const blob = await response.blob();
  const url = window.URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  a.remove();
  window.URL.revokeObjectURL(url);
}

export const chemTrackApi = {

  restoreSession: () => tryRefreshAccessToken(),
  signup: async (payload) => {
    const data = await request('/auth/signup', { method: 'POST', body: JSON.stringify(payload) });
    setAccessToken(data.token);
    return data;
  },
  login: async (username, password) => {
    const data = await request('/auth/login', {
      method: 'POST',
      body: JSON.stringify({ username, password }),
    });
    setAccessToken(data.token);
    return data;
  },
  logout: async () => {
    try {
      await request('/auth/logout', { method: 'POST' }, false);
    } finally {
      clearAccessToken();
    }
  },
  changePassword: (payload) =>
    request('/auth/change-password', { method: 'POST', body: JSON.stringify(payload) }),
  forgotPasswordReset: (payload) =>
    request('/auth/forgot-password', { method: 'POST', body: JSON.stringify(payload) }),
  me: () => request('/auth/me'),
  getHealth: () => request('/health'),
  getDashboardSummary: () => request('/dashboard/summary'),

  getUsers: () => request('/admin/users'),
  getSupervisors: () => request('/admin/users/supervisors'),
  getOrgEnums: () => request('/admin/users/enums'),
  createUser: (payload) =>
    request('/admin/users', { method: 'POST', body: JSON.stringify(payload) }),
  updateUserRole: (userId, payload) =>
    request(`/admin/users/${userId}/role`, { method: 'PATCH', body: JSON.stringify(payload) }),

  getBatches: () => request('/batches'),
  getBatchesPaged: (page = 0, size = 10) => request(`/batches/paged?page=${page}&size=${size}`),
  getBatchDetails: (batchId) => request(`/batches/${encodeURIComponent(batchId)}`),
  createBatch: (payload) =>
    request('/batches', { method: 'POST', body: JSON.stringify(payload) }),
  logBatchChemicalUsage: (batchId, payload) =>
    request(`/batches/${encodeURIComponent(batchId)}/usages`, {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  getChemicals: () => request('/chemicals'),
  getChemicalsPaged: (page = 0, size = 10) => request(`/chemicals/paged?page=${page}&size=${size}`),
  getChemicalLots: (chemicalId) => request(`/chemicals/${encodeURIComponent(chemicalId)}/lots`),
  createChemical: (payload) =>
    request('/chemicals', { method: 'POST', body: JSON.stringify(payload) }),
  adjustStock: (payload) =>
    request('/chemicals/adjust', { method: 'POST', body: JSON.stringify(payload) }),
  uploadSds: (chemicalId, file) => {
    const fd = new FormData();
    fd.append('file', file);
    return request(`/chemicals/${encodeURIComponent(chemicalId)}/sds`, { method: 'POST', body: fd });
  },
  downloadSds: (chemicalId) =>
    downloadFile(`/chemicals/${encodeURIComponent(chemicalId)}/sds`, `${chemicalId}-SDS.pdf`),

  buyChemical: (payload) =>
    request('/procurement/buy', { method: 'POST', body: JSON.stringify(payload) }),
  sellChemical: (payload) =>
    request('/distribution/sell', { method: 'POST', body: JSON.stringify(payload) }),
  getTransactions: () => request('/chemicals/transactions'),
  submitPurchaseRequest: (payload) =>
    request('/procurement/requests', { method: 'POST', body: JSON.stringify(payload) }),
  getPurchaseRequests: () => request('/procurement/requests'),
  approvePurchaseRequest: (id, remarks) =>
    request(`/procurement/requests/${id}/approve`, { method: 'POST', body: JSON.stringify({ remarks }) }),
  rejectPurchaseRequest: (id, remarks) =>
    request(`/procurement/requests/${id}/reject`, { method: 'POST', body: JSON.stringify({ remarks }) }),

  getSuppliers: () => request('/suppliers'),
  createSupplier: (payload) => request('/suppliers', { method: 'POST', body: JSON.stringify(payload) }),
  getCustomers: () => request('/customers'),
  createCustomer: (payload) => request('/customers', { method: 'POST', body: JSON.stringify(payload) }),
  getProducts: () => request('/products'),
  createProduct: (payload) => request('/products', { method: 'POST', body: JSON.stringify(payload) }),
  getPurchaseOrders: () => request('/purchase-orders'),
  createPurchaseOrder: (payload) => request('/purchase-orders', { method: 'POST', body: JSON.stringify(payload) }),
  receivePurchaseOrder: (id, payload) =>
    request(`/purchase-orders/${id}/receive`, { method: 'POST', body: JSON.stringify(payload) }),
  getInvoices: () => request('/invoices'),
  downloadInvoicePdf: (id, invoiceNumber) =>
    downloadFile(`/invoices/${id}/pdf`, `${invoiceNumber || `invoice-${id}`}.pdf`),

  getQcQueue: () => request('/qc'),
  submitQcResults: (id, payload) =>
    request(`/qc/${id}/submit`, { method: 'POST', body: JSON.stringify(payload) }),
  verifyQcInspection: (id, payload) =>
    request(`/qc/${id}/verify`, { method: 'POST', body: JSON.stringify(payload) }),

  getShifts: () => request('/shifts'),
  getShiftRoster: () => request('/shifts/roster'),
  createShift: (payload) => request('/shifts', { method: 'POST', body: JSON.stringify(payload) }),
  getShiftCoverages: () => request('/shifts/coverage'),
  getCoverageStaff: () => request('/shifts/coverage/staff'),
  reportShiftAbsence: (payload) =>
    request('/shifts/coverage', { method: 'POST', body: JSON.stringify(payload) }),
  coverShift: (id, coveringUserId) =>
    request(`/shifts/coverage/${id}/cover`, {
      method: 'POST',
      body: JSON.stringify(coveringUserId ? { coveringUserId } : {}),
    }),
  getShiftHandovers: () => request('/shifts/handovers'),
  logShiftHandover: (payload) =>
    request('/shifts/handovers', { method: 'POST', body: JSON.stringify(payload) }),
  getHolidays: () => request('/holidays'),
  createHoliday: (payload) => request('/holidays', { method: 'POST', body: JSON.stringify(payload) }),
  deleteHoliday: (id) => request(`/holidays/${id}`, { method: 'DELETE' }),
  getAttendance: () => request('/attendance'),
  punchIn: (payload) => request('/attendance/punch-in', { method: 'POST', body: JSON.stringify(payload) }),
  punchOut: (payload) => request('/attendance/punch-out', { method: 'POST', body: JSON.stringify(payload) }),

  getMyLeaveBalance: (year) => request(`/leaves/balance${year ? `?year=${year}` : ''}`),
  getAllLeaveBalances: (year) => request(`/leaves/balances${year ? `?year=${year}` : ''}`),
  adminSetLeaveBalance: (userId, payload) =>
    request(`/admin/leaves/balances/${userId}`, { method: 'PUT', body: JSON.stringify(payload) }),
  getLeaveRequests: () => request('/leaves/requests'),
  submitLeaveRequest: (payload) =>
    request('/leaves/requests', { method: 'POST', body: JSON.stringify(payload) }),
  approveLeaveRequest: (id, remarks) =>
    request(`/leaves/requests/${id}/approve`, { method: 'POST', body: JSON.stringify({ remarks }) }),
  rejectLeaveRequest: (id, remarks) =>
    request(`/leaves/requests/${id}/reject`, { method: 'POST', body: JSON.stringify({ remarks }) }),
  cancelLeaveRequest: (id) => request(`/leaves/requests/${id}/cancel`, { method: 'POST' }),
  getPayroll: () => request('/payroll'),
  processPayroll: (payrollMonth) =>
    request('/payroll/process', { method: 'POST', body: JSON.stringify(payrollMonth ? { payrollMonth } : {}) }),

  downloadCoaPdf: (batchId) => downloadFile(`/reports/batches/${encodeURIComponent(batchId)}/coa.pdf`, `CoA-${batchId}.pdf`),
  downloadBmrPdf: (batchId) => downloadFile(`/reports/batches/${encodeURIComponent(batchId)}/bmr.pdf`, `BMR-${batchId}.pdf`),
  exportCsvReport: (reportType) => downloadFile(`/reports/export/${reportType}.csv`, `chemtrack-${reportType}.csv`),
  getAlerts: () => request('/alerts'),
  triggerAlerts: () => request('/alerts/evaluate', { method: 'POST' }),
  acknowledgeAlert: (id) => request(`/alerts/${id}/ack`, { method: 'POST' }),

  searchAuditLogs: (params = {}) => {
    const qs = new URLSearchParams();
    Object.entries(params).forEach(([k, v]) => {
      if (v !== undefined && v !== null && v !== '') qs.set(k, v);
    });
    return request(`/audit?${qs.toString()}`);
  },
  verifyAuditChain: () => request('/audit/verify'),
  exportAuditCsv: (params = {}) => {
    const qs = new URLSearchParams();
    Object.entries(params).forEach(([k, v]) => {
      if (v !== undefined && v !== null && v !== '') qs.set(k, v);
    });
    return downloadFile(`/audit/export?${qs.toString()}`, 'chem-track-audit-trail.csv');
  },
  getSettings: () => request('/settings'),
  updateSettings: (payload) => request('/settings', { method: 'PUT', body: JSON.stringify(payload) }),
};
