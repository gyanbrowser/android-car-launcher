package com.gyanbrowser.carlauncher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;

public class SpeedometerView extends View {
    private static final float START_ANGLE = 145f;
    private static final float SWEEP_ANGLE = 250f;
    private static final float MAX_SPEED = 180f;

    private float targetSpeed = 0f;
    private float currentSpeed = 0f;
    private int speedLimit = 80;
    private String tripText = "Trip: 0.0 km • 0m";
    private boolean isDark = true;

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowOuterPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowMidPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint majorTickPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint minorTickPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint needleGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint needlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint speedTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint unitTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint limitBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint limitTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tripTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final RectF arcRect = new RectF();
    private final RectF limitRect = new RectF();

    public SpeedometerView(Context context) {
        super(context);
        init();
    }

    public SpeedometerView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public SpeedometerView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeCap(Paint.Cap.ROUND);

        glowOuterPaint.setStyle(Paint.Style.STROKE);
        glowOuterPaint.setStrokeCap(Paint.Cap.ROUND);
        glowOuterPaint.setColor(Color.argb(45, 255, 59, 64));

        glowMidPaint.setStyle(Paint.Style.STROKE);
        glowMidPaint.setStrokeCap(Paint.Cap.ROUND);
        glowMidPaint.setColor(Color.argb(105, 255, 59, 64));

        arcPaint.setStyle(Paint.Style.STROKE);
        arcPaint.setStrokeCap(Paint.Cap.ROUND);
        arcPaint.setColor(Color.parseColor("#FF3B40"));

        majorTickPaint.setStyle(Paint.Style.STROKE);
        minorTickPaint.setStyle(Paint.Style.STROKE);

