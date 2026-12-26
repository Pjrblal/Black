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

public class MainActivity extends Activity {
    SharedPreferences prefs;
    ClockPreview preview;
    TextView styleLabel;
    final Handler handler = new Handler();
    final String[] styleNames = {"Varsity Inline", "Heavy Block", "Condensed"};
    final int[] styles = {0, 1, 2};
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
        subtitle.setText("VARSITY CLOCK STUDIO  •  TRANSPARENT DESIGN");
        subtitle.setTextColor(Color.LTGRAY);
        subtitle.setTextSize(10);
        root.addView(subtitle);

        preview = new ClockPreview();
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(-1, 0, 1f);
        pp.setMargins(0, dp(10), 0, dp(12));
        root.addView(preview, pp);

        TextView fontTitle = label("CLOCK STYLE");
        root.addView(fontTitle);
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

        TextView note = label("No AM/PM • No wallpaper • Clock artwork has no painted background");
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

    int dp(int x) {
        return (int)(x * getResources().getDisplayMetrics().density + 0.5f);
    }

    TextView label(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(Color.LTGRAY);
        t.setTextSize(13);
        return t;
    }

    Button button(String s) {
        Button b = new Button(this);
        b.setText(s);
        b.setTextColor(Color.WHITE);
        b.setTextSize(11);
        b.setAllCaps(false);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(40, 40, 44)));
        return b;
    }

    class ClockPreview extends View {
        final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        final Path textPath = new Path();

        ClockPreview() { super(MainActivity.this); setLayerType(View.LAYER_TYPE_SOFTWARE, null); }

        Typeface clockTypeface(int style) {
            if (style == 1) return Typeface.create("sans-serif-black", Typeface.BOLD);
            if (style == 2) return Typeface.create("sans-serif-condensed", Typeface.BOLD);
            return Typeface.create("sans-serif-condensed", Typeface.BOLD);
        }

        @Override protected void onDraw(Canvas c) {
            super.onDraw(c);
            // Intentionally do not paint a background: the clock artwork is transparent.
            float w = getWidth(), h = getHeight();
            Calendar now = Calendar.getInstance();
            String time = String.format(Locale.getDefault(), "%d:%02d",
                    (now.get(Calendar.HOUR) == 0 ? 12 : now.get(Calendar.HOUR)),
                    now.get(Calendar.MINUTE));

            int selected = Math.max(0, Math.min(styleNames.length - 1, prefs.getInt("font", 0)));
            float size = Math.min(w * 0.30f, h * 0.28f);
            paint.setTypeface(clockTypeface(selected));
            paint.setTextSize(size);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setStrokeJoin(Paint.Join.ROUND);

            // Thick athletic outline, white face, and fine inline detail emulate varsity lettering.
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(dp(2), size * 0.055f));
            paint.setColor(Color.rgb(15, 15, 18));
            c.drawText(time, w / 2f, h * 0.46f, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.WHITE);
            c.drawText(time, w / 2f, h * 0.46f, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(dp(1), size * 0.012f));
            paint.setColor(Color.rgb(95, 95, 100));
            c.drawText(time, w / 2f, h * 0.46f, paint);
            paint.setStyle(Paint.Style.FILL);

            if (prefs.getBoolean("showDate", true)) {
                String date = android.text.format.DateFormat.format("EEE, MMM d", now).toString().toUpperCase(Locale.getDefault());
                float dateSize = Math.max(dp(13), size * 0.19f);
                paint.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
                paint.setTextSize(dateSize);
                paint.setTextAlign(Paint.Align.CENTER);
                paint.setColor(Color.WHITE);
                float baseline = h * 0.58f;

                // Distressed horizontal-streak display treatment, clipped to the date glyphs.
                textPath.reset();
                paint.getTextPath(date, 0, date.length(), w / 2f - paint.measureText(date) / 2f, baseline, textPath);
                c.save();
                c.clipPath(textPath);
                c.drawText(date, w / 2f, baseline, paint);
                paint.setColor(Color.rgb(12, 12, 14));
                paint.setStrokeWidth(Math.max(1f, dateSize * 0.045f));
                paint.setStyle(Paint.Style.STROKE);
                float left = w * 0.15f, right = w * 0.85f;
                for (int i = 0; i < 9; i++) {
                    float y = baseline - dateSize * 0.78f + i * dateSize * 0.105f;
                    float inset = (i % 3) * dateSize * 0.32f;
                    c.drawLine(left + inset, y, right - inset * 0.65f, y, paint);
                }
                paint.setStyle(Paint.Style.FILL);
                c.restore();
            }
        }
    }
}