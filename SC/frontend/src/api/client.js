import axios from 'axios';

const baseURL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api';

const apiClient = axios.create({
  baseURL,
  timeout: 15000,
  headers: {
    'Content-Type': 'application/json',
  },
});

apiClient.interceptors.request.use((config) => {
  const token = localStorage.getItem('sc_token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

apiClient.interceptors.response.use(
  (response) => response,
  (error) => {
    if (!error.response) {
      error.friendlyMessage =
        'Unable to reach the Smart Canteen server. Please verify the backend is running or try again shortly.';
    } else {
      const serverMsg = error.response.data?.message;
      error.friendlyMessage = serverMsg || `Request failed (${error.response.status})`;
      if (error.response.status === 401 && !error.config?.url?.includes('/auth/login')) {
        localStorage.removeItem('sc_token');
        localStorage.removeItem('sc_user');
      }
    }
    return Promise.reject(error);
  }
);

export function getErrorMessage(err) {
  return (
    err?.friendlyMessage ||
    err?.response?.data?.message ||
    'Something went wrong. Please try again.'
  );
}

export default apiClient;
