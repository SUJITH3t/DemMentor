import axios from 'axios';

export const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api/v1';

export const WS_URL =
  import.meta.env.VITE_WS_URL || 'http://localhost:8080/ws';

export const SALES_WEBSITE_URL =
  import.meta.env.VITE_SALES_WEBSITE_URL || 'http://localhost:5173';

export const api = axios.create({
  baseURL: API_BASE_URL,
  headers: { 'Content-Type': 'application/json' },
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('dm_access_token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

api.interceptors.response.use(
  (res) => res,
  async (error) => {
    const original = error.config;
    if (error.response?.status === 401 && !original?._retry) {
      const refreshToken = localStorage.getItem('dm_refresh_token');
      if (refreshToken) {
        original._retry = true;
        try {
          const res = await axios.post(`${API_BASE_URL}/auth/refresh`, { refreshToken });
          const { accessToken, refreshToken: nextRefresh } = res.data.data;
          localStorage.setItem('dm_access_token', accessToken);
          localStorage.setItem('dm_refresh_token', nextRefresh);
          original.headers.Authorization = `Bearer ${accessToken}`;
          return api(original);
        } catch {
          localStorage.removeItem('dm_access_token');
          localStorage.removeItem('dm_refresh_token');
        }
      }
    }
    return Promise.reject(error);
  }
);

export async function downloadAuthenticatedFile(url: string, filename: string) {
  const res = await api.get(url, { responseType: 'blob' });
  const blobUrl = URL.createObjectURL(res.data);
  const link = document.createElement('a');
  link.href = blobUrl;
  link.download = filename;
  document.body.appendChild(link);
  link.click();
  link.remove();
  setTimeout(() => URL.revokeObjectURL(blobUrl), 5000);
}

export async function fetchAuthenticatedBlobUrl(url: string): Promise<string> {
  const res = await api.get(url, { responseType: 'blob' });
  return URL.createObjectURL(res.data);
}
