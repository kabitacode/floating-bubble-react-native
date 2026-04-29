package com.example.floatingbubble;

import android.content.Intent;
import android.os.Build;

import com.facebook.react.bridge.Promise;
import com.facebook.react.bridge.ReactApplicationContext;
import com.facebook.react.bridge.ReadableMap;
import com.facebook.react.bridge.WritableMap;
import com.facebook.react.bridge.Arguments;

public class FloatingBubbleModule {

    private final ReactApplicationContext reactContext;
    private final PermissionHelper permissionHelper;

    public FloatingBubbleModule(ReactApplicationContext ctx) {
        this.reactContext = ctx;
        this.permissionHelper = new PermissionHelper(ctx);
        BubbleEventEmitter.setReactContext(ctx);
    }

    public void requestPermission(Promise promise) {
        permissionHelper.requestPermission(promise);
    }

    public void hasPermission(Promise promise) {
        promise.resolve(permissionHelper.hasPermission());
    }

    public void initialize(ReadableMap options, Promise promise) {
        promise.resolve(null);
    }

    public void destroy(Promise promise) {
        Intent intent = new Intent(reactContext, BubbleService.class);
        reactContext.stopService(intent);
        promise.resolve(null);
    }

    public void showBubble(double x, double y, Promise promise) {
        if (!permissionHelper.hasPermission()) {
            promise.reject("PERMISSION_DENIED",
                    "SYSTEM_ALERT_WINDOW permission required. Call requestPermission() first.");
            return;
        }

        try {
            Intent intent = new Intent(reactContext, BubbleService.class);
            intent.setAction(BubbleService.ACTION_SHOW);
            intent.putExtra(BubbleService.EXTRA_X, (int) x);
            intent.putExtra(BubbleService.EXTRA_Y, (int) y);

            // startForegroundService only for ACTION_SHOW
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                reactContext.startForegroundService(intent);
            } else {
                reactContext.startService(intent);
            }
            promise.resolve(null);
        } catch (Exception e) {
            promise.reject("START_SERVICE_FAILED", e.getMessage(), e);
        }
    }

    public void hideBubble(Promise promise) {
        try {
            // To hide, send ACTION_HIDE via the regular startService
            // BubbleService.hideBubble() will call stopSelf() itself
            Intent intent = new Intent(reactContext, BubbleService.class);
            intent.setAction(BubbleService.ACTION_HIDE);
            reactContext.startService(intent);
            promise.resolve(null);
        } catch (Exception e) {
            promise.reject("STOP_SERVICE_FAILED", e.getMessage(), e);
        }
    }

    public void setBubbleIcon(String iconName, Promise promise) {
        Intent intent = new Intent(reactContext, BubbleService.class);
        intent.setAction(BubbleService.ACTION_SHOW);
        intent.putExtra(BubbleService.EXTRA_ICON, iconName);
        reactContext.startService(intent);
        promise.resolve(null);
    }

    public void getBubblePosition(Promise promise) {
        WritableMap map = Arguments.createMap();
        map.putInt("x", 0);
        map.putInt("y", 0);
        promise.resolve(map);
    }
}
