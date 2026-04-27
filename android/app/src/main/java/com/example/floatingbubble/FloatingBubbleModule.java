package com.example.floatingbubble;

import android.content.Intent;

import com.facebook.react.bridge.Promise;
import com.facebook.react.bridge.ReactApplicationContext;
import com.facebook.react.bridge.ReadableMap;
import com.facebook.react.bridge.WritableMap;
import com.facebook.react.bridge.Arguments;

/**
 * FloatingBubbleModule — pure implementation logic, no RN module boilerplate.
 * Instantiated by FloatingBubbleModuleImpl.
 */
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
            android.util.Log.e("Bubble", "NO PERMISSION");
            promise.reject("PERMISSION_DENIED",
                    "SYSTEM_ALERT_WINDOW permission is required. Call requestPermission() first.");
            return;
        }

        Intent intent = new Intent(reactContext, BubbleService.class);
        intent.setAction(BubbleService.ACTION_SHOW);
        intent.putExtra(BubbleService.EXTRA_X, (int) x);
        intent.putExtra(BubbleService.EXTRA_Y, (int) y);
        reactContext.startForegroundService(intent);
        promise.resolve(null);
    }

    public void hideBubble(Promise promise) {
        Intent intent = new Intent(reactContext, BubbleService.class);
        intent.setAction(BubbleService.ACTION_HIDE);
        reactContext.startForegroundService(intent);
        promise.resolve(null);
    }

    public void setBubbleIcon(String iconName, Promise promise) {
        Intent intent = new Intent(reactContext, BubbleService.class);
        intent.setAction(BubbleService.ACTION_SHOW);
        intent.putExtra(BubbleService.EXTRA_ICON, iconName);
        reactContext.startForegroundService(intent);
        promise.resolve(null);
    }

    public void getBubblePosition(Promise promise) {
        WritableMap map = Arguments.createMap();
        map.putInt("x", 0);
        map.putInt("y", 0);
        promise.resolve(map);
    }
}
