import { useEffect, useRef, useState } from 'react';
import { api } from './api';

const position = () => new Promise((resolve, reject) =>
  navigator.geolocation.getCurrentPosition(resolve,
    () => reject(new Error('Allow location access to clock in or out')),
    { enableHighAccuracy: true, timeout: 20000, maximumAge: 0 }));

export default function Clock() {
  const [status, setStatus] = useState(null);
  const [message, setMessage] = useState({});
  const [busy, setBusy] = useState(false);
  const video = useRef(null);

  const load = () => api('/me').then(setStatus).catch((e) => setMessage({ error: e.message }));

  useEffect(() => {
    load();
    let stream;
    let closed = false;
    navigator.mediaDevices?.getUserMedia({ video: { facingMode: 'user', width: 640 } })
      .then((s) => {
        if (closed) return s.getTracks().forEach((t) => t.stop());
        stream = s;
        video.current.srcObject = s;
      })
      .catch(() => setMessage({ error: 'Allow camera access to take your photo' }));
    return () => { closed = true; stream?.getTracks().forEach((t) => t.stop()); };
  }, []);

  async function punch(type) {
    setBusy(true);
    setMessage({ info: 'Getting your location…' });
    try {
      const v = video.current;
      if (!v.videoWidth) throw new Error('Camera is not ready');
      const { coords } = await position();
      const canvas = document.createElement('canvas');
      canvas.width = v.videoWidth;
      canvas.height = v.videoHeight;
      canvas.getContext('2d').drawImage(v, 0, 0);
      const photo = await new Promise((r) => canvas.toBlob(r, 'image/jpeg', 0.85));
      const form = new FormData();
      form.append('type', type);
      form.append('latitude', coords.latitude);
      form.append('longitude', coords.longitude);
      form.append('accuracy', coords.accuracy);
      form.append('photo', photo, 'photo.jpg');
      const saved = await api('/me/punches', { method: 'POST', form });
      setMessage({ info: `Clocked ${type.toLowerCase()} at ${saved.site}` });
      await load();
    } catch (e) {
      setMessage({ error: e.message });
    } finally {
      setBusy(false);
    }
  }

  const type = status?.clockedIn ? 'OUT' : 'IN';
  return (
    <>
      <section className="card">
        <video ref={video} autoPlay playsInline muted />
        <p className="muted">Your photo and location are recorded each time you clock in or out.</p>
        <button disabled={!status || busy} onClick={() => punch(type)}>
          {busy ? 'Please wait…' : `Clock ${type.toLowerCase()}`}
        </button>
        {message.error && <p className="error" role="alert">{message.error}</p>}
        {message.info && <p role="status">{message.info}</p>}
      </section>
      <section className="card">
        <h2>My history</h2>
        <table><tbody>
          {status?.history.map((p) => (
            <tr key={p.id}>
              <td>{p.type}</td><td>{new Date(p.at).toLocaleString()}</td><td>{p.site}</td>
            </tr>
          ))}
        </tbody></table>
        {status?.history.length === 0 && <p className="muted">No entries yet.</p>}
      </section>
    </>
  );
}
