export const session = {
  get: () => JSON.parse(sessionStorage.getItem('session') || 'null'),
  set: (s) => sessionStorage.setItem('session', JSON.stringify(s)),
  clear: () => sessionStorage.removeItem('session'),
};

export async function api(path, { method = 'GET', json, form, blob } = {}) {
  const headers = {};
  const token = session.get()?.token;
  if (token && !path.startsWith('/auth/')) headers.Authorization = `Bearer ${token}`;
  if (json !== undefined) headers['Content-Type'] = 'application/json';
  const res = await fetch(https:
    \\attendanceproject-c6mf.onrender.com/api${path},{
    method,
    headers,
    body: form ?? (json !== undefined ? JSON.stringify(json) : undefined),
  });
  if (res.status === 401 && token && !path.startsWith('/auth/')) {
    session.clear();
    location.reload();
  }
  if (!res.ok) {
    const body = await res.json().catch(() => ({}));
    throw new Error(body.message || `Request failed (${res.status})`);
  }
  return blob ? res.blob() : res.json();
}
