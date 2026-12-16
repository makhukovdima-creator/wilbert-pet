package com.makhukov.wilbert;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/**
 * Облачко с морковкой: висит над головой, пока Wilbert голоден.
 */
public class CarrotBubbleView extends View {

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint carrot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path tail = new Path();
    private final float dp;
    private final long t0 = System.currentTimeMillis();

    public CarrotBubbleView(Context c) {
        super(c);
        dp = c.getResources().getDisplayMetrics().density;
        fill.setColor(0xFFF4F7FB);
        stroke.setColor(0xFFD6DFEC);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(dp);
        carrot.setStyle(Paint.Style.FILL);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        float pad = dp * 2f;
        float tailH = dp * 9f;
        RectF body = new RectF(pad, pad, w - pad, h - pad - tailH);

        canvas.drawRoundRect(body, dp * 18f, dp * 18f, fill);
        canvas.drawRoundRect(body, dp * 18f, dp * 18f, stroke);

        tail.reset();
        tail.moveTo(w * 0.44f, body.bottom - 1f);
        tail.lineTo(w * 0.50f, h - pad);
        tail.lineTo(w * 0.60f, body.bottom - 1f);
        tail.close();
        canvas.drawPath(tail, fill);

        float t = (System.currentTimeMillis() - t0) / 1000f;
        float bob = (float) Math.sin(t * 2.2f) * dp * 1.4f;
        canvas.save();
        canvas.translate(w / 2f, body.centerY() + bob);
        canvas.rotate(-18f);

        // морковка: тело
        Paint bodyPaint = carrot;
        bodyPaint.setColor(0xFFEE8A20);
        Path root = new Path();
        root.moveTo(-dp * 5f, -dp * 6f);
        root.lineTo(dp * 5f, -dp * 6f);
        root.lineTo(dp * 1.6f, dp * 11f);
        root.lineTo(-dp * 1.6f, dp * 11f);
        root.close();
        canvas.drawPath(root, bodyPaint);

        // хвостики
        bodyPaint.setColor(0xFF5CA848);
        bodyPaint.setStrokeWidth(dp * 2.4f);
        bodyPaint.setStyle(Paint.Style.STROKE);
        bodyPaint.setStrokeCap(Paint.Cap.ROUND);
        canvas.drawLine(0f, -dp * 6f, -dp * 2f, -dp * 13f, bodyPaint);
        canvas.drawLine(0f, -dp * 6f, dp * 1.5f, -dp * 14f, bodyPaint);
        canvas.drawLine(0f, -dp * 6f, dp * 5f, -dp * 11f, bodyPaint);
        bodyPaint.setStyle(Paint.Style.FILL);

        canvas.restore();
        postInvalidateDelayed(50);
    }
}
