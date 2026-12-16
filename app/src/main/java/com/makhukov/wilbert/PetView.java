package com.makhukov.wilbert;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

import java.util.ArrayList;
import java.util.Random;

/**
 * Сам Wilbert: дышит, качается, спит, ест, злится и млеет, когда его гладят.
 * Эмоции это отдельные кадры, без дорисовки поверх лица.
 */
public class PetView extends View {

    public static final int EMO_REST = 0;
    public static final int EMO_CALM = 1;
    public static final int EMO_HAPPY = 2;
    public static final int EMO_SAD = 3;
    public static final int EMO_ANGRY = 4;
    public static final int EMO_SMIRK = 5;
    public static final int EMO_SLEEP = 6;
    public static final int EMO_LOVE = 7;

    public interface Listener {
        void onDragStart(float rawX, float rawY);

        void onDrag(float rawX, float rawY);

        void onDragEnd(float vx, float vy);

        void onTap();

        void onPetStart();

        void onPetEnd();
    }

    private final Bitmap[] frames;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint shadow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint label = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint heartPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix fit = new Matrix();
    private final RectF srcRect = new RectF();
    private final RectF dstRect = new RectF();
    private final Path heartPath = new Path();
    private final ArrayList<Heart> hearts = new ArrayList<>();
    private final Random rnd = new Random();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final float dp;
    private final int slop;

    private Listener listener;
    private boolean asleep;
    private boolean hungry;
    private boolean charging;
    private boolean dragging;
    private boolean petting;
    private float happy;
    private long happyUntil;
    private long angryUntil;
    private long smirkUntil;
    private long calmUntil;
    private long sadUntil;
    private long nextBlink;
    private long blinkUntil;
    private long danceUntil;
    private int outfit;
    private int holiday;
    private int stage = 1;
    private long lastHeartAt;
    private long lastFrame = System.currentTimeMillis();
    private float downRawX;
    private float downRawY;
    private float lastMoveX;
    private float lastMoveY;
    private long lastMoveTime;
    private float dragVx;
    private float dragVy;

    private final Runnable longPress = new Runnable() {
        @Override
        public void run() {
            if (dragging || petting) return;
            petting = true;
            spawnHearts(4);
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            if (listener != null) listener.onPetStart();
            invalidate();
        }
    };

    public PetView(Context c, Bitmap[] frames) {
        super(c);
        this.frames = frames;
        this.dp = c.getResources().getDisplayMetrics().density;
        this.slop = ViewConfiguration.get(c).getScaledTouchSlop();
        shadow.setColor(0x3D000000);
        label.setTypeface(Typeface.DEFAULT);
        nextBlink = System.currentTimeMillis() + 3000;
        setContentDescription("Wilbert");
    }

    public void setListener(Listener l) {
        this.listener = l;
    }

    public void setAsleep(boolean v) {
        asleep = v;
        invalidate();
    }

    public void setHungry(boolean v) {
        hungry = v;
        invalidate();
    }

    public void setCharging(boolean v) {
        charging = v;
        invalidate();
    }

    public void setOutfit(int v) {
        outfit = v;
        invalidate();
    }

    public void setHoliday(int v) {
        holiday = v;
        invalidate();
    }

    public void setStage(int v) {
        stage = Math.max(1, Math.min(5, v));
        invalidate();
    }

    public void playHappy() {
        happy = 1f;
        happyUntil = System.currentTimeMillis() + 1900;
        angryUntil = 0;
        postInvalidateOnAnimation();
    }

    public void playAngry() {
        angryUntil = System.currentTimeMillis() + 2200;
        happyUntil = 0;
        postInvalidateOnAnimation();
    }

    public void playSmirk() {
        smirkUntil = System.currentTimeMillis() + 1700;
        postInvalidateOnAnimation();
    }

    public void playCalm() {
        calmUntil = System.currentTimeMillis() + 2200;
        postInvalidateOnAnimation();
    }

    public void playSad() {
        sadUntil = System.currentTimeMillis() + 2600;
        postInvalidateOnAnimation();
    }

    public void startDance() {
        danceUntil = System.currentTimeMillis() + 22000;
        postInvalidateOnAnimation();
    }

