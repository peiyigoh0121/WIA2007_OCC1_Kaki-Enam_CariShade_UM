package com.um.carishade.ui;

import android.graphics.Color;

import com.um.carishade.model.ShadeSegment;
import com.um.carishade.model.ShadeSegment.ShadeType;
import com.um.carishade.model.ShadedRoute;

import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Polyline;

import java.util.ArrayList;
import java.util.List;

public class ShadedMapOverlayManager {

    private MapView mapView;

    public void attachMap(MapView mapView) {
        this.mapView = mapView;
    }

    public int getColorForShadeType(ShadeType shadeType) {
        switch (shadeType) {
            case INDOOR_AC:
                return Color.parseColor("#0D9488"); // Teal for indoor AC corridors
            case COVERED_WALKWAY:
                return Color.parseColor("#15803D"); // Deep green for covered walkways
            case TREE_CANOPY:
                return Color.parseColor("#65A30D"); // Leaf green for tree shade
            case EXPOSED_SUN:
            default:
                return Color.parseColor("#EA580C"); // Warm orange for sun exposure
        }
    }

    public void renderShadedNetwork(List<ShadeSegment> segments) {
        if (mapView == null || segments == null || segments.isEmpty()) return;

        for (ShadeSegment segment : segments) {
            int color = getColorForShadeType(segment.getShadeType());
            List<double[]> coords = segment.getPolylineCoords();

            if (coords.size() >= 2) {
                List<GeoPoint> geoPoints = new ArrayList<>();
                for (double[] latLng : coords) {
                    geoPoints.add(new GeoPoint(latLng[0], latLng[1]));
                }

                Polyline line = new Polyline(mapView);
                line.setPoints(geoPoints);
                line.getOutlinePaint().setColor(color);
                line.getOutlinePaint().setStrokeWidth(10f);
                mapView.getOverlays().add(line);
            }
        }
        mapView.invalidate();
    }

    public void highlightActiveRoute(ShadedRoute route) {
        if (route == null || route.isEmpty()) return;
        renderShadedNetwork(route.getSegments());
    }
}