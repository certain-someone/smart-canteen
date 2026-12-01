import apiClient from './client';

export const menuApi = {
  listActive: () => apiClient.get('/menu').then((r) => r.data),
  getById: (id) => apiClient.get(`/menu/${id}`).then((r) => r.data),
  listAllAdmin: () => apiClient.get('/admin/menu').then((r) => r.data),
  create: (payload) => apiClient.post('/admin/menu', payload).then((r) => r.data),
  update: (id, payload) => apiClient.put(`/admin/menu/${id}`, payload).then((r) => r.data),
  setAvailability: (id, available) =>
    apiClient.patch(`/admin/menu/${id}/availability`, { available }).then((r) => r.data),
  setCompulsoryPayment: (id, compulsoryPayment) =>
    apiClient
      .patch(`/admin/menu/${id}/compulsory-payment`, { compulsoryPayment })
      .then((r) => r.data),
  deactivate: (id) => apiClient.delete(`/admin/menu/${id}`).then((r) => r.data),
  reactivate: (id) => apiClient.patch(`/admin/menu/${id}/reactivate`).then((r) => r.data),
};
