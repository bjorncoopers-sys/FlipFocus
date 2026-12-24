package com.flipfocus;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class TimerReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        if (Alarms.TOGGLE.equals(i.getAction())) {
            Alarms.toggle(c);
            return;
        }
        // Alarm, reboot or app update: finish an overdue timer, otherwise re-arm it.
        Alarms.finishIfDue(c);
        Pomodoro p = Store.load(c);
        if (p.running) Alarms.apply(c, p);
    }
}