    private Bitmap frame() {
        long now = System.currentTimeMillis();
        int id;
        if (asleep) {
            id = EMO_SLEEP;
        } else if (petting) {
            id = EMO_LOVE;
        } else if (now < angryUntil) {
            id = EMO_ANGRY;
        } else if (now < happyUntil) {
            id = EMO_HAPPY;
        } else if (now < sadUntil) {
            id = EMO_SAD;
        } else if (now < calmUntil) {
            id = EMO_CALM;
        } else if (now < smirkUntil) {
            id = EMO_SMIRK;
        } else if (now < danceUntil) {
            id = EMO_HAPPY;
        } else if (hungry) {
            id = EMO_SAD;
        } else {
            id = EMO_REST;
            if (now >= nextBlink) {
                blinkUntil = now + 130;
                nextBlink = now + 2500 + (long) (rnd.nextFloat() * 4000);
            }
            if (now < blinkUntil) {
                id = EMO_SLEEP;
            }
        }
        Bitmap b = frames[id];
        if (b == null) b = frames[EMO_REST];
        return b;
    }

    private void spawnHearts(int count) {
        for (int i = 0; i < count; i++) {
            Heart h = new Heart();
            h.x = 0.22f + rnd.nextFloat() * 0.56f;
            h.y = 0.42f + rnd.nextFloat() * 0.25f;
            h.size = dp * (4.5f + rnd.nextFloat() * 4f);
            h.vy = -dp * (16f + rnd.nextFloat() * 14f);
            h.alpha = 235;
            h.rot = -12f + rnd.nextFloat() * 24f;
            h.spin = -40f + rnd.nextFloat() * 80f;
            hearts.add(h);
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        Bitmap bmp = frame();
        if (bmp == null) return;

        long now = System.currentTimeMillis();
        float dt = Math.min(0.1f, (now - lastFrame) / 1000f);
        lastFrame = now;
        happy = Math.max(0f, happy - dt * 1.7f);

        float t = (now % 100000L) / 1000f;
        boolean dancing = now < danceUntil && !asleep && !petting;
        float bob = (float) Math.sin(t * (asleep ? 1.1 : 2.1)) * dp * (asleep ? 2f : 3.2f);
        float breath = 1f + (float) Math.sin(t * 1.7) * 0.014f;
        float rot = asleep ? 7f : (float) Math.sin(t * 0.85) * 1.4f;
        if (petting) {
            bob = (float) Math.sin(t * 7.5) * dp * 1.3f;
            rot = (float) Math.sin(t * 9.5) * 2.4f;
        } else if (dancing) {
            bob = (float) Math.sin(t * 7f) * dp * 3.4f;
            rot = (float) Math.sin(t * 7f) * 4.5f;
        }

        float w = getWidth();
        float h = getHeight();
        float dw = w * 0.93f;
        float dh = dw * bmp.getHeight() / bmp.getWidth();
        float cx = w / 2f;
        float cy = h / 2f + bob;

        // тень
        canvas.save();
        canvas.translate(cx, h * 0.955f);
        canvas.scale(1f, 0.16f);
        canvas.drawCircle(0f, 0f, dw * 0.33f * (1f + happy * 0.06f), shadow);
        canvas.restore();

        // сам питомец
        paint.setAlpha(asleep ? 215 : 255);
        canvas.save();
        canvas.translate(cx, cy);
        canvas.rotate(rot);
        float sx = breath * (1f - 0.06f * happy);
        float sy = breath * (1f + 0.11f * happy);
        if (asleep) {
            sx *= 1.05f;
            sy *= 0.84f;
        }
        float st = 0.86f + (stage - 1) * 0.045f;
        sx *= st;
        sy *= st;
        canvas.scale(sx, sy);

        srcRect.set(0f, 0f, bmp.getWidth(), bmp.getHeight());
        dstRect.set(-dw / 2f, -dh / 2f, dw / 2f, dh / 2f);
        fit.setRectToRect(srcRect, dstRect, Matrix.ScaleToFit.CENTER);
        canvas.drawBitmap(bmp, fit, paint);
        drawLook(canvas, dw, dh);
        drawCrown(canvas, dw, dh);
        canvas.restore();

        // сердечки
        if (petting && now >= angryUntil && now - lastHeartAt > 180) {
            lastHeartAt = now;
            spawnHearts(1);
        }
        for (int i = hearts.size() - 1; i >= 0; i--) {
            Heart hh = hearts.get(i);
            hh.y += hh.vy * dt / h;
            hh.alpha -= dt * 70f;
            hh.rot += hh.spin * dt;
            if (hh.alpha <= 0 || hh.y < -0.05f) {
                hearts.remove(i);
                continue;
            }
            drawHeart(canvas, w * hh.x, h * hh.y, hh.size, (int) hh.alpha, hh.rot);
        }

        // зарядка
        if (charging && !asleep) {
            label.setTextSize(dp * 19f);
            label.setColor(0xFFF7C948);
            label.setAlpha((int) (170 + 85 * Math.sin(t * 3.5)));
            canvas.drawText("⚡", w * 0.06f, h * 0.2f + bob, label);
        }

        // сон
        if (asleep) {
            label.setColor(0xFFB9C7E6);
            for (int i = 0; i < 3; i++) {
                float phase = (t * 0.55f + i * 0.33f) % 1f;
                label.setTextSize(dp * (11f + i * 4f));
                label.setAlpha((int) (200 * (1f - phase)));
                canvas.drawText("z", cx + dw * 0.34f + phase * dp * 9f,
                        h * 0.28f - phase * dp * 26f + bob, label);
            }
        }

        // танцует под музыку
        if (dancing) {
            label.setColor(0xFFB9C7E6);
            for (int i = 0; i < 2; i++) {
                float phase = (t * 0.8f + i * 0.5f) % 1f;
                label.setTextSize(dp * (14f + i * 5f));
                label.setAlpha((int) (220 * (1f - phase)));
                float nx = w * (0.2f + i * 0.58f) + (float) Math.sin(t * 4f + i) * dp * 4f;
                canvas.drawText("♪", nx, h * 0.34f - phase * dp * 32f + bob, label);
            }
        }

        if (holiday == 1) {
            label.setColor(0xFFDCE8FF);
            for (int i = 0; i < 4; i++) {
                float phase = (t * 0.28f + i * 0.25f) % 1f;
                label.setTextSize(dp * (8f + i * 2.5f));
                label.setAlpha((int) (210 * (1f - phase)));
                float px = w * (0.12f + i * 0.24f) + (float) Math.sin(t * 1.7f + i) * dp * 10f;
                canvas.drawText("❄", px, h * 0.92f - phase * h * 0.85f, label);
            }
        } else if (holiday == 2) {
            label.setColor(0xFFE0C8FF);
            for (int i = 0; i < 3; i++) {
                float phase = (t * 0.3f + i * 0.33f) % 1f;
                label.setTextSize(dp * (12f + i * 3f));
                label.setAlpha((int) (200 * (1f - phase)));
                float px = w * (0.15f + i * 0.3f) + (float) Math.sin(t * 2.3f + i) * dp * 14f;
                canvas.drawText("🦇", px, h * 0.9f - phase * h * 0.8f, label);
            }
        }

        postInvalidateDelayed(33);
    }

    private void drawLook(Canvas c, float dw, float dh) {
        if (holiday == 1) {
            drawSanta(c, dw, dh);
            return;
        }
        if (holiday == 2) {
            drawWitch(c, dw, dh);
            return;
        }
        if (outfit == 0) {
            return;
        }
        float l = -dw / 2f;
        float t = -dh / 2f;
        float W = dw;
        float H = dh;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        switch (outfit) {
            case 1: { // вязаная шапка
                Path dome = new Path();
                dome.moveTo(l + W * 0.37f, t + H * 0.25f);
                dome.cubicTo(l + W * 0.37f, t + H * 0.03f, l + W * 0.69f, t + H * 0.03f,
                        l + W * 0.69f, t + H * 0.25f);
                dome.close();
                p.setColor(0xFFD64545);
                c.drawPath(dome, p);
                p.setColor(0xFFF4F4F4);
                c.drawRoundRect(new RectF(l + W * 0.345f, t + H * 0.235f, l + W * 0.715f, t + H * 0.30f),
                        H * 0.03f, H * 0.03f, p);
                c.drawCircle(l + W * 0.53f, t + H * 0.035f, W * 0.035f, p);
                p.setColor(0xFFE8B4B4);
                c.drawRect(l + W * 0.44f, t + H * 0.245f, l + W * 0.46f, t + H * 0.29f, p);
                c.drawRect(l + W * 0.58f, t + H * 0.245f, l + W * 0.60f, t + H * 0.29f, p);
                break;
            }
            case 2: { // шарф
                p.setColor(0xFF3E6FB0);
                c.drawRoundRect(new RectF(l + W * 0.25f, t + H * 0.79f, l + W * 0.78f, t + H * 0.91f),
                        H * 0.05f, H * 0.05f, p);
                c.drawRoundRect(new RectF(l + W * 0.60f, t + H * 0.88f, l + W * 0.70f, t + H * 1.08f),
                        H * 0.02f, H * 0.02f, p);
                p.setColor(0xFFEAF0F8);
                for (float fx = 0.30f; fx < 0.76f; fx += 0.11f) {
                    c.drawRect(l + W * fx, t + H * 0.80f, l + W * (fx + 0.025f), t + H * 0.90f, p);
                }
                c.drawRect(l + W * 0.62f, t + H * 0.96f, l + W * 0.68f, t + H * 0.99f, p);
                break;
            }
            case 3: { // зонт
                p.setColor(0xFF5A3A22);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(W * 0.012f);
                p.setStrokeCap(Paint.Cap.ROUND);
                c.drawLine(l + W * 0.79f, t + H * 0.16f, l + W * 0.79f, t + H * 0.44f, p);
                c.drawLine(l + W * 0.79f, t + H * 0.44f, l + W * 0.75f, t + H * 0.48f, p);
                c.drawLine(l + W * 0.75f, t + H * 0.48f, l + W * 0.71f, t + H * 0.44f, p);
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFF7B5EA7);
                Path canopy = new Path();
                canopy.moveTo(l + W * 0.32f, t + H * 0.15f);
                canopy.quadTo(l + W * 0.61f, t - H * 0.09f, l + W * 0.90f, t + H * 0.15f);
                canopy.lineTo(l + W * 0.82f, t + H * 0.19f);
                canopy.quadTo(l + W * 0.76f, t + H * 0.12f, l + W * 0.70f, t + H * 0.19f);
                canopy.quadTo(l + W * 0.64f, t + H * 0.12f, l + W * 0.58f, t + H * 0.19f);
                canopy.quadTo(l + W * 0.52f, t + H * 0.12f, l + W * 0.46f, t + H * 0.19f);
                canopy.quadTo(l + W * 0.40f, t + H * 0.12f, l + W * 0.32f, t + H * 0.19f);
                canopy.close();
                c.drawPath(canopy, p);
                p.setColor(0xFFB9A7D6);
                p.setStrokeWidth(W * 0.008f);
                p.setStyle(Paint.Style.STROKE);
                c.drawLine(l + W * 0.61f, t - H * 0.02f, l + W * 0.61f, t + H * 0.15f, p);
                c.drawLine(l + W * 0.61f, t - H * 0.02f, l + W * 0.46f, t + H * 0.15f, p);
                c.drawLine(l + W * 0.61f, t - H * 0.02f, l + W * 0.76f, t + H * 0.15f, p);
                break;
            }
            case 4: { // праздничный колпак
                p.setColor(0xFFFFC857);
                Path cone = new Path();
                cone.moveTo(l + W * 0.54f, t - H * 0.02f);
                cone.lineTo(l + W * 0.41f, t + H * 0.23f);
                cone.lineTo(l + W * 0.67f, t + H * 0.23f);
                cone.close();
                c.drawPath(cone, p);
                p.setColor(0xFFE85D75);
                c.drawRect(l + W * 0.435f, t + H * 0.13f, l + W * 0.645f, t + H * 0.16f, p);
                c.drawRect(l + W * 0.47f, t + H * 0.06f, l + W * 0.61f, t + H * 0.085f, p);
                p.setColor(0xFF6C63C9);
                c.drawRoundRect(new RectF(l + W * 0.40f, t + H * 0.22f, l + W * 0.68f, t + H * 0.27f),
                        H * 0.02f, H * 0.02f, p);
                p.setColor(0xFFF4F4F4);
                c.drawCircle(l + W * 0.54f, t - H * 0.025f, W * 0.032f, p);
                break;
            }
        }
    }

