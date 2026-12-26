package c.puzzle;
import android.app.Activity;
import android.content.Context;
import android.graphics.*;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.view.View;
import java.util.*;

public class MainActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setShowWhenLocked(true); // stays visible over the lock screen
        setContentView(new Face(this));
    }

    static class Face extends View {
        final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Random random = new Random();
        Puzzle puzzle;
        long key = -1;
        final Runnable tick = new Runnable() {
            public void run() {
                if (refresh()) invalidate();
                postDelayed(this, 1000 - System.currentTimeMillis() % 1000);
            }
        };
        Face(Context c) {
            super(c);
            paint.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
            paint.setColor(Color.WHITE);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1f * getResources().getDisplayMetrics().density);
            setOnClickListener(v -> { key = -1; invalidate(); }); // tap = new puzzle
        }
        boolean refresh() {
            Calendar now = Calendar.getInstance();
            int h = now.get(Calendar.HOUR_OF_DAY), m = now.get(Calendar.MINUTE);
            boolean is24 = DateFormat.is24HourFormat(getContext());
            long k = h * 120 + m * 2 + (is24 ? 1 : 0);
            if (k == key) return false;
            key = k;
            puzzle = Puzzle.make(h, m, is24, puzzle == null ? -1 : puzzle.kind, random);
            return true;
        }
        float text(Canvas c, String s, float x, float y, float size) {
            paint.setTextSize(size);
            c.drawText(s, x, y, paint);
            return paint.measureText(s);
        }
        float width(String s, float size) { paint.setTextSize(size); return paint.measureText(s); }
        @Override protected void onDraw(Canvas c) {
            refresh();
            String main = puzzle.hour + ":" + puzzle.minute;
            float base = 100;
            float total = width(main, base) + width(puzzle.power, 45) + width(puzzle.tail, 28);
            float s = getWidth() * 0.9f / Math.max(total, width("00:00", base) * 1.2f);
            float x = (getWidth() - total * s) / 2, y = getHeight() * 0.38f;
            paint.setStyle(Paint.Style.STROKE); paint.setAlpha(255);
            x += text(c, main, x, y, base * s);
            paint.setStyle(Paint.Style.FILL); paint.setAlpha(160);
            x += text(c, puzzle.power, x, y - 45 * s, 45 * s);
            text(c, puzzle.tail, x, y, 28 * s);
            String date = DateFormat.format("EEEE, d MMMM", new Date()).toString();
            text(c, date, (getWidth() - width(date, 13 * s)) / 2, y + 30 * s, 13 * s);
        }
        @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); post(tick); }
        @Override protected void onDetachedFromWindow() { removeCallbacks(tick); super.onDetachedFromWindow(); }
        @Override protected void onWindowVisibilityChanged(int v) { super.onWindowVisibilityChanged(v); invalidate(); }
    }
}