package com.example.floatingbubble;

import com.facebook.react.bridge.ReactContext;
import com.facebook.react.bridge.WritableMap;
import com.facebook.react.bridge.Arguments;
import com.facebook.react.modules.core.DeviceEventManagerModule;

import androidx.annotation.Nullable;

public class BubbleEventEmitter {

    private static @Nullable ReactContext reactContext;

    public static final String EVENT_PRESS  = "floating-bubble-press";
    public static final String EVENT_REMOVE = "floating-bubble-remove";
    public static final String EVENT_MOVE   = "floating-bubble-move";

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

        // hasActiveCatalystInstance() is deprecated & crashes in RN 0.71+ and Use this safe way instead
        try {
            reactContext
                .getJSModule(DeviceEventManagerModule.RCTDeviceEventEmitter.class)
                .emit(name, params);
        } catch (Exception e) {
            android.util.Log.w("BubbleEventEmitter", "Failed to send event: " + name, e);
        }
    }
}
