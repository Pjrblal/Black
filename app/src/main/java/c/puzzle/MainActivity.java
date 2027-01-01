package c.puzzle;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.*;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.Calendar;
import java.util.Locale;
import java.util.Random;

public class MainActivity extends Activity {
    private SharedPreferences prefs;
    private ClockPreview preview;
    private TextView selectedLabel, puzzleHint;
    private final Handler handler = new Handler();
    private final Random random = new Random();
    private int lastKind = -1;
    private Puzzle puzzle;
    private final String[] clockNames = {
        "Varsity Outline", "Double Outline", "College Block", "Tall Athletic",
        "Slab Bold", "Inline Narrow", "Stencil", "Scoreboard", "Classic Thin",
        "Heavy Block", "Condensed", "Wide Outline", "Squared", "Jersey",
        "Minimal", "Digital", "Italic Sport", "Vintage", "Sharp", "Clean"
    };
    private final String[] dateNames = {"Distressed", "Bold Sans", "Condensed"};
    private long lastPuzzleChange = System.currentTimeMillis();
    private int lastMinute = -1;
    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            long now = System.currentTimeMillis();
            int interval = Math.max(1, Math.min(30, prefs.getInt("cycleMinutes", 2)));
            Calendar c = Calendar.getInstance();
            int currentMinute = c.get(Calendar.MINUTE);
            boolean cycle = puzzle == null || now - lastPuzzleChange >= interval * 60_000L;
            boolean minuteChanged = lastMinute != currentMinute;
            if (cycle) {
                puzzle = Puzzle.make(c.get(Calendar.HOUR_OF_DAY), currentMinute, false, lastKind, random);
                lastKind = puzzle.kind;
                lastPuzzleChange = now;
                lastMinute = currentMinute;
                refresh();
            } else if (minuteChanged) {
                // Keep the current puzzle style, but update its numbers to the real current time.
                puzzle = Puzzle.make(c.get(Calendar.HOUR_OF_DAY), currentMinute, false, lastKind, random, lastKind);
                lastMinute = currentMinute;
                refresh();
            } else if (preview != null) {
                preview.invalidate();
            }
            handler.postDelayed(this, 1000);
        }
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("clock", MODE_PRIVATE);
        getWindow().setStatusBarColor(Color.rgb(8, 8, 10));
        getWindow().setNavigationBarColor(Color.rgb(8, 8, 10));
        buildUi();
    }
    @Override protected void onResume() {
        super.onResume();
        handler.removeCallbacks(ticker);
        handler.post(ticker);
    }
    @Override protected void onPause() {
        handler.removeCallbacks(ticker);
        super.onPause();
    }

    private int dp(float n) {
        return (int)(n * getResources().getDisplayMetrics().density + 0.5f);
    }
    private TextView label(String text, int size) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(Color.rgb(205, 205, 210));
        t.setTextSize(size);
        return t;
    }
    private Button button(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(Color.WHITE);
        b.setTextSize(11);
        b.setAllCaps(false);
        b.setPadding(dp(3), dp(2), dp(3), dp(2));
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(40, 40, 44)));
        return b;
    }
    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(12), dp(18), dp(22));
        root.setBackgroundColor(Color.rgb(8, 8, 10));
        scroll.addView(root);

        TextView title = label("PuzzleClock", 27);
        title.setTextColor(Color.WHITE);
        title.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        root.addView(title, new LinearLayout.LayoutParams(-1, dp(44)));
        root.addView(label("CLOCK DESIGN STUDIO  •  TRANSPARENT CLOCK ART", 10));

        preview = new ClockPreview();
        preview.setContentDescription("Tap to cycle puzzle clock representations");
        preview.setOnClickListener(v -> nextPuzzle());
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(-1, dp(300));
        pp.setMargins(0, dp(10), 0, dp(12));
        root.addView(preview, pp);

        puzzleHint = label("Tap the clock to change its puzzle representation", 12);
        puzzleHint.setTextColor(Color.WHITE);
        puzzleHint.setGravity(Gravity.CENTER);
        root.addView(puzzleHint, new LinearLayout.LayoutParams(-1, dp(34)));
        TextView lockNote = label("The clock overlay uses a transparent layer and does not replace your wallpaper. Lock-screen visibility depends on Android/One UI.", 11);
        lockNote.setTextColor(Color.rgb(230, 190, 130));
        lockNote.setPadding(0, dp(8), 0, dp(8));
        root.addView(lockNote, new LinearLayout.LayoutParams(-1, -2));

        Button interval = button("Puzzle change interval: " + prefs.getInt("cycleMinutes", 2) + " min");
        interval.setOnClickListener(v -> {
            final int[] values = {1, 2, 3, 5, 10};
            final String[] labels = {"Every 1 minute", "Every 2 minutes", "Every 3 minutes", "Every 5 minutes", "Every 10 minutes"};
            new android.app.AlertDialog.Builder(MainActivity.this)
                .setTitle("Automatic puzzle change")
                .setItems(labels, (dialog, which) -> {
                    prefs.edit().putInt("cycleMinutes", values[which]).apply();
                    interval.setText("Puzzle change interval: " + values[which] + " min");
                }).show();
        });
        root.addView(interval, new LinearLayout.LayoutParams(-1, dp(44)));

        Button preciseUpdates = button("Enable precise minute updates");
        preciseUpdates.setOnClickListener(v -> {
            if (android.os.Build.VERSION.SDK_INT >= 31) {
                android.app.AlarmManager alarms = (android.app.AlarmManager) getSystemService(ALARM_SERVICE);
                if (alarms != null && !alarms.canScheduleExactAlarms()) {
                    try {
                        startActivity(new android.content.Intent(
                                android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                android.net.Uri.parse("package:" + getPackageName())));
                    } catch (Exception ex) {
                        startActivity(new android.content.Intent(
                                android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                android.net.Uri.parse("package:" + getPackageName())));
                    }
                } else {
                    PuzzleClockWidget.scheduleNextMinute(MainActivity.this);
                    PuzzleClockWidget.updateAll(MainActivity.this);
                    Toast.makeText(MainActivity.this, "Minute-aligned updates enabled", Toast.LENGTH_SHORT).show();
                }
            } else {
                PuzzleClockWidget.scheduleNextMinute(MainActivity.this);
                PuzzleClockWidget.updateAll(MainActivity.this);
                Toast.makeText(MainActivity.this, "Minute-aligned updates enabled", Toast.LENGTH_SHORT).show();
            }
        });
        root.addView(preciseUpdates, new LinearLayout.LayoutParams(-1, dp(44)));

        Button lockOverlay = button(prefs.getBoolean("overlayEnabled", false)
                ? "Lock-screen clock overlay: ON" : "Enable lock-screen clock overlay");
        lockOverlay.setOnClickListener(v -> {
            if (prefs.getBoolean("overlayEnabled", false)) {
                prefs.edit().putBoolean("overlayEnabled", false).apply();
                stopService(new android.content.Intent(MainActivity.this, LockScreenClockService.class));
                lockOverlay.setText("Enable lock-screen clock overlay");
                Toast.makeText(MainActivity.this, "Lock-screen clock overlay stopped", Toast.LENGTH_SHORT).show();
            } else {
                prefs.edit().putBoolean("overlayEnabled", true).apply();
                if (!android.provider.Settings.canDrawOverlays(MainActivity.this)) {
                    android.content.Intent permission = new android.content.Intent(
                            android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            android.net.Uri.parse("package:" + getPackageName()));
                    startActivity(permission);
                    Toast.makeText(MainActivity.this,
                            "Allow PuzzleClock to display over other apps, then return here",
                            Toast.LENGTH_LONG).show();
                } else {
                    startLockOverlay();
                    lockOverlay.setText("Lock-screen clock overlay: ON");
                }
            }
        });
        root.addView(lockOverlay, new LinearLayout.LayoutParams(-1, dp(48)));
        TextView overlayNote = label("Uses a transparent overlay and does not replace your wallpaper. Android/One UI may keep system security screens above overlays, so lock-screen visibility must be checked on this phone.", 10);
        overlayNote.setTextColor(Color.rgb(230, 190, 130));
        overlayNote.setPadding(0, dp(5), 0, dp(8));
        root.addView(overlayNote);

        Button lockStarGuide = button("Try adding PuzzleClock to LockStar");
        lockStarGuide.setOnClickListener(v -> new android.app.AlertDialog.Builder(MainActivity.this)
                .setTitle("PuzzleClock on the lock screen")
                .setMessage("1. Open Good Lock and choose LockStar.\\n\\n2. Enable Lock screen editing.\\n\\n3. Look for Widgets / Add widget and select PuzzleClock if it appears.\\n\\n4. Save the layout and lock the phone to test it.\\n\\nIf PuzzleClock is not listed, this One UI version is not exposing third-party widgets there. The transparent overlay option is a separate fallback and may be blocked by Samsung. Your wallpaper is not changed by either method.")
                .setPositiveButton("OK", null)
                .show());
        root.addView(lockStarGuide, new LinearLayout.LayoutParams(-1, dp(44)));

        root.addView(label("CHANGE CLOCK STYLE", 14));
        selectedLabel = label("", 11);
        root.addView(selectedLabel);
        GridLayout clockGrid = new GridLayout(this);
        clockGrid.setColumnCount(4);
        clockGrid.setUseDefaultMargins(false);
        for (int i = 0; i < clockNames.length; i++) {
            final int index = i;
            LinearLayout tile = new LinearLayout(this);
            tile.setOrientation(LinearLayout.VERTICAL);
            tile.setGravity(Gravity.CENTER);
            tile.setPadding(dp(2), dp(5), dp(2), dp(4));
            tile.setBackgroundTintList(null);
            TextView sample = new TextView(this);
            sample.setText("26");
            sample.setTextColor(Color.rgb(25, 25, 28));
            sample.setTextSize(24);
            sample.setGravity(Gravity.CENTER);
            sample.setTypeface(typefaceFor(index), typefaceStyleFor(index));
            if (index == 0 || index == 1 || index == 2 || index == 5 || index == 11)
                sample.setPaintFlags(sample.getPaintFlags() | Paint.SUBPIXEL_TEXT_FLAG);
            TextView name = new TextView(this);
            name.setText(clockNames[i]);
            name.setTextColor(Color.rgb(70, 70, 75));
            name.setTextSize(8);
            name.setGravity(Gravity.CENTER);
            tile.addView(sample, new LinearLayout.LayoutParams(-1, dp(40)));
            tile.addView(name, new LinearLayout.LayoutParams(-1, dp(22)));
            tile.setBackgroundColor(prefs.getInt("clockStyle", 0) == i ? Color.rgb(221, 210, 165) : Color.rgb(238, 238, 240));
            tile.setOnClickListener(v -> {
                prefs.edit().putInt("clockStyle", index).apply();
                refresh();
            });
            GridLayout.LayoutParams gp = new GridLayout.LayoutParams();
            gp.width = 0;
            gp.height = dp(66);
            gp.columnSpec = GridLayout.spec(i % 4, 1f);
            gp.rowSpec = GridLayout.spec(i / 4);
            gp.setMargins(dp(3), dp(3), dp(3), dp(3));
            clockGrid.addView(tile, gp);
        }
        root.addView(clockGrid);

        root.addView(label("DATE STYLE", 14));
        LinearLayout dateRow = new LinearLayout(this);
        for (int i = 0; i < dateNames.length; i++) {
            final int index = i;
            Button b = button(dateNames[i]);
            b.setOnClickListener(v -> {
                prefs.edit().putInt("dateStyle", index).apply();
                refresh();
            });
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(0, dp(44), 1f);
            bp.setMargins(dp(2), dp(3), dp(2), dp(3));
            dateRow.addView(b, bp);
        }
        root.addView(dateRow);

        CheckBox showDate = new CheckBox(this);
        showDate.setText("Show date");
        showDate.setTextColor(Color.WHITE);
        showDate.setButtonTintList(android.content.res.ColorStateList.valueOf(Color.WHITE));
        showDate.setChecked(prefs.getBoolean("showDate", true));
        showDate.setOnCheckedChangeListener((v, checked) -> {
            prefs.edit().putBoolean("showDate", checked).apply();
            refresh();
        });
        root.addView(showDate);

        Button reset = button("Reset puzzle to current time");
        reset.setOnClickListener(v -> {
            puzzle = null;
            lastKind = -1;
            refresh();
        });
        root.addView(reset, new LinearLayout.LayoutParams(-1, dp(44)));

        TextView note = label("12-hour time • No AM/PM • Transparent clock artwork • Auto puzzle in preview", 10);
        note.setPadding(0, dp(8), 0, 0);
        root.addView(note);
        setContentView(scroll);
        refresh();
    }

    private Typeface typefaceFor(int style) {
        switch (style) {
            case 0: case 1: case 2: case 5: case 11:
                return Typeface.create("sans-serif-condensed", Typeface.NORMAL);
            case 3: case 6: case 9: case 13: case 16:
                return Typeface.create("sans-serif-condensed", Typeface.BOLD);
            case 4: case 7: case 15: case 18:
                return Typeface.create("monospace", Typeface.BOLD);
            case 8: case 14: case 19:
                return Typeface.create("sans-serif-light", Typeface.NORMAL);
            case 10: case 12: case 17:
                return Typeface.create("sans-serif", Typeface.BOLD);
            default: return Typeface.DEFAULT;
        }
    }
    private int typefaceStyleFor(int style) {
        return (style == 3 || style == 4 || style == 6 || style == 7 || style == 9 ||
                style == 10 || style == 12 || style == 13 || style == 15 || style == 16 ||
                style == 17 || style == 18) ? Typeface.BOLD : Typeface.NORMAL;
    }
    private void nextPuzzle() {
        Calendar c = Calendar.getInstance();
        puzzle = Puzzle.make(c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), false,
                lastKind, random);
        lastKind = puzzle.kind;
        lastPuzzleChange = System.currentTimeMillis();
        lastMinute = c.get(Calendar.MINUTE);
        refresh();
    }
    private void startLockOverlay() {
        android.content.Intent intent = new android.content.Intent(this, LockScreenClockService.class);
        if (android.os.Build.VERSION.SDK_INT >= 26) startForegroundService(intent);
        else startService(intent);
    }

    @Override protected void onPostResume() {
        super.onPostResume();
        if (prefs != null) {
            // Always refresh immediately when the app returns to the foreground.
            // Exact alarms are preferred, but keep a best-effort inexact alarm scheduled too.
            PuzzleClockWidget.updateAll(this);
            PuzzleClockWidget.scheduleNextMinute(this);

            if (android.os.Build.VERSION.SDK_INT >= 31) {
                android.app.AlarmManager alarms =
                        (android.app.AlarmManager) getSystemService(ALARM_SERVICE);
                boolean exactAllowed = alarms != null && alarms.canScheduleExactAlarms();
                if (!exactAllowed && !prefs.getBoolean("exactAlarmHelpShown", false)) {
                    prefs.edit().putBoolean("exactAlarmHelpShown", true).apply();
                    new android.app.AlertDialog.Builder(this)
                            .setTitle("Keep the clock updating")
                            .setMessage("Android may delay minute updates while the phone is idle unless exact alarms are allowed. Tap Enable to open the system setting, then allow alarms for PuzzleClock.")
                            .setPositiveButton("Enable", (dialog, which) -> {
                                try {
                                    startActivity(new android.content.Intent(
                                            android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                            android.net.Uri.parse("package:" + getPackageName())));
                                } catch (Exception ex) {
                                    startActivity(new android.content.Intent(
                                            android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                            android.net.Uri.parse("package:" + getPackageName())));
                                }
                            })
                            .setNegativeButton("Later", null)
                            .show();
                }
            }
            if (prefs.getBoolean("overlayEnabled", false)
                    && android.provider.Settings.canDrawOverlays(this)) startLockOverlay();
        }
    }

    private void refresh() {
        if (preview != null) preview.invalidate();
        if (selectedLabel != null) {
            int index = Math.max(0, Math.min(clockNames.length - 1, prefs.getInt("clockStyle", 0)));
            selectedLabel.setText("Selected: " + clockNames[index]);
        }
        if (puzzleHint != null) {
            puzzleHint.setText(puzzle == null ? "Tap the clock to change its puzzle representation"
                    : "Puzzle mode " + (puzzle.kind + 1) + "  •  Tap for another");
        }
    }

    private class ClockPreview extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        private final Path glyphs = new Path();
        ClockPreview() { super(MainActivity.this); setLayerType(View.LAYER_TYPE_SOFTWARE, null); }

        private Typeface clockTypeface(int style) {
            if (style == 7 || style == 15) return Typeface.create("monospace", Typeface.BOLD);
            if (style == 8 || style == 14 || style == 19) return Typeface.create("sans-serif-light", Typeface.NORMAL);
            if (style == 3 || style == 4 || style == 6 || style == 9 || style == 10 ||
                style == 12 || style == 13 || style == 16 || style == 17 || style == 18)
                return Typeface.create("sans-serif-condensed", Typeface.BOLD);
            return Typeface.create("sans-serif-condensed", Typeface.NORMAL);
        }

        private void outlineText(Canvas c, String s, float x, float y, float size, int style) {
            p.setTypeface(clockTypeface(style));
            p.setTextSize(size);
            p.setTextAlign(Paint.Align.CENTER);
            p.setStrokeJoin(Paint.Join.MITER);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(dp(2), size * (style == 1 ? 0.065f : 0.043f)));
            p.setColor(Color.WHITE);
            c.drawText(s, x, y, p);
            if (style == 1 || style == 2 || style == 5 || style == 11) {
                p.setStrokeWidth(Math.max(1f, size * 0.012f));
                p.setColor(Color.rgb(8, 8, 10));
                c.drawText(s, x, y, p);
            }
            p.setStyle(Paint.Style.FILL);
        }

        @Override protected void onDraw(Canvas c) {
            super.onDraw(c);
            float w = getWidth(), h = getHeight(), center = w / 2f;
            // No canvas background is painted: clock artwork remains transparent.
            Calendar now = Calendar.getInstance();
            int hour = now.get(Calendar.HOUR);
            if (hour == 0) hour = 12;
            String hh = String.valueOf(hour);
            String mm = String.format(Locale.getDefault(), "%02d", now.get(Calendar.MINUTE));
            String top = hh, bottom = mm, tail = "", power = "";
            if (puzzle != null) {
                top = puzzle.hour;
                bottom = puzzle.minute;
                tail = puzzle.tail;
                power = puzzle.power;
            }
            int style = Math.max(0, Math.min(clockNames.length - 1, prefs.getInt("clockStyle", 0)));
            float numberSize = Math.min(w * 0.31f, h * 0.30f);
            float topY = h * 0.43f, bottomY = h * 0.72f;
            outlineText(c, top, center, topY, numberSize, style);
            outlineText(c, bottom, center, bottomY, numberSize, style);

            if (!power.isEmpty()) {
                p.setTypeface(clockTypeface(style)); p.setTextSize(numberSize * 0.36f);
                p.setTextAlign(Paint.Align.LEFT); p.setStyle(Paint.Style.FILL); p.setColor(Color.WHITE);
                float bw = p.measureText(bottom);
                c.drawText(power, center + bw * 0.52f, bottomY - numberSize * 0.50f, p);
            }
            if (!tail.isEmpty()) {
                p.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
                p.setTextSize(numberSize * 0.19f); p.setTextAlign(Paint.Align.CENTER);
                p.setStyle(Paint.Style.FILL); p.setColor(Color.WHITE);
                c.drawText(tail, center, bottomY + numberSize * 0.28f, p);
            }

            if (prefs.getBoolean("showDate", true)) {
                String date = android.text.format.DateFormat.format("EEEE, MMMM d", now).toString();
                int dateStyle = prefs.getInt("dateStyle", 0);
                p.setTypeface(dateStyle == 2 ? Typeface.create("sans-serif-condensed", Typeface.BOLD)
                        : Typeface.create("sans-serif", Typeface.BOLD));
                p.setTextSize(Math.max(dp(12), Math.min(w * 0.050f, h * 0.045f)));
                p.setTextAlign(Paint.Align.CENTER); p.setStyle(Paint.Style.FILL); p.setColor(Color.WHITE);
                float base = h * 0.91f;
                float measured = p.measureText(date);
                float scale = Math.min(1f, w * 0.94f / Math.max(1f, measured));
                c.save(); c.translate(center, base); c.scale(scale, 1f); c.translate(-center, -base);
                c.drawText(date, center, base, p);
                if (dateStyle == 0) {
                    glyphs.reset();
                    p.getTextPath(date, 0, date.length(), center - measured / 2f, base, glyphs);
                    c.save(); c.clipPath(glyphs);
                    p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.SQUARE);
                    p.setStrokeWidth(Math.max(1f, p.getTextSize() * 0.07f)); p.setColor(Color.rgb(8, 8, 10));
                    for (int i = 0; i < 17; i++) {
                        float y = base - p.getTextSize() * 0.84f + i * p.getTextSize() * 0.10f;
                        float l = center - measured * 0.58f + (i % 5) * p.getTextSize() * 0.19f;
                        float r = center + measured * 0.58f - ((i + 2) % 5) * p.getTextSize() * 0.17f;
                        c.drawLine(l, y, r, y, p);
                    }
                    p.setStyle(Paint.Style.FILL); c.restore();
                }
                c.restore();
            }
        }
    }
}