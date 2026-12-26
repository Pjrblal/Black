package c.puzzle;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.widget.RemoteViews;
import java.util.Calendar;
import java.util.Locale;
import java.util.Random;

/** A transparent clock widget. Samsung lock-screen placement depends on LockStar/One UI support. */
public class PuzzleClockWidget extends AppWidgetProvider {
    @Override public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) update(context, manager, id);
    }

    static void update(Context context, AppWidgetManager manager, int id) {
        Calendar c = Calendar.getInstance();
        int hour = c.get(Calendar.HOUR);
        if (hour == 0) hour = 12;
        int minute = c.get(Calendar.MINUTE);
        int interval = context.getSharedPreferences("clock", Context.MODE_PRIVATE)
                .getInt("cycleMinutes", 2);
        interval = Math.max(1, Math.min(10, interval));
        int kind = (int)((System.currentTimeMillis() / (interval * 60_000L)) % 5);
        String h = String.valueOf(hour);
        String m = String.format(Locale.getDefault(), "%02d", minute);
        String line;
        switch (kind) {
            case 1:
                int k = Math.min(10, minute);
                line = h + "\n" + Math.max(0, minute-k) + " + " + k;
                break;
            case 2:
                int sub = Math.min(10, 59-minute);
                line = h + "\n" + (minute+sub) + " − " + sub;
                break;
            case 3:
                int a = minute == 0 ? 0 : (minute % 2 == 0 ? 2 : 3);
                int b = a == 0 ? 1 : minute / a;
                line = h + "\n" + (a == 0 ? "0" : (minute % a == 0 ? a + " × " + b : m));
                break;
            case 4:
                if (minute >= 16) line = h + "\n" + "2⁴" + (minute == 16 ? "" : " + " + (minute-16));
                else line = h + "\n" + m;
                break;
            default:
                line = h + "\n" + m;
        }
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.puzzle_clock_widget);
        views.setTextViewText(R.id.widget_clock, line);
        views.setTextViewText(R.id.widget_date,
                android.text.format.DateFormat.format("EEE, MMM d", c).toString());
        manager.updateAppWidget(id, views);
    }

    @Override public void onReceive(Context context, android.content.Intent intent) {
        super.onReceive(context, intent);
        String action = intent.getAction();
        if (IntentActions.isClockAction(action)) {
            AppWidgetManager manager = AppWidgetManager.getInstance(context);
            for (int id : manager.getAppWidgetIds(new android.content.ComponentName(context, PuzzleClockWidget.class)))
                update(context, manager, id);
        }
    }

    private static final class IntentActions {
        static boolean isClockAction(String a) {
            return android.content.Intent.ACTION_TIME_TICK.equals(a)
                    || android.content.Intent.ACTION_TIME_CHANGED.equals(a)
                    || android.content.Intent.ACTION_TIMEZONE_CHANGED.equals(a)
                    || android.content.Intent.ACTION_DATE_CHANGED.equals(a);
        }
    }
}