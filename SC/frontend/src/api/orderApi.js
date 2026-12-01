import apiClient from './client';

export const orderApi = {
  placeOrder: ({ items, paymentMethod, upiTransactionId, upiVpa }, idempotencyKey) =>
    apiClient
      .post(
        '/orders',
        {
          items,
          paymentMethod,
          ...(upiTransactionId ? { upiTransactionId } : {}),
          ...(upiVpa ? { upiVpa } : {}),
        },
        { headers: { 'Idempotency-Key': idempotencyKey } }
      )
      .then((r) => r.data),
  getMyOrders: () => apiClient.get('/orders/my').then((r) => r.data),
  getOrder: (id) => apiClient.get(`/orders/${id}`).then((r) => r.data),
  cancelOrder: (id) => apiClient.post(`/orders/${id}/cancel`).then((r) => r.data),

  getStaffOrders: (includeCompleted = false) =>
    apiClient
      .get('/staff/orders', { params: { includeCompleted } })
      .then((r) => r.data),
  updateStatus: (id, status) =>
    apiClient.patch(`/staff/orders/${id}/status`, { status }).then((r) => r.data),
  recordPayment: (id) => apiClient.post(`/staff/orders/${id}/payment`).then((r) => r.data),
  confirmCollection: (id) =>
    apiClient.post(`/staff/orders/${id}/collection`).then((r) => r.data),
};
