package c.puzzle;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.*;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.widget.*;
import java.util.Calendar;
import java.util.Locale;

public class MainActivity extends Activity {
    SharedPreferences prefs;
    ClockPreview preview;
    TextView styleLabel;
    final Handler handler = new Handler();
    final String[] styleNames = {"Varsity Inline", "Double Outline", "Condensed"};
    final Runnable ticker = new Runnable() {
        @Override public void run() {
            if (preview != null) preview.invalidate();
            handler.postDelayed(this, 1000);
        }
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("clock", MODE_PRIVATE);
        getWindow().setStatusBarColor(Color.rgb(12, 12, 14));
        getWindow().setNavigationBarColor(Color.rgb(12, 12, 14));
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

    void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(12), dp(18), dp(18));
        root.setBackgroundColor(Color.rgb(12, 12, 14));

        TextView title = new TextView(this);
        title.setText("PuzzleClock");
        title.setTextColor(Color.WHITE);
        title.setTextSize(25);
        title.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        root.addView(title, new LinearLayout.LayoutParams(-1, dp(48)));

        TextView subtitle = new TextView(this);
        subtitle.setText("INLINE VARSITY  •  TRANSPARENT CLOCK ART");
        subtitle.setTextColor(Color.LTGRAY);
        subtitle.setTextSize(10);
        root.addView(subtitle);

        preview = new ClockPreview();
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(-1, 0, 1f);
        pp.setMargins(0, dp(10), 0, dp(12));
        root.addView(preview, pp);

        root.addView(label("CLOCK STYLE"));
        styleLabel = label("");
        root.addView(styleLabel);
        LinearLayout stylesRow = new LinearLayout(this);
        for (int i = 0; i < styleNames.length; i++) {
            final int index = i;
            Button b = button(styleNames[i]);
            b.setOnClickListener(v -> {
                prefs.edit().putInt("font", index).apply();
                refresh();
            });
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(0, dp(46), 1f);
            bp.setMargins(dp(2), dp(3), dp(2), dp(3));
            stylesRow.addView(b, bp);
        }
        root.addView(stylesRow);

        CheckBox date = new CheckBox(this);
        date.setText("Show date");
        date.setTextColor(Color.WHITE);
        date.setButtonTintList(android.content.res.ColorStateList.valueOf(Color.WHITE));
        date.setChecked(prefs.getBoolean("showDate", true));
        date.setOnCheckedChangeListener((v, checked) -> {
            prefs.edit().putBoolean("showDate", checked).apply();
            refresh();
        });
        root.addView(date);
        TextView note = label("12-hour time • No AM/PM • No wallpaper");
        note.setTextSize(11);
        note.setPadding(0, dp(8), 0, 0);
        root.addView(note);
        setContentView(root);
        refresh();
    }

    void refresh() {
        if (preview != null) preview.invalidate();
        if (styleLabel != null) {
            int selected = Math.max(0, Math.min(styleNames.length - 1, prefs.getInt("font", 0)));
            styleLabel.setText("Selected: " + styleNames[selected]);
        }
    }
    int dp(int x) { return (int)(x * getResources().getDisplayMetrics().density + 0.5f); }
    TextView label(String s) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextColor(Color.LTGRAY); t.setTextSize(13);
        return t;
    }
    Button button(String s) {
        Button b = new Button(this);
        b.setText(s); b.setTextColor(Color.WHITE); b.setTextSize(11); b.setAllCaps(false);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(40, 40, 44)));
        return b;
    }

    class ClockPreview extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        final Path glyphPath = new Path();
        ClockPreview() { super(MainActivity.this); setLayerType(View.LAYER_TYPE_SOFTWARE, null); }

        Typeface clockTypeface(int style) {
            // The reference uses tall, narrow, outlined athletic digits.
            if (style == 1) return Typeface.create("sans-serif", Typeface.NORMAL);
            if (style == 2) return Typeface.create("sans-serif-condensed", Typeface.BOLD);
            return Typeface.create("sans-serif-condensed", Typeface.NORMAL);
        }

        void drawInlineNumber(Canvas c, String text, float centerX, float baseline, float size, int style) {
            p.setTypeface(clockTypeface(style));
            p.setTextSize(size);
            p.setTextAlign(Paint.Align.CENTER);
            p.setStrokeJoin(Paint.Join.MITER);
            p.setStrokeCap(Paint.Cap.SQUARE);
            // Hollow varsity digit: white outer outline with a narrow dark inner keyline.
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(dp(2), size * 0.050f));
            p.setColor(Color.WHITE);
            c.drawText(text, centerX, baseline, p);
            p.setStrokeWidth(Math.max(1f, size * 0.014f));
            p.setColor(Color.rgb(12, 12, 14));
            c.drawText(text, centerX, baseline, p);
        }

        @Override protected void onDraw(Canvas c) {
            super.onDraw(c);
            // Keep the view's own canvas transparent; never draw a wallpaper or panel.
            float w = getWidth(), h = getHeight();
            Calendar now = Calendar.getInstance();
            int hour = now.get(Calendar.HOUR);
            if (hour == 0) hour = 12;
            String hh = Integer.toString(hour);
            String mm = String.format(Locale.getDefault(), "%02d", now.get(Calendar.MINUTE));
            int style = Math.max(0, Math.min(styleNames.length - 1, prefs.getInt("font", 0)));

            float numberSize = Math.min(w * 0.285f, h * 0.235f);
            float center = w / 2f;
            float topBaseline = h * 0.40f;
            float bottomBaseline = h * 0.63f;
            drawInlineNumber(c, hh, center, topBaseline, numberSize, style);
            drawInlineNumber(c, mm, center, bottomBaseline, numberSize, style);

            if (prefs.getBoolean("showDate", true)) {
                String date = android.text.format.DateFormat.format("EEEE, MMMM d", now)
                        .toString().toUpperCase(Locale.getDefault());
                float dateSize = Math.max(dp(12), Math.min(w * 0.052f, h * 0.050f));
                p.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
                p.setTextSize(dateSize);
                p.setTextAlign(Paint.Align.CENTER);
                p.setStyle(Paint.Style.FILL);
                p.setColor(Color.WHITE);
                float baseline = h * 0.705f;
                float measured = p.measureText(date);
                // Slightly compressed tracking keeps the date on one line like the reference.
                c.save();
                c.translate(center, baseline);
                c.scale(Math.min(1f, (w * 0.94f) / Math.max(1f, measured)), 1f);
                c.translate(-center, -baseline);
                p.getTextPath(date, 0, date.length(), center - measured / 2f, baseline, glyphPath);
                c.drawText(date, center, baseline, p);
                c.save();
                c.clipPath(glyphPath);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeCap(Paint.Cap.SQUARE);
                p.setStrokeWidth(Math.max(1f, dateSize * 0.065f));
                p.setColor(Color.rgb(12, 12, 14));
                // Dense irregular horizontal streaks clipped inside the date letters.
                for (int i = 0; i < 15; i++) {
                    float y = baseline - dateSize * 0.82f + i * dateSize * 0.105f;
                    float left = center - measured * 0.58f + (i % 4) * dateSize * 0.23f;
                    float right = center + measured * 0.58f - ((i + 1) % 5) * dateSize * 0.19f;
                    c.drawLine(left, y, right, y, p);
                }
                p.setStyle(Paint.Style.FILL);
                c.restore();
                c.restore();
            }
            p.setStyle(Paint.Style.FILL);
        }
    }
}