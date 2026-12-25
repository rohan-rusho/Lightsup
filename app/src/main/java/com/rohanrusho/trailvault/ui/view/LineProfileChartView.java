package com.rohanrusho.trailvault.ui.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.rohanrusho.trailvault.R;

import java.util.ArrayList;
import java.util.List;

/**
 * Smooth area/line profile chart for speed and elevation analytics.
 */
public class LineProfileChartView extends View {

    private final List<Float> values = new ArrayList<>();
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path linePath = new Path();
    private final Path fillPath = new Path();

    public LineProfileChartView(Context context) { super(context); init(context); }
    public LineProfileChartView(Context context, @Nullable AttributeSet attrs) { super(context, attrs); init(context); }
    public LineProfileChartView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) { super(context, attrs, defStyleAttr); init(context); }

    private void init(Context context) {
        linePaint.setColor(ContextCompat.getColor(context, R.color.tv_accent));
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(4.5f);
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setStrokeJoin(Paint.Join.ROUND);

        fillPaint.setColor(0x28B8D98A);
        fillPaint.setStyle(Paint.Style.FILL);

        gridPaint.setColor(ContextCompat.getColor(context, R.color.tv_divider));
        gridPaint.setStrokeWidth(1.5f);

        textPaint.setColor(ContextCompat.getColor(context, R.color.tv_text_secondary));
        textPaint.setTextSize(24f);
        textPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setAccentColor(int color) {
        linePaint.setColor(color);
        fillPaint.setColor((color & 0x00FFFFFF) | 0x28000000);
        invalidate();
    }

    public void setValues(List<Float> list) {
        values.clear();
        if (list != null) values.addAll(list);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (values.size() < 2) {
            canvas.drawText("No profile samples yet", w * 0.5f, h * 0.5f, textPaint);
            return;
        }
        float min = Float.MAX_VALUE, max = -Float.MAX_VALUE;
        for (float v : values) {
            if (v < min) min = v;
            if (v > max) max = v;
        }
        float span = Math.max(1f, max - min);
        float pad = 20f;
        float cw = w - pad * 2f;
        float ch = h - pad * 2f;

        canvas.drawLine(pad, h - pad, w - pad, h - pad, gridPaint);
        canvas.drawLine(pad, h * 0.5f, w - pad, h * 0.5f, gridPaint);

        linePath.reset();
        fillPath.reset();
        for (int i = 0; i < values.size(); i++) {
            float x = pad + (i / (float) (values.size() - 1)) * cw;
            float y = (h - pad) - ((values.get(i) - min) / span) * ch;
            if (i == 0) {
                linePath.moveTo(x, y);
                fillPath.moveTo(x, h - pad);
                fillPath.lineTo(x, y);
            } else {
                linePath.lineTo(x, y);
                fillPath.lineTo(x, y);
            }
        }
        fillPath.lineTo(w - pad, h - pad);
        fillPath.close();

        canvas.drawPath(fillPath, fillPaint);
        canvas.drawPath(linePath, linePaint);
    }
}
