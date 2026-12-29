package com.gyanbrowser.carlauncher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.SystemClock;
import android.speech.tts.TextToSpeech;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import java.util.Locale;

public class KidsLockMascotView extends View {

    private static final String[] MESSAGES = {
            "No-No! Abhi drive chal rahi hai!",
            "Oops! Don't touch please!",
            "Hands off the screen!"
    };

    private final Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bodyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bodyDarkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cabinPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cyanGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cyanPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint wheelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint eyePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cheekPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint wiperPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bubblePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bubbleBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bubbleTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint headlightFlashPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final RectF rect = new RectF();
    private final Path path = new Path();

    private boolean active = false;
    private boolean soundEnabled = false;
    private long startMs = 0L;
    private long tapReactionEndMs = 0L;
    private int msgIndex = 0;

    private TextToSpeech tts;
    private boolean ttsReady = false;
    private ToneGenerator toneGen;

    public KidsLockMascotView(Context context) {
        super(context);
        init();
    }

    public KidsLockMascotView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public KidsLockMascotView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        shadowPaint.setColor(Color.argb(120, 0, 0, 0));

        bodyPaint.setColor(Color.parseColor("#E5252A"));
        bodyDarkPaint.setColor(Color.parseColor("#991B1B"));
        cabinPaint.setColor(Color.parseColor("#181E29"));

        cyanGlowPaint.setColor(Color.argb(70, 34, 211, 238));
        cyanPaint.setColor(Color.parseColor("#22D3EE"));
        wheelPaint.setColor(Color.parseColor("#111622"));

        eyePaint.setColor(Color.WHITE);
        eyePaint.setStyle(Paint.Style.STROKE);
        eyePaint.setStrokeCap(Paint.Cap.ROUND);

        cheekPaint.setColor(Color.argb(170, 251, 113, 133));

        wiperPaint.setColor(Color.parseColor("#94A3B8"));
        wiperPaint.setStyle(Paint.Style.STROKE);
        wiperPaint.setStrokeCap(Paint.Cap.ROUND);

        bubblePaint.setColor(Color.WHITE);
        bubbleBorderPaint.setColor(Color.parseColor("#22D3EE"));
        bubbleBorderPaint.setStyle(Paint.Style.STROKE);
        bubbleBorderPaint.setStrokeWidth(4f);

