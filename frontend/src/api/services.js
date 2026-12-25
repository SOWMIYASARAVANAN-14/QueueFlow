import { apiClient } from './client';

export const authApi = {
  register: (payload) => apiClient.post('/auth/register', payload).then((r) => r.data),
  login: (payload) => apiClient.post('/auth/login', payload).then((r) => r.data),
  logout: () => apiClient.post('/auth/logout').then((r) => r.data),
  me: () => apiClient.get('/auth/me').then((r) => r.data),
  updateProfile: (payload) => apiClient.put('/auth/me', payload).then((r) => r.data),
  changePassword: (payload) => apiClient.post('/auth/change-password', payload).then((r) => r.data),
};

export const serviceApi = {
  list: (includeInactive = false) =>
    apiClient.get('/services', { params: { includeInactive } }).then((r) => r.data),
  get: (id) => apiClient.get(`/services/${id}`).then((r) => r.data),
  slots: (id, date) =>
    apiClient.get(`/services/${id}/slots`, { params: { date } }).then((r) => r.data),
  create: (payload) => apiClient.post('/services', payload).then((r) => r.data),
  update: (id, payload) => apiClient.put(`/services/${id}`, payload).then((r) => r.data),
  toggleActive: (id, active) =>
    apiClient.patch(`/services/${id}/active`, { active }).then((r) => r.data),
  deactivate: (id) => apiClient.delete(`/services/${id}`).then((r) => r.data),
  getAvailability: (id) => apiClient.get(`/services/${id}/availability`).then((r) => r.data),
  addAvailability: (id, payload) =>
    apiClient.post(`/services/${id}/availability`, payload).then((r) => r.data),
  deleteAvailability: (availabilityId) => apiClient.delete(`/availability/${availabilityId}`),
};

export const appointmentApi = {
  create: (payload) => apiClient.post('/appointments', payload).then((r) => r.data),
  listByDate: (date) => apiClient.get('/appointments', { params: { date } }).then((r) => r.data),
  search: (params) => apiClient.get('/appointments/search', { params }).then((r) => r.data),
  mine: (params) => apiClient.get('/appointments/mine', { params }).then((r) => r.data),
  get: (id) => apiClient.get(`/appointments/${id}`).then((r) => r.data),
  updateStatus: (id, status, reason) =>
    apiClient.patch(`/appointments/${id}/status`, { status, reason }).then((r) => r.data),
  cancel: (id, reason) =>
    apiClient.post(`/appointments/${id}/cancel`, { reason }).then((r) => r.data),
  reschedule: (id, payload) =>
    apiClient.put(`/appointments/${id}/reschedule`, payload).then((r) => r.data),
};

export const queueApi = {
  board: (date, serviceId) =>
    apiClient.get('/queue/board', { params: { date, serviceId: serviceId || undefined } }).then((r) => r.data),
  entry: (appointmentId) => apiClient.get(`/queue/appointments/${appointmentId}`).then((r) => r.data),
  start: (appointmentId) => apiClient.post(`/queue/appointments/${appointmentId}/start`).then((r) => r.data),
  complete: (appointmentId) => apiClient.post(`/queue/appointments/${appointmentId}/complete`).then((r) => r.data),
  skip: (appointmentId, reason) =>
    apiClient.post(`/queue/appointments/${appointmentId}/skip`, { reason }).then((r) => r.data),
  recall: (appointmentId) => apiClient.post(`/queue/appointments/${appointmentId}/recall`).then((r) => r.data),
  cancel: (appointmentId, reason) =>
    apiClient.post(`/queue/appointments/${appointmentId}/cancel`, { reason }).then((r) => r.data),
};

export const analyticsApi = {
  dashboard: (date) => apiClient.get('/dashboard', { params: { date } }).then((r) => r.data),
  report: (date) => apiClient.get('/analytics/report', { params: { date } }).then((r) => r.data),
};

export const userApi = {
  list: (params) => apiClient.get('/users', { params }).then((r) => r.data),
  get: (id) => apiClient.get(`/users/${id}`).then((r) => r.data),
  create: (payload) => apiClient.post('/users', payload).then((r) => r.data),
  updateRole: (id, role) => apiClient.patch(`/users/${id}/role`, { role }).then((r) => r.data),
  updateStatus: (id, active) => apiClient.patch(`/users/${id}/status`, { active }).then((r) => r.data),
  listStaff: () => apiClient.get('/staff').then((r) => r.data),
  listCustomers: () => apiClient.get('/customers').then((r) => r.data),
};

export const notificationApi = {
  list: (params) => apiClient.get('/notifications', { params }).then((r) => r.data),
  unreadCount: () => apiClient.get('/notifications/unread-count').then((r) => r.data),
  markRead: (id) => apiClient.patch(`/notifications/${id}/read`).then((r) => r.data),
  markAllRead: () => apiClient.post('/notifications/read-all').then((r) => r.data),
};
