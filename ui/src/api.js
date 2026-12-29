import { API_BASE } from './config.js';
import { buildIamAuthHeader } from './iam.js';
import { getCredentials, signOut } from './session.js';

/** Calls the API with explicit credentials (used at sign-in). */
export async function apiWithCredentials(creds, path, { method = 'GET', body } = {}) {
  const headers = { 'X-Iam-Auth': await buildIamAuthHeader(creds) };
  if (body !== undefined) headers['Content-Type'] = 'application/json';

  const res = await fetch(`${API_BASE}${path}`, {
    method,
    headers,
    body: body !== undefined ? JSON.stringify(body) : undefined,
  });
  if (!res.ok) {
    const error = await res.json().catch(() => ({}));
    const reason = res.status === 401 ? 'IAM signature rejected' : res.status === 403 ? 'Access denied for this IAM user' : '';
    throw Object.assign(new Error(error.message || reason || `Request failed (${res.status})`), { status: res.status });
  }
  return res.status === 204 ? null : res.json();
}

/** Calls the API as the signed-in IAM user. */
export async function api(path, options) {
  const creds = getCredentials();
  if (!creds) {
    throw new Error('Please sign in.');
  }
  try {
    return await apiWithCredentials(creds, path, options);
  } catch (err) {
    if (err.status === 401) {
      signOut();
      window.location.assign('/');
    }
    throw err;
  }
}

export const formatMoney = (value) =>
  new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR' }).format(value);
