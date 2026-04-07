package com.pasa.audioeffectstestapp;

import static com.pasa.audioeffectstestapp.AudioAppConstants.MAX_PROGRESS;
import static com.pasa.audioeffectstestapp.AudioAppConstants.ZERO_PROGRESS;
import static com.pasa.audioeffectstestapp.AudioAppConstants.cornerRadius;
import static com.pasa.audioeffectstestapp.AudioAppConstants.glowRadius;
import static com.pasa.audioeffectstestapp.AudioAppConstants.thumbRadius;
import static com.pasa.audioeffectstestapp.AudioAppConstants.trackWidth;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.NonNull;

/**
 * EqBandView.java
 * Custom vertical EQ band view that draws:
 * - Dark background track (full height)
 * - Blue fill growing UP from zero line when value > 14
 * - Blue fill growing DOWN from zero line when value < 14
 * - No fill when value == 14 (at zero line)
 * - Circular thumb at current value position
 * Progress range : 0–27 (matches HAL parameter range)
 * Zero position  : 14 (maps to 0 dB display)
 */
public class EqBandView extends View {

    public void setLabelHeights(float topPx, float bottomPx) {
        this.topLabelHeightPx    = topPx;
        this.bottomLabelHeightPx = bottomPx;
        invalidate();
    }

    //  Listener
    public interface OnProgressChangedListener {
        void onProgressChanged(EqBandView eqBandView, int progress, boolean fromUser);

        void onStartTrackingTouch(EqBandView eqBandView);

        void onStopTrackingTouch(EqBandView view);
    }

    //  Paint objects
    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thumbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF trackRect = new RectF();
    private final RectF fillRect  = new RectF();
    //  State
    private int progress = ZERO_PROGRESS; // default at zero line
    private boolean enabled = true;
    private float topLabelHeightPx  = 0f;
    private float bottomLabelHeightPx = 0f;
    private OnProgressChangedListener listener;

    //  Constructors
    public EqBandView(Context context) {
        super(context);
        init();
    }

    public EqBandView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public EqBandView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        // Track background — dark navy
        trackPaint.setColor(0xFF1A2A3A);
        trackPaint.setStyle(Paint.Style.FILL);
        // Fill — cyan blue
        fillPaint.setColor(0xFF00B4D8);
        fillPaint.setStyle(Paint.Style.FILL);
        // Thumb — white center
        thumbPaint.setColor(0xFFFFFFFF);
        thumbPaint.setStyle(Paint.Style.FILL);
        // Glow ring around thumb
        glowPaint.setColor(0x4400B4D8);
        glowPaint.setStyle(Paint.Style.FILL);
        setLayerType(View.LAYER_TYPE_HARDWARE, null);
        setWillNotDraw(false);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        // Fix measured dimensions to avoid remeasure during scroll
        setMeasuredDimension(getMeasuredWidth(), getMeasuredHeight());
    }

    //  Drawing
    @SuppressLint("DrawAllocation")
    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        float width = getWidth();
        float height = getHeight();
        float cx = width / 2f;
        // Usable height excluding thumb radius padding at top and bottom
        float trackTop = thumbRadius + 4f;
        float trackBottom = height - trackTop;
        float trackHeight = trackBottom - trackTop;
        if (trackHeight <= 0) return;
        //  Zero line Y position
        float zeroY = trackBottom
                - (ZERO_PROGRESS / (float) MAX_PROGRESS) * trackHeight;
        //  Thumb Y position
        float thumbY = trackBottom
                - (progress / (float) MAX_PROGRESS) * trackHeight;
        // 1. Draw background track
        trackRect.set(cx - trackWidth / 2f, trackTop,
                cx + trackWidth / 2f, trackBottom);
        canvas.drawRoundRect(trackRect, cornerRadius, cornerRadius, trackPaint);
        // 2. Draw fill from zero line to thumb (only if not at zero)
        if (progress != ZERO_PROGRESS) {
            float fillTop = Math.min(thumbY, zeroY);
            float fillBottom = Math.max(thumbY, zeroY);
            fillRect.set(cx - trackWidth / 2f, fillTop,
                    cx + trackWidth / 2f, fillBottom);
            // Dim fill when disabled
            fillPaint.setAlpha(enabled ? 255 : 100);
            canvas.drawRoundRect(fillRect, cornerRadius, cornerRadius, fillPaint);
        }
        // 3. Draw glow ring around thumb
        glowPaint.setAlpha(enabled ? 0x44 : 0x22);
        canvas.drawCircle(cx, thumbY, glowRadius, glowPaint);
        // 4. Draw thumb circle
        thumbPaint.setAlpha(enabled ? 255 : 150);
        canvas.drawCircle(cx, thumbY, thumbRadius, thumbPaint);
    }

    //  Touch handling
    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (!enabled) return false;
        float height = getHeight();
        float trackTop = thumbRadius + 4f;
        float trackBottom = height - trackTop;
        float trackHeight = trackBottom - trackTop;
        if (trackHeight <= 0) return false;
        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                if (listener != null) listener.onStartTrackingTouch(this);
                updateProgressFromTouch(event.getY(), trackTop, trackBottom);
                return true;
            case MotionEvent.ACTION_MOVE:
                updateProgressFromTouch(event.getY(), trackTop, trackBottom);
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                updateProgressFromTouch(event.getY(), trackTop, trackBottom);
                if (listener != null) listener.onStopTrackingTouch(this);
                return true;
        }
        return super.onTouchEvent(event);
    }

    private void updateProgressFromTouch(float touchY,
                                         float trackTop,
                                         float trackBottom) {
        float trackHeight = trackBottom - trackTop;
        // Clamp touch within track bounds
        float clampedY = Math.max(trackTop, Math.min(touchY, trackBottom));
        // Convert Y position to progress
        // trackTop = max progress (27), trackBottom = min progress (0)
        float fraction = 1f - ((clampedY - trackTop) / trackHeight);
        int newProgress = Math.round(fraction * MAX_PROGRESS);
        newProgress = Math.max(0, Math.min(MAX_PROGRESS, newProgress));
        if (newProgress != progress) {
            progress = newProgress;
            invalidate();
            if (listener != null) {
                listener.onProgressChanged(this, progress, true);
            }
        }
    }

    /**
     * Sets current progress without triggering listener.
     */
    public void setProgress(int progress) {
        this.progress = Math.max(0, Math.min(MAX_PROGRESS, progress));
        invalidate();
    }

    /**
     * Returns current progress value 0–27.
     */
    public int getProgress() {
        return progress;
    }

    /**
     * Enables or disables interaction and dims the view.
     */
    public void setEqEnabled(boolean enabled) {
        this.enabled = enabled;
        setClickable(enabled);
        invalidate();
    }

    /**
     * Sets the progress change listener.
     */
    public void setOnProgressChangedListener(OnProgressChangedListener listener) {
        this.listener = listener;
    }
}