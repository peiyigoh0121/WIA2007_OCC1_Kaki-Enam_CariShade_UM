package com.um.carishade.logic;

import org.osmdroid.util.BoundingBox;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;

public final class CampusMapBoundsConfig {

    // Tighter UM Campus Bounds (FSKTM, KK8, KK10, Perdanasiswa)
    public static final double NORTH_LAT = 3.1295;
    public static final double SOUTH_LAT = 3.1165;
    public static final double EAST_LON  = 101.6585;
    public static final double WEST_LON  = 101.6465;

    // Centred directly on the FSKTM - KK8 - KK10 corridor
    public static final GeoPoint UM_DEFAULT_CENTER = new GeoPoint(3.1235, 101.6525);
    public static final double DEFAULT_ZOOM = 17.0;
    public static final double MIN_ZOOM = 15.5;
    public static final double MAX_ZOOM = 19.5;

    private CampusMapBoundsConfig() {}

    public static BoundingBox getUmCampusBoundingBox() {
        return new BoundingBox(NORTH_LAT, EAST_LON, SOUTH_LAT, WEST_LON);
    }

    public static void applyCampusBoundaries(MapView mapView) {
        if (mapView == null) return;

        mapView.setMultiTouchControls(true);
        mapView.setMinZoomLevel(MIN_ZOOM);
        mapView.setMaxZoomLevel(MAX_ZOOM);
        mapView.setScrollableAreaLimitDouble(getUmCampusBoundingBox());

        mapView.getController().setZoom(DEFAULT_ZOOM);
        mapView.getController().setCenter(UM_DEFAULT_CENTER);
    }
}