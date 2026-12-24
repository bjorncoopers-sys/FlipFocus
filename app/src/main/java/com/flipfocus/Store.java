package com.flipfocus;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.TimeZone;

final class Store {
    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("flipfocus", Context.MODE_PRIVATE);
    }

    static long day() {
        long now = System.currentTimeMillis();
        return (now + TimeZone.getDefault().getOffset(now)) / 86_400_000L;
    }

    static Pomodoro load(Context c) {
        SharedPreferences s = prefs(c);
        Pomodoro p = new Pomodoro();
        p.preset = s.getInt("preset", 0);
        p.phase = s.getInt("phase", 0);
        p.round = s.getInt("round", 0);
        p.today = s.getInt("today", 0);
        p.streak = s.getInt("streak", 0);
        p.running = s.getBoolean("running", false);
        p.endAt = s.getLong("endAt", 0);
        p.lastDay = s.getLong("lastDay", 0);
        p.remaining = s.getLong("remaining", p.duration());
        return p;
    }

    static void save(Context c, Pomodoro p) {
        prefs(c).edit()
                .putInt("preset", p.preset).putInt("phase", p.phase)
                .putInt("round", p.round).putInt("today", p.today)
                .putInt("streak", p.streak).putBoolean("running", p.running)
                .putLong("endAt", p.endAt).putLong("lastDay", p.lastDay)
                .putLong("remaining", p.remaining)
                .apply();
    }
}