    private void drawCrown(Canvas c, float dw, float dh) {
        if (stage < 5) return;
        float l = -dw / 2f;
        float t = -dh / 2f;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Path crown = new Path();
        crown.moveTo(l + dw * 0.40f, t + dh * 0.13f);
        crown.lineTo(l + dw * 0.42f, t + dh * 0.04f);
        crown.lineTo(l + dw * 0.47f, t + dh * 0.09f);
        crown.lineTo(l + dw * 0.52f, t + dh * 0.02f);
        crown.lineTo(l + dw * 0.57f, t + dh * 0.09f);
        crown.lineTo(l + dw * 0.62f, t + dh * 0.04f);
        crown.lineTo(l + dw * 0.64f, t + dh * 0.13f);
        crown.close();
        p.setColor(0xFFFFD447);
        c.drawPath(crown, p);
        p.setColor(0xFFE85D75);
        c.drawCircle(l + dw * 0.52f, t + dh * 0.10f, dw * 0.015f, p);
    }

    private void drawSanta(Canvas c, float dw, float dh) {        float l = -dw / 2f;
        float t = -dh / 2f;
        float W = dw;
        float H = dh;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Path hat = new Path();
        hat.moveTo(l + W * 0.36f, t + H * 0.24f);
        hat.cubicTo(l + W * 0.36f, t + H * 0.02f, l + W * 0.60f, t - H * 0.02f,
                l + W * 0.68f, t + H * 0.09f);
        hat.lineTo(l + W * 0.72f, t + H * 0.21f);
        hat.close();
        p.setColor(0xFFD64545);
        c.drawPath(hat, p);
        p.setColor(0xFFF4F4F4);
        c.drawRoundRect(new RectF(l + W * 0.34f, t + H * 0.21f, l + W * 0.72f, t + H * 0.285f),
                H * 0.035f, H * 0.035f, p);
        c.drawCircle(l + W * 0.70f, t + H * 0.045f, W * 0.04f, p);
    }

