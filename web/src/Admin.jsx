import { useEffect, useState } from 'react';
import { api } from './api';

const today = () => new Date().toLocaleDateString('en-CA');

export default function Admin() {
  const [sites, setSites] = useState([]);
  const [employees, setEmployees] = useState([]);
  const [punches, setPunches] = useState([]);
  const [range, setRange] = useState({ from: today(), to: today() });
  const [error, setError] = useState('');
  const [photo, setPhoto] = useState(null);

  const run = async (work) => {
    setError('');
    try { await work(); } catch (e) { setError(e.message); }
  };
  const load = () => run(async () => {
    setSites(await api('/admin/sites'));
    setEmployees(await api('/admin/employees'));
    setPunches(await api(`/admin/punches?from=${range.from}&to=${range.to}`));
  });
  useEffect(() => { load(); }, [range]);

  const submit = (path, toBody) => (e) => {
    e.preventDefault();
    const formEl = e.target;
    run(async () => {
      await api(path, { method: 'POST', json: toBody(new FormData(formEl)) });
      formEl.reset();
      await load();
    });
  };

  const useMyLocation = (e) => {
    const f = e.target.form;
    navigator.geolocation.getCurrentPosition(({ coords }) => {
      f.latitude.value = coords.latitude;
      f.longitude.value = coords.longitude;
    }, () => setError('Location not available'), { enableHighAccuracy: true });
  };

  const showPhoto = (id) => run(async () => {
    setPhoto(URL.createObjectURL(await api(`/admin/punches/${id}/photo`, { blob: true })));
  });

  const download = () => run(async () => {
    const blob = await api(`/admin/punches.csv?from=${range.from}&to=${range.to}`, { blob: true });
    const a = document.createElement('a');
    a.href = URL.createObjectURL(blob);
    a.download = 'attendance.csv';
    a.click();
    URL.revokeObjectURL(a.href);
  });

  const reset = (id) => {
    const temporaryPassword = window.prompt('New temporary password (10+ characters)');
    if (!temporaryPassword) return;
    run(async () => {
      await api(`/admin/employees/${id}/reset`, { method: 'POST', json: { temporaryPassword } });
      await load();
    });
  };

  const toggle = (e) => run(async () => {
    await api(`/admin/employees/${e.id}/active?value=${!e.active}`, { method: 'POST' });
    await load();
  });

  return (
    <>
      {error && <p className="error" role="alert">{error}</p>}

      <section className="card">
        <h2>Attendance</h2>
        <label>From<input type="date" value={range.from} onChange={(e) => setRange({ ...range, from: e.target.value })} /></label>
        <label>To<input type="date" value={range.to} onChange={(e) => setRange({ ...range, to: e.target.value })} /></label>
        <button type="button" onClick={download}>Download CSV</button>
        {photo && <p><img src={photo} alt="Clock-in photo" width="240" />
          <button className="link" onClick={() => { URL.revokeObjectURL(photo); setPhoto(null); }}>Close photo</button></p>}
        <table><tbody>
          {punches.map((p) => (
            <tr key={p.id}>
              <td>{p.employee}</td><td>{p.type}</td><td>{new Date(p.at).toLocaleString()}</td>
              <td>{p.site} ({p.distanceMeters} m)</td>
              <td>{p.hasPhoto && <button className="link" onClick={() => showPhoto(p.id)}>Photo</button>}</td>
            </tr>
          ))}
        </tbody></table>
      </section>

      <section className="card">
        <h2>Sites</h2>
        <ul>{sites.map((s) => <li key={s.id}>{s.name}: {s.radiusMeters} m, {s.timeZone}</li>)}</ul>
        <form onSubmit={submit('/admin/sites', (f) => ({
          name: f.get('name'), latitude: Number(f.get('latitude')), longitude: Number(f.get('longitude')),
          radiusMeters: Number(f.get('radius')), timeZone: f.get('timeZone'),
        }))}>
          <input name="name" placeholder="Site name" required />
          <input name="latitude" type="number" step="any" placeholder="Latitude" required />
          <input name="longitude" type="number" step="any" placeholder="Longitude" required />
          <button type="button" className="link" onClick={useMyLocation}>Use my current location</button>
          <input name="radius" type="number" min="20" max="5000" defaultValue="150" aria-label="Radius in metres" required />
          <input name="timeZone" defaultValue={Intl.DateTimeFormat().resolvedOptions().timeZone} aria-label="Time zone" required />
          <button>Add site</button>
        </form>
      </section>

      <section className="card">
        <h2>Employees</h2>
        <table><tbody>
          {employees.map((e) => (
            <tr key={e.id}>
              <td>{e.name}<br /><span className="muted">{e.email}</span></td>
              <td>{!e.active ? 'Disabled' : e.authenticatorSetUp ? 'Active' : 'Setup pending'}</td>
              <td>
                <button className="link" onClick={() => reset(e.id)}>Reset login</button>
                <button className="link" onClick={() => toggle(e)}>{e.active ? 'Disable' : 'Enable'}</button>
              </td>
            </tr>
          ))}
        </tbody></table>
        <form onSubmit={submit('/admin/employees', (f) => ({
          name: f.get('name'), email: f.get('email'), temporaryPassword: f.get('password'),
          siteIds: f.getAll('site').map(Number),
        }))}>
          <input name="name" placeholder="Full name" required />
          <input name="email" type="email" placeholder="Work email" required />
          <input name="password" type="password" placeholder="Temporary password" minLength="10" required />
          <fieldset>
            <legend>Allowed sites</legend>
            {sites.map((s) => <label key={s.id} className="check"><input type="checkbox" name="site" value={s.id} />{s.name}</label>)}
          </fieldset>
          <button>Add employee</button>
        </form>
      </section>
    </>
  );
}
