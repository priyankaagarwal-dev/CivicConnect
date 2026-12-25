import axios from 'axios';

export const API_BASE = (import.meta.env.VITE_API_URL || '').replace(/\/$/, '');
const TOKEN_KEY = 'cc_token';

export const getToken = () => {
  try {
    return localStorage.getItem(TOKEN_KEY);
  } catch {
    return null;
  }
};

export const setToken = (token) => {
  try {
    if (token) localStorage.setItem(TOKEN_KEY, token);
    else localStorage.removeItem(TOKEN_KEY);
  } catch {
    // Private browsing or blocked storage shouldn't crash the app.
  }
};

export const mediaUrl = (path) => {
  if (!path) return '';
  if (/^https?:\/\//i.test(path)) return path;
  return `${API_BASE}${path}`;
};

let onUnauthorized = () => {};
export const setUnauthorizedHandler = (fn) => {
  onUnauthorized = fn;
};

export const apiClient = axios.create({
  baseURL: `${API_BASE}/api`,
});

apiClient.interceptors.request.use((config) => {
  const token = getToken();
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

apiClient.interceptors.response.use(
  (response) => response,
  (error) => {
    const status = error.response?.status ?? 0;
    const data = error.response?.data;
    const hadToken = Boolean(error.config?.headers?.Authorization);

    // Avoid triggering logout loops on failed login attempts that never sent a token.
    if (status === 401 && hadToken) {
      onUnauthorized();
    }

    const message =
      data?.message ||
      data?.error ||
      (status === 0
        ? 'Could not reach the server. Make sure the backend is running and try again.'
        : 'Something went wrong. Please try again.');

    const normalized = new Error(message);
    normalized.status = status;
    normalized.fieldErrors = data?.fieldErrors || null;
    return Promise.reject(normalized);
  }
);
