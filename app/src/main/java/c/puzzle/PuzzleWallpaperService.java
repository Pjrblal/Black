package c.puzzle;

import android.service.wallpaper.WallpaperService;
import android.view.SurfaceHolder;
import android.graphics.*;
import android.net.Uri;
import android.text.format.DateFormat;
import java.util.Calendar;

public class PuzzleWallpaperService extends WallpaperService {
    @Override public Engine onCreateEngine() { return new ClockEngine(); }

    class ClockEngine extends Engine {
        boolean visible;
        final android.os.Handler handler = new android.os.Handler();
        final Runnable drawTask = new Runnable() { public void run() { draw(); } };
        Bitmap bg;
        String loaded = "";
        ClockEngine() { setTouchEventsEnabled(false); }
        @Override public void onVisibilityChanged(boolean v) { visible=v; if(v) draw(); else handler.removeCallbacks(drawTask); }
        @Override public void onSurfaceChanged(SurfaceHolder h,int f,int w,int height) { super.onSurfaceChanged(h,f,w,height); draw(); }
        @Override public void onDestroy() { visible=false; handler.removeCallbacks(drawTask); super.onDestroy(); }

        void draw() {
            handler.removeCallbacks(drawTask);
            if(!visible) return;
            SurfaceHolder holder=getSurfaceHolder();
            Canvas c=null;
            try {
                c=holder.lockCanvas();
                if(c!=null) {
                    int w=c.getWidth(), h=c.getHeight();
                    android.content.SharedPreferences pref=getSharedPreferences("clock", MODE_PRIVATE);
                    String uri=pref.getString("background","");
                    if(!uri.equals(loaded)) {
                        loaded=uri; bg=null;
                        if(!uri.isEmpty()) try { bg=BitmapFactory.decodeStream(getContentResolver().openInputStream(Uri.parse(uri))); } catch(Exception ignored) {}
                    }
                    Paint p=new Paint(3);
                    if(bg!=null) { c.drawBitmap(bg,null,new Rect(0,0,w,h),p); c.drawColor(0x55000000); }
                    else c.drawColor(Color.rgb(18,18,22));
                    String[] fonts={"sans-serif-light","sans-serif","serif","monospace","sans-serif-condensed"};
                    int fi=Math.max(0,Math.min(fonts.length-1,pref.getInt("font",0)));
                    p.setTypeface(Typeface.create(fonts[fi],Typeface.NORMAL));
                    p.setColor(Color.WHITE); p.setTextAlign(Paint.Align.CENTER); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1f,w/500f));
                    Calendar now=Calendar.getInstance();
                    String time=String.format(java.util.Locale.getDefault(), "%02d:%02d",now.get(Calendar.HOUR_OF_DAY),now.get(Calendar.MINUTE));
                    float size=Math.min(w*0.22f,h*0.14f); p.setTextSize(size);
                    c.drawText(time,w/2f,h*0.40f,p);
                    p.setStyle(Paint.Style.FILL); p.setAlpha(220); p.setTextSize(size*0.18f);
                    if(pref.getBoolean("showDate",true)) c.drawText(DateFormat.format("EEEE, d MMMM",now).toString(),w/2f,h*0.46f,p);
                }
            } catch(Exception ignored) { }
            finally { if(c!=null) holder.unlockCanvasAndPost(c); }
            handler.postDelayed(drawTask,1000);
        }
    }
}
