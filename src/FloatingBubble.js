// src/FloatingBubble.js
import { NativeModules, NativeEventEmitter } from 'react-native';

const { RNFloatingBubble } = NativeModules;
const emitter = new NativeEventEmitter(RNFloatingBubble);

export const requestPermission = () => RNFloatingBubble.requestPermission();
export const hasPermission = () => RNFloatingBubble.hasPermission();
export const initialize = (opts = {}) => RNFloatingBubble.initialize(opts);
export const showBubble = (x = 100, y = 100) => RNFloatingBubble.showBubble(x, y);
export const hideBubble = () => RNFloatingBubble.hideBubble();

export const onBubblePress = (cb) => {
  const sub = emitter.addListener('floating-bubble-press', cb);
  return () => sub.remove();
};
export const onBubbleRemove = (cb) => {
  const sub = emitter.addListener('floating-bubble-remove', cb);
  return () => sub.remove();
};