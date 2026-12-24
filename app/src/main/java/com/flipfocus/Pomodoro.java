package com.flipfocus;

/** Timer state machine. Plain Java. Stores an end timestamp, so nothing has to tick. */
public final class Pomodoro {
    public static final int FOCUS = 0, SHORT = 1, LONG = 2;
    public static final int[][] PRESETS = {{25, 5, 15}, {50, 10, 20}, {15, 3, 10}};

    public int preset, phase = FOCUS, round, today, streak;
    public boolean running;
    public long endAt, remaining, lastDay;

    public Pomodoro() { remaining = duration(); }

    public long duration() { return PRESETS[preset][phase] * 60_000L; }

    public long remaining(long now) {
        return running ? Math.max(0, endAt - now) : remaining;
    }

    public void start(long now) {
        if (running) return;
        endAt = now + remaining;
        running = true;
    }

    public void pause(long now) {
        if (!running) return;
        remaining = remaining(now);
        running = false;
    }

    public void reset() {
        running = false;
        remaining = duration();
    }

    /** Moves to the next phase. A skipped focus block is not counted. */
    public void skip() {
        if (phase == FOCUS) {
            phase = SHORT;
        } else {
            if (phase == LONG) round = 0;
            phase = FOCUS;
        }
        reset();
    }

    /** Safe to call repeatedly; returns true only when a phase has just ended. */
    public boolean completeIfDue(long now, long day) {
        if (!running || now < endAt) return false;
        if (phase == FOCUS) {
            streak = lastDay == day ? streak : lastDay == day - 1 ? streak + 1 : 1;
            today = lastDay == day ? today + 1 : 1;
            lastDay = day;
            round++;
            phase = round >= 4 ? LONG : SHORT;
            reset();
        } else {
            skip();
        }
        return true;
    }

    public int todayOn(long day) { return lastDay == day ? today : 0; }

    public int streakOn(long day) { return day - lastDay <= 1 ? streak : 0; }
}
