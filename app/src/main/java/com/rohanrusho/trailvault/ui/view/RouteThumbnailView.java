package com.rohanrusho.trailvault.ui.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.rohanrusho.trailvault.R;
import com.rohanrusho.trailvault.data.db.entity.LocationPointEntity;

import java.util.ArrayList;
import java.util.List;

/**
 * Compact rounded route preview thumbnail for journey cards.
 */
public class RouteThumbnailView extends View {

    private final List<LocationPointEntity> points = new ArrayList<>();
    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();

    public RouteThumbnailView(Context context) { super(context); init(context); }
    public RouteThumbnailView(Context context, @Nullable AttributeSet attrs) { super(context, attrs); init(context); }
    public RouteThumbnailView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) { super(context, attrs, defStyleAttr); init(context); }

    private void init(Context context) {
        bgPaint.setColor(ContextCompat.getColor(context, R.color.tv_map_bg));
        linePaint.setColor(ContextCompat.getColor(context, R.color.tv_route_line));
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(4.5f);
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setStrokeJoin(Paint.Join.ROUND);
    }

    public void setPoints(List<LocationPointEntity> pts) {
        points.clear();
        if (pts != null) points.addAll(pts);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        rect.set(0, 0, w, h);
        canvas.drawRoundRect(rect, 28f, 28f, bgPaint);

        if (points.size() < 2) {
            dotPaint.setColor(0x44B8D98A);
            canvas.drawCircle(w * 0.5f, h * 0.5f, 8f, dotPaint);
            return;
        }

        double minLat = Double.MAX_VALUE, maxLat = -Double.MAX_VALUE;
        double minLng = Double.MAX_VALUE, maxLng = -Double.MAX_VALUE;
        for (LocationPointEntity p : points) {
            if (p.latitude < minLat) minLat = p.latitude;
            if (p.latitude > maxLat) maxLat = p.latitude;
            if (p.longitude < minLng) minLng = p.longitude;
            if (p.longitude > maxLng) maxLng = p.longitude;
        }
        double latSpan = Math.max(1e-5, maxLat - minLat);
        double lngSpan = Math.max(1e-5, maxLng - minLng);
        float pad = 20f;
        float rw = w - pad * 2f;
        float rh = h - pad * 2f;

        path.reset();
        float sx = 0, sy = 0, ex = 0, ey = 0;
        for (int i = 0; i < points.size(); i++) {
            LocationPointEntity p = points.get(i);
            float px = pad + (float) ((p.longitude - minLng) / lngSpan) * rw;
            float py = h - pad - (float) ((p.latitude - minLat) / latSpan) * rh;
            if (i == 0) {
                path.moveTo(px, py);
                sx = px;
                sy = py;
            } else {
                path.lineTo(px, py);
            }
            ex = px;
            ey = py;
        }
        canvas.drawPath(path, linePaint);
        dotPaint.setColor(ContextCompat.getColor(getContext(), R.color.tv_marker_start));
        canvas.drawCircle(sx, sy, 5.5f, dotPaint);
        dotPaint.setColor(ContextCompat.getColor(getContext(), R.color.tv_marker_end));
        canvas.drawCircle(ex, ey, 5.5f, dotPaint);
    }
}
