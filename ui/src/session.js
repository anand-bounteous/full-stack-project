// Sign-in with an AWS IAM user's access key. Credentials stay in sessionStorage for this tab only.
// Demo/sample use: a browser holding long-term keys is not production practice (see docs/security.md).
import { apiWithCredentials } from './api.js';

const CREDENTIALS_KEY = 'claims.iam_credentials';
const USER_KEY = 'claims.user';

export async function signIn({ accessKeyId, secretAccessKey, sessionToken }) {
  const creds = {
    accessKeyId: accessKeyId.trim(),
    secretAccessKey: secretAccessKey.trim(),
    sessionToken: sessionToken ? sessionToken.trim() : undefined,
  };
  // /api/me succeeds only for IAM principals the service knows about.
  const me = await apiWithCredentials(creds, '/api/me');
  sessionStorage.setItem(CREDENTIALS_KEY, JSON.stringify(creds));
  sessionStorage.setItem(USER_KEY, JSON.stringify(me));
  return me;
}

export function signOut() {
  sessionStorage.removeItem(CREDENTIALS_KEY);
  sessionStorage.removeItem(USER_KEY);
}

export function getCredentials() {
  const raw = sessionStorage.getItem(CREDENTIALS_KEY);
  return raw ? JSON.parse(raw) : null;
}

/** { username, roles } for the signed-in IAM user, or null. */
export function currentUser() {
  const raw = sessionStorage.getItem(USER_KEY);
  return raw && getCredentials() ? JSON.parse(raw) : null;
}
