import axios from 'axios';

const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL || 'http://localhost:8080/api',
});

api.interceptors.request.use((config) => {
  const token = sessionStorage.getItem('token');
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});

api.interceptors.response.use(
  (response) => response,
  (error) => {
    const isAuth = error.config?.url?.includes('/auth/');
    if (error.response?.status === 401 && !isAuth) {
      sessionStorage.clear();
      window.location.href = '/login';
    }
    return Promise.reject(error);
  }
);

export const errorMessage = (error) =>
  error.response?.data?.message || (error.response ? 'Something went wrong' : 'Cannot reach the server');

/** Photos and documents need the JWT, so fetch them as a blob instead of using a plain <img src>. */
export async function fetchBlobUrl(fileId) {
  const res = await api.get(`/files/${fileId}`, { responseType: 'blob' });
  return URL.createObjectURL(res.data);
}

export async function openFile(fileId) {
  const url = await fetchBlobUrl(fileId);
  window.open(url, '_blank', 'noopener');
}

export default api;
