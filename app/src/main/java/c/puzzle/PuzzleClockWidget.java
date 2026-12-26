package c.puzzle;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;
import java.util.Calendar;
import java.util.Random;

/**
 * Transparent home-screen clock widget.
 * Lock-screen placement and refresh frequency depend on Android/One UI support.
 */
public class PuzzleClockWidget extends AppWidgetProvider {
    @Override public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) update(context, manager, id);
    }

    static void update(Context context, AppWidgetManager manager, int id) {
        Calendar c = Calendar.getInstance();
        int hour24 = c.get(Calendar.HOUR_OF_DAY);
        int minute = c.get(Calendar.MINUTE);
        int interval = context.getSharedPreferences("clock", Context.MODE_PRIVATE)
                .getInt("cycleMinutes", 2);
        interval = Math.max(1, Math.min(10, interval));
        int kind = (int)((System.currentTimeMillis() / (interval * 60_000L)) % 5);

        Puzzle puzzle = Puzzle.make(hour24, minute, false, -1, new Random(), kind);
        String expression = puzzle.minute;
        if (!puzzle.power.isEmpty()) expression += "^" + puzzle.power;
        expression += puzzle.tail;
        String line = puzzle.hour + "\n" + expression;

        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.puzzle_clock_widget);
        views.setTextViewText(R.id.widget_clock, line);
        views.setTextViewText(R.id.widget_date,
                android.text.format.DateFormat.format("EEE, MMM d", c).toString());
        manager.updateAppWidget(id, views);
    }

    @Override public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        String action = intent.getAction();
        if (Intent.ACTION_TIME_TICK.equals(action)
                || Intent.ACTION_TIME_CHANGED.equals(action)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(action)
                || Intent.ACTION_DATE_CHANGED.equals(action)) {
            AppWidgetManager manager = AppWidgetManager.getInstance(context);
            int[] ids = manager.getAppWidgetIds(
                    new ComponentName(context, PuzzleClockWidget.class));
            for (int id : ids) update(context, manager, id);
        }
    }
}