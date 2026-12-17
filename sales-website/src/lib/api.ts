import axios from 'axios';
import { AuthResponse } from '../types';

export const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api/v1';

export const DOCTOR_DASHBOARD_URL =
  import.meta.env.VITE_DOCTOR_DASHBOARD_URL || 'http://localhost:5174';

export const api = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('dm_sales_access_token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

export function saveAuthSession(auth: AuthResponse) {
  localStorage.setItem('dm_sales_access_token', auth.accessToken);
  localStorage.setItem('dm_sales_refresh_token', auth.refreshToken);
  localStorage.setItem('dm_sales_user', JSON.stringify(auth.user));
}

export function clearAuthSession() {
  localStorage.removeItem('dm_sales_access_token');
  localStorage.removeItem('dm_sales_refresh_token');
  localStorage.removeItem('dm_sales_user');
}

export function getSavedAuth(): { accessToken: string; refreshToken: string; user: AuthResponse['user'] } | null {
  const accessToken = localStorage.getItem('dm_sales_access_token');
  const refreshToken = localStorage.getItem('dm_sales_refresh_token') || '';
  const userRaw = localStorage.getItem('dm_sales_user');
  if (!accessToken || !userRaw) return null;
  try {
    return { accessToken, refreshToken, user: JSON.parse(userRaw) };
  } catch {
    return null;
  }
}

export function redirectToDashboard(accessToken: string, refreshToken: string) {
  const hash = new URLSearchParams({
    accessToken,
    refreshToken,
  }).toString();
  window.location.href = `${DOCTOR_DASHBOARD_URL}/auth-handoff#${hash}`;
}

