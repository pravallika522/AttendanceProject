import { fetch } from 'expo/fetch';

// Your computer's address on the Wi-Fi for testing; your HTTPS domain in production.
const BASE = process.env.EXPO_PUBLIC_API_URL ?? 'http://localhost:8080';

export async function api(path, { method = 'GET', token, json, form } = {}) {
  const headers = {};
  if (token) headers.Authorization = `Bearer ${token}`;
  if (json) headers['Content-Type'] = 'application/json';
  const res = await fetch(`${BASE}/api${path}`, {
    method,
    headers,
    body: form ?? (json ? JSON.stringify(json) : undefined),
  });
  if (!res.ok) {
    const body = await res.json().catch(() => ({}));
    const error = new Error(body.message || `Request failed (${res.status})`);
    error.status = res.status;
    throw error;
  }
  return res.json();
}
