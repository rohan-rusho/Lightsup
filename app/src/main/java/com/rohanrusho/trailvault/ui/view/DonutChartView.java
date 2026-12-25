package com.rohanrusho.trailvault.ui.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.rohanrusho.trailvault.R;
import com.rohanrusho.trailvault.data.model.JourneyType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Donut ring chart displaying journey type distribution.
 */
public class DonutChartView extends View {

    private static final int[] COLORS = {
            0xFFB8D98A, 0xFF4A9B78, 0xFF246B50, 0xFF60A5FA, 0xFFFACC15, 0xFFFB923C, 0xFF94A3B8
    };

    private final List<Double> slices = new ArrayList<>();
    private final Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();
    private double total = 0.0;

    public DonutChartView(Context context) { super(context); init(context); }
    public DonutChartView(Context context, @Nullable AttributeSet attrs) { super(context, attrs); init(context); }
    public DonutChartView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) { super(context, attrs, defStyleAttr); init(context); }

    private void init(Context context) {
        arcPaint.setStyle(Paint.Style.STROKE);
        arcPaint.setStrokeCap(Paint.Cap.BUTT);
        textPaint.setColor(ContextCompat.getColor(context, R.color.tv_text_primary));
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setFakeBoldText(true);
    }

    public void setDistribution(Map<JourneyType, Double> map) {
        slices.clear();
        total = 0.0;
        if (map != null) {
            for (Double val : map.values()) {
                if (val != null && val > 0) {
                    slices.add(val);
                    total += val;
                }
            }
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        float size = Math.min(w, h) * 0.78f;
        float stroke = size * 0.19f;
        arcPaint.setStrokeWidth(stroke);
        oval.set((w - size) * 0.5f, (h - size) * 0.5f, (w + size) * 0.5f, (h + size) * 0.5f);

        if (total <= 0.0 || slices.isEmpty()) {
            arcPaint.setColor(ContextCompat.getColor(getContext(), R.color.tv_surface_elevated));
            canvas.drawOval(oval, arcPaint);
            textPaint.setTextSize(26f);
            canvas.drawText("—", w * 0.5f, h * 0.5f + 10f, textPaint);
            return;
        }

        float startAngle = -90f;
        for (int i = 0; i < slices.size(); i++) {
            float sweep = (float) (slices.get(i) / total) * 360f;
            arcPaint.setColor(COLORS[i % COLORS.length]);
            canvas.drawArc(oval, startAngle, Math.max(1f, sweep - 2f), false, arcPaint);
            startAngle += sweep;
        }
        textPaint.setTextSize(size * 0.17f);
        canvas.drawText(slices.size() + " types", w * 0.5f, h * 0.5f + 8f, textPaint);
    }
}
