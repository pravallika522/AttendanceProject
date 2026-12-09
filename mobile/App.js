import { useState } from 'react';
import { StatusBar } from 'expo-status-bar';
import { SafeAreaProvider, SafeAreaView } from 'react-native-safe-area-context';
import Login from './Login';
import Clock from './Clock';

export default function App() {
  const [user, setUser] = useState(null);
  return (
    <SafeAreaProvider>
      <SafeAreaView style={{ flex: 1, backgroundColor: '#f3f5f8' }}>
        <StatusBar style="dark" />
        {user
          ? <Clock user={user} onSignOut={() => setUser(null)} />
          : <Login onSignedIn={setUser} />}
      </SafeAreaView>
    </SafeAreaProvider>
  );
}
