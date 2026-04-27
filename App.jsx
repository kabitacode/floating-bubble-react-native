// example/App.js
import React, { useEffect, useState } from 'react';
import {
  StyleSheet,
  Text,
  TouchableOpacity,
  View,
  Alert,
  Platform,
  NativeModules,
} from 'react-native';
import {
  requestPermission,
  hasPermission,
  initialize,
  showBubble,
  hideBubble,
  onBubblePress,
  onBubbleRemove,
  onBubbleMove,
} from './src/FloatingBubble';

import {SafeAreaView} from 'react-native-safe-area-context';



export default function App() {
  const [permitted, setPermitted] = useState(false);
  const [initialized, setInitialized] = useState(false);
  const [showing, setShowing] = useState(false);
  const [lastEvent, setLastEvent] = useState('—');


  const { RNFloatingBubble } = NativeModules;
  console.log('modules:', RNFloatingBubble);
  

  // ── Check permission on mount ─────────────────────────────────────────────
  useEffect(() => {
    hasPermission().then(setPermitted);
  }, []);

  // ── Subscribe to bubble events ────────────────────────────────────────────
  // useEffect(() => {
  //   const unsubPress   = onBubblePress(()        => setLastEvent('Bubble pressed! 👆'));
  //   const unsubRemove  = onBubbleRemove(()       => { setLastEvent('Bubble removed 🗑️'); setShowing(false); });
  //   const unsubMove    = onBubbleMove(({ x, y }) => setLastEvent(`Bubble moved → (${x}, ${y})`));
  //   return () => { unsubPress(); unsubRemove(); unsubMove(); };
  // }, []);

  // ── Handlers ──────────────────────────────────────────────────────────────

  const handleRequestPermission = async () => {
    const granted = await requestPermission();
    setPermitted(granted);
    if (!granted) Alert.alert('Permission needed', 'Please allow "Draw Over Other Apps".');
  };

  const handleInitialize = async () => {
    await initialize({ bubbleIconName: 'bubble_icon' });
    setInitialized(true);
    setLastEvent('Initialized ✅');
  };

  const handleShow = async () => {
    const granted = await requestPermission();

console.log('Permission result:', granted);

  if (!granted) {
    Alert.alert('Permission belum diizinkan');
    return;
  }

 await showBubble(100, 200);
  setShowing(true);
  };

  const handleHide = async () => {
    await hideBubble();
    setShowing(false);
    setLastEvent('Bubble hidden 🙈');
  };

  if (Platform.OS !== 'android') {
    return (
      <SafeAreaView style={styles.container}>
        <Text style={styles.title}>react-native-floating-bubble</Text>
        <Text style={styles.subtitle}>Android only 🤖</Text>
      </SafeAreaView>
    );
  }

  return (
    <SafeAreaView style={styles.container}>
      <Text style={styles.title}>Floating Bubble Demo</Text>
      <Text style={styles.subtitle}>
        New Architecture + Old Architecture support
      </Text>

      {/* Status row */}
      <View style={styles.statusRow}>
        <StatusBadge label="Permission" ok={permitted} />
        <StatusBadge label="Initialized" ok={initialized} />
        <StatusBadge label="Showing" ok={showing} />
      </View>

      {/* Buttons */}
      <Btn label="1. Request Permission" onPress={handleRequestPermission} disabled={permitted} />
      <Btn label="2. Initialize"         onPress={handleInitialize}        disabled={!permitted || initialized} />
      <Btn label="3. Show Bubble"        onPress={handleShow}              disabled={!initialized || showing} />
      <Btn label="4. Hide Bubble"        onPress={handleHide}              disabled={!showing} />

      {/* Event log */}
      <View style={styles.eventBox}>
        <Text style={styles.eventLabel}>Last event:</Text>
        <Text style={styles.eventText}>{lastEvent}</Text>
      </View>
    </SafeAreaView>
  );
}

function StatusBadge({ label, ok }) {
  return (
    <View style={[styles.badge, ok ? styles.badgeOk : styles.badgeNo]}>
      <Text style={styles.badgeText}>{label}: {ok ? '✅' : '❌'}</Text>
    </View>
  );
}

function Btn({ label, onPress, disabled }) {
  return (
    <TouchableOpacity
      style={[styles.btn, disabled && styles.btnDisabled]}
      onPress={onPress}
      disabled={disabled}>
      <Text style={styles.btnText}>{label}</Text>
    </TouchableOpacity>
  );
}

const styles = StyleSheet.create({
  container:   { flex: 1, padding: 24, backgroundColor: '#f5f5f5' },
  title:       { fontSize: 22, fontWeight: '700', color: '#111', marginBottom: 4 },
  subtitle:    { fontSize: 13, color: '#666', marginBottom: 24 },
  statusRow:   { flexDirection: 'row', gap: 8, marginBottom: 24, flexWrap: 'wrap' },
  badge:       { paddingHorizontal: 10, paddingVertical: 4, borderRadius: 20 },
  badgeOk:     { backgroundColor: '#d4edda' },
  badgeNo:     { backgroundColor: '#f8d7da' },
  badgeText:   { fontSize: 12, fontWeight: '600' },
  btn:         { backgroundColor: '#4f46e5', padding: 14, borderRadius: 10, marginBottom: 12, alignItems: 'center' },
  btnDisabled: { backgroundColor: '#c5c4e6' },
  btnText:     { color: '#fff', fontWeight: '600', fontSize: 15 },
  eventBox:    { marginTop: 24, backgroundColor: '#fff', padding: 16, borderRadius: 10, elevation: 2 },
  eventLabel:  { fontSize: 12, color: '#888', marginBottom: 4 },
  eventText:   { fontSize: 15, color: '#333', fontWeight: '500' },
});
