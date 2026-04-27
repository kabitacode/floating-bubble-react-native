package com.example.floatingbubble;

import com.facebook.react.bridge.ReactContext;
import com.facebook.react.bridge.WritableMap;
import com.facebook.react.bridge.Arguments;
import com.facebook.react.modules.core.DeviceEventManagerModule;

import androidx.annotation.Nullable;

/**
 * Static helper that holds a ReactContext reference and fires
 * JavaScript events through it.
 *
 * Because BubbleService is a plain Android Service (not a React
 * Native module), it cannot directly talk to JS.  We store the
 * ReactContext here so the service can reach it.
 */
public class BubbleEventEmitter {

    private static @Nullable ReactContext reactContext;

    // ── Events ────────────────────────────────────────────────────────────────
    public static final String EVENT_PRESS  = "floating-bubble-press";
    public static final String EVENT_REMOVE = "floating-bubble-remove";
    public static final String EVENT_MOVE   = "floating-bubble-move";

    // ─────────────────────────────────────────────────────────────────────────

    public static void setReactContext(ReactContext ctx) {
        reactContext = ctx;
    }

    public static void sendPressEvent() {
        sendEvent(EVENT_PRESS, null);
    }

    public static void sendRemoveEvent() {
        sendEvent(EVENT_REMOVE, null);
    }

    public static void sendMoveEvent(int x, int y) {
        WritableMap params = Arguments.createMap();
        params.putInt("x", x);
        params.putInt("y", y);
        sendEvent(EVENT_MOVE, params);
    }

    private static void sendEvent(String name, @Nullable WritableMap params) {
        if (reactContext == null) return;
        if (!reactContext.hasActiveCatalystInstance()) return;

        reactContext
                .getJSModule(DeviceEventManagerModule.RCTDeviceEventEmitter.class)
                .emit(name, params);
    }
}
