package com.flipfocus;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.service.dreams.DreamService;

/** Flip clock screensaver: dim, and redraws once a minute. */
public class ClockDream extends DreamService {
    private FlipView view;
    private final BroadcastReceiver tick = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            ClockFace.draw(ClockDream.this, view);
        }
    };

    @Override
    public void onAttachedToWindow() {
        super.onAttachedToWindow();
        setFullscreen(true);
        setScreenBright(false);
        setInteractive(false);
        view = new FlipView(this);
        setContentView(view);
        registerReceiver(tick, new IntentFilter(Intent.ACTION_TIME_TICK));
        ClockFace.draw(this, view);
    }

    @Override
    public void onDetachedFromWindow() {
        unregisterReceiver(tick);
        super.onDetachedFromWindow();
    }
}
