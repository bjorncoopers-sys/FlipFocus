package com.flipfocus;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;

/** Two split-flap cards on true black. Redraws only when something changes. */
final class FlipView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF card = new RectF();
    private final String[] now = {"00", "00"}, old = {"00", "00"};
    private final float[] progress = {1f, 1f};
    private final ValueAnimator[] anim = new ValueAnimator[2];
    private String caption = "", footer = "";
    private boolean night;
    private int shiftX, shiftY;

    FlipView(Context c) {
        super(c);
        setBackgroundColor(Color.BLACK);
        paint.setTextAlign(Paint.Align.CENTER);
    }

    void show(String left, String right, String top, String bottom,
              boolean animateLeft, boolean animateRight) {
        boolean changed = !top.equals(caption) || !bottom.equals(footer);
        caption = top;
        footer = bottom;
        changed |= set(0, left, animateLeft);
        changed |= set(1, right, animateRight);
        setContentDescription(top + " " + left + " " + right);
        if (changed) invalidate();
    }

    void setNight(boolean on) {
        if (night == on) return;
        night = on;
        invalidate();
    }

    /** Burn-in protection: nudge the picture a few pixels each minute. */
    void shift(long minute) {
        float d = getResources().getDisplayMetrics().density;
        int x = Math.round((Math.abs(minute % 12 - 6) - 3) * 2 * d);
        int y = Math.round((Math.abs(minute / 12 % 12 - 6) - 3) * 2 * d);
        if (x == shiftX && y == shiftY) return;
        shiftX = x;
        shiftY = y;
        invalidate();
    }

    private boolean set(int i, String value, boolean animate) {
        if (value.equals(now[i])) return false;
        if (anim[i] != null) anim[i].cancel();
        old[i] = now[i];
        now[i] = value;
        progress[i] = 1f;
        if (animate && isShown()) {
            ValueAnimator a = ValueAnimator.ofFloat(0f, 1f).setDuration(280);
            a.addUpdateListener(v -> {
                progress[i] = (float) v.getAnimatedValue();
                invalidate();
            });
            anim[i] = a;
            progress[i] = 0f;
            a.start();
        }
        return true;
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        boolean wide = w > h;
        float size = wide ? Math.min(w * 0.4f, h * 0.62f) : Math.min(w * 0.66f, h * 0.33f);
        float gap = size * 0.08f;
        float cx = w / 2 + shiftX, cy = h / 2 + shiftY;
        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? -1 : 1;
            float x = wide ? cx + side * (size + gap) / 2 : cx;
            float y = wide ? cy : cy + side * (size + gap) / 2;
            card.set(x - size / 2, y - size / 2, x + size / 2, y + size / 2);
            drawCard(c, i);
        }
        float block = wide ? size / 2 : size + gap / 2;
        paint.setTypeface(Typeface.DEFAULT);
        paint.setTextSize(Math.min(w, h) * 0.042f);
        paint.setColor(night ? 0xFF5A1410 : 0xFF8A8A8A);
        c.drawText(caption, cx, Math.max(paint.getTextSize() * 1.5f, cy - block - gap), paint);
        c.drawText(footer, cx, Math.min(h - gap, cy + block + gap + paint.getTextSize()), paint);
    }

    private void drawCard(Canvas c, int i) {
        float p = progress[i];
        half(c, now[i], true, 1f);
        half(c, p < 1f ? old[i] : now[i], false, 1f);
        if (p < 0.5f) half(c, old[i], true, 1f - 2f * p);
        else if (p < 1f) half(c, now[i], false, 2f * p - 1f);
        paint.setColor(Color.BLACK);
        float line = Math.max(2f, card.height() * 0.008f);
        c.drawRect(card.left, card.centerY() - line / 2, card.right, card.centerY() + line / 2, paint);
    }

    private void half(Canvas c, String text, boolean top, float scale) {
        float mid = card.centerY();
        c.save();
        c.scale(1f, scale, card.centerX(), mid);
        c.clipRect(card.left, top ? card.top : mid, card.right, top ? mid : card.bottom);
        paint.setColor(night ? 0xFF0C0202 : 0xFF121212);
        float radius = card.width() * 0.08f;
        c.drawRoundRect(card, radius, radius, paint);
        paint.setColor(night ? 0xFF8C1F18 : 0xFFCFCFCF);
        paint.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        paint.setTextSize(card.height() * 0.72f);
        c.drawText(text, card.centerX(), mid - (paint.ascent() + paint.descent()) / 2, paint);
        c.restore();
    }
}
