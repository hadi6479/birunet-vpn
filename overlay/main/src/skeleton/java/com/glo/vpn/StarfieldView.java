package com.glo.vpn;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

import java.util.Random;

/** Full-screen background: twinkling stars that speed up into warp lines when connected. */
public class StarfieldView extends View {
    private static final int N = 90;
    private final float[] x = new float[N], y = new float[N], z = new float[N], tw = new float[N];
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Random rnd = new Random();
    private final ValueAnimator loop;
    private float speed = 0.01f, target = 0.01f, t;
    private long last;
    private int tint = 0xFFFFFFFF;

    public StarfieldView(Context c) {
        this(c, null);
    }

    public StarfieldView(Context c, AttributeSet a) {
        super(c, a);
        for (int i = 0; i < N; i++) {
            x[i] = rnd.nextFloat();
            y[i] = rnd.nextFloat();
            z[i] = 0.2f + rnd.nextFloat() * 0.8f;
            tw[i] = rnd.nextFloat() * 6.28f;
        }
        p.setStrokeCap(Paint.Cap.ROUND);
        loop = ValueAnimator.ofFloat(0, 1);
        loop.setDuration(1000);
        loop.setRepeatCount(ValueAnimator.INFINITE);
        loop.setInterpolator(new LinearInterpolator());
        loop.addUpdateListener(an -> {
            long now = System.nanoTime();
            float dt = last == 0 ? 0 : Math.min(0.05f, (now - last) / 1e9f);
            last = now;
            t += dt;
            speed += (target - speed) * Math.min(1, dt * 2.5f);
            for (int i = 0; i < N; i++) {
                y[i] += dt * speed * z[i];
                if (y[i] > 1.05f) {
                    y[i] = -0.05f;
                    x[i] = rnd.nextFloat();
                }
            }
            invalidate();
        });
    }

    /** 0 = idle, 1 = connecting, 2 = connected */
    public void setMode(int mode) {
        target = mode == 2 ? 0.55f : mode == 1 ? 0.12f : 0.01f;
        tint = mode == 2 ? 0xFF9FE8FF : mode == 1 ? 0xFFFFE0A8 : 0xFFFFFFFF;
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        last = 0;
        loop.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        loop.cancel();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        float d = getResources().getDisplayMetrics().density;
        for (int i = 0; i < N; i++) {
            float px = x[i] * w, py = y[i] * h;
            int a = (int) (40 + 120 * z[i] * (0.6f + 0.4f * Math.sin(t * 2 + tw[i])));
            p.setColor(tint);
            p.setAlpha(Math.max(0, Math.min(255, a)));
            float len = speed * z[i] * h * 0.09f;
            if (len > 2 * d) {
                p.setStrokeWidth(z[i] * 1.6f * d);
                c.drawLine(px, py, px, py - len, p);
            } else {
                c.drawCircle(px, py, z[i] * 1.3f * d, p);
            }
        }
    }
}
