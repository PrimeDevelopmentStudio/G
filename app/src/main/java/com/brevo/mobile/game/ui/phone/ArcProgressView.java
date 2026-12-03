package com.brevo.mobile.game.ui.phone;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import com.brevo.mobile.game.R;

public class ArcProgressView extends View {

    private final RectF rect = new RectF();

    private float progress = 0.35f; // 0..1
    private int trackColor = 0x5A5A5AFF;
    private int progressColor = 0xCFCFCFFF;
    private float strokeWidthPx;

    private float startAngle = 180f; // Text Text: 180..360
    private float sweepAngle = 180f;

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint progressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public ArcProgressView(Context context) {
        this(context, null);
    }

    public ArcProgressView(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public ArcProgressView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);

        strokeWidthPx = dp(6f);
// Source comment
        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeCap(Paint.Cap.ROUND);

        progressPaint.setStyle(Paint.Style.STROKE);
        progressPaint.setStrokeCap(Paint.Cap.ROUND);
// Source comment
        if (isInEditMode()) {
            progress = 0.45f;
            startAngle = 180f;
            sweepAngle = -180f;
        }

        if (attrs != null) {
            TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.ArcProgressView);

            progress = clamp01(a.getFloat(R.styleable.ArcProgressView_apv_progress, progress));
            trackColor = a.getColor(R.styleable.ArcProgressView_apv_trackColor, trackColor);
            progressColor = a.getColor(R.styleable.ArcProgressView_apv_progressColor, progressColor);
            strokeWidthPx = a.getDimension(R.styleable.ArcProgressView_apv_strokeWidth, strokeWidthPx);
            startAngle = a.getFloat(R.styleable.ArcProgressView_apv_startAngle, startAngle);
            sweepAngle = a.getFloat(R.styleable.ArcProgressView_apv_sweepAngle, sweepAngle);

            a.recycle();
        }

        applyPaints();
    }

    private void applyPaints() {
        trackPaint.setColor(trackColor);
        progressPaint.setColor(progressColor);
        trackPaint.setStrokeWidth(strokeWidthPx);
        progressPaint.setStrokeWidth(strokeWidthPx);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);

        float size = Math.min(w, h);
        float pad = strokeWidthPx / 2f;

        rect.set(
                (w - size) / 2f + pad,
                (h - size) / 2f + pad,
                (w + size) / 2f - pad,
                (h + size) / 2f - pad
        );
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
// Source comment
        canvas.drawArc(rect, startAngle, sweepAngle, false, trackPaint);
// Source comment
        float pSweep = sweepAngle * progress;
        canvas.drawArc(rect, startAngle, pSweep, false, progressPaint);
    }

    public void setProgress(float value) {
        progress = clamp01(value);
        invalidate();
    }

    public float getProgress() {
        return progress;
    }

    public void setTrackColor(int color) {
        this.trackColor = color;
        trackPaint.setColor(color);
        invalidate();
    }

    public void setProgressColor(int color) {
        this.progressColor = color;
        progressPaint.setColor(color);
        invalidate();
    }

    public void setStrokeWidthPx(float px) {
        this.strokeWidthPx = px;
        trackPaint.setStrokeWidth(px);
        progressPaint.setStrokeWidth(px);
        requestLayout();
        invalidate();
    }

    public void setStartAngle(float startAngle) {
        this.startAngle = startAngle;
        invalidate();
    }

    public void setSweepAngle(float sweepAngle) {
        this.sweepAngle = sweepAngle;
        invalidate();
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    private float clamp01(float v) {
        if (v < 0f) return 0f;
        if (v > 1f) return 1f;
        return v;
    }
}