import { StrictMode, useState } from 'react';
import { createRoot } from 'react-dom/client';
import { session } from './api';
import Login from './Login';
import Clock from './Clock';
import Admin from './Admin';
import './style.css';

function App() {
  const [user, setUser] = useState(session.get());
  const [tab, setTab] = useState('clock');
  if (!user) return <Login onSignedIn={(u) => { session.set(u); setUser(u); }} />;
  return (
    <main>
      <header>
        <strong>{user.name}</strong>
        <nav>
          {user.role === 'ADMIN' && <>
            <button className="link" onClick={() => setTab('clock')}>Clock</button>
            <button className="link" onClick={() => setTab('admin')}>Admin</button>
          </>}
          <button className="link" onClick={() => { session.clear(); setUser(null); }}>Sign out</button>
        </nav>
      </header>
      {tab === 'admin' ? <Admin /> : <Clock />}
    </main>
  );
}

createRoot(document.getElementById('root')).render(<StrictMode><App /></StrictMode>);
