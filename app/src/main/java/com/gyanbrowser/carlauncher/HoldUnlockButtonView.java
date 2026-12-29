package com.gyanbrowser.carlauncher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

public class HoldUnlockButtonView extends View {

    private static final long HOLD_DURATION_MS = 3000L;

    public interface OnUnlockedListener {
        void onUnlocked();
    }

    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint progressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF ringRect = new RectF();
    private final RectF pillRect = new RectF();

    private boolean holding = false;
    private long holdStartMs = 0L;
    private float progress = 0f;
    private boolean unlockedTriggered = false;
    private OnUnlockedListener listener;

    public HoldUnlockButtonView(Context context) {
        super(context);
        init();
    }

    public HoldUnlockButtonView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public HoldUnlockButtonView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        bgPaint.setColor(Color.parseColor("#181E29"));
        borderPaint.setColor(Color.parseColor("#334155"));
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(2f);

        trackPaint.setColor(Color.parseColor("#334155"));
        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeWidth(5f);

        progressPaint.setColor(Color.parseColor("#22D3EE"));
        progressPaint.setStyle(Paint.Style.STROKE);
        progressPaint.setStrokeCap(Paint.Cap.ROUND);
        progressPaint.setStrokeWidth(5f);

        textPaint.setColor(Color.WHITE);
        textPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        textPaint.setTextSize(26f);
    }

    public void setOnUnlockedListener(OnUnlockedListener listener) {
        this.listener = listener;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                holding = true;
                unlockedTriggered = false;
                holdStartMs = SystemClock.uptimeMillis();
                progress = 0f;
                postInvalidateOnAnimation();
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                holding = false;
                progress = 0f;
                invalidate();
                return true;
        }
        return super.onTouchEvent(event);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        if (holding && !unlockedTriggered) {
            long elapsed = SystemClock.uptimeMillis() - holdStartMs;
            progress = Math.min(1f, elapsed / (float) HOLD_DURATION_MS);
            if (progress >= 1f) {
                unlockedTriggered = true;
                holding = false;
                progress = 0f;
                if (listener != null) {
                    post(() -> listener.onUnlocked());
                }
            } else {
                postInvalidateOnAnimation();
            }
        }

        pillRect.set(2f, 2f, w - 2f, h - 2f);
        canvas.drawRoundRect(pillRect, h * 0.5f, h * 0.5f, bgPaint);
        canvas.drawRoundRect(pillRect, h * 0.5f, h * 0.5f, borderPaint);

        float ringR = h * 0.28f;
        float ringCx = h * 0.5f;
        float ringCy = h * 0.5f;
        ringRect.set(ringCx - ringR, ringCy - ringR, ringCx + ringR, ringCy + ringR);

        canvas.drawCircle(ringCx, ringCy, ringR, trackPaint);
        if (progress > 0f) {
            canvas.drawArc(ringRect, -90f, progress * 360f, false, progressPaint);
        }

        textPaint.setTextSize(h * 0.26f);
        String label = holding ? "Unlocking..." : "Hold 3s to Unlock";
        canvas.drawText(label, h * 0.92f, ringCy + textPaint.getTextSize() * 0.35f, textPaint);
    }
}
