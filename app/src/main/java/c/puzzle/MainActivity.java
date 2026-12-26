package c.puzzle;

import android.app.Activity;
import android.app.WallpaperManager;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.ComponentName;
import android.content.SharedPreferences;
import android.graphics.*;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.Calendar;

public class MainActivity extends Activity {
    static final int PICK_BG = 41;
    SharedPreferences prefs;
    Preview preview;
    TextView fontLabel, bgLabel;
    String[] fonts = {"sans-serif-light", "sans-serif", "serif", "monospace", "sans-serif-condensed"};
    String[] fontNames = {"Thin", "Modern", "Serif", "Digital", "Condensed"};

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("clock", MODE_PRIVATE);
        getWindow().setStatusBarColor(Color.BLACK);
        getWindow().setNavigationBarColor(Color.BLACK);
        buildUi();
    }

    void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(18), dp(18), dp(18));
        root.setBackgroundColor(Color.rgb(12,12,14));
        TextView title = new TextView(this);
        title.setText("Puzzle Clock");
        title.setTextColor(Color.WHITE); title.setTextSize(26);
        title.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(title, new LinearLayout.LayoutParams(-1, dp(48)));

        preview = new Preview();
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(-1, 0, 1f);
        pp.setMargins(0, dp(12), 0, dp(14));
        root.addView(preview, pp);

        TextView fontTitle = label("Clock font");
        root.addView(fontTitle);
        fontLabel = label("");
        root.addView(fontLabel);
        LinearLayout fontsRow = new LinearLayout(this);
        for (int i=0; i<fonts.length; i++) {
            final int index=i;
            Button b = button(fontNames[i]);
            b.setOnClickListener(v -> { prefs.edit().putInt("font", index).apply(); refresh(); });
            fontsRow.addView(b, new LinearLayout.LayoutParams(0, dp(46), 1f));
        }
        root.addView(fontsRow);

        LinearLayout actions = new LinearLayout(this);
        Button background = button("Choose photo");
        background.setOnClickListener(v -> chooseBackground());
        Button clear = button("No photo");
        clear.setOnClickListener(v -> { prefs.edit().remove("background").apply(); refresh(); });
        actions.addView(background, new LinearLayout.LayoutParams(0, dp(48), 1f));
        actions.addView(clear, new LinearLayout.LayoutParams(0, dp(48), 1f));
        root.addView(actions);

        CheckBox date = new CheckBox(this);
        date.setText("Show date"); date.setTextColor(Color.WHITE);
        date.setButtonTintList(android.content.res.ColorStateList.valueOf(Color.WHITE));
        date.setChecked(prefs.getBoolean("showDate", true));
        date.setOnCheckedChangeListener((v, checked) -> { prefs.edit().putBoolean("showDate", checked).apply(); refresh(); });
        root.addView(date);

        Button apply = button("Use on lock screen");
        apply.setTextSize(16);
        apply.setOnClickListener(v -> applyWallpaper());
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(-1, dp(54));
        ap.setMargins(0, dp(8), 0, 0);
        root.addView(apply, ap);
        setContentView(root);
        refresh();
    }

    void chooseBackground() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.setType("image/*"); i.addCategory(Intent.CATEGORY_OPENABLE);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(i, PICK_BG);
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == PICK_BG && result == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            try { getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION); } catch (Exception ignored) {}
            prefs.edit().putString("background", uri.toString()).apply();
            refresh();
        }
    }

    void applyWallpaper() {
        try {
            Intent i = new Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER);
            i.putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                    new ComponentName(this, PuzzleWallpaperService.class));
            startActivity(i);
        } catch (Exception e) {
            new AlertDialog.Builder(this).setMessage("This phone could not open the live wallpaper chooser. You can still design the clock in this app.").setPositiveButton("OK", null).show();
        }
    }

    void refresh() {
        if (preview != null) preview.invalidate();
        if (fontLabel != null) fontLabel.setText("Selected: " + fontNames[Math.max(0, Math.min(fonts.length-1, prefs.getInt("font",0)))]);
    }
    int dp(int x) { return (int)(x * getResources().getDisplayMetrics().density + 0.5f); }
    TextView label(String s) { TextView t=new TextView(this); t.setText(s); t.setTextColor(Color.LTGRAY); t.setTextSize(14); return t; }
    Button button(String s) { Button b=new Button(this); b.setText(s); b.setTextColor(Color.WHITE); b.setAllCaps(false); b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(40,40,44))); return b; }

    class Preview extends View {
        Paint p = new Paint(3);
        Bitmap bg;
        String loaded = "";
        Preview() { super(MainActivity.this); }
        @Override protected void onDraw(Canvas c) {
            super.onDraw(c);
            int w=getWidth(), h=getHeight();
            c.drawColor(Color.rgb(35,35,38));
            String u=prefs.getString("background","");
            if (!u.equals(loaded)) {
                loaded=u; bg=null;
                if (!u.isEmpty()) try { bg=BitmapFactory.decodeStream(getContentResolver().openInputStream(Uri.parse(u))); } catch(Exception ignored) {}
            }
            if(bg!=null) { p.setColor(Color.WHITE); p.setAlpha(255); c.drawBitmap(bg,null,new Rect(0,0,w,h),p); p.setColor(Color.WHITE); c.drawColor(0x55000000); }
            p.setColor(Color.WHITE); p.setTypeface(Typeface.create(fonts[Math.max(0,Math.min(fonts.length-1,prefs.getInt("font",0)))],Typeface.NORMAL));
            p.setTextAlign(Paint.Align.CENTER); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(dp(1.5f));
            Calendar now=Calendar.getInstance(); String time=String.format(java.util.Locale.getDefault(), "%02d:%02d", now.get(Calendar.HOUR_OF_DAY),now.get(Calendar.MINUTE));
            float size=Math.min(w*0.22f, h*0.27f); p.setTextSize(size);
            c.drawText(time,w/2f,h*0.48f,p);
            p.setStyle(Paint.Style.FILL); p.setAlpha(210); p.setTextSize(Math.max(dp(12),size*0.16f));
            if(prefs.getBoolean("showDate",true)) c.drawText(android.text.format.DateFormat.format("EEEE, MMMM d",now).toString(),w/2f,h*0.58f,p);
            p.setTextSize(dp(10)); p.setAlpha(150); c.drawText("LIVE CLOCK PREVIEW",w/2f,h-dp(18),p);
        }
    }
}
