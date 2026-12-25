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
import com.rohanrusho.trailvault.data.repository.StatisticsRepository;

import java.util.ArrayList;
import java.util.List;

/**
 * Minimal rounded bar chart view for daily/weekly/monthly distances.
 */
public class BarChartView extends View {

    private final List<StatisticsRepository.BarEntry> entries = new ArrayList<>();
    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    public BarChartView(Context context) { super(context); init(context); }
    public BarChartView(Context context, @Nullable AttributeSet attrs) { super(context, attrs); init(context); }
    public BarChartView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) { super(context, attrs, defStyleAttr); init(context); }

    private void init(Context context) {
        barPaint.setColor(ContextCompat.getColor(context, R.color.tv_accent));
        trackPaint.setColor(ContextCompat.getColor(context, R.color.tv_surface_elevated));
        labelPaint.setColor(ContextCompat.getColor(context, R.color.tv_text_secondary));
        labelPaint.setTextSize(24f);
        labelPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setEntries(List<StatisticsRepository.BarEntry> list) {
        entries.clear();
        if (list != null) entries.addAll(list);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (entries.isEmpty()) {
            canvas.drawText("No recorded distance data yet", w * 0.5f, h * 0.5f, labelPaint);
            return;
        }
        double max = 0.0;
        for (StatisticsRepository.BarEntry e : entries) {
            if (e.value > max) max = e.value;
        }
        if (max <= 0.0) max = 1.0;

        int n = Math.min(entries.size(), 12);
        int start = Math.max(0, entries.size() - n);
        float slotW = w / n;
        float barW = Math.min(48f, slotW * 0.56f);
        float topPad = 18f;
        float bottomPad = 42f;
        float maxBarH = h - topPad - bottomPad;

        for (int i = 0; i < n; i++) {
            StatisticsRepository.BarEntry e = entries.get(start + i);
            float cx = slotW * i + slotW * 0.5f;
            float left = cx - barW * 0.5f;
            float right = cx + barW * 0.5f;

            rect.set(left, topPad, right, h - bottomPad);
            canvas.drawRoundRect(rect, 12f, 12f, trackPaint);

            float frac = (float) Math.max(e.value > 0 ? 0.06 : 0.0, e.value / max);
            float barTop = (h - bottomPad) - maxBarH * frac;
            if (e.value > 0) {
                rect.set(left, barTop, right, h - bottomPad);
                canvas.drawRoundRect(rect, 12f, 12f, barPaint);
            }
            canvas.drawText(e.label, cx, h - 12f, labelPaint);
        }
    }
}
