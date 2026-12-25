import { apiClient } from './apiClient.js';

export const authService = {
  register: async (payload) => {
    const { data } = await apiClient.post('/auth/register', payload);
    return data;
  },
  login: async (payload) => {
    const { data } = await apiClient.post('/auth/login', payload);
    return data;
  },
  me: async () => {
    const { data } = await apiClient.get('/auth/me');
    return data;
  },
};
