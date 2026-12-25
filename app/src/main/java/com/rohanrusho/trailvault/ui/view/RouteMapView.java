package com.rohanrusho.trailvault.ui.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.rohanrusho.trailvault.R;
import com.rohanrusho.trailvault.data.db.entity.BookmarkEntity;
import com.rohanrusho.trailvault.data.db.entity.LocationPointEntity;
import com.rohanrusho.trailvault.data.db.entity.StopEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 100% offline coordinate-based route canvas with topographic grid aesthetic,
 * glowing lime-moss route polyline, direction arrows, start/finish/stop/bookmark markers,
 * pinch-to-zoom, pan, and tap-to-inspect telemetry.
 */
public class RouteMapView extends View {

    public interface OnPointInspectListener {
        void onPointSelected(LocationPointEntity point);
        void onBookmarkSelected(BookmarkEntity bookmark);
        void onStopSelected(StopEntity stop);
    }

    private final List<LocationPointEntity> points = new ArrayList<>();
    private final List<StopEntity> stops = new ArrayList<>();
    private final List<BookmarkEntity> bookmarks = new ArrayList<>();

    private double currentLat, currentLng;
    private boolean hasCurrentLocation;
    private float currentBearingDeg;
    private boolean interactive = true;

    private double minLat, maxLat, minLng, maxLng;
    private boolean hasBounds;

    private float zoom = 1f;
    private float panX = 0f;
    private float panY = 0f;
    private int selectedPointIndex = -1;

    private OnPointInspectListener inspectListener;
    private ScaleGestureDetector scaleDetector;
    private GestureDetector gestureDetector;

    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint contourPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint routePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dashPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint markerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint markerRingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path routePath = new Path();

    public RouteMapView(Context context) {
        super(context);
        init(context);
    }

    public RouteMapView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public RouteMapView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        bgPaint.setColor(ContextCompat.getColor(context, R.color.tv_map_bg));
        gridPaint.setColor(ContextCompat.getColor(context, R.color.tv_map_grid));
        gridPaint.setStrokeWidth(1.5f);

        contourPaint.setColor(ContextCompat.getColor(context, R.color.tv_map_contour));
        contourPaint.setStyle(Paint.Style.STROKE);
        contourPaint.setStrokeWidth(1.5f);

        glowPaint.setColor(ContextCompat.getColor(context, R.color.tv_route_glow));
        glowPaint.setStyle(Paint.Style.STROKE);
        glowPaint.setStrokeWidth(18f);
        glowPaint.setStrokeCap(Paint.Cap.ROUND);
        glowPaint.setStrokeJoin(Paint.Join.ROUND);

        routePaint.setColor(ContextCompat.getColor(context, R.color.tv_route_line));
        routePaint.setStyle(Paint.Style.STROKE);
        routePaint.setStrokeWidth(6.5f);
        routePaint.setStrokeCap(Paint.Cap.ROUND);
        routePaint.setStrokeJoin(Paint.Join.ROUND);

        dashPaint.setColor(0x66B8D98A);
        dashPaint.setStyle(Paint.Style.STROKE);
        dashPaint.setStrokeWidth(3f);
        dashPaint.setPathEffect(new DashPathEffect(new float[]{10f, 12f}, 0f));

        markerRingPaint.setColor(0xFFFFFFFF);
        markerRingPaint.setStyle(Paint.Style.STROKE);
        markerRingPaint.setStrokeWidth(3.5f);

        textPaint.setColor(ContextCompat.getColor(context, R.color.tv_text_on_hero_muted));
        textPaint.setTextSize(26f);

