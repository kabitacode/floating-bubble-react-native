package com.example.floatingbubble;

import androidx.annotation.NonNull;

import com.facebook.react.bridge.Promise;
import com.facebook.react.bridge.ReactApplicationContext;
import com.facebook.react.bridge.ReactContextBaseJavaModule;
import com.facebook.react.bridge.ReactMethod;
import com.facebook.react.bridge.ReadableMap;
import com.facebook.react.module.annotations.ReactModule;

/**
 * FloatingBubbleModuleImpl
 *
 * Single module class that works on BOTH Old Architecture (Bridge) and
 * New Architecture (TurboModules / JSI).
 *
 * On New Architecture, React Native will automatically use the JSI/TurboModule
 * fast path for any ReactContextBaseJavaModule whose name matches a
 * TurboModuleRegistry.getEnforcing() call in JS — no need to extend a
 * codegen-generated spec class.
 *
 * This avoids the dual oldarch/newarch srcDir complexity entirely, while still
 * being fully compatible with both architectures.
 */
@ReactModule(name = FloatingBubbleModuleImpl.NAME)
public class FloatingBubbleModuleImpl extends ReactContextBaseJavaModule {

    public static final String NAME = "RNFloatingBubble";

    private final FloatingBubbleModule impl;

    public FloatingBubbleModuleImpl(ReactApplicationContext ctx) {
        super(ctx);
        impl = new FloatingBubbleModule(ctx);
    }

    @NonNull
    @Override
    public String getName() {
        return NAME;
    }

    @ReactMethod
    public void requestPermission(Promise promise) {
        impl.requestPermission(promise);
    }

    @ReactMethod
    public void hasPermission(Promise promise) {
        impl.hasPermission(promise);
    }

    @ReactMethod
    public void initialize(ReadableMap options, Promise promise) {
        impl.initialize(options, promise);
    }

    @ReactMethod
    public void destroy(Promise promise) {
        impl.destroy(promise);
    }

    @ReactMethod
    public void showBubble(double x, double y, Promise promise) {
        impl.showBubble(x, y, promise);
    }

    @ReactMethod
    public void hideBubble(Promise promise) {
        impl.hideBubble(promise);
    }

    @ReactMethod
    public void setBubbleIcon(String iconName, Promise promise) {
        impl.setBubbleIcon(iconName, promise);
    }

    @ReactMethod
    public void getBubblePosition(Promise promise) {
        impl.getBubblePosition(promise);
    }

    // Required for NativeEventEmitter — both arch need these
    @ReactMethod
    public void addListener(String eventName) {}

    @ReactMethod
    public void removeListeners(int count) {}
}
