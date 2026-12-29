import { API_BASE, getAccessToken, logout } from './auth.js';

/** Thin fetch wrapper: adds the bearer token and turns error bodies into Errors. */
export async function api(path, { method = 'GET', body } = {}) {
  const headers = { Authorization: `Bearer ${getAccessToken()}` };
  if (body !== undefined) headers['Content-Type'] = 'application/json';

  const res = await fetch(`${API_BASE}${path}`, {
    method,
    headers,
    body: body !== undefined ? JSON.stringify(body) : undefined,
  });

  if (res.status === 401) {
    logout();
    window.location.assign('/');
    throw new Error('Your session has expired. Please sign in again.');
  }
  if (!res.ok) {
    const error = await res.json().catch(() => ({}));
    throw new Error(error.message || `Request failed (${res.status})`);
  }
  return res.status === 204 ? null : res.json();
}

export const formatMoney = (value) =>
  new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR' }).format(value);
