import { useState } from 'react';
import { Linking, ScrollView, Text, TextInput } from 'react-native';
import { api } from './api';
import { Button, styles } from './ui';

export default function Login({ onSignedIn }) {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [code, setCode] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [setup, setSetup] = useState(null);
  const [error, setError] = useState('');

  async function submit() {
    setError('');
    try {
      const result = setup
        ? await api('/auth/enroll', { method: 'POST', json: { enrollmentToken: setup.enrollmentToken, code, newPassword } })
        : await api('/auth/login', { method: 'POST', json: { email, password, code } });
      if (result.token) return onSignedIn(result);
      setCode('');
      setSetup(result);
    } catch (e) {
      setError(e.message);
    }
  }

  const input = (placeholder, value, onChangeText, props) => (
    <TextInput style={styles.input} placeholder={placeholder} value={value} onChangeText={onChangeText}
      autoCapitalize="none" autoCorrect={false} {...props} />
  );

  return (
    <ScrollView contentContainerStyle={styles.screen} keyboardShouldPersistTaps="handled">
      <Text style={styles.title}>{setup ? 'Set up your authenticator' : 'Sign in'}</Text>
      {setup ? <>
        <Text>Add this key to Microsoft or Google Authenticator, then enter the code it shows.</Text>
        <Text selectable style={styles.title}>{setup.secret}</Text>
        <Button title="Open authenticator app" onPress={() =>
          Linking.openURL(setup.otpauthUri).catch(() => setError('Add the key manually in your authenticator'))} />
        {input('6-digit code', code, setCode, { keyboardType: 'number-pad' })}
        {input('New password (10+ characters)', newPassword, setNewPassword, { secureTextEntry: true })}
      </> : <>
        {input('Work email', email, setEmail, { keyboardType: 'email-address' })}
        {input('Password', password, setPassword, { secureTextEntry: true })}
        {input('Authenticator code (empty the first time)', code, setCode, { keyboardType: 'number-pad' })}
      </>}
      {!!error && <Text style={styles.error}>{error}</Text>}
      <Button title={setup ? 'Finish setup' : 'Sign in'} onPress={submit} />
    </ScrollView>
  );
}
