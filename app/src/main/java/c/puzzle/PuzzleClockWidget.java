package c.puzzle;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.os.Build;
import android.widget.RemoteViews;
import java.util.Calendar;
import java.util.Locale;
import java.util.Random;

/** Custom clock bitmap + minute-aligned refresh for home/lock-screen widget hosts. */
public class PuzzleClockWidget extends AppWidgetProvider {
    public static final String ACTION_MINUTE_TICK = "c.puzzle.ACTION_MINUTE_TICK";

    @Override public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) update(context, manager, id);
        scheduleNextMinute(context);
    }

    static void updateAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, PuzzleClockWidget.class));
        for (int id : ids) update(context, manager, id);
    }

    public static void scheduleNextMinute(Context context) {
        AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarms == null) return;
        Intent intent = new Intent(context, PuzzleClockWidget.class).setAction(ACTION_MINUTE_TICK);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pending = PendingIntent.getBroadcast(context, 6107, intent, flags);
        long now = System.currentTimeMillis();
        long nextMinute = (now / 60000L + 1L) * 60000L + 80L;
        try {
            if (Build.VERSION.SDK_INT >= 31 && alarms.canScheduleExactAlarms()) {
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextMinute, pending);
            } else if (Build.VERSION.SDK_INT >= 23) {
                alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextMinute, pending);
            } else {
                alarms.setExact(AlarmManager.RTC_WAKEUP, nextMinute, pending);
            }
        } catch (SecurityException ignored) {
            if (Build.VERSION.SDK_INT >= 23) {
                alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextMinute, pending);
            } else {
                alarms.set(AlarmManager.RTC_WAKEUP, nextMinute, pending);
            }
        }
    }

    static void update(Context context, AppWidgetManager manager, int id) {
        Calendar c = Calendar.getInstance();
        int hour24 = c.get(Calendar.HOUR_OF_DAY);
        int minute = c.get(Calendar.MINUTE);
        // Keep the 12-hour clock and rotate the puzzle math family at every minute.
        int kind = minute % 6;
        Puzzle puzzle = Puzzle.make(hour24, minute, false, -1, new Random(), kind);
        int style = Math.max(0, Math.min(19, context.getSharedPreferences("clock", Context.MODE_PRIVATE)
                .getInt("clockStyle", 0)));
        int dateStyle = Math.max(0, Math.min(2, context.getSharedPreferences("clock", Context.MODE_PRIVATE)
                .getInt("dateStyle", 0)));
        boolean showDate = context.getSharedPreferences("clock", Context.MODE_PRIVATE)
                .getBoolean("showDate", true);

        Bitmap bitmap = Bitmap.createBitmap(600, 430, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        float center = 300f;
        float size = 112f;
        Typeface face = clockFace(style);
        drawOutline(canvas, paint, puzzle.hour, center, 145f, size, style, face);
        drawOutline(canvas, paint, puzzle.minute, center, 275f, size, style, face);
        if (puzzle.power != null && !puzzle.power.isEmpty()) {
            paint.setTypeface(face); paint.setTextSize(size * .34f); paint.setTextAlign(Paint.Align.LEFT);
            paint.setStyle(Paint.Style.FILL); paint.setColor(Color.WHITE);
            float bw = paint.measureText(puzzle.minute);
            canvas.drawText(puzzle.power, center + bw * .52f + 22f, 275f - size * .48f, paint);
        }
        if (puzzle.tail != null && !puzzle.tail.isEmpty()) {
            paint.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
            paint.setTextSize(size * .19f); paint.setTextAlign(Paint.Align.CENTER);
            paint.setStyle(Paint.Style.FILL); paint.setColor(Color.WHITE);
            canvas.drawText(puzzle.tail, center, 275f + size * .27f, paint);
        }
        if (showDate) drawDate(canvas, paint, c, dateStyle, center);

        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.puzzle_clock_widget);
        views.setImageViewBitmap(R.id.widget_art, bitmap);
        views.setViewVisibility(R.id.widget_date, android.view.View.GONE);
        manager.updateAppWidget(id, views);
    }

    private static Typeface clockFace(int style) {
        if (style == 7 || style == 15) return Typeface.create("monospace", Typeface.BOLD);
        if (style == 8 || style == 14 || style == 19) return Typeface.create("sans-serif-light", Typeface.NORMAL);
        if (style == 3 || style == 4 || style == 6 || style == 9 || style == 10 ||
                style == 12 || style == 13 || style == 16 || style == 17 || style == 18)
            return Typeface.create("sans-serif-condensed", Typeface.BOLD);
        return Typeface.create("sans-serif-condensed", Typeface.NORMAL);
    }

    private static void drawDate(Canvas canvas, Paint paint, Calendar c, int dateStyle, float center) {
        String date = android.text.format.DateFormat.format("EEEE, MMMM d", c).toString();
        paint.setTypeface(dateStyle == 2
                ? Typeface.create("sans-serif-condensed", Typeface.BOLD)
                : Typeface.create("sans-serif", Typeface.BOLD));
        paint.setTextSize(25f);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.WHITE);
        float base = 405f;
        float measured = paint.measureText(date);
        float scale = Math.min(1f, 570f / Math.max(1f, measured));
        canvas.save();
        canvas.translate(center, base);
        canvas.scale(scale, 1f);
        canvas.translate(-center, -base);
        canvas.drawText(date, center, base, paint);
        if (dateStyle == 0) {
            Path glyphs = new Path();
            paint.getTextPath(date, 0, date.length(), center - measured / 2f, base, glyphs);
            canvas.save();
            canvas.clipPath(glyphs);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.SQUARE);
            paint.setStrokeWidth(1.8f);
            paint.setColor(Color.rgb(8, 8, 10));
            for (int i = 0; i < 17; i++) {
                float y = base - paint.getTextSize() * .84f + i * paint.getTextSize() * .10f;
                float left = center - measured * .58f + (i % 5) * paint.getTextSize() * .19f;
                float right = center + measured * .58f - ((i + 2) % 5) * paint.getTextSize() * .17f;
                canvas.drawLine(left, y, right, y, paint);
            }
            canvas.restore();
        }
        canvas.restore();
    }

    private static void drawOutline(Canvas canvas, Paint paint, String text, float x, float y,
                                    float size, int style, Typeface face) {
        paint.setTypeface(face);
        paint.setTextSize(size);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeJoin(Paint.Join.MITER);
        paint.setStrokeWidth(Math.max(2f, size * (style == 1 ? .065f : .043f)));
        paint.setColor(Color.WHITE);
        canvas.drawText(text, x, y, paint);
        if (style == 1 || style == 2 || style == 5 || style == 11) {
            paint.setStrokeWidth(Math.max(1f, size * .012f));
            paint.setColor(Color.rgb(8, 8, 10));
            canvas.drawText(text, x, y, paint);
        }
        paint.setStyle(Paint.Style.FILL);
    }

    @Override public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        String action = intent == null ? null : intent.getAction();
        if (ACTION_MINUTE_TICK.equals(action)
                || Intent.ACTION_TIME_CHANGED.equals(action)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(action)
                || Intent.ACTION_DATE_CHANGED.equals(action)) {
            updateAll(context);
        }
        if (ACTION_MINUTE_TICK.equals(action)
                || Intent.ACTION_TIME_CHANGED.equals(action)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(action)
                || Intent.ACTION_DATE_CHANGED.equals(action)
                || AppWidgetManager.ACTION_APPWIDGET_UPDATE.equals(action)) {
            scheduleNextMinute(context);
        }
    }
}
