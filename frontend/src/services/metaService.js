import { apiClient } from './apiClient.js';

export const metaService = {
  getMeta: async () => {
    const { data } = await apiClient.get('/meta');
    return data;
  },
  listDepartments: async () => {
    const { data } = await apiClient.get('/departments');
    return data;
  },
};
