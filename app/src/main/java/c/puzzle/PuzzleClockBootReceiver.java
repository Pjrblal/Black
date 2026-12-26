package c.puzzle;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.provider.Settings;

/** Restarts the overlay after reboot only if the user previously enabled it. */
public class PuzzleClockBootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())
                && context.getSharedPreferences("clock", Context.MODE_PRIVATE)
                    .getBoolean("overlayEnabled", false)
                && Settings.canDrawOverlays(context)) {
            Intent service = new Intent(context, LockScreenClockService.class);
            if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(service);
            else context.startService(service);
        }
    }
}