        scaleDetector = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScale(ScaleGestureDetector detector) {
                if (!interactive) return false;
                zoom = Math.max(0.6f, Math.min(8f, zoom * detector.getScaleFactor()));
                invalidate();
                return true;
            }
        });

        gestureDetector = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onScroll(MotionEvent e1, MotionEvent e2, float dx, float dy) {
                if (!interactive) return false;
                panX -= dx;
                panY -= dy;
                invalidate();
                return true;
            }

            @Override
            public boolean onDoubleTap(MotionEvent e) {
                if (!interactive) return false;
                resetCamera();
                return true;
            }

            @Override
            public boolean onSingleTapConfirmed(MotionEvent e) {
                if (!interactive) return false;
                handleTap(e.getX(), e.getY());
                return true;
            }
        });
    }

    public void setInteractive(boolean interactive) {
        this.interactive = interactive;
    }

    public void setOnPointInspectListener(OnPointInspectListener listener) {
        this.inspectListener = listener;
    }

    public void setData(List<LocationPointEntity> pts, List<StopEntity> stopList, List<BookmarkEntity> bmList) {
        points.clear();
        if (pts != null) points.addAll(pts);
        stops.clear();
        if (stopList != null) stops.addAll(stopList);
        bookmarks.clear();
        if (bmList != null) bookmarks.addAll(bmList);
        selectedPointIndex = -1;
        recomputeBounds();
        invalidate();
    }

    public void setCurrentLocation(double lat, double lng, boolean hasLoc, float bearingDeg) {
        this.currentLat = lat;
        this.currentLng = lng;
        this.hasCurrentLocation = hasLoc;
        this.currentBearingDeg = bearingDeg;
        if (hasLoc && !hasBounds) {
            minLat = maxLat = lat;
            minLng = maxLng = lng;
            hasBounds = true;
        }
        invalidate();
    }

    public void resetCamera() {
        zoom = 1f;
        panX = 0f;
        panY = 0f;
        invalidate();
    }

    private void recomputeBounds() {
        hasBounds = false;
        minLat = Double.MAX_VALUE;
        maxLat = -Double.MAX_VALUE;
        minLng = Double.MAX_VALUE;
        maxLng = -Double.MAX_VALUE;

        for (LocationPointEntity p : points) {
            expandBounds(p.latitude, p.longitude);
        }
        for (StopEntity s : stops) {
            expandBounds(s.latitude, s.longitude);
        }
        for (BookmarkEntity b : bookmarks) {
            expandBounds(b.latitude, b.longitude);
        }
        if (hasCurrentLocation) {
            expandBounds(currentLat, currentLng);
        }
    }

    private void expandBounds(double lat, double lng) {
        if (lat < minLat) minLat = lat;
        if (lat > maxLat) maxLat = lat;
        if (lng < minLng) minLng = lng;
        if (lng > maxLng) maxLng = lng;
        hasBounds = true;
    }

    private float toScreenX(double lng, float w, float h) {
        double latMid = (minLat + maxLat) * 0.5;
        double cosLat = Math.max(0.2, Math.cos(Math.toRadians(latMid)));
        double spanLng = Math.max(0.0008, (maxLng - minLng)) * cosLat;
        double spanLat = Math.max(0.0008, maxLat - minLat);
        float pad = Math.min(w, h) * 0.14f;
        float scale = Math.min((w - pad * 2f) / (float) spanLng, (h - pad * 2f) / (float) spanLat) * zoom;
        double midLng = (minLng + maxLng) * 0.5;
        return w * 0.5f + panX + (float) ((lng - midLng) * cosLat * scale);
    }

    private float toScreenY(double lat, float w, float h) {
        double latMid = (minLat + maxLat) * 0.5;
        double cosLat = Math.max(0.2, Math.cos(Math.toRadians(latMid)));
        double spanLng = Math.max(0.0008, (maxLng - minLng)) * cosLat;
        double spanLat = Math.max(0.0008, maxLat - minLat);
        float pad = Math.min(w, h) * 0.14f;
        float scale = Math.min((w - pad * 2f) / (float) spanLng, (h - pad * 2f) / (float) spanLat) * zoom;
        return h * 0.5f + panY - (float) ((lat - latMid) * scale);
    }

    private void handleTap(float x, float y) {
        if (inspectListener == null || !hasBounds) return;
        float w = getWidth();
        float h = getHeight();
        float threshold = 48f;

        for (BookmarkEntity b : bookmarks) {
            float bx = toScreenX(b.longitude, w, h);
            float by = toScreenY(b.latitude, w, h);
            if (Math.hypot(x - bx, y - by) < threshold) {
                inspectListener.onBookmarkSelected(b);
                return;
            }
        }
        for (StopEntity s : stops) {
            float sx = toScreenX(s.longitude, w, h);
            float sy = toScreenY(s.latitude, w, h);
            if (Math.hypot(x - sx, y - sy) < threshold) {
                inspectListener.onStopSelected(s);
                return;
            }
        }
        float bestDist = threshold;
        int bestIdx = -1;
        for (int i = 0; i < points.size(); i++) {
            LocationPointEntity p = points.get(i);
            float px = toScreenX(p.longitude, w, h);
            float py = toScreenY(p.latitude, w, h);
            float d = (float) Math.hypot(x - px, y - py);
            if (d < bestDist) {
                bestDist = d;
                bestIdx = i;
            }
        }
        if (bestIdx >= 0) {
            selectedPointIndex = bestIdx;
            inspectListener.onPointSelected(points.get(bestIdx));
            invalidate();
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (!interactive) return super.onTouchEvent(event);
        getParent().requestDisallowInterceptTouchEvent(true);
        boolean s = scaleDetector.onTouchEvent(event);
        boolean g = gestureDetector.onTouchEvent(event);
        return s || g || super.onTouchEvent(event);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();

        // Dark forest map backdrop
        canvas.drawRect(0, 0, w, h, bgPaint);

        // Subtle topographic contour rings
        float cx = w * 0.5f;
        float cy = h * 0.5f;
        for (int r = 1; r <= 4; r++) {
            canvas.drawCircle(cx + panX * 0.12f, cy + panY * 0.12f, Math.min(w, h) * 0.18f * r, contourPaint);
        }

        // Coordinate grid
        float step = Math.max(60f, Math.min(w, h) / 6f);
        for (float x = step * 0.5f; x < w; x += step) {
            canvas.drawLine(x, 0, x, h, gridPaint);
        }
        for (float y = step * 0.5f; y < h; y += step) {
            canvas.drawLine(0, y, w, y, gridPaint);
        }

        if (!hasBounds || (points.isEmpty() && !hasCurrentLocation)) {
            textPaint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText("Offline GPS canvas ready", cx, cy - 8f, textPaint);
            textPaint.setTextSize(22f);
            canvas.drawText("Waiting for satellite coordinates…", cx, cy + 28f, textPaint);
            textPaint.setTextSize(26f);
            textPaint.setTextAlign(Paint.Align.LEFT);
            return;
        }

        // Draw route polyline
        if (points.size() >= 2) {
            routePath.reset();
            for (int i = 0; i < points.size(); i++) {
                LocationPointEntity p = points.get(i);
                float px = toScreenX(p.longitude, w, h);
                float py = toScreenY(p.latitude, w, h);
                if (i == 0) routePath.moveTo(px, py);
                else routePath.lineTo(px, py);
            }
            canvas.drawPath(routePath, glowPaint);
            canvas.drawPath(routePath, routePaint);
            canvas.drawPath(routePath, dashPaint);

            // Direction chevrons every ~1/5 of route
            int arrowStep = Math.max(8, points.size() / 5);
            for (int i = arrowStep; i < points.size() - 2; i += arrowStep) {
                LocationPointEntity a = points.get(i - 1);
                LocationPointEntity b = points.get(i);
                float ax = toScreenX(a.longitude, w, h);
                float ay = toScreenY(a.latitude, w, h);
                float bx = toScreenX(b.longitude, w, h);
                float by = toScreenY(b.latitude, w, h);
                float angle = (float) Math.atan2(by - ay, bx - ax);
                drawArrow(canvas, bx, by, angle);
            }
        }

        // Stop markers (amber)
        for (StopEntity s : stops) {
            float sx = toScreenX(s.longitude, w, h);
            float sy = toScreenY(s.latitude, w, h);
            markerPaint.setColor(ContextCompat.getColor(getContext(), R.color.tv_marker_stop));
            canvas.drawCircle(sx, sy, 10f, markerPaint);
            canvas.drawCircle(sx, sy, 10f, markerRingPaint);
        }

        // Bookmark markers (blue)
        for (BookmarkEntity b : bookmarks) {
            float bx = toScreenX(b.longitude, w, h);
            float by = toScreenY(b.latitude, w, h);
            markerPaint.setColor(ContextCompat.getColor(getContext(), R.color.tv_marker_bookmark));
            canvas.drawCircle(bx, by, 10f, markerPaint);
            canvas.drawCircle(bx, by, 10f, markerRingPaint);
        }

        // Start & finish markers
        if (!points.isEmpty()) {
            LocationPointEntity start = points.get(0);
            float sx = toScreenX(start.longitude, w, h);
            float sy = toScreenY(start.latitude, w, h);
            markerPaint.setColor(ContextCompat.getColor(getContext(), R.color.tv_marker_start));
            canvas.drawCircle(sx, sy, 12f, markerPaint);
            canvas.drawCircle(sx, sy, 12f, markerRingPaint);

            LocationPointEntity end = points.get(points.size() - 1);
            float ex = toScreenX(end.longitude, w, h);
            float ey = toScreenY(end.latitude, w, h);
            markerPaint.setColor(ContextCompat.getColor(getContext(), R.color.tv_marker_end));
            canvas.drawCircle(ex, ey, 11f, markerPaint);
            canvas.drawCircle(ex, ey, 11f, markerRingPaint);
        }

        // Live current position dot + heading cone
        if (hasCurrentLocation) {
            float px = toScreenX(currentLng, w, h);
            float py = toScreenY(currentLat, w, h);
            markerPaint.setColor(0x44B8D98A);
            canvas.drawCircle(px, py, 28f, markerPaint);
            markerPaint.setColor(ContextCompat.getColor(getContext(), R.color.tv_accent));
            canvas.drawCircle(px, py, 12f, markerPaint);
            canvas.drawCircle(px, py, 12f, markerRingPaint);
        }

        // Selected point ring
        if (selectedPointIndex >= 0 && selectedPointIndex < points.size()) {
            LocationPointEntity sp = points.get(selectedPointIndex);
            float sx = toScreenX(sp.longitude, w, h);
            float sy = toScreenY(sp.latitude, w, h);
            markerPaint.setColor(0xFFFFFFFF);
            canvas.drawCircle(sx, sy, 14f, markerPaint);
            markerPaint.setColor(ContextCompat.getColor(getContext(), R.color.tv_primary));
            canvas.drawCircle(sx, sy, 8f, markerPaint);
        }

        // Subtle offline label + live coordinate footer
        textPaint.setTextAlign(Paint.Align.LEFT);
        textPaint.setTextSize(22f);
        String coordHint = String.format(Locale.US, "OFFLINE GRID · %.4f, %.4f",
                (minLat + maxLat) * 0.5, (minLng + maxLng) * 0.5);
        canvas.drawText(coordHint, 24f, h - 22f, textPaint);
    }

    private void drawArrow(Canvas canvas, float x, float y, float angleRad) {
        float size = 12f;
        Path p = new Path();
        p.moveTo(x + (float) Math.cos(angleRad) * size, y + (float) Math.sin(angleRad) * size);
        p.lineTo(x + (float) Math.cos(angleRad + 2.4f) * size, y + (float) Math.sin(angleRad + 2.4f) * size);
        p.lineTo(x + (float) Math.cos(angleRad - 2.4f) * size, y + (float) Math.sin(angleRad - 2.4f) * size);
        p.close();
        markerPaint.setColor(ContextCompat.getColor(getContext(), R.color.tv_accent));
        canvas.drawPath(p, markerPaint);
    }
}
