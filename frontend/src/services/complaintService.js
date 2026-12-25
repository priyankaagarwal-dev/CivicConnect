import { apiClient } from './apiClient.js';

export const complaintService = {
  create: async (formData) => {
    const { data } = await apiClient.post('/complaints', formData);
    return data;
  },
  listMine: async ({ page = 0, size = 20 } = {}) => {
    const { data } = await apiClient.get('/complaints/mine', { params: { page, size } });
    return data;
  },
  myStats: async () => {
    const { data } = await apiClient.get('/complaints/mine/stats');
    return data;
  },
  listAll: async (params = {}) => {
    const clean = Object.fromEntries(
      Object.entries(params).filter(([, value]) => value !== '' && value !== null && value !== undefined)
    );
    const { data } = await apiClient.get('/complaints', { params: clean });
    return data;
  },
  stats: async () => {
    const { data } = await apiClient.get('/complaints/stats');
    return data;
  },
  getById: async (id) => {
    const { data } = await apiClient.get(`/complaints/${id}`);
    return data;
  },
  updateStatus: async (id, payload) => {
    const { data } = await apiClient.patch(`/complaints/${id}/status`, payload);
    return data;
  },
  assignDepartment: async (id, payload) => {
    const { data } = await apiClient.patch(`/complaints/${id}/department`, payload);
    return data;
  },
};
