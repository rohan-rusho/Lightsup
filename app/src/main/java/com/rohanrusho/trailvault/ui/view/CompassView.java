package com.rohanrusho.trailvault.ui.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.rohanrusho.trailvault.R;
import com.rohanrusho.trailvault.tracking.math.GeoCalculator;

import java.util.Locale;

/**
 * Clean circular compass heading dial inspired by TrailVault's outdoor design language.
 */
public class CompassView extends View {

    private float bearingDeg = 0f;

    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tickPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint accentPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint subTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public CompassView(Context context) { super(context); init(context); }
    public CompassView(Context context, @Nullable AttributeSet attrs) { super(context, attrs); init(context); }
    public CompassView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) { super(context, attrs, defStyleAttr); init(context); }

    private void init(Context context) {
        ringPaint.setColor(ContextCompat.getColor(context, R.color.tv_stroke));
        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeWidth(3f);

        tickPaint.setColor(ContextCompat.getColor(context, R.color.tv_text_muted));
        tickPaint.setStrokeWidth(2f);

        accentPaint.setColor(ContextCompat.getColor(context, R.color.tv_accent));
        accentPaint.setStrokeWidth(6f);
        accentPaint.setStrokeCap(Paint.Cap.ROUND);

        textPaint.setColor(ContextCompat.getColor(context, R.color.tv_text_primary));
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setFakeBoldText(true);

        subTextPaint.setColor(ContextCompat.getColor(context, R.color.tv_text_secondary));
        subTextPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setBearing(float bearingDeg) {
        this.bearingDeg = ((bearingDeg % 360f) + 360f) % 360f;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        float cx = w * 0.5f;
        float cy = h * 0.5f;
        float r = Math.min(w, h) * 0.42f;

        canvas.drawCircle(cx, cy, r, ringPaint);
        canvas.drawCircle(cx, cy, r * 0.72f, ringPaint);

        for (int deg = 0; deg < 360; deg += 15) {
            double rad = Math.toRadians(deg - 90);
            float inner = (deg % 45 == 0) ? r * 0.80f : r * 0.88f;
            float x1 = cx + (float) Math.cos(rad) * inner;
            float y1 = cy + (float) Math.sin(rad) * inner;
            float x2 = cx + (float) Math.cos(rad) * r;
            float y2 = cy + (float) Math.sin(rad) * r;
            canvas.drawLine(x1, y1, x2, y2, tickPaint);
        }

        // Heading indicator arc/tick on outer ring
        double headRad = Math.toRadians(bearingDeg - 90);
        float hx1 = cx + (float) Math.cos(headRad) * (r * 0.76f);
        float hy1 = cy + (float) Math.sin(headRad) * (r * 0.76f);
        float hx2 = cx + (float) Math.cos(headRad) * (r * 1.02f);
        float hy2 = cy + (float) Math.sin(headRad) * (r * 1.02f);
        canvas.drawLine(hx1, hy1, hx2, hy2, accentPaint);

        // Cardinals
        subTextPaint.setTextSize(r * 0.16f);
        canvas.drawText("N", cx, cy - r * 1.06f, subTextPaint);
        canvas.drawText("S", cx, cy + r * 1.18f, subTextPaint);
        canvas.drawText("E", cx + r * 1.14f, cy + r * 0.06f, subTextPaint);
        canvas.drawText("W", cx - r * 1.14f, cy + r * 0.06f, subTextPaint);

        // Center degree + cardinal readout
        textPaint.setTextSize(r * 0.36f);
        canvas.drawText(String.format(Locale.US, "%.0f°", bearingDeg), cx, cy + r * 0.06f, textPaint);
        subTextPaint.setTextSize(r * 0.18f);
        canvas.drawText(GeoCalculator.cardinalDirection(bearingDeg), cx, cy + r * 0.30f, subTextPaint);
    }
}
