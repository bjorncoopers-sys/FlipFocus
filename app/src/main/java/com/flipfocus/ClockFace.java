package com.flipfocus;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/** Shared by the app and the screensaver. */
final class ClockFace {
    static boolean isNight(Context c) {
        int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        return (h >= 22 || h < 6) && Store.prefs(c).getBoolean("night", true);
    }

    static void draw(Context c, FlipView view) {
        Date now = new Date();
        boolean h24 = Store.prefs(c).getBoolean("h24", true);
        Intent b = c.getApplicationContext()
                .registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        String battery = "";
        if (b != null) {
            int level = b.getIntExtra(BatteryManager.EXTRA_LEVEL, 0);
            int scale = b.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            battery = (level * 100 / Math.max(1, scale)) + "%";
        }
        view.setNight(isNight(c));
        view.shift(now.getTime() / 60_000);
        view.show(format(h24 ? "HH" : "hh", now), format("mm", now),
                format(h24 ? "EEE d MMM" : "EEE d MMM \u00B7 a", now), battery, true, true);
    }

    private static String format(String pattern, Date d) {
        return new SimpleDateFormat(pattern, Locale.getDefault()).format(d);
    }
}
