package c.puzzle;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.IntentFilter;
import android.app.KeyguardManager;
import android.os.PowerManager;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import java.util.Calendar;
import java.util.Locale;
import java.util.Random;

/**
 * Transparent clock overlay. It never paints a background, so the user's wallpaper remains visible.
 * Android/One UI may place the secure keyguard above application overlays; visibility varies by device.
 */
public class LockScreenClockService extends Service {
    private static final String CHANNEL = "puzzle_clock_overlay";
    private static final int NOTIFICATION_ID = 701;
    private final Handler handler = new Handler();
    private WindowManager windowManager;
    private ClockView clockView;
    private KeyguardManager keyguardManager;
    private PowerManager powerManager;
    private BroadcastReceiver screenReceiver;
    private boolean receiverRegistered;
    private boolean added;
    private int lastMinute = -1;
    private int lastWidgetMinute = -1;
    private int lastHour = -1;
    private long lastBucket = -1;
    private Puzzle puzzle;
    private final Random random = new Random();

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            syncOverlayVisibility();
            Calendar now = Calendar.getInstance();
            int minute = now.get(Calendar.MINUTE);
            if (minute != lastWidgetMinute) {
                lastWidgetMinute = minute;
                PuzzleClockWidget.updateAll(LockScreenClockService.this);
            }
            if (added && clockView != null) {
            int hour24 = now.get(Calendar.HOUR_OF_DAY);
            int interval = Math.max(1, Math.min(10,
                    getSharedPreferences("clock", MODE_PRIVATE).getInt("cycleMinutes", 2)));
            long bucket = System.currentTimeMillis() / (interval * 60_000L);
            if (puzzle == null || minute != lastMinute || hour24 != lastHour || bucket != lastBucket) {
                int kind = (int)(bucket % 6L);
                puzzle = Puzzle.make(hour24, minute, false, -1, random, kind);
                lastMinute = minute;
                lastHour = hour24;
                lastBucket = bucket;
            }
            clockView.invalidate();
            }
            handler.postDelayed(this, 1000L);
        }
    };

    @Override public void onCreate() {
        super.onCreate();
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        keyguardManager = (KeyguardManager) getSystemService(KEYGUARD_SERVICE);
        powerManager = (PowerManager) getSystemService(POWER_SERVICE);
        createNotificationChannel();
        screenReceiver = new BroadcastReceiver() {
            @Override public void onReceive(Context context, Intent intent) {
                String action = intent == null ? null : intent.getAction();
                if (Intent.ACTION_SCREEN_OFF.equals(action)) {
                    removeClockView();
                } else {
                    // Re-sync immediately on screen-on/unlock; do not wait for an old delayed tick.
                    syncOverlayVisibility();
                    handler.removeCallbacks(tick);
                    handler.post(tick);
                }
            }
        };
        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_SCREEN_OFF);
        filter.addAction(Intent.ACTION_SCREEN_ON);
        filter.addAction(Intent.ACTION_USER_PRESENT);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(screenReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(screenReceiver, filter);
        }
        receiverRegistered = true;
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (!getSharedPreferences("clock", MODE_PRIVATE).getBoolean("overlayEnabled", false)
                || !Settings.canDrawOverlays(this)) {
            stopSelf();
            return START_NOT_STICKY;
        }
        startForeground(NOTIFICATION_ID, makeNotification());
        syncOverlayVisibility();
        handler.removeCallbacks(tick);
        handler.post(tick);
        return START_STICKY;
    }

    /**
     * Never show the clock over ordinary apps. The overlay exists only while the display is
     * interactive and Android reports the keyguard as locked.
     */
    private void syncOverlayVisibility() {
        boolean screenOn = powerManager != null && powerManager.isInteractive();
        boolean locked = keyguardManager != null && keyguardManager.isKeyguardLocked();
        if (screenOn && locked) {
            if (!added) addClockView();
        } else {
            removeClockView();
        }
    }

    private void removeClockView() {
        if (added && windowManager != null && clockView != null) {
            try { windowManager.removeView(clockView); } catch (RuntimeException ignored) {}
        }
        added = false;
        clockView = null;
    }

    private void addClockView() {
        if (windowManager == null || added) return;
        clockView = new ClockView();
        int flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                | WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED;
        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                flags,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        params.setTitle("PuzzleClock transparent lock-screen clock");
        try {
            windowManager.addView(clockView, params);
            added = true;
        } catch (RuntimeException e) {
            added = false;
            clockView = null;
            stopSelf();
        }
    }

    private Notification makeNotification() {
        Intent open = new Intent(this, MainActivity.class);
        PendingIntent pending = PendingIntent.getActivity(this, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        if (Build.VERSION.SDK_INT >= 26) {
            return new Notification.Builder(this, CHANNEL)
                    .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                    .setContentTitle("PuzzleClock is active")
                    .setContentText("Transparent clock overlay is running")
                    .setContentIntent(pending)
                    .setOngoing(true)
                    .build();
        }
        return new Notification.Builder(this)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle("PuzzleClock is active")
                .setContentText("Transparent clock overlay is running")
                .setContentIntent(pending)
                .setOngoing(true)
                .build();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(CHANNEL,
                    "PuzzleClock overlay", NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("Shows when the transparent clock overlay is running");
            ((NotificationManager)getSystemService(NOTIFICATION_SERVICE))
                    .createNotificationChannel(channel);
        }
    }

    @Override public void onDestroy() {
        handler.removeCallbacks(tick);
        removeClockView();
        if (receiverRegistered && screenReceiver != null) {
            try { unregisterReceiver(screenReceiver); } catch (RuntimeException ignored) {}
            receiverRegistered = false;
        }
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }

    private class ClockView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        ClockView() {
            super(LockScreenClockService.this);
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        }

        private Typeface face(int style) {
            if (style == 7 || style == 15) return Typeface.create("monospace", Typeface.BOLD);
            if (style == 8 || style == 14 || style == 19) return Typeface.create("sans-serif-light", Typeface.NORMAL);
            if (style == 3 || style == 4 || style == 6 || style == 9 || style == 10 ||
                    style == 12 || style == 13 || style == 16 || style == 17 || style == 18)
                return Typeface.create("sans-serif-condensed", Typeface.BOLD);
            return Typeface.create("sans-serif-condensed", Typeface.NORMAL);
        }

        private void drawOutline(Canvas canvas, String text, float x, float y, float size, int style) {
            paint.setTypeface(face(style));
            paint.setTextSize(size);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setStrokeWidth(Math.max(2f, size * (style == 1 ? .065f : .043f)));
            paint.setColor(Color.WHITE);
            canvas.drawText(text, x, y, paint);
            if (style == 1 || style == 2 || style == 5 || style == 11) {
                paint.setStrokeWidth(Math.max(1f, size * .012f));
                paint.setColor(Color.argb(230, 12, 12, 14));
                canvas.drawText(text, x, y, paint);
            }
            paint.setStyle(Paint.Style.FILL);
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            // Deliberately do not paint a background: wallpaper shows through.
            Calendar now = Calendar.getInstance();
            int style = getSharedPreferences("clock", MODE_PRIVATE).getInt("clockStyle", 0);
            style = Math.max(0, Math.min(19, style));
            float width = getWidth(), height = getHeight(), center = width / 2f;
            float size = Math.min(width * .18f, height * .095f);
            float topY = height * .30f, bottomY = topY + size * 1.18f;
            String hour = puzzle == null ? String.valueOf(now.get(Calendar.HOUR) == 0 ? 12 : now.get(Calendar.HOUR))
                    : puzzle.hour;
            String minute = puzzle == null ? String.format(Locale.getDefault(), "%02d", now.get(Calendar.MINUTE))
                    : puzzle.minute;
            drawOutline(canvas, hour, center, topY, size, style);
            drawOutline(canvas, minute, center, bottomY, size, style);

            if (puzzle != null && !puzzle.power.isEmpty()) {
                paint.setTypeface(face(style));
                paint.setTextSize(size * .34f);
                paint.setTextAlign(Paint.Align.LEFT);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Color.WHITE);
                float bw = paint.measureText(minute);
                canvas.drawText(puzzle.power, center + bw * .52f, bottomY - size * .48f, paint);
            }
            if (puzzle != null && !puzzle.tail.isEmpty()) {
                paint.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
                paint.setTextSize(size * .19f);
                paint.setTextAlign(Paint.Align.CENTER);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Color.WHITE);
                canvas.drawText(puzzle.tail, center, bottomY + size * .27f, paint);
            }
            if (getSharedPreferences("clock", MODE_PRIVATE).getBoolean("showDate", true)) {
                String date = android.text.format.DateFormat.format("EEEE, MMMM d", now).toString();
                int dateStyle = getSharedPreferences("clock", MODE_PRIVATE).getInt("dateStyle", 0);
                paint.setTypeface(dateStyle == 2 ? Typeface.create("sans-serif-condensed", Typeface.BOLD)
                        : Typeface.create("sans-serif", Typeface.BOLD));
                paint.setTextSize(Math.max(12f, Math.min(width * .034f, 18f)));
                paint.setTextAlign(Paint.Align.CENTER);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Color.WHITE);
                paint.setShadowLayer(3f, 1f, 1f, Color.BLACK);
                canvas.drawText(date, center, bottomY + size * .75f, paint);
                paint.clearShadowLayer();
            }
        }
    }
}