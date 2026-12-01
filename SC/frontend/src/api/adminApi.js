import apiClient from './client';

export const adminApi = {
  getAllOrders: () => apiClient.get('/admin/orders').then((r) => r.data),
  getReports: (from, to) =>
    apiClient
      .get('/admin/reports', { params: { ...(from ? { from } : {}), ...(to ? { to } : {}) } })
      .then((r) => r.data),
  listUsers: () => apiClient.get('/admin/users').then((r) => r.data),
  createUser: (payload) => apiClient.post('/admin/users', payload).then((r) => r.data),
  updateUserRole: (id, role) =>
    apiClient.patch(`/admin/users/${id}/role`, { role }).then((r) => r.data),
  updateUserActive: (id, active) =>
    apiClient.patch(`/admin/users/${id}/active`, { active }).then((r) => r.data),
  deleteUser: (id) => apiClient.delete(`/admin/users/${id}`),
};