    private void drawWitch(Canvas c, float dw, float dh) {
        float l = -dw / 2f;
        float t = -dh / 2f;
        float W = dw;
        float H = dh;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0xFF2B2233);
        c.drawOval(new RectF(l + W * 0.27f, t + H * 0.18f, l + W * 0.83f, t + H * 0.27f), p);
        Path cone = new Path();
        cone.moveTo(l + W * 0.55f, t - H * 0.05f);
        cone.lineTo(l + W * 0.40f, t + H * 0.215f);
        cone.lineTo(l + W * 0.66f, t + H * 0.215f);
        cone.close();
        c.drawPath(cone, p);
        p.setColor(0xFFF28C28);
        c.drawRoundRect(new RectF(l + W * 0.44f, t + H * 0.185f, l + W * 0.66f, t + H * 0.225f),
                H * 0.02f, H * 0.02f, p);
        p.setColor(0xFFFFD447);
        c.drawRect(l + W * 0.52f, t + H * 0.195f, l + W * 0.58f, t + H * 0.215f, p);
    }

    private void drawOutfit(Canvas c, float dw, float dh) {
        if (outfit == 0) return;
        float l = -dw / 2f;
        float t = -dh / 2f;
        float W = dw;
        float H = dh;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        switch (outfit) {
            case 1: { // шапка
                p.setColor(0xFFD64545);
                c.drawRoundRect(new RectF(l + W * 0.36f, t + H * 0.05f, l + W * 0.70f, t + H * 0.27f),
                        W * 0.14f, W * 0.14f, p);
                p.setColor(0xFFF4F4F4);
                c.drawRoundRect(new RectF(l + W * 0.34f, t + H * 0.24f, l + W * 0.72f, t + H * 0.31f),
                        H * 0.03f, H * 0.03f, p);
                c.drawCircle(l + W * 0.53f, t + H * 0.035f, W * 0.035f, p);
                break;
            }
            case 2: { // шарф
                p.setColor(0xFF3E6FB0);
                c.drawRoundRect(new RectF(l + W * 0.25f, t + H * 0.79f, l + W * 0.78f, t + H * 0.91f),
                        H * 0.05f, H * 0.05f, p);
                c.drawRoundRect(new RectF(l + W * 0.60f, t + H * 0.88f, l + W * 0.70f, t + H * 1.07f),
                        H * 0.02f, H * 0.02f, p);
                p.setColor(0xFFEAF0F8);
                c.drawRect(l + W * 0.33f, t + H * 0.83f, l + W * 0.70f, t + H * 0.85f, p);
                c.drawRect(l + W * 0.63f, t + H * 0.95f, l + W * 0.67f, t + H * 1.02f, p);
                break;
            }
            case 3: { // зонт
                p.setColor(0xFF5A3A22);
                p.setStrokeWidth(W * 0.012f);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeCap(Paint.Cap.ROUND);
                c.drawLine(l + W * 0.55f, t + H * 0.12f, l + W * 0.55f, t + H * 0.28f, p);
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFF7B5EA7);
                Path canopy = new Path();
                canopy.moveTo(l + W * 0.24f, t + H * 0.16f);
                canopy.quadTo(l + W * 0.55f, t - H * 0.08f, l + W * 0.86f, t + H * 0.16f);
                canopy.close();
                c.drawPath(canopy, p);
                p.setColor(0xFFB9A7D6);
                c.drawRect(l + W * 0.54f, t + H * 0.02f, l + W * 0.56f, t + H * 0.16f, p);
                break;
            }
            case 4: { // колпак
                p.setColor(0xFFFFC857);
                Path cone = new Path();
                cone.moveTo(l + W * 0.54f, t + H * 0.00f);
                cone.lineTo(l + W * 0.40f, t + H * 0.24f);
                cone.lineTo(l + W * 0.68f, t + H * 0.24f);
                cone.close();
                c.drawPath(cone, p);
                p.setColor(0xFFE85D75);
                c.drawRect(l + W * 0.47f, t + H * 0.11f, l + W * 0.61f, t + H * 0.14f, p);
                p.setColor(0xFFF4F4F4);
                c.drawCircle(l + W * 0.54f, t - H * 0.005f, W * 0.03f, p);
                break;
            }
        }
    }

    private void drawHeart(Canvas c, float x, float y, float r, int alpha, float rot) {
        heartPath.reset();
        heartPath.moveTo(0f, r * 0.35f);
        heartPath.cubicTo(-r * 1.15f, -r * 0.55f, -r * 0.45f, -r * 1.2f, 0f, -r * 0.45f);
        heartPath.cubicTo(r * 0.45f, -r * 1.2f, r * 1.15f, -r * 0.55f, 0f, r * 0.35f);
        heartPath.close();
        heartPaint.setColor(0xFFFF6F91);
        heartPaint.setAlpha(alpha);
        c.save();
        c.translate(x, y);
        c.rotate(rot);
        c.drawPath(heartPath, heartPaint);
        c.restore();
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downRawX = e.getRawX();
                downRawY = e.getRawY();
                lastMoveX = downRawX;
                lastMoveY = downRawY;
                lastMoveTime = System.currentTimeMillis();
                dragVx = 0f;
                dragVy = 0f;
                dragging = false;
                petting = false;
                handler.postDelayed(longPress, 420);
                return true;
            case MotionEvent.ACTION_MOVE:
                if (petting) {
                    return true;
                }
                if (!dragging) {
                    float dx = e.getRawX() - downRawX;
                    float dy = e.getRawY() - downRawY;
                    if (Math.hypot(dx, dy) > slop) {
                        dragging = true;
                        handler.removeCallbacks(longPress);
                        if (listener != null) listener.onDragStart(downRawX, downRawY);
                    }
                }
                if (dragging && listener != null) {
                    long now = System.currentTimeMillis();
                    float dt = Math.max(0.008f, (now - lastMoveTime) / 1000f);
                    float nvx = (e.getRawX() - lastMoveX) / dt;
                    float nvy = (e.getRawY() - lastMoveY) / dt;
                    dragVx = dragVx * 0.6f + nvx * 0.4f;
                    dragVy = dragVy * 0.6f + nvy * 0.4f;
                    lastMoveX = e.getRawX();
                    lastMoveY = e.getRawY();
                    lastMoveTime = now;
                    listener.onDrag(e.getRawX(), e.getRawY());
                }
                return true;
            case MotionEvent.ACTION_UP:
                handler.removeCallbacks(longPress);
                if (petting) {
                    petting = false;
                    happyUntil = System.currentTimeMillis() + 2400;
                    if (listener != null) listener.onPetEnd();
                } else if (dragging) {
                    if (listener != null) listener.onDragEnd(dragVx, dragVy);
                } else if (listener != null) {
                    listener.onTap();
                }
                dragging = false;
                return true;
            case MotionEvent.ACTION_CANCEL:
                handler.removeCallbacks(longPress);
                if (petting) {
                    petting = false;
                    if (listener != null) listener.onPetEnd();
                }
                if (dragging && listener != null) listener.onDragEnd(dragVx, dragVy);
                dragging = false;
                return true;
        }
        return super.onTouchEvent(e);
    }

    private static class Heart {
        float x;
        float y;
        float size;
        float vy;
        float alpha;
        float rot;
        float spin;
    }
}
