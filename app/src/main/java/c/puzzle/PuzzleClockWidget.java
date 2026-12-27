package c.puzzle;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.widget.RemoteViews;
import java.util.Calendar;
import java.util.Random;

/** Draws the widget clock into a transparent bitmap so its type treatment matches the app. */
public class PuzzleClockWidget extends AppWidgetProvider {
    @Override public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) update(context, manager, id);
    }

    static void updateAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, PuzzleClockWidget.class));
        for (int id : ids) update(context, manager, id);
    }

    static void update(Context context, AppWidgetManager manager, int id) {
        Calendar c = Calendar.getInstance();
        int hour24 = c.get(Calendar.HOUR_OF_DAY);
        int minute = c.get(Calendar.MINUTE);
        // Rotate the puzzle representation on every minute.
        int kind = minute % 5;
        Puzzle puzzle = Puzzle.make(hour24, minute, false, -1, new Random(), kind);
        int style = Math.max(0, Math.min(19, context.getSharedPreferences("clock", Context.MODE_PRIVATE)
                .getInt("clockStyle", 0)));

        Bitmap bitmap = Bitmap.createBitmap(600, 360, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        float center = 300f;
        float size = 112f;
        Typeface face = face(style);
        drawOutline(canvas, paint, puzzle.hour, center, 145f, size, style, face);
        drawOutline(canvas, paint, puzzle.minute, center, 275f, size, style, face);
        if (puzzle.power != null && !puzzle.power.isEmpty()) {
            paint.setTypeface(face); paint.setTextSize(size * .34f); paint.setTextAlign(Paint.Align.LEFT);
            paint.setStyle(Paint.Style.FILL); paint.setColor(Color.WHITE);
            float bw = paint.measureText(puzzle.minute);
            canvas.drawText(puzzle.power, center + bw * .52f, 275f - size * .48f, paint);
        }
        if (puzzle.tail != null && !puzzle.tail.isEmpty()) {
            paint.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
            paint.setTextSize(size * .19f); paint.setTextAlign(Paint.Align.CENTER);
            paint.setStyle(Paint.Style.FILL); paint.setColor(Color.WHITE);
            canvas.drawText(puzzle.tail, center, 275f + size * .27f, paint);
        }

        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.puzzle_clock_widget);
        views.setImageViewBitmap(R.id.widget_art, bitmap);
        views.setTextViewText(R.id.widget_date,
                android.text.format.DateFormat.format("EEE, MMM d", c).toString());
        manager.updateAppWidget(id, views);
    }

    private static Typeface face(int style) {
        if (style == 7 || style == 15) return Typeface.create("monospace", Typeface.BOLD);
        if (style == 8 || style == 14 || style == 19) return Typeface.create("sans-serif-light", Typeface.NORMAL);
        if (style == 3 || style == 4 || style == 6 || style == 9 || style == 10 ||
                style == 12 || style == 13 || style == 16 || style == 17 || style == 18)
            return Typeface.create("sans-serif-condensed", Typeface.BOLD);
        return Typeface.create("sans-serif-condensed", Typeface.NORMAL);
    }

    private static void drawOutline(Canvas canvas, Paint paint, String text, float x, float y,
                                    float size, int style, Typeface face) {
        paint.setTypeface(face);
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

    @Override public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        String action = intent == null ? null : intent.getAction();
        if (Intent.ACTION_TIME_TICK.equals(action)
                || Intent.ACTION_TIME_CHANGED.equals(action)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(action)
                || Intent.ACTION_DATE_CHANGED.equals(action)) {
            updateAll(context);
        }
    }
}
