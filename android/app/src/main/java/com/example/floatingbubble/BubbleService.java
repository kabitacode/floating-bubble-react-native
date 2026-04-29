package com.example.floatingbubble;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.graphics.PixelFormat;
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

public class BubbleService extends Service {

    public static final String ACTION_SHOW = "BUBBLE_SHOW";
    public static final String ACTION_HIDE = "BUBBLE_HIDE";
    public static final String EXTRA_X     = "bubble_x";
    public static final String EXTRA_Y     = "bubble_y";
    public static final String EXTRA_ICON  = "bubble_icon";

    private static final String CHANNEL_ID = "floating_bubble_channel";
    private static final int    NOTIF_ID   = 1001;

    private WindowManager windowManager;
    private View          bubbleView;
    private WindowManager.LayoutParams params;

    private int   initialX, initialY;
    private float initialTouchX, initialTouchY;
    private long  touchStartTime;
    private static final int CLICK_THRESHOLD_MS = 200;

    private int screenWidth, screenHeight;

    private boolean foregroundStarted = false;

    @Override
    public void onCreate() {
        super.onCreate();
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        measureScreen();
        startForegroundNotification();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) return START_NOT_STICKY;

        String action = intent.getAction() == null ? "" : intent.getAction();
        android.util.Log.d("BubbleService", "onStartCommand action: " + action);

        switch (action) {
            case ACTION_SHOW:
                int x      = intent.getIntExtra(EXTRA_X, 100);
                int y      = intent.getIntExtra(EXTRA_Y, 200);
                String icon = intent.getStringExtra(EXTRA_ICON);
                showBubble(x, y, icon);
                break;

            case ACTION_HIDE:
                hideBubble();
                break;
        }
        return START_STICKY;
    }

    // Show / Hide

    private void showBubble(int x, int y, @Nullable String iconName) {
        if (bubbleView != null) {
            params.x = x;
            params.y = y;
            try {
                windowManager.updateViewLayout(bubbleView, params);
            } catch (Exception e) {
                android.util.Log.e("BubbleService", "updateViewLayout failed", e);
            }
            return;
        }

        int iconRes = resolveIcon(iconName);

        ImageView imageView = new ImageView(this);
        imageView.setImageResource(iconRes);

        int sizePx = dpToPx(60);
        imageView.setLayoutParams(new android.view.ViewGroup.LayoutParams(sizePx, sizePx));
        imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        imageView.setPadding(8, 8, 8, 8);
        imageView.setBackgroundResource(android.R.drawable.ic_dialog_info);

        int overlayType = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

        params = new WindowManager.LayoutParams(
                sizePx,
                sizePx,
                overlayType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
        );
        params.gravity = Gravity.TOP | Gravity.START;
        params.x = x;
        params.y = y;

        imageView.setOnTouchListener(new BubbleTouchListener());

        bubbleView = imageView;
        try {
            windowManager.addView(bubbleView, params);
            android.util.Log.d("BubbleService", "Bubble added at " + x + ", " + y);
        } catch (Exception e) {
            android.util.Log.e("BubbleService", "addView failed: " + e.getMessage(), e);
            bubbleView = null;
        }
    }

    private void hideBubble() {
        if (bubbleView != null) {
            try {
                windowManager.removeView(bubbleView);
            } catch (Exception e) {
                android.util.Log.e("BubbleService", "removeView failed", e);
            }
            bubbleView = null;
        }
        stopForeground(true);
        stopSelf();
    }

    // Touch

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
                    int newX = initialX + (int)(event.getRawX() - initialTouchX);
                    int newY = initialY + (int)(event.getRawY() - initialTouchY);
                    // FIX: clamp supaya bubble tidak keluar layar
                    params.x = Math.max(0, Math.min(newX, screenWidth  - dpToPx(60)));
                    params.y = Math.max(0, Math.min(newY, screenHeight - dpToPx(60)));
                    try {
                        windowManager.updateViewLayout(bubbleView, params);
                    } catch (Exception e) {
                        android.util.Log.e("BubbleService", "move failed", e);
                    }
                    BubbleEventEmitter.sendMoveEvent(params.x, params.y);
                    return true;

                case MotionEvent.ACTION_UP:
                    long duration = System.currentTimeMillis() - touchStartTime;
                    float dx = Math.abs(event.getRawX() - initialTouchX);
                    float dy = Math.abs(event.getRawY() - initialTouchY);

                    if (duration < CLICK_THRESHOLD_MS && dx < 10 && dy < 10) {
                        BubbleEventEmitter.sendPressEvent();
                    } else if (isOverRemoveZone(event)) {
                        BubbleEventEmitter.sendRemoveEvent();
                        hideBubble();
                    }
                    return true;
            }
            return false;
        }
    }

    // Helpers

    private boolean isOverRemoveZone(MotionEvent event) {
        float centerX      = screenWidth  / 2f;
        float bottomZoneTop = screenHeight * 0.85f;
        return event.getRawY() > bottomZoneTop
                && Math.abs(event.getRawX() - centerX) < 150;
    }

    private int resolveIcon(@Nullable String iconName) {
        if (iconName != null && !iconName.isEmpty()) {
            int res = getResources().getIdentifier(iconName, "drawable", getPackageName());
            if (res != 0) return res;
        }
        int res = getResources().getIdentifier("bubble_icon", "drawable", getPackageName());
        if (res != 0) return res;
        return android.R.drawable.ic_menu_mylocation;
    }

    private void measureScreen() {
        DisplayMetrics dm = new DisplayMetrics();
        windowManager.getDefaultDisplay().getMetrics(dm);
        screenWidth  = dm.widthPixels;
        screenHeight = dm.heightPixels;
    }

    private int dpToPx(int dp) {
        float density = getResources().getDisplayMetrics().density;
        return Math.round(dp * density);
    }

    // Foreground notification

    private void startForegroundNotification() {
        if (foregroundStarted) return;
        foregroundStarted = true;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Floating Bubble",
                    NotificationManager.IMPORTANCE_MIN
            );
            channel.setShowBadge(false);
            channel.setSound(null, null);
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm != null) nm.createNotificationChannel(channel);
        }

        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Floating Bubble")
                .setContentText("Tap to return to app")
                .setSmallIcon(android.R.drawable.ic_menu_mylocation)
                .setPriority(NotificationCompat.PRIORITY_MIN)
                .setSilent(true)
                .setOngoing(true)
                .build();

        // Android 14+ doesn't need foregroundServiceType for bubble overlay set the regular startForeground
        startForeground(NOTIF_ID, notification);
        android.util.Log.d("BubbleService", "Foreground started");
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) { return null; }

    @Override
    public void onDestroy() {
        if (bubbleView != null) {
            try {
                windowManager.removeView(bubbleView);
            } catch (Exception ignored) {}
            bubbleView = null;
        }
        super.onDestroy();
    }
}
