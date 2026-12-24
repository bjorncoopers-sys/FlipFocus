package com.flipfocus;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.GestureDetector;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

public class MainActivity extends Activity {
    private FlipView view;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = this::render;
    private boolean timerPage, resumed;

    private final BroadcastReceiver system = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            keepScreen();
            render();
        }
    };
    // Held in a field: SharedPreferences keeps only a weak reference.
    private final SharedPreferences.OnSharedPreferenceChangeListener changed =
            (s, key) -> {
                handler.removeCallbacks(tick);
                handler.post(tick);
            };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        view = new FlipView(this);
        setContentView(view);
        timerPage = Store.prefs(this).getBoolean("page", false);
        WindowManager.LayoutParams lp = getWindow().getAttributes();
        lp.preferredRefreshRate = 60f;
        getWindow().setAttributes(lp);
        gestures();
    }

    @Override
    protected void onResume() {
        super.onResume();
        resumed = true;
        IntentFilter f = new IntentFilter();
        f.addAction(Intent.ACTION_TIME_TICK);
        f.addAction(Intent.ACTION_TIME_CHANGED);
        f.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        f.addAction(Intent.ACTION_POWER_CONNECTED);
        f.addAction(Intent.ACTION_POWER_DISCONNECTED);
        registerReceiver(system, f);
        Store.prefs(this).registerOnSharedPreferenceChangeListener(changed);
        keepScreen();
        render();
    }

    @Override
    protected void onPause() {
        resumed = false;
        handler.removeCallbacks(tick);
        unregisterReceiver(system);
        Store.prefs(this).unregisterOnSharedPreferenceChangeListener(changed);
        super.onPause();
    }

    @Override
    public void onWindowFocusChanged(boolean focus) {
        super.onWindowFocusChanged(focus);
        if (focus) {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    | View.SYSTEM_UI_FLAG_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION);
        }
    }

    private void keepScreen() {
        Intent b = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        boolean plugged = b != null && b.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
        if (plugged && Store.prefs(this).getBoolean("desk", true)) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        } else {
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
    }

    private void render() {
        handler.removeCallbacks(tick);
        if (!resumed) return;
        if (!timerPage) {
            Alarms.finishIfDue(this);
            ClockFace.draw(this, view);
            // While a timer runs, wake once more exactly when it ends.
            Pomodoro p = Store.load(this);
            if (p.running) handler.postDelayed(tick, p.remaining(System.currentTimeMillis()) + 20);
            return;
        }
        Alarms.finishIfDue(this);
        Pomodoro p = Store.load(this);
        long left = p.remaining(System.currentTimeMillis());
        long secs = (left + 999) / 1000;
        StringBuilder dots = new StringBuilder();
        for (int i = 0; i < 4; i++) dots.append(i < p.round ? "\u25CF " : "\u25CB ");
        long day = Store.day();
        view.setNight(ClockFace.isNight(this));
        view.shift(System.currentTimeMillis() / 60_000);
        view.show(two(secs / 60), two(secs % 60),
                Alarms.NAMES[p.phase] + (p.running ? "" : " \u00B7 tap to start"),
                dots + "  today " + p.todayOn(day) + " \u00B7 streak " + p.streakOn(day) + "d",
                true, false); // seconds snap instead of flipping, to save power
        if (p.running) handler.postDelayed(tick, left % 1000 + 10);
    }

    private static String two(long n) {
        return (n < 10 ? "0" : "") + n;
    }

    private void gestures() {
        GestureDetector g = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onDown(MotionEvent e) {
                return true;
            }

            @Override
            public boolean onSingleTapUp(MotionEvent e) {
                if (timerPage) {
                    askNotifications();
                    view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                    Alarms.toggle(MainActivity.this);
                    render();
                }
                return true;
            }

            @Override
            public void onLongPress(MotionEvent e) {
                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                if (timerPage) {
                    Pomodoro p = Store.load(MainActivity.this);
                    p.reset();
                    Alarms.apply(MainActivity.this, p);
                    render();
                } else {
                    settings();
                }
            }

            @Override
            public boolean onFling(MotionEvent a, MotionEvent b, float vx, float vy) {
                if (Math.abs(vx) > Math.abs(vy)) {
                    timerPage = !timerPage;
                    Store.prefs(MainActivity.this).edit().putBoolean("page", timerPage).apply();
                } else if (vy < 0) {
                    settings();
                } else if (timerPage) {
                    Pomodoro p = Store.load(MainActivity.this);
                    p.skip();
                    Alarms.apply(MainActivity.this, p);
                }
                render();
                return true;
            }
        });
        view.setOnTouchListener((v, e) -> g.onTouchEvent(e));
    }

    private void askNotifications() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
    }

    private void settings() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(20 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad, pad, pad);
        toggle(box, "24-hour clock", "h24", true);
        toggle(box, "Dim red at night (10 pm to 6 am)", "night", true);
        toggle(box, "Keep screen on while charging", "desk", true);
        toggle(box, "Auto-start next phase", "auto", false);

        TextView preset = new TextView(this);
        preset.setPadding(0, pad, 0, pad);
        preset.setTextSize(16);
        label(preset, Store.load(this).preset);
        preset.setOnClickListener(v -> {
            Pomodoro p = Store.load(this);
            p.preset = (p.preset + 1) % Pomodoro.PRESETS.length;
            p.reset();
            Alarms.apply(this, p);
            label(preset, p.preset);
        });
        box.addView(preset);

        TextView help = new TextView(this);
        help.setText("Swipe sideways: clock / timer\nTap: start or pause\nHold: reset timer\n"
                + "Swipe down: skip phase\nSwipe up: settings");
        box.addView(help);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(box);
        new AlertDialog.Builder(this).setTitle("Settings").setView(scroll)
                .setPositiveButton("Done", null)
                .setOnDismissListener(d -> {
                    keepScreen();
                    render();
                })
                .show();
    }

    private void label(TextView t, int i) {
        int[] m = Pomodoro.PRESETS[i];
        t.setText("Timer: " + m[0] + " / " + m[1] + " / " + m[2] + " min (tap to change)");
    }

    private void toggle(LinearLayout box, String text, String key, boolean fallback) {
        Switch s = new Switch(this);
        s.setText(text);
        s.setChecked(Store.prefs(this).getBoolean(key, fallback));
        s.setOnCheckedChangeListener((b, on) -> Store.prefs(this).edit().putBoolean(key, on).apply());
        box.addView(s);
    }
}
