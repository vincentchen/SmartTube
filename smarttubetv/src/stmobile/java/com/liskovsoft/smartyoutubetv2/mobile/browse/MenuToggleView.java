package com.liskovsoft.smartyoutubetv2.mobile.browse;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/**
 * Hamburger toggle icon for the left category headers.
 * <p>
 * Three bars rotate from horizontal (closed) to vertical (open) with a short
 * animation, drawn centered in the view so it stays aligned with the title bar row.
 */
public class MenuToggleView extends View {
    private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float mProgress; // 0 = horizontal bars (closed), 1 = vertical bars (open)
    private boolean mOpen;
    private ValueAnimator mAnimator;

    public MenuToggleView(Context context) {
        super(context);
        init();
    }

    public MenuToggleView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public MenuToggleView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        mPaint.setColor(Color.WHITE);
        mPaint.setStrokeWidth(3f * getResources().getDisplayMetrics().density);
        mPaint.setStrokeCap(Paint.Cap.ROUND);
        mPaint.setStyle(Paint.Style.STROKE);
    }

    public void setOpen(boolean open) {
        float target = open ? 1f : 0f;

        if (open == mOpen && mProgress == target) {
            return;
        }
        mOpen = open;

        if (mAnimator != null) {
            mAnimator.cancel();
        }

        mAnimator = ValueAnimator.ofFloat(mProgress, target);
        mAnimator.setDuration(250);
        mAnimator.setInterpolator(new DecelerateInterpolator());
        mAnimator.addUpdateListener(animation -> {
            mProgress = (float) animation.getAnimatedValue();
            invalidate();
        });
        mAnimator.start();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        float centerX = getWidth() / 2f;
        float centerY = getHeight() / 2f;
        float barLength = Math.min(getWidth(), getHeight()) * 0.48f;
        float spacing = Math.min(getWidth(), getHeight()) * 0.22f;

        double angle = Math.toRadians(90.0 * mProgress);
        float dirX = (float) Math.cos(angle);
        float dirY = (float) Math.sin(angle);
        // Perpendicular offset direction (rotates together with the bars).
        float perpX = -dirY;
        float perpY = dirX;

        for (int i = -1; i <= 1; i++) {
            float offsetX = centerX + perpX * i * spacing;
            float offsetY = centerY + perpY * i * spacing;
            float half = barLength / 2f;

            canvas.drawLine(offsetX - dirX * half, offsetY - dirY * half,
                    offsetX + dirX * half, offsetY + dirY * half, mPaint);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        if (mAnimator != null) {
            mAnimator.cancel();
        }
        super.onDetachedFromWindow();
    }
}
