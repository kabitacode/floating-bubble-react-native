package com.example.floatingbubble;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.graphics.Point;
import android.os.Build;
import android.os.IBinder;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

/**
 * BubbleService — foreground service that renders a draggable overlay bubble.
 *
 * The service keeps running even when the host app is in the background, which
 * is the whole point of a floating bubble.  It emits React Native events via
 * {@link BubbleEventEmitter}.
 */
public class BubbleService extends Service {

    // ── Intent extras ────────────────────────────────────────────────────────
    public static final String ACTION_SHOW   = "BUBBLE_SHOW";
    public static final String ACTION_HIDE   = "BUBBLE_HIDE";
    public static final String EXTRA_X       = "bubble_x";
    public static final String EXTRA_Y       = "bubble_y";
    public static final String EXTRA_ICON    = "bubble_icon";

    // ── Notification ─────────────────────────────────────────────────────────
    private static final String CHANNEL_ID   = "floating_bubble_channel";
    private static final int    NOTIF_ID     = 1001;

    // ── Window management ────────────────────────────────────────────────────
    private WindowManager       windowManager;
    private View                bubbleView;
    private WindowManager.LayoutParams params;

    // ── Touch tracking ───────────────────────────────────────────────────────
    private int initialX, initialY;
    private float initialTouchX, initialTouchY;
    private long  touchStartTime;
    private static final int CLICK_THRESHOLD_MS = 200;

    // ── Remove zone ──────────────────────────────────────────────────────────
    private View removeZone;
    private int  screenWidth, screenHeight;

    // ─────────────────────────────────────────────────────────────────────────

    @Override
    public void onCreate() {
        super.onCreate();
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        measureScreen();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        startForegroundNotification();
        if (intent == null) return START_NOT_STICKY;

        switch (intent.getAction() == null ? "" : intent.getAction()) {
            case ACTION_SHOW:
                int x       = intent.getIntExtra(EXTRA_X, 100);
                int y       = intent.getIntExtra(EXTRA_Y, 200);
                String icon = intent.getStringExtra(EXTRA_ICON);
                showBubble(x, y, icon);
                break;
            case ACTION_HIDE:
                hideBubble();
                break;
        }
        return START_STICKY;
    }

    // ── Show / Hide ───────────────────────────────────────────────────────────

    private void showBubble(int x, int y, @Nullable String iconName) {
        if (bubbleView != null) {
            // Already showing — just update position
            params.x = x;
            params.y = y;
            windowManager.updateViewLayout(bubbleView, params);
            return;
        }

        // Resolve icon drawable
        int iconRes = resolveIcon(iconName);

        ImageView imageView = new ImageView(this);
        imageView.setImageResource(iconRes);

        // Window layout params
        int overlayType = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

        params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                overlayType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
        );
        params.gravity = Gravity.TOP | Gravity.START;
        params.x = x;
        params.y = y;

        imageView.setOnTouchListener(new BubbleTouchListener());

        bubbleView = imageView;
        try {
            windowManager.addView(bubbleView, params);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void hideBubble() {
        if (bubbleView != null) {
            windowManager.removeView(bubbleView);
            bubbleView = null;
        }
        stopSelf();
    }

    // ── Touch ─────────────────────────────────────────────────────────────────

    private class BubbleTouchListener implements View.OnTouchListener {
        @Override
        public boolean onTouch(View v, MotionEvent event) {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    initialX      = params.x;
                    initialY      = params.y;
                    initialTouchX = event.getRawX();
                    initialTouchY = event.getRawY();
                    touchStartTime = System.currentTimeMillis();
                    return true;

                case MotionEvent.ACTION_MOVE:
                    params.x = initialX + (int)(event.getRawX() - initialTouchX);
                    params.y = initialY + (int)(event.getRawY() - initialTouchY);
                    windowManager.updateViewLayout(bubbleView, params);
                    BubbleEventEmitter.sendMoveEvent(params.x, params.y);
                    return true;

                case MotionEvent.ACTION_UP:
                    long duration = System.currentTimeMillis() - touchStartTime;
                    float dx = Math.abs(event.getRawX() - initialTouchX);
                    float dy = Math.abs(event.getRawY() - initialTouchY);

                    if (duration < CLICK_THRESHOLD_MS && dx < 10 && dy < 10) {
                        // It's a tap
                        BubbleEventEmitter.sendPressEvent();
                    } else if (isOverRemoveZone(event)) {
                        // Dragged to remove zone
                        BubbleEventEmitter.sendRemoveEvent();
                        hideBubble();
                    }
                    return true;
            }
            return false;
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private boolean isOverRemoveZone(MotionEvent event) {
        // Simple bottom-centre remove zone: bottom 15% of screen, centred
        float centerX = screenWidth / 2f;
        float bottomZoneTop = screenHeight * 0.85f;
        float rawX = event.getRawX();
        float rawY = event.getRawY();
        return rawY > bottomZoneTop && Math.abs(rawX - centerX) < 150;
    }

    private int resolveIcon(@Nullable String iconName) {
        if (iconName != null && !iconName.isEmpty()) {
            int res = getResources().getIdentifier(iconName, "drawable", getPackageName());
            if (res != 0) return res;
        }
        // Fallback: look for bubble_icon in host app, then our own placeholder
        int res = getResources().getIdentifier("bubble_icon", "drawable", getPackageName());
        if (res != 0) return res;
        return android.R.drawable.ic_dialog_info;
    }

    private void measureScreen() {
        DisplayMetrics dm = new DisplayMetrics();
        windowManager.getDefaultDisplay().getMetrics(dm);
        screenWidth  = dm.widthPixels;
        screenHeight = dm.heightPixels;
    }

    // ── Foreground notification ───────────────────────────────────────────────

    private void startForegroundNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, "Floating Bubble", NotificationManager.IMPORTANCE_MIN);
            channel.setShowBadge(false);
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm != null) nm.createNotificationChannel(channel);
        }

        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Floating Bubble")
                .setContentText("Running in background")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setPriority(NotificationCompat.PRIORITY_MIN)
                .setOngoing(true)
                .build();

        startForeground(NOTIF_ID, notification);
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) { return null; }

    @Override
    public void onDestroy() {
        if (bubbleView != null) {
            windowManager.removeView(bubbleView);
            bubbleView = null;
        }
        super.onDestroy();
    }
}
