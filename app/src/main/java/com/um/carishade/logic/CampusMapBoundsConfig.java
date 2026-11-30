package com.um.carishade.logic;

import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.BoundingBox;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;

public class CampusMapBoundsConfig {

    // UM campus coordinates covering FSKTM, KK8, and KK10
    private static final double NORTH_LAT = 3.1335;
    private static final double SOUTH_LAT = 3.1245;
    private static final double EAST_LNG = 101.6565;
    private static final double WEST_LNG = 101.6480;

    private static final GeoPoint UM_CAMPUS_CENTER = new GeoPoint(3.1288, 101.6518);
    private static final double DEFAULT_ZOOM = 17.0;
    private static final double MIN_ZOOM = 15.5;
    private static final double MAX_ZOOM = 20.5;

    public static void applyCampusBoundaries(MapView mapView) {
        if (mapView == null) return;

        mapView.setTileSource(TileSourceFactory.MAPNIK);
        mapView.setMultiTouchControls(true);

        // Lock zoom range around the campus
        mapView.setMinZoomLevel(MIN_ZOOM);
        mapView.setMaxZoomLevel(MAX_ZOOM);

        // Restrict scrollable area to FSKTM - KK8 - KK10
        BoundingBox umCampusBounds = new BoundingBox(NORTH_LAT, EAST_LNG, SOUTH_LAT, WEST_LNG);
        mapView.setScrollableAreaLimitDouble(umCampusBounds);

        // Center initial camera view
        mapView.getController().setZoom(DEFAULT_ZOOM);
        mapView.getController().setCenter(UM_CAMPUS_CENTER);
    }
}