import { Pressable, StyleSheet, Text } from 'react-native';

export function Button({ title, onPress, disabled }) {
  return (
    <Pressable accessibilityRole="button" onPress={onPress} disabled={disabled}
      style={[styles.button, disabled && { opacity: 0.5 }]}>
      <Text style={styles.buttonText}>{title}</Text>
    </Pressable>
  );
}

export const styles = StyleSheet.create({
  screen: { padding: 16, gap: 12 },
  title: { fontSize: 22, fontWeight: '600' },
  input: { backgroundColor: '#fff', borderColor: '#b9c1ce', borderWidth: 1, borderRadius: 8, padding: 12 },
  button: { backgroundColor: '#1f5fbf', borderRadius: 8, padding: 14, alignItems: 'center' },
  buttonText: { color: '#fff', fontWeight: '600' },
  camera: { height: 340, borderRadius: 10, overflow: 'hidden' },
  error: { color: '#b42318' },
  muted: { color: '#667085' },
});