        labelPaint.setTextAlign(Paint.Align.CENTER);
        labelPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));

        needleGlowPaint.setStyle(Paint.Style.STROKE);
        needleGlowPaint.setStrokeCap(Paint.Cap.ROUND);
        needleGlowPaint.setColor(Color.argb(90, 255, 59, 64));

        needlePaint.setStyle(Paint.Style.STROKE);
        needlePaint.setStrokeCap(Paint.Cap.ROUND);
        needlePaint.setColor(Color.parseColor("#FF454A"));

        speedTextPaint.setTextAlign(Paint.Align.CENTER);
        speedTextPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));

        unitTextPaint.setTextAlign(Paint.Align.CENTER);
        unitTextPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));

        limitBgPaint.setStyle(Paint.Style.FILL);
        limitBgPaint.setColor(Color.parseColor("#DC2626"));

        limitTextPaint.setTextAlign(Paint.Align.CENTER);
        limitTextPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        limitTextPaint.setColor(Color.WHITE);

        tripTextPaint.setTextAlign(Paint.Align.CENTER);
        tripTextPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));

        applyThemeColors();
    }

    private void applyThemeColors() {
        trackPaint.setColor(isDark ? Color.parseColor("#252B3B") : Color.parseColor("#D4DCE8"));
        majorTickPaint.setColor(isDark ? Color.parseColor("#8E97AB") : Color.parseColor("#4B5563"));
        minorTickPaint.setColor(isDark ? Color.parseColor("#3D4659") : Color.parseColor("#9CA3AF"));
        labelPaint.setColor(isDark ? Color.parseColor("#9AA3B5") : Color.parseColor("#374151"));
        speedTextPaint.setColor(isDark ? Color.WHITE : Color.parseColor("#111827"));
        unitTextPaint.setColor(isDark ? Color.parseColor("#8E97AB") : Color.parseColor("#6B7280"));
        tripTextPaint.setColor(isDark ? Color.parseColor("#8E97AB") : Color.parseColor("#4B5563"));
    }

    public void setDarkMode(boolean dark) {
        if (this.isDark != dark) {
            this.isDark = dark;
            applyThemeColors();
            invalidate();
        }
    }

    public void setSpeed(float kmh) {
        float clamped = Math.max(0f, Math.min(MAX_SPEED, kmh));
        if (Math.abs(clamped - targetSpeed) > 0.2f) {
            targetSpeed = clamped;
            postInvalidateOnAnimation();
        }
    }

    public void setSpeedLimit(int limit) {
        if (this.speedLimit != limit) {
            this.speedLimit = limit;
            invalidate();
        }
    }

    public void setTripText(String text) {
        if (!text.equals(this.tripText)) {
            this.tripText = text;
            invalidate();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        // Smooth interpolation towards targetSpeed
        float diff = targetSpeed - currentSpeed;
        if (Math.abs(diff) > 0.3f) {
            currentSpeed += diff * 0.22f;
            postInvalidateOnAnimation();
        } else {
            currentSpeed = targetSpeed;
        }

        float cx = w * 0.5f;
        float cy = h * 0.52f;
        float radius = Math.min(w * 0.42f, h * 0.45f);

        float strokeW = Math.max(6f, radius * 0.06f);
        trackPaint.setStrokeWidth(strokeW);
        arcPaint.setStrokeWidth(strokeW);
        glowMidPaint.setStrokeWidth(strokeW * 2.0f);
        glowOuterPaint.setStrokeWidth(strokeW * 3.4f);

        arcRect.set(cx - radius, cy - radius, cx + radius, cy + radius);

        // Background track arc
        canvas.drawArc(arcRect, START_ANGLE, SWEEP_ANGLE, false, trackPaint);

        // Active glowing red arc
        float speedSweep = (currentSpeed / MAX_SPEED) * SWEEP_ANGLE;
        if (speedSweep > 0.5f) {
            canvas.drawArc(arcRect, START_ANGLE, speedSweep, false, glowOuterPaint);
            canvas.drawArc(arcRect, START_ANGLE, speedSweep, false, glowMidPaint);
            canvas.drawArc(arcRect, START_ANGLE, speedSweep, false, arcPaint);
        }

        // Ticks & Labels (0 to 180)
        majorTickPaint.setStrokeWidth(Math.max(2f, radius * 0.018f));
        minorTickPaint.setStrokeWidth(Math.max(1.5f, radius * 0.011f));
        labelPaint.setTextSize(radius * 0.135f);

        float outerTickR = radius - strokeW * 1.15f;
        float majorInnerR = outerTickR - radius * 0.095f;
        float minorInnerR = outerTickR - radius * 0.055f;
        float labelR = outerTickR - radius * 0.24f;

        for (int s = 0; s <= 180; s += 5) {
            float angleDeg = START_ANGLE + (s / MAX_SPEED) * SWEEP_ANGLE;
            double rad = Math.toRadians(angleDeg);
            float cos = (float) Math.cos(rad);
            float sin = (float) Math.sin(rad);

            boolean isMajor = (s % 20 == 0);
            float rIn = isMajor ? majorInnerR : minorInnerR;
            canvas.drawLine(
                    cx + cos * rIn, cy + sin * rIn,
                    cx + cos * outerTickR, cy + sin * outerTickR,
                    isMajor ? majorTickPaint : minorTickPaint
            );

            if (isMajor) {
                float lx = cx + cos * labelR;
                float ly = cy + sin * labelR + labelPaint.getTextSize() * 0.35f;
                canvas.drawText(String.valueOf(s), lx, ly, labelPaint);
            }
        }

        // Needle
        float needleAngleDeg = START_ANGLE + speedSweep;
        double needleRad = Math.toRadians(needleAngleDeg);
        float nCos = (float) Math.cos(needleRad);
        float nSin = (float) Math.sin(needleRad);
        float needleStartR = radius * 0.77f;
        float needleEndR = radius * 0.98f;

        needleGlowPaint.setStrokeWidth(Math.max(6f, radius * 0.055f));
        needlePaint.setStrokeWidth(Math.max(3f, radius * 0.028f));

        canvas.drawLine(
                cx + nCos * needleStartR, cy + nSin * needleStartR,
                cx + nCos * needleEndR, cy + nSin * needleEndR,
                needleGlowPaint
        );
        canvas.drawLine(
                cx + nCos * needleStartR, cy + nSin * needleStartR,
                cx + nCos * needleEndR, cy + nSin * needleEndR,
                needlePaint
        );

        // Digital speed readout
        int displaySpeed = Math.round(currentSpeed);
        boolean overspeed = displaySpeed > speedLimit;

        speedTextPaint.setTextSize(radius * 0.48f);
        if (overspeed) {
            speedTextPaint.setShadowLayer(18f, 0f, 0f, Color.parseColor("#FF3B40"));
        } else {
            speedTextPaint.clearShadowLayer();
        }
        canvas.drawText(String.valueOf(displaySpeed), cx, cy + radius * 0.06f, speedTextPaint);

        // km/h unit
        unitTextPaint.setTextSize(radius * 0.145f);
        canvas.drawText("km/h", cx, cy + radius * 0.25f, unitTextPaint);

        // Overspeed LIMIT pill
        if (overspeed) {
            String limitStr = "LIMIT " + speedLimit;
            limitTextPaint.setTextSize(radius * 0.115f);
            float textW = limitTextPaint.measureText(limitStr);
            float pillW = textW + radius * 0.24f;
            float pillH = radius * 0.21f;
            float pillTop = cy + radius * 0.34f;
            limitRect.set(cx - pillW * 0.5f, pillTop, cx + pillW * 0.5f, pillTop + pillH);
            canvas.drawRoundRect(limitRect, pillH * 0.5f, pillH * 0.5f, limitBgPaint);
            canvas.drawText(limitStr, cx, pillTop + pillH * 0.69f, limitTextPaint);
        }

        // Trip text below
        tripTextPaint.setTextSize(radius * 0.125f);
        canvas.drawText(tripText, cx, cy + radius * 0.72f, tripTextPaint);
    }
}
