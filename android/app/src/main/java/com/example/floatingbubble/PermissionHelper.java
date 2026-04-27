package com.example.floatingbubble;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

import com.facebook.react.bridge.ActivityEventListener;
import com.facebook.react.bridge.BaseActivityEventListener;
import com.facebook.react.bridge.Promise;
import com.facebook.react.bridge.ReactApplicationContext;

/**
 * Wraps the SYSTEM_ALERT_WINDOW permission flow.
 *
 * On API ≥ 23, the user must explicitly grant "Draw Over Other Apps" through
 * a system settings screen.  We open that screen and resolve the promise
 * when the user comes back to the app.
 */
public class PermissionHelper {

    private static final int OVERLAY_PERMISSION_REQUEST = 5463;

    private final ReactApplicationContext reactContext;
    private Promise pendingPromise;

    private final ActivityEventListener activityEventListener =
            new BaseActivityEventListener() {
                @Override
                public void onActivityResult(
                        android.app.Activity activity,
                        int requestCode,
                        int resultCode,
                        Intent data) {
                    if (requestCode == OVERLAY_PERMISSION_REQUEST) {
                        boolean granted = Settings.canDrawOverlays(reactContext);
                        if (pendingPromise != null) {
                            pendingPromise.resolve(granted);
                            pendingPromise = null;
                        }
                    }
                }
            };

    public PermissionHelper(ReactApplicationContext ctx) {
        this.reactContext = ctx;
        ctx.addActivityEventListener(activityEventListener);
    }

    public boolean hasPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return true;
        return Settings.canDrawOverlays(reactContext);
    }

    public void requestPermission(Promise promise) {
        if (hasPermission()) {
            promise.resolve(true);
            return;
        }

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            promise.resolve(true);
            return;
        }

        pendingPromise = promise;
        Intent intent = new Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + reactContext.getPackageName()));
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

        android.app.Activity activity = reactContext.getCurrentActivity();
        if (activity != null) {
            activity.startActivityForResult(intent, OVERLAY_PERMISSION_REQUEST);
        } else {
            // No activity — open settings anyway, resolve based on current state
            reactContext.startActivity(intent);
            promise.resolve(false);
            pendingPromise = null;
        }
    }
}
