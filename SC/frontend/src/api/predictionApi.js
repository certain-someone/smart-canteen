import apiClient from './client';

export const predictionApi = {
  getDaily: (date) =>
    apiClient.get('/predictions/daily', { params: date ? { date } : {} }).then((r) => r.data),
  getWeekly: (weekStart) =>
    apiClient
      .get('/predictions/weekly', { params: weekStart ? { weekStart } : {} })
      .then((r) => r.data),
  evaluate: () => apiClient.get('/predictions/evaluate').then((r) => r.data),
  recentRuns: () => apiClient.get('/predictions/runs').then((r) => r.data),
};
