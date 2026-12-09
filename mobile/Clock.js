import { useCallback, useEffect, useRef, useState } from 'react';
import { ScrollView, Text } from 'react-native';
import { CameraView, useCameraPermissions } from 'expo-camera';
import * as Location from 'expo-location';
import { File } from 'expo-file-system';
import { api } from './api';
import { Button, styles } from './ui';

export default function Clock({ user, onSignOut }) {
  const [permission, requestPermission] = useCameraPermissions();
  const [status, setStatus] = useState(null);
  const [message, setMessage] = useState('');
  const [busy, setBusy] = useState(false);
  const camera = useRef(null);

  const load = useCallback(async () => {
    try {
      setStatus(await api('/me', { token: user.token }));
    } catch (e) {
      if (e.status === 401) return onSignOut();
      setMessage(e.message);
    }
  }, [user.token]);

  useEffect(() => { load(); }, [load]);

  async function punch(type) {
    setBusy(true);
    setMessage('Getting your location…');
    try {
      const location = await Location.requestForegroundPermissionsAsync();
      if (!location.granted) throw new Error('Allow location access to clock in or out');
      const { coords, mocked } = await Location.getCurrentPositionAsync({ accuracy: Location.Accuracy.Highest });
      if (!camera.current) throw new Error('Camera is not ready');
      const shot = await camera.current.takePictureAsync({ quality: 0.6 });
      const form = new FormData();
      form.append('type', type);
      form.append('latitude', String(coords.latitude));
      form.append('longitude', String(coords.longitude));
      form.append('accuracy', String(coords.accuracy));
      form.append('mocked', String(!!mocked));
      form.append('photo', new File(shot.uri));
      const saved = await api('/me/punches', { method: 'POST', token: user.token, form });
      setMessage(`Clocked ${type.toLowerCase()} at ${saved.site}`);
      await load();
    } catch (e) {
      if (e.status === 401) return onSignOut();
      setMessage(e.message);
    } finally {
      setBusy(false);
    }
  }

  const type = status?.clockedIn ? 'OUT' : 'IN';
  return (
    <ScrollView contentContainerStyle={styles.screen}>
      <Text style={styles.title}>{user.name}</Text>
      {permission?.granted
        ? <CameraView ref={camera} style={styles.camera} facing="front" />
        : <Button title="Allow camera" onPress={requestPermission} />}
      <Text style={styles.muted}>Your photo and location are recorded each time you clock in or out.</Text>
      <Button title={busy ? 'Please wait…' : `Clock ${type.toLowerCase()}`}
        disabled={busy || !status || !permission?.granted} onPress={() => punch(type)} />
      {!!message && <Text>{message}</Text>}
      {status?.history.slice(0, 14).map((p) => (
        <Text key={p.id}>{p.type}  {new Date(p.at).toLocaleString()}  {p.site}</Text>
      ))}
      <Button title="Sign out" onPress={onSignOut} />
    </ScrollView>
  );
}
