import { useState } from 'react';
import QRCode from 'qrcode';
import { api } from './api';

export default function Login({ onSignedIn }) {
  const [form, setForm] = useState({ email: '', password: '', code: '', newPassword: '' });
  const [setup, setSetup] = useState(null);
  const [error, setError] = useState('');
  const field = (name, label, props = {}) => (
    <label>{label}
      <input value={form[name]} onChange={(e) => setForm({ ...form, [name]: e.target.value })} {...props} />
    </label>
  );

  async function submit(e) {
    e.preventDefault();
    setError('');
    try {
      if (setup) {
        onSignedIn(await api('/auth/enroll', {
          method: 'POST',
          json: { enrollmentToken: setup.enrollmentToken, code: form.code, newPassword: form.newPassword },
        }));
        return;
      }
      const result = await api('/auth/login', {
        method: 'POST', json: { email: form.email, password: form.password, code: form.code },
      });
      if (result.token) return onSignedIn(result);
      setForm({ ...form, code: '' });
      setSetup({ ...result, qr: await QRCode.toDataURL(result.otpauthUri) });
    } catch (err) {
      setError(err.message);
    }
  }

  return (
    <main>
      <h1>{setup ? 'Set up your authenticator' : 'Sign in'}</h1>
      <form onSubmit={submit} className="card">
        {setup ? <>
          <p>Scan this in Microsoft or Google Authenticator, then enter the code it shows.</p>
          <img src={setup.qr} alt="Authenticator QR code" />
          <p className="muted">Or type this key: <code>{setup.secret}</code></p>
          {field('code', '6-digit code', { inputMode: 'numeric', required: true })}
          {field('newPassword', 'New password (10+ characters)', { type: 'password', required: true, minLength: 10 })}
        </> : <>
          {field('email', 'Work email', { type: 'email', required: true })}
          {field('password', 'Password', { type: 'password', required: true })}
          {field('code', 'Authenticator code (leave empty the first time)', { inputMode: 'numeric' })}
        </>}
        {error && <p className="error" role="alert">{error}</p>}
        <button>{setup ? 'Finish setup' : 'Sign in'}</button>
      </form>
    </main>
  );
}
