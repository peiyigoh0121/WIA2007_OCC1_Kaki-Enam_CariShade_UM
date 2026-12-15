package com.um.carishade.ui;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;

import androidx.core.graphics.ColorUtils;

import com.um.carishade.model.CampusNode;
import com.um.carishade.model.ShadeSegment;
import com.um.carishade.model.ShadeSegment.ShadeType;
import com.um.carishade.model.ShadedRoute;

import org.osmdroid.util.BoundingBox;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ShadedMapOverlayManager {

    private static final int COLOR_NETWORK_SHADED = Color.parseColor("#A5D6A7");
    private static final int COLOR_NETWORK_EXPOSED = Color.parseColor("#FFE082");

    private static final int COLOR_ROUTE_SHADOW = Color.parseColor("#550D2B45");
    private static final int COLOR_ACTIVE_STEP = Color.parseColor("#1565C0");
    private static final int COLOR_COMPLETED_STEP = Color.parseColor("#66BB6A");
    private static final int COLOR_SHADED_UPCOMING = Color.parseColor("#2E7D32");
    private static final int COLOR_EXPOSED_UPCOMING = Color.parseColor("#EF6C00");

    private static final float WIDTH_NETWORK = 5f;
    private static final float WIDTH_UPCOMING = 12f;
    private static final float WIDTH_COMPLETED = 10f;
    private static final float WIDTH_ACTIVE_STEP = 18f;

    private static final float TILT_3D_DEGREES = 46f;
    private static final double WAZE_ZOOM_3D = 18.6;
    private static final double WAZE_ZOOM_2D = 18.2;

    private MapView mapView;
    private final List<Polyline> networkPolylines = new ArrayList<>();
    private final Map<Polyline, Integer> networkBaseColors = new HashMap<>();
    private final List<Polyline> activeRoutePolylines = new ArrayList<>();
    private Marker startMarker;
    private Marker endMarker;
    private Marker liveWalkerMarker;
    private Drawable walker3DArrowDrawable;
    private boolean is3DModeEnabled = true;

    private GeoPoint lastWalkerPos;
    private GeoPoint lastWalkerAhead;
    private int lastStepsTaken = 0;

    public ShadedMapOverlayManager() {
    }

    public ShadedMapOverlayManager(MapView mapView) {
        attachMap(mapView);
    }

    public void attachMap(MapView mapView) {
        this.mapView = mapView;
        if (mapView != null) {
            if (walker3DArrowDrawable == null) {
                walker3DArrowDrawable = create3DNavigationPuckDrawable(mapView);
            }
            apply3DPerspective(is3DModeEnabled);
        }
    }

    public void set3DModeEnabled(boolean enabled) {
        this.is3DModeEnabled = enabled;
        apply3DPerspective(enabled);
    }

    public boolean is3DModeEnabled() {
        return is3DModeEnabled;
    }

    public void apply3DPerspective(boolean enable3D) {
        if (mapView == null) {
            return;
        }
        mapView.post(() -> {
            float density = mapView.getContext().getResources().getDisplayMetrics().density;
            mapView.setCameraDistance(8000f * density);
            if (enable3D) {
                mapView.setPivotX(mapView.getWidth() / 2f);
                mapView.setPivotY(mapView.getHeight() * 0.62f);
                mapView.setRotationX(TILT_3D_DEGREES);
                mapView.setScaleX(1.24f);
                mapView.setScaleY(1.36f);
            } else {
                mapView.setRotationX(0f);
                mapView.setScaleX(1.0f);
                mapView.setScaleY(1.0f);
                mapView.setMapOrientation(0f, false);
            }
            mapView.invalidate();
        });
    }

    public void renderShadedNetwork(List<ShadeSegment> segments) {
        if (mapView == null) {
            return;
        }
        clearListPolylines(networkPolylines);
        networkBaseColors.clear();

        if (segments != null) {
            for (ShadeSegment segment : segments) {
                List<GeoPoint> points = extractCleanPoints(segment);
                if (points.size() < 2) {
                    continue;
                }
                int baseColor = segment.isShaded() ? COLOR_NETWORK_SHADED : COLOR_NETWORK_EXPOSED;
                Polyline line = new Polyline(mapView);
                line.setPoints(points);
                line.setWidth(WIDTH_NETWORK);
                line.setColor(baseColor);
                mapView.getOverlays().add(line);
                networkPolylines.add(line);
                networkBaseColors.put(line, baseColor);
            }
        }
        mapView.invalidate();
    }

    public void highlightActiveRoute(ShadedRoute route) {
        highlightStep(route, 0, true);
    }

    public void highlightStep(ShadedRoute route, int activeStepIndex) {
        highlightStep(route, activeStepIndex, true);
    }

    public void highlightStep(ShadedRoute route, int activeStepIndex, boolean centerCamera) {
        if (mapView == null) {
            return;
        }
        clearActiveRouteMarkersAndLines();

        if (route == null || route.isEmpty()) {
            mapView.invalidate();
            return;
        }

        List<ShadeSegment> segments = route.getSegments();
        int clampedIndex = Math.max(0, Math.min(activeStepIndex, segments.size() - 1));

        for (Polyline netLine : networkPolylines) {
            Integer baseColor = networkBaseColors.get(netLine);
            if (baseColor != null) {
                netLine.setColor(ColorUtils.setAlphaComponent(baseColor, 40));
            }
            if (netLine.getOutlinePaint() != null) {
                netLine.getOutlinePaint().setAlpha(40);
            }
        }

        List<GeoPoint> allRoutePoints = new ArrayList<>();
        List<GeoPoint> activeStepPoints = null;

        for (int i = 0; i < segments.size(); i++) {
            ShadeSegment segment = segments.get(i);
            List<GeoPoint> points = extractCleanPoints(segment);
            if (points.size() < 2) {
                continue;
            }

            List<GeoPoint> shadowPoints = offsetPointsFor3DShadow(points);
            Polyline shadowLine = new Polyline(mapView);
            shadowLine.setPoints(shadowPoints);
            shadowLine.setColor(COLOR_ROUTE_SHADOW);
            shadowLine.setWidth(i == clampedIndex ? WIDTH_ACTIVE_STEP + 6f : WIDTH_UPCOMING + 4f);
            mapView.getOverlays().add(shadowLine);
            activeRoutePolylines.add(shadowLine);

            Polyline line = new Polyline(mapView);
            line.setPoints(points);
            line.setTitle("Step " + (i + 1) + ": " + segment.getInstructionText());

            if (i == clampedIndex) {
                line.setColor(COLOR_ACTIVE_STEP);
                line.setWidth(WIDTH_ACTIVE_STEP);
                activeStepPoints = points;
            } else if (i < clampedIndex) {
                line.setColor(COLOR_COMPLETED_STEP);
                line.setWidth(WIDTH_COMPLETED);
            } else {
                boolean isShaded = segment.isShaded() || segment.getShadeType() != ShadeType.EXPOSED_SUN;
                line.setColor(isShaded ? COLOR_SHADED_UPCOMING : COLOR_EXPOSED_UPCOMING);
                line.setWidth(WIDTH_UPCOMING);
            }

            mapView.getOverlays().add(line);
            activeRoutePolylines.add(line);
            allRoutePoints.addAll(points);
        }

        if (!allRoutePoints.isEmpty()) {
            GeoPoint originPt = allRoutePoints.get(0);
            GeoPoint destPt = allRoutePoints.get(allRoutePoints.size() - 1);

            startMarker = new Marker(mapView);
            startMarker.setPosition(originPt);
            startMarker.setTitle("Start: " + (route.getOrigin() != null ? route.getOrigin().getName() : "Origin"));
            startMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            mapView.getOverlays().add(startMarker);

            endMarker = new Marker(mapView);
            endMarker.setPosition(destPt);
            endMarker.setTitle("Destination: " + (route.getDestination() != null ? route.getDestination().getName() : "Destination"));
            endMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            mapView.getOverlays().add(endMarker);

            if (activeStepPoints != null && !activeStepPoints.isEmpty()) {
                GeoPoint stepStart = activeStepPoints.get(0);
                GeoPoint stepNext = activeStepPoints.size() > 1 ? activeStepPoints.get(1) : stepStart;
                updateLivePosition(stepStart, stepNext, 0, centerCamera);
            }
        }

        apply3DPerspective(is3DModeEnabled);
        mapView.invalidate();
    }

    public void updateLivePosition(GeoPoint currentPos, GeoPoint targetAhead, int totalStepsTaken, boolean centerCamera) {
        if (mapView == null || currentPos == null) {
            return;
        }
        lastWalkerPos = currentPos;
        lastWalkerAhead = targetAhead != null ? targetAhead : currentPos;
        lastStepsTaken = totalStepsTaken;

        if (walker3DArrowDrawable == null) {
            walker3DArrowDrawable = create3DNavigationPuckDrawable(mapView);
        }
        if (liveWalkerMarker == null) {
            liveWalkerMarker = new Marker(mapView);
            liveWalkerMarker.setIcon(walker3DArrowDrawable);
            liveWalkerMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER);
            mapView.getOverlays().add(liveWalkerMarker);
        }

        double bearing = calculateBearing(currentPos, lastWalkerAhead);
        liveWalkerMarker.setPosition(currentPos);
        liveWalkerMarker.setRotation(is3DModeEnabled ? 0f : (float) bearing);
        liveWalkerMarker.setTitle(String.format(Locale.US, "Steps: %d · Heading %.0f°", totalStepsTaken, bearing));

        if (centerCamera) {
            focusCameraWazeStyle(currentPos, lastWalkerAhead, bearing, true);
        }
        mapView.invalidate();
    }

    public void focusCameraWazeStyle(GeoPoint currentPos, GeoPoint targetAhead, double bearing, boolean animate) {
        if (mapView == null || currentPos == null) {
            return;
        }
        GeoPoint ahead = targetAhead != null ? targetAhead : currentPos;
        double effectiveBearing = (bearing >= 0) ? bearing : calculateBearing(currentPos, ahead);

        apply3DPerspective(is3DModeEnabled);
        double routeViewingZoom = 16.8;
        if (is3DModeEnabled) {
            mapView.setMapOrientation((float) -effectiveBearing, false);
            double lookLat = currentPos.getLatitude() + (ahead.getLatitude() - currentPos.getLatitude()) * 0.25;
            double lookLon = currentPos.getLongitude() + (ahead.getLongitude() - currentPos.getLongitude()) * 0.25;
            mapView.getController().setZoom(routeViewingZoom);
            GeoPoint target = new GeoPoint(lookLat, lookLon);
            if (animate) {
                mapView.getController().animateTo(target);
            } else {
                mapView.getController().setCenter(target);
            }
        } else {
            mapView.setMapOrientation(0f, false);
            mapView.getController().setZoom(routeViewingZoom);
            if (animate) {
                mapView.getController().animateTo(currentPos);
            } else {
                mapView.getController().setCenter(currentPos);
            }
        }
        mapView.invalidate();
    }

    public GeoPoint getLastWalkerPos() {
        return lastWalkerPos;
    }

    public GeoPoint getLastWalkerAhead() {
        return lastWalkerAhead;
    }

    public void frameRouteBounds(ShadedRoute route) {
        if (mapView == null || route == null || route.isEmpty()) {
            return;
        }
        List<GeoPoint> pts = new ArrayList<>();
        for (ShadeSegment seg : route.getSegments()) {
            pts.addAll(extractCleanPoints(seg));
        }
        if (pts.size() >= 2) {
            BoundingBox box = BoundingBox.fromGeoPoints(pts);
            mapView.post(() -> {
                mapView.zoomToBoundingBox(box, true, 160);
                apply3DPerspective(is3DModeEnabled);
            });
        }
    }

    public List<GeoPoint> getSegmentPoints(ShadeSegment segment) {
        return extractCleanPoints(segment);
    }

    public void clearActiveRoute() {
        if (mapView == null) {
            return;
        }
        clearActiveRouteMarkersAndLines();
        for (Polyline netLine : networkPolylines) {
            Integer baseColor = networkBaseColors.get(netLine);
            if (baseColor != null) {
                netLine.setColor(baseColor);
            }
            if (netLine.getOutlinePaint() != null) {
                netLine.getOutlinePaint().setAlpha(255);
            }
        }
        apply3DPerspective(is3DModeEnabled);
        mapView.invalidate();
    }

    private List<GeoPoint> offsetPointsFor3DShadow(List<GeoPoint> src) {
        List<GeoPoint> out = new ArrayList<>(src.size());
        for (GeoPoint p : src) {
            out.add(new GeoPoint(p.getLatitude() - 0.000035, p.getLongitude() + 0.000035));
        }
        return out;
    }

    private Drawable create3DNavigationPuckDrawable(MapView view) {
        int size = Math.round(42 * view.getContext().getResources().getDisplayMetrics().density);
        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);

        float cx = size / 2f;
        float cy = size / 2f;

        Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        shadowPaint.setColor(Color.parseColor("#55000000"));
        canvas.drawCircle(cx, cy + size * 0.08f, size * 0.36f, shadowPaint);

        Paint haloPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        haloPaint.setColor(Color.WHITE);
        canvas.drawCircle(cx, cy, size * 0.36f, haloPaint);

        Paint arrowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        arrowPaint.setColor(Color.parseColor("#1565C0"));
        Path chevron = new Path();
        chevron.moveTo(cx, cy - size * 0.24f);
        chevron.lineTo(cx + size * 0.20f, cy + size * 0.18f);
        chevron.lineTo(cx, cy + size * 0.08f);
        chevron.lineTo(cx - size * 0.20f, cy + size * 0.18f);
        chevron.close();
        canvas.drawPath(chevron, arrowPaint);

        return new BitmapDrawable(view.getResources(), bmp);
    }

    private double calculateBearing(GeoPoint from, GeoPoint to) {
        double lat1 = Math.toRadians(from.getLatitude());
        double lat2 = Math.toRadians(to.getLatitude());
        double dLon = Math.toRadians(to.getLongitude() - from.getLongitude());

        double y = Math.sin(dLon) * Math.cos(lat2);
        double x = Math.cos(lat1) * Math.sin(lat2)
                - Math.sin(lat1) * Math.cos(lat2) * Math.cos(dLon);
        double bearing = Math.toDegrees(Math.atan2(y, x));
        return (bearing + 360.0) % 360.0;
    }

    private void clearActiveRouteMarkersAndLines() {
        clearListPolylines(activeRoutePolylines);
        if (startMarker != null) {
            mapView.getOverlays().remove(startMarker);
            startMarker = null;
        }
        if (endMarker != null) {
            mapView.getOverlays().remove(endMarker);
            endMarker = null;
        }
        if (liveWalkerMarker != null) {
            mapView.getOverlays().remove(liveWalkerMarker);
            liveWalkerMarker = null;
        }
    }

    private void clearListPolylines(List<Polyline> targetList) {
        for (Polyline line : targetList) {
            mapView.getOverlays().remove(line);
        }
        targetList.clear();
    }

    private List<GeoPoint> extractCleanPoints(ShadeSegment segment) {
        List<GeoPoint> points = new ArrayList<>();
        if (segment == null) {
            return points;
        }

        List<double[]> coords = segment.getPolylineCoords();
        if (coords != null && !coords.isEmpty()) {
            for (double[] pair : coords) {
                if (pair != null && pair.length >= 2) {
                    points.add(new GeoPoint(pair[0], pair[1]));
                }
            }
        }

        if (points.size() < 2) {
            points.clear();
            CampusNode start = segment.getStartNode();
            CampusNode end = segment.getEndNode();
            if (start != null) {
                points.add(new GeoPoint(start.getLatitude(), start.getLongitude()));
            }
            if (end != null) {
                points.add(new GeoPoint(end.getLatitude(), end.getLongitude()));
            }
        }

        return points;
    }
}