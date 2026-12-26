package c.puzzle;

import android.service.wallpaper.WallpaperService;
import android.view.SurfaceHolder;
import android.graphics.*;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import java.util.Calendar;
import java.util.Random;

public class PuzzleWallpaperService extends WallpaperService {
    @Override public Engine onCreateEngine() { return new ClockEngine(); }

    private final class ClockEngine extends Engine {
        private final Handler handler = new Handler(Looper.getMainLooper());
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        private final Random random = new Random();
        private boolean visible;
        private int lastKind = -1;
        private long lastPuzzleChange = 0;
        private Puzzle puzzle;
        private final Runnable drawTask = new Runnable() {
            @Override public void run() { if (visible) drawFrame(); }
        };

        ClockEngine() { getSurfaceHolder().setFormat(android.graphics.PixelFormat.TRANSLUCENT); }
        @Override public void onVisibilityChanged(boolean isVisible) {
            visible = isVisible;
            if (visible) drawFrame(); else handler.removeCallbacks(drawTask);
        }
        @Override public void onSurfaceChanged(SurfaceHolder holder, int format, int width, int height) {
            super.onSurfaceChanged(holder, format, width, height);
            if (visible) drawFrame();
        }
        @Override public void onSurfaceDestroyed(SurfaceHolder holder) {
            visible = false; handler.removeCallbacks(drawTask); super.onSurfaceDestroyed(holder);
        }
        @Override public void onDestroy() {
            visible = false; handler.removeCallbacks(drawTask); super.onDestroy();
        }

        private void drawFrame() {
            if (!visible) return;
            Calendar now = Calendar.getInstance();
            long time = now.getTimeInMillis();
            SharedPreferences prefs = getSharedPreferences("clock", MODE_PRIVATE);
            int interval = Math.max(1, Math.min(30, prefs.getInt("cycleMinutes", 2)));
            if (puzzle == null || time - lastPuzzleChange >= interval * 60_000L) {
                puzzle = Puzzle.make(now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), false, lastKind, random);
                lastKind = puzzle.kind;
                lastPuzzleChange = time;
            }
            SurfaceHolder holder = getSurfaceHolder();
            Canvas c = null;
            try {
                c = holder.lockCanvas();
                if (c == null) return;
                c.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR);
                float w = c.getWidth(), h = c.getHeight(), cx = w / 2f;
                int style = Math.max(0, Math.min(19, prefs.getInt("clockStyle", 0)));
                float size = Math.min(w * .29f, h * .115f);
                float y1 = h * .465f, y2 = h * .585f;
                drawOutline(c, puzzle.hour, cx, y1, size, style);
                drawOutline(c, puzzle.minute, cx, y2, size, style);
                if (!puzzle.power.isEmpty()) {
                    p.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
                    p.setTextSize(size * .32f); p.setTextAlign(Paint.Align.LEFT);
                    p.setStyle(Paint.Style.FILL); p.setColor(Color.WHITE);
                    c.drawText(puzzle.power, cx + size * .34f, y2 - size * .48f, p);
                }
                if (!puzzle.tail.isEmpty()) {
                    p.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
                    p.setTextSize(size * .20f); p.setTextAlign(Paint.Align.CENTER);
                    p.setStyle(Paint.Style.FILL); p.setColor(Color.WHITE);
                    c.drawText(puzzle.tail, cx, y2 + size * .28f, p);
                }
                if (prefs.getBoolean("showDate", true)) {
                    String date = android.text.format.DateFormat.format("EEEE, MMMM d", now).toString();
                    float ds = Math.min(w * .045f, h * .020f);
                    p.setTypeface(prefs.getInt("dateStyle", 0) == 2
                        ? Typeface.create("sans-serif-condensed", Typeface.BOLD)
                        : Typeface.create("sans-serif", Typeface.BOLD));
                    p.setTextSize(ds); p.setTextAlign(Paint.Align.CENTER);
                    p.setStyle(Paint.Style.FILL); p.setColor(Color.WHITE);
                    float base = h * .635f, measured = p.measureText(date);
                    float scale = Math.min(1f, w * .92f / Math.max(1f, measured));
                    c.save(); c.translate(cx, base); c.scale(scale, 1f); c.translate(-cx, -base);
                    c.drawText(date, cx, base, p);
                    if (prefs.getInt("dateStyle", 0) == 0) {
                        Path path = new Path();
                        p.getTextPath(date, 0, date.length(), cx - measured / 2f, base, path);
                        c.save(); c.clipPath(path);
                        p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.SQUARE);
                        p.setStrokeWidth(Math.max(1f, ds * .075f)); p.setColor(Color.BLACK);
                        for (int i = 0; i < 13; i++) {
                            float yy = base - ds * .8f + i * ds * .12f;
                            c.drawLine(cx - measured * .55f + (i % 4) * ds * .3f, yy,
                                cx + measured * .55f - ((i + 1) % 4) * ds * .25f, yy, p);
                        }
                        p.setStyle(Paint.Style.FILL); c.restore();
                    }
                    c.restore();
                }
            } catch (RuntimeException ignored) {
                // Android can destroy or replace the wallpaper surface during lock-screen transitions.
            } finally {
                if (c != null) {
                    try { holder.unlockCanvasAndPost(c); } catch (RuntimeException ignored) {}
                }
            }
            handler.removeCallbacks(drawTask);
            handler.postDelayed(drawTask, 1000);
        }

        private void drawOutline(Canvas c, String text, float x, float y, float size, int style) {
            Typeface face;
            if (style == 7 || style == 15) face = Typeface.create("monospace", Typeface.BOLD);
            else if (style == 8 || style == 14 || style == 19) face = Typeface.create("sans-serif-light", Typeface.NORMAL);
            else if (style == 3 || style == 4 || style == 6 || style == 9 || style == 10 ||
                    style == 12 || style == 13 || style == 16 || style == 17 || style == 18)
                face = Typeface.create("sans-serif-condensed", Typeface.BOLD);
            else face = Typeface.create("sans-serif-condensed", Typeface.NORMAL);
            p.setTypeface(face); p.setTextSize(size); p.setTextAlign(Paint.Align.CENTER);
            p.setStrokeJoin(Paint.Join.MITER); p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(2f, size * .045f)); p.setColor(Color.WHITE);
            c.drawText(text, x, y, p);
            if (style == 0 || style == 1 || style == 2 || style == 5 || style == 11) {
                p.setStrokeWidth(Math.max(1f, size * .012f)); p.setColor(Color.BLACK);
                c.drawText(text, x, y, p);
            }
            p.setStyle(Paint.Style.FILL);
        }
    }
}