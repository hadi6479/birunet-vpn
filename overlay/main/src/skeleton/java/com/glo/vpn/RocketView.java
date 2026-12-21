package com.glo.vpn;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

import java.util.Random;

/**
 * The big connect button: a rocket inside a glowing ring.
 * IDLE: rocket rests, dim ring. CONNECTING: rocket shakes, flame + smoke, ring spins.
 * CONNECTED: rocket blasts off, comes back flying with stars streaming past, ring glows.
 */
public class RocketView extends View {

    public static final int IDLE = 0, CONNECTING = 1, CONNECTED = 2;

    private static final int BLUE = 0xFF1E7BFF, CYAN = 0xFF00D1FF, ORANGE = 0xFFFFB020, GREEN = 0xFF22D38A;

    private int state = IDLE;
    private float t;                 // seconds since start
    private float launchT = -1;      // seconds since launch began
    private float lastFrame;
    private final Random rnd = new Random();

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();
    private final Matrix m = new Matrix();

    private final float[] sx = new float[40], sy = new float[40], ss = new float[40];
    private final float[] px = new float[18], py = new float[18], pr = new float[18], pa = new float[18];
    private int puff;

    private final ValueAnimator loop;
    private BlurMaskFilter ringBlur, flameBlur;
    private float blurFor = -1;

    public RocketView(Context c) {
        this(c, null);
    }

    public RocketView(Context c, AttributeSet a) {
        super(c, a);
        setLayerType(LAYER_TYPE_SOFTWARE, null);  // for blur glow
        for (int i = 0; i < sx.length; i++) {
            sx[i] = rnd.nextFloat();
            sy[i] = rnd.nextFloat();
            ss[i] = 0.4f + rnd.nextFloat();
        }
        loop = ValueAnimator.ofFloat(0, 1);
        loop.setDuration(1000);
        loop.setRepeatCount(ValueAnimator.INFINITE);
        loop.setInterpolator(new LinearInterpolator());
        loop.addUpdateListener(an -> {
            float dt = Math.min(0.05f, Math.max(0f, (System.nanoTime() / 1e9f) - lastFrame));
            lastFrame = System.nanoTime() / 1e9f;
            step(dt);
            invalidate();
        });
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        lastFrame = System.nanoTime() / 1e9f;
        loop.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        loop.cancel();
        super.onDetachedFromWindow();
    }

    public void setState(int s) {
        if (s == state) return;
        if (s == CONNECTED && state != CONNECTED) launchT = 0;
        if (s != CONNECTED) launchT = -1;
        state = s;
        invalidate();
    }

    private void step(float dt) {
        t += dt;
        if (launchT >= 0) launchT += dt;
        float speed = state == CONNECTED ? 0.9f : state == CONNECTING ? 0.35f : 0.03f;
        for (int i = 0; i < sx.length; i++) {
            sy[i] += dt * speed * ss[i];
            if (sy[i] > 1.1f) {
                sy[i] = -0.1f;
                sx[i] = rnd.nextFloat();
            }
        }
        // smoke puffs while the engine runs
        if (state != IDLE && rnd.nextFloat() < (state == CONNECTING ? 0.6f : 0.35f)) {
            int i = puff++ % px.length;
            px[i] = (rnd.nextFloat() - 0.5f) * 0.12f;
            py[i] = 0.30f;
            pr[i] = 0.03f + rnd.nextFloat() * 0.03f;
            pa[i] = 0.7f;
        }
        for (int i = 0; i < px.length; i++) {
            if (pa[i] <= 0) continue;
            py[i] += dt * (state == CONNECTED ? 0.9f : 0.25f);
            px[i] += (px[i] > 0 ? 1 : -1) * dt * 0.05f;
            pr[i] += dt * 0.06f;
            pa[i] -= dt * 0.9f;
        }
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        float cx = w / 2f, cy = h / 2f;
        float R = Math.min(w, h) / 2f;
        float ringR = R * 0.92f, discR = R * 0.80f;
        int accent = state == CONNECTED ? CYAN : state == CONNECTING ? ORANGE : 0xFF2A3B63;

        // outer glow
        glow.setStyle(Paint.Style.STROKE);
        glow.setStrokeWidth(R * 0.07f);
        glow.setColor(accent);
        glow.setAlpha(state == IDLE ? 40 : (int) (110 + 60 * Math.sin(t * 3)));
        if (blurFor != R) {
            blurFor = R;
            ringBlur = new BlurMaskFilter(R * 0.12f, BlurMaskFilter.Blur.NORMAL);
            flameBlur = new BlurMaskFilter(R * 0.62f * 0.12f, BlurMaskFilter.Blur.NORMAL);
        }
        glow.setMaskFilter(ringBlur);
        c.drawCircle(cx, cy, ringR, glow);

        // ring: spinning sweep while connecting, solid while connected
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(R * 0.035f);
        p.setMaskFilter(null);
        if (state == CONNECTING) {
            SweepGradient sg = new SweepGradient(cx, cy, new int[]{0x00FFB020, ORANGE, CYAN, 0x0000D1FF}, new float[]{0f, 0.45f, 0.8f, 1f});
            m.setRotate((t * 300) % 360, cx, cy);
            sg.setLocalMatrix(m);
            p.setShader(sg);
        } else if (state == CONNECTED) {
            SweepGradient sg = new SweepGradient(cx, cy, new int[]{BLUE, CYAN, GREEN, CYAN, BLUE}, null);
            m.setRotate((t * 40) % 360, cx, cy);
            sg.setLocalMatrix(m);
            p.setShader(sg);
        } else {
            p.setShader(null);
            p.setColor(0xFF22345A);
        }
        c.drawCircle(cx, cy, ringR, p);
        p.setShader(null);

        // tick marks
        p.setStrokeWidth(R * 0.012f);
        for (int i = 0; i < 60; i++) {
            double a = Math.toRadians(i * 6);
            float r1 = R * 0.985f, r2 = i % 5 == 0 ? R * 0.955f : R * 0.97f;
            p.setColor(i % 5 == 0 ? 0x664FA3FF : 0x334FA3FF);
            c.drawLine(cx + (float) Math.cos(a) * r1, cy + (float) Math.sin(a) * r1,
                    cx + (float) Math.cos(a) * r2, cy + (float) Math.sin(a) * r2, p);
        }

        // inner disc (everything inside is clipped)
        p.setStyle(Paint.Style.FILL);
        p.setShader(new RadialGradient(cx, cy * 0.85f, discR * 1.2f,
                state == CONNECTED ? new int[]{0xFF153A7A, 0xFF071229} : new int[]{0xFF14233F, 0xFF070C18}, null, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, discR, p);
        p.setShader(null);

        c.save();
        path.reset();
        path.addCircle(cx, cy, discR, Path.Direction.CW);
        c.clipPath(path);

        // stars / speed lines
        for (int i = 0; i < sx.length; i++) {
            float x = cx - discR + sx[i] * discR * 2, y = cy - discR + sy[i] * discR * 2;
            p.setColor(Color.WHITE);
            if (state == CONNECTED) {
                p.setAlpha((int) (120 * ss[i]));
                p.setStrokeWidth(R * 0.012f);
                c.drawLine(x, y, x, y - R * 0.12f * ss[i], p);
            } else {
                p.setAlpha((int) (90 + 80 * Math.sin(t * 2 + i)));
                c.drawCircle(x, y, R * 0.008f * ss[i] + 1, p);
            }
        }

        // rocket position
        float rx = cx, ry = cy - R * 0.08f, scale = R * 0.62f;
        if (state == CONNECTING) {
            rx += (float) Math.sin(t * 55) * R * 0.012f;
            ry += (float) Math.cos(t * 47) * R * 0.008f;
        } else if (state == CONNECTED) {
            if (launchT >= 0 && launchT < 0.6f) {                 // blast off upwards
                float k = launchT / 0.6f;
                ry -= k * k * discR * 2.2f;
            } else if (launchT >= 0.6f && launchT < 1.6f) {       // fly back in from below
                float k = (launchT - 0.6f) / 1.0f;
                float e = 1 - (1 - k) * (1 - k) * (1 - k);
                ry += (1 - e) * discR * 2.0f;
            } else {                                             // cruising
                ry += (float) Math.sin(t * 2.2) * R * 0.03f;
                rx += (float) Math.sin(t * 1.3) * R * 0.015f;
            }
        } else {
            ry += (float) Math.sin(t * 1.5) * R * 0.01f;
        }

        // smoke
        for (int i = 0; i < px.length; i++) {
            if (pa[i] <= 0) continue;
            p.setColor(0xFFB8C6E6);
            p.setAlpha((int) (Math.max(0, pa[i]) * 120));
            c.drawCircle(rx + px[i] * R, ry + py[i] * R, pr[i] * R, p);
        }

        drawRocket(c, rx, ry, scale);
        c.restore();
    }

    private void drawRocket(Canvas c, float x, float y, float s) {
        // flame
        if (state != IDLE) {
            float fl = s * (state == CONNECTED ? 0.75f : 0.5f) * (0.85f + rnd.nextFloat() * 0.3f);
            float top = y + s * 0.42f;
            path.reset();
            path.moveTo(x - s * 0.13f, top);
            path.quadTo(x - s * 0.10f, top + fl * 0.6f, x, top + fl);
            path.quadTo(x + s * 0.10f, top + fl * 0.6f, x + s * 0.13f, top);
            path.close();
            glow.setStyle(Paint.Style.FILL);
            glow.setColor(ORANGE);
            glow.setAlpha(200);
            glow.setMaskFilter(flameBlur);
            c.drawPath(path, glow);
            p.setShader(new LinearGradient(x, top, x, top + fl, new int[]{0xFFFFFFFF, 0xFFFFE066, 0xFFFF7A1A, 0x00FF4D00}, null, Shader.TileMode.CLAMP));
            c.drawPath(path, p);
            p.setShader(null);
        }

        // fins
        p.setColor(BLUE);
        path.reset();
        path.moveTo(x - s * 0.17f, y + s * 0.05f);
        path.lineTo(x - s * 0.36f, y + s * 0.38f);
        path.lineTo(x - s * 0.17f, y + s * 0.32f);
        path.close();
        path.moveTo(x + s * 0.17f, y + s * 0.05f);
        path.lineTo(x + s * 0.36f, y + s * 0.38f);
        path.lineTo(x + s * 0.17f, y + s * 0.32f);
        path.close();
        c.drawPath(path, p);

        // body
        path.reset();
        path.moveTo(x, y - s * 0.62f);
        path.cubicTo(x + s * 0.26f, y - s * 0.40f, x + s * 0.22f, y + s * 0.20f, x + s * 0.15f, y + s * 0.42f);
        path.lineTo(x - s * 0.15f, y + s * 0.42f);
        path.cubicTo(x - s * 0.22f, y + s * 0.20f, x - s * 0.26f, y - s * 0.40f, x, y - s * 0.62f);
        path.close();
        p.setShader(new LinearGradient(x - s * 0.25f, y, x + s * 0.25f, y, new int[]{0xFFFFFFFF, 0xFFDDE6F7, 0xFF9FB0D0}, null, Shader.TileMode.CLAMP));
        c.drawPath(path, p);
        p.setShader(null);

        // nose cone
        path.reset();
        path.moveTo(x, y - s * 0.62f);
        path.cubicTo(x + s * 0.13f, y - s * 0.53f, x + s * 0.19f, y - s * 0.44f, x + s * 0.21f, y - s * 0.36f);
        path.lineTo(x - s * 0.21f, y - s * 0.36f);
        path.cubicTo(x - s * 0.19f, y - s * 0.44f, x - s * 0.13f, y - s * 0.53f, x, y - s * 0.62f);
        path.close();
        p.setColor(state == CONNECTED ? CYAN : BLUE);
        c.drawPath(path, p);

        // window
        p.setColor(0xFF0A1224);
        c.drawCircle(x, y - s * 0.12f, s * 0.11f, p);
        p.setShader(new RadialGradient(x - s * 0.03f, y - s * 0.15f, s * 0.1f,
                state == IDLE ? new int[]{0xFF6E8BC0, 0xFF22345A} : new int[]{0xFFB5F3FF, CYAN}, null, Shader.TileMode.CLAMP));
        c.drawCircle(x, y - s * 0.12f, s * 0.08f, p);
        p.setShader(null);

        // nozzle
        p.setColor(0xFF2A3B63);
        rect.set(x - s * 0.12f, y + s * 0.38f, x + s * 0.12f, y + s * 0.46f);
        c.drawRoundRect(rect, s * 0.03f, s * 0.03f, p);

    }
}
