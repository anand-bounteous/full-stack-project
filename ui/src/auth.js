// OAuth 2.0 Authorization Code flow with PKCE against the claim-service authorization server.
// Tokens are kept in sessionStorage (per tab). The UI is a public client: no client secret.

// Empty string means same-origin (used when CloudFront routes /api and /oauth2 to the ALB).
export const AUTH_BASE = import.meta.env.VITE_AUTH_BASE ?? 'http://localhost:8080';
export const API_BASE = import.meta.env.VITE_API_BASE ?? 'http://localhost:8080';

const CLIENT_ID = 'claims-ui';
const SCOPES = 'claims.read claims.write';
const TOKEN_KEY = 'claims.access_token';
const VERIFIER_KEY = 'claims.pkce_verifier';
const STATE_KEY = 'claims.oauth_state';

const redirectUri = () => `${window.location.origin}/callback`;

function base64UrlEncode(buffer) {
  let binary = '';
  new Uint8Array(buffer).forEach((b) => { binary += String.fromCharCode(b); });
  return btoa(binary).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
}

function randomString(byteLength) {
  const bytes = new Uint8Array(byteLength);
  crypto.getRandomValues(bytes);
  return base64UrlEncode(bytes);
}

async function sha256Challenge(verifier) {
  const digest = await crypto.subtle.digest('SHA-256', new TextEncoder().encode(verifier));
  return base64UrlEncode(digest);
}

export async function startLogin() {
  const verifier = randomString(48);
  const state = randomString(16);
  sessionStorage.setItem(VERIFIER_KEY, verifier);
  sessionStorage.setItem(STATE_KEY, state);

  const params = new URLSearchParams({
    response_type: 'code',
    client_id: CLIENT_ID,
    redirect_uri: redirectUri(),
    scope: SCOPES,
    state,
    code_challenge: await sha256Challenge(verifier),
    code_challenge_method: 'S256',
  });
  window.location.assign(`${AUTH_BASE}/oauth2/authorize?${params.toString()}`);
}

export async function completeLogin(search) {
  const params = new URLSearchParams(search);
  if (params.get('error')) {
    throw new Error(`Authorization failed: ${params.get('error')}`);
  }
  if (params.get('state') !== sessionStorage.getItem(STATE_KEY)) {
    throw new Error('OAuth state mismatch');
  }

  const body = new URLSearchParams({
    grant_type: 'authorization_code',
    code: params.get('code'),
    redirect_uri: redirectUri(),
    client_id: CLIENT_ID,
    code_verifier: sessionStorage.getItem(VERIFIER_KEY),
  });
  const res = await fetch(`${AUTH_BASE}/oauth2/token`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    body,
  });
  if (!res.ok) {
    throw new Error(`Token exchange failed (${res.status})`);
  }
  const token = await res.json();
  sessionStorage.setItem(TOKEN_KEY, token.access_token);
  sessionStorage.removeItem(VERIFIER_KEY);
  sessionStorage.removeItem(STATE_KEY);
}

export function getAccessToken() {
  return sessionStorage.getItem(TOKEN_KEY);
}

export function logout() {
  sessionStorage.removeItem(TOKEN_KEY);
}

function decodeJwtPayload(token) {
  const base64 = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
  return JSON.parse(atob(base64));
}

/** Returns { username, roles } from the access token, or null when signed out or expired. */
export function currentUser() {
  const token = getAccessToken();
  if (!token) return null;
  const payload = decodeJwtPayload(token);
  if (payload.exp * 1000 < Date.now()) {
    logout();
    return null;
  }
  return { username: payload.sub, roles: payload.roles || [] };
}