        bubbleTextPaint.setColor(Color.parseColor("#0F172A"));
        bubbleTextPaint.setTextAlign(Paint.Align.CENTER);
        bubbleTextPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));

        headlightFlashPaint.setColor(Color.argb(150, 103, 232, 249));
    }

    public void setSoundEnabled(boolean enabled) {
        this.soundEnabled = enabled;
        if (enabled && tts == null) {
            try {
                tts = new TextToSpeech(getContext().getApplicationContext(), status -> {
                    if (status == TextToSpeech.SUCCESS) {
                        tts.setLanguage(Locale.US);
                        ttsReady = true;
                    }
                });
            } catch (Exception ignored) {
            }
        }
    }

    public void startAnimation() {
        active = true;
        startMs = SystemClock.uptimeMillis();
        tapReactionEndMs = 0L;
        invalidate();
    }

    public void stopAnimation() {
        active = false;
        if (tts != null) {
            try {
                tts.stop();
            } catch (Exception ignored) {
            }
        }
    }

    public void triggerTapReaction() {
        long now = SystemClock.uptimeMillis();
        tapReactionEndMs = now + 2200L;
        msgIndex = (msgIndex + 1) % MESSAGES.length;
        String msg = MESSAGES[msgIndex];

        if (soundEnabled) {
            playFeedbackSound(msg);
        }
        invalidate();
    }

    private void playFeedbackSound(String msg) {
        if (ttsReady && tts != null) {
            try {
                tts.speak(msg, TextToSpeech.QUEUE_FLUSH, null, "kids_lock_msg");
                return;
            } catch (Exception ignored) {
            }
        }
        try {
            if (toneGen == null) {
                toneGen = new ToneGenerator(AudioManager.STREAM_MUSIC, 70);
            }
            toneGen.startTone(ToneGenerator.TONE_PROP_BEEP2, 160);
        } catch (Exception ignored) {
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            triggerTapReaction();
            return true;
        }
        return super.onTouchEvent(event);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (!active) return;

        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        long now = SystemClock.uptimeMillis();
        float t = (now - startMs) / 1000f;

        boolean reacting = now < tapReactionEndMs;
        float reactProgress = reacting ? (tapReactionEndMs - now) / 2200f : 0f;

        // Gentle floating bounce
        float bounceY = (float) Math.sin(t * 3.2f) * (h * 0.022f);
        float shakeDeg = reacting ? (float) Math.sin(t * 28f) * 6.5f * Math.min(1f, reactProgress * 1.5f) : 0f;

        float cx = w * 0.5f;
        float cy = h * 0.58f + bounceY;
        float carW = Math.min(w * 0.34f, h * 0.52f);
        float carH = carW * 0.62f;

        // Ground shadow
        float shadowScale = 1f - (bounceY / (h * 0.15f));
        rect.set(cx - carW * 0.48f * shadowScale, h * 0.58f + carH * 0.52f,
                cx + carW * 0.48f * shadowScale, h * 0.58f + carH * 0.64f);
        canvas.drawOval(rect, shadowPaint);

        // Speech bubble when reacting (or subtle prompt)
        if (reacting) {
            String msg = MESSAGES[msgIndex];
            bubbleTextPaint.setTextSize(Math.max(22f, carW * 0.085f));
            float textW = bubbleTextPaint.measureText(msg);
            float bw = textW + carW * 0.28f;
            float bh = carW * 0.22f;
            float bx = cx;
            float by = cy - carH * 0.85f;
            rect.set(bx - bw * 0.5f, by - bh * 0.5f, bx + bw * 0.5f, by + bh * 0.5f);
            canvas.drawRoundRect(rect, bh * 0.45f, bh * 0.45f, bubblePaint);
            canvas.drawRoundRect(rect, bh * 0.45f, bh * 0.45f, bubbleBorderPaint);

            // Little pointer triangle
            path.reset();
            path.moveTo(bx - 14f, by + bh * 0.5f - 2f);
            path.lineTo(bx + 14f, by + bh * 0.5f - 2f);
            path.lineTo(bx, by + bh * 0.5f + 16f);
            path.close();
            canvas.drawPath(path, bubblePaint);

            canvas.drawText(msg, bx, by + bubbleTextPaint.getTextSize() * 0.34f, bubbleTextPaint);
        }

        canvas.save();
        canvas.rotate(shakeDeg, cx, cy);

        // Cyan neon underglow
        rect.set(cx - carW * 0.48f, cy + carH * 0.26f, cx + carW * 0.48f, cy + carH * 0.42f);
        canvas.drawOval(rect, cyanGlowPaint);

        // Bouncy wheels
        float wheelR = carW * 0.14f;
        float wheelY = cy + carH * 0.32f - Math.abs((float) Math.sin(t * 3.2f)) * 4f;
        float leftWX = cx - carW * 0.30f;
        float rightWX = cx + carW * 0.30f;

        canvas.drawCircle(leftWX, wheelY, wheelR, wheelPaint);
        canvas.drawCircle(rightWX, wheelY, wheelR, wheelPaint);
        canvas.drawCircle(leftWX, wheelY, wheelR * 0.52f, cyanPaint);
        canvas.drawCircle(rightWX, wheelY, wheelR * 0.52f, cyanPaint);
        canvas.drawCircle(leftWX, wheelY, wheelR * 0.28f, wheelPaint);
        canvas.drawCircle(rightWX, wheelY, wheelR * 0.28f, wheelPaint);

        // Roof / Cabin (charcoal)
        rect.set(cx - carW * 0.36f, cy - carH * 0.54f, cx + carW * 0.36f, cy + carH * 0.05f);
        canvas.drawRoundRect(rect, carW * 0.16f, carW * 0.16f, cabinPaint);

        // Roof cyan accent light bar
        rect.set(cx - carW * 0.14f, cy - carH * 0.58f, cx + carW * 0.14f, cy - carH * 0.51f);
        canvas.drawRoundRect(rect, 8f, 8f, cyanPaint);

        // Main chibi red body
        rect.set(cx - carW * 0.50f, cy - carH * 0.14f, cx + carW * 0.50f, cy + carH * 0.34f);
        canvas.drawRoundRect(rect, carW * 0.14f, carW * 0.14f, bodyPaint);

        // Lower bumper trim
        rect.set(cx - carW * 0.44f, cy + carH * 0.20f, cx + carW * 0.44f, cy + carH * 0.32f);
        canvas.drawRoundRect(rect, 10f, 10f, bodyDarkPaint);

        // Cyan grille accent
        rect.set(cx - carW * 0.18f, cy + carH * 0.22f, cx + carW * 0.18f, cy + carH * 0.28f);
        canvas.drawRoundRect(rect, 6f, 6f, cyanPaint);

        // Windshield
        rect.set(cx - carW * 0.30f, cy - carH * 0.45f, cx + carW * 0.30f, cy - carH * 0.12f);
        canvas.drawRoundRect(rect, carW * 0.09f, carW * 0.09f, cabinPaint);

        // Smiling Eyes on Windshield (blink every ~3.5s)
        float blinkCycle = t % 3.5f;
        boolean blinking = blinkCycle > 3.35f;
        float eyeY = cy - carH * 0.28f;
        float eyeOffsetX = carW * 0.13f;
        float eyeR = carW * 0.055f;
        eyePaint.setStrokeWidth(Math.max(4f, carW * 0.025f));

        if (blinking) {
            canvas.drawLine(cx - eyeOffsetX - eyeR, eyeY, cx - eyeOffsetX + eyeR, eyeY, eyePaint);
            canvas.drawLine(cx + eyeOffsetX - eyeR, eyeY, cx + eyeOffsetX + eyeR, eyeY, eyePaint);
        } else {
            // Happy curved smiling eyes (upside-down U)
            rect.set(cx - eyeOffsetX - eyeR, eyeY - eyeR, cx - eyeOffsetX + eyeR, eyeY + eyeR);
            canvas.drawArc(rect, 195f, 150f, false, eyePaint);
            rect.set(cx + eyeOffsetX - eyeR, eyeY - eyeR, cx + eyeOffsetX + eyeR, eyeY + eyeR);
            canvas.drawArc(rect, 195f, 150f, false, eyePaint);
        }

        // Rosy cheeks
        float cheekR = carW * 0.042f;
        canvas.drawCircle(cx - carW * 0.21f, cy - carH * 0.20f, cheekR, cheekPaint);
        canvas.drawCircle(cx + carW * 0.21f, cy - carH * 0.20f, cheekR, cheekPaint);

        // Cute smile on front bumper
        rect.set(cx - carW * 0.09f, cy + carH * 0.01f, cx + carW * 0.09f, cy + carH * 0.13f);
        canvas.drawArc(rect, 15f, 150f, false, eyePaint);

        // Wagging windshield wiper
        float wiperAngle = (float) Math.sin(t * (reacting ? 12f : 2.5f)) * 28f;
        double wRad = Math.toRadians(-90 + wiperAngle);
        float wx0 = cx;
        float wy0 = cy - carH * 0.13f;
        float wLen = carW * 0.14f;
        wiperPaint.setStrokeWidth(Math.max(3f, carW * 0.016f));
        canvas.drawLine(wx0, wy0, wx0 + (float) Math.cos(wRad) * wLen, wy0 + (float) Math.sin(wRad) * wLen, wiperPaint);

        // Headlights (glowing cyan; flash bright when tapped!)
        float hlR = carW * 0.068f;
        float hlY = cy + carH * 0.06f;
        float hlLeftX = cx - carW * 0.36f;
        float hlRightX = cx + carW * 0.36f;
        if (reacting && ((int) (t * 10) % 2 == 0)) {
            canvas.drawCircle(hlLeftX, hlY, hlR * 2.1f, headlightFlashPaint);
            canvas.drawCircle(hlRightX, hlY, hlR * 2.1f, headlightFlashPaint);
        } else {
            canvas.drawCircle(hlLeftX, hlY, hlR * 1.45f, cyanGlowPaint);
            canvas.drawCircle(hlRightX, hlY, hlR * 1.45f, cyanGlowPaint);
        }
        canvas.drawCircle(hlLeftX, hlY, hlR, cyanPaint);
        canvas.drawCircle(hlRightX, hlY, hlR, cyanPaint);

        canvas.restore();

        postInvalidateOnAnimation();
    }
}
