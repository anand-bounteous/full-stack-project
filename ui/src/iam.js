// Browser-side AWS SigV4 signer for an sts:GetCallerIdentity request.
// The server replays the signed request to STS to learn who the IAM user is (see IamRequestVerifier).
// Keep in sync with shared/insurance-common/.../security/IamRequestSigner.java and SigV4.java.

const STS_HOST = 'sts.amazonaws.com';
const STS_REGION = 'us-east-1';
const STS_BODY = 'Action=GetCallerIdentity&Version=2011-06-15';
const CONTENT_TYPE = 'application/x-www-form-urlencoded; charset=utf-8';
const encoder = new TextEncoder();

const toHex = (buffer) => [...new Uint8Array(buffer)].map((b) => b.toString(16).padStart(2, '0')).join('');

async function sha256Hex(text) {
  return toHex(await crypto.subtle.digest('SHA-256', encoder.encode(text)));
}

async function hmac(key, text) {
  const cryptoKey = await crypto.subtle.importKey('raw', key, { name: 'HMAC', hash: 'SHA-256' }, false, ['sign']);
  return new Uint8Array(await crypto.subtle.sign('HMAC', cryptoKey, encoder.encode(text)));
}

function base64Url(text) {
  return btoa(text).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
}

/** AMZ timestamp for a Date, e.g. 20260101T120000Z. */
export function amzDate(now = new Date()) {
  return now.toISOString().replace(/[:-]/g, '').replace(/\.\d{3}/, '');
}

/**
 * Returns the X-Iam-Auth header value for the given credentials.
 * creds: { accessKeyId, secretAccessKey, sessionToken? }
 */
export async function buildIamAuthHeader(creds, now = new Date()) {
  const date = amzDate(now);
  const dateStamp = date.slice(0, 8);

  const headers = { 'content-type': CONTENT_TYPE, host: STS_HOST, 'x-amz-date': date };
  if (creds.sessionToken) headers['x-amz-security-token'] = creds.sessionToken;

  const names = Object.keys(headers).sort();
  const canonicalHeaders = names.map((name) => `${name}:${headers[name]}\n`).join('');
  const signedHeaders = names.join(';');
  const canonicalRequest = ['POST', '/', '', canonicalHeaders, signedHeaders, await sha256Hex(STS_BODY)].join('\n');

  const scope = `${dateStamp}/${STS_REGION}/sts/aws4_request`;
  const stringToSign = ['AWS4-HMAC-SHA256', date, scope, await sha256Hex(canonicalRequest)].join('\n');

  let key = await hmac(encoder.encode(`AWS4${creds.secretAccessKey}`), dateStamp);
  key = await hmac(key, STS_REGION);
  key = await hmac(key, 'sts');
  key = await hmac(key, 'aws4_request');
  const signature = toHex(await hmac(key, stringToSign));

  const envelope = {
    authorization: `AWS4-HMAC-SHA256 Credential=${creds.accessKeyId}/${scope}, SignedHeaders=${signedHeaders}, Signature=${signature}`,
    'x-amz-date': date,
    'content-type': CONTENT_TYPE,
  };
  if (creds.sessionToken) envelope['x-amz-security-token'] = creds.sessionToken;
  return base64Url(JSON.stringify(envelope));
}
