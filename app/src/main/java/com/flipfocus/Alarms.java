package com.flipfocus;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/** One system alarm and one system-drawn countdown. No service, no wake lock. */
final class Alarms {
    static final String FIRE = "com.flipfocus.FIRE", TOGGLE = "com.flipfocus.TOGGLE";
    static final String[] NAMES = {"Focus", "Short break", "Long break"};
    private static final int ONGOING = 1, DONE = 2;

    private static PendingIntent broadcast(Context c, String action) {
        Intent i = new Intent(c, TimerReceiver.class).setAction(action);
        return PendingIntent.getBroadcast(c, action.hashCode(), i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static Notification.Builder builder(Context c, String channel) {
        PendingIntent open = PendingIntent.getActivity(c, 0,
                new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(c, channel)
                .setSmallIcon(R.drawable.ic_stat)
                .setContentIntent(open);
    }

    private static NotificationManager manager(Context c) {
        NotificationManager n = c.getSystemService(NotificationManager.class);
        n.createNotificationChannel(new NotificationChannel(
                "running", "Running timer", NotificationManager.IMPORTANCE_LOW));
        NotificationChannel done = new NotificationChannel(
                "done", "Timer finished", NotificationManager.IMPORTANCE_HIGH);
        done.enableVibration(true);
        n.createNotificationChannel(done);
        return n;
    }

    /** Saves state, then makes the alarm and notification match it. */
    static void apply(Context c, Pomodoro p) {
        Store.save(c, p);
        AlarmManager am = c.getSystemService(AlarmManager.class);
        NotificationManager n = manager(c);
        PendingIntent fire = broadcast(c, FIRE);
        am.cancel(fire);
        if (!p.running) {
            n.cancel(ONGOING);
            return;
        }
        n.cancel(DONE);
        if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, p.endAt, fire);
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, p.endAt, fire);
        }
        n.notify(ONGOING, builder(c, "running")
                .setContentTitle(NAMES[p.phase])
                .setOngoing(true)
                .setWhen(p.endAt)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                .addAction(new Notification.Action.Builder(null, "Pause",
                        broadcast(c, TOGGLE)).build())
                .build());
    }

    static void finishIfDue(Context c) {
        Pomodoro p = Store.load(c);
        int ended = p.phase;
        long now = System.currentTimeMillis();
        if (!p.completeIfDue(now, Store.day())) return;
        boolean auto = Store.prefs(c).getBoolean("auto", false);
        if (auto) p.start(now);
        apply(c, p);
        Notification.Builder b = builder(c, "done")
                .setContentTitle(NAMES[ended] + " finished")
                .setContentText("Next: " + NAMES[p.phase])
                .setAutoCancel(true);
        if (!auto) {
            b.addAction(new Notification.Action.Builder(null, "Start",
                    broadcast(c, TOGGLE)).build());
        }
        manager(c).notify(DONE, b.build());
    }

    static void toggle(Context c) {
        Pomodoro p = Store.load(c);
        long now = System.currentTimeMillis();
        if (p.running) p.pause(now);
        else p.start(now);
        apply(c, p);
    }
}
