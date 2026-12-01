package com.um.carishade;

import android.os.Bundle;
import android.util.Log;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.um.carishade.data.CampusPathRepository;
import com.um.carishade.data.CoolShelterDatabaseHelper;
import com.um.carishade.logic.CampusMapBoundsConfig;
import com.um.carishade.logic.RouteScoreCalculator;
import com.um.carishade.logic.ShadedPathfinder;
import com.um.carishade.model.CampusNode;
import com.um.carishade.model.CoolShelter;
import com.um.carishade.model.ShadeSegment;
import com.um.carishade.model.ShadedRoute;
import com.um.carishade.ui.CoolShelterOverlayManager;
import com.um.carishade.ui.NavigationOverlayFragment;
import com.um.carishade.ui.ShadedMapOverlayManager;
import com.um.carishade.ui.ShelterDetailsBottomSheet;

import org.osmdroid.config.Configuration;
import org.osmdroid.util.BoundingBox;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "CariShade_Map";

    private MapView mapView;
    private CampusPathRepository pathRepository;
    private ShadedPathfinder shadedPathfinder;
    private ShadedMapOverlayManager overlayManager;
    private List<ShadeSegment> allSegments;
    private ShadedRoute bestRoute;
    private CoolShelterDatabaseHelper shelterDbHelper;
    private CoolShelterOverlayManager shelterOverlayManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Required by osmdroid before inflating MapView so OpenStreetMap serves map tiles
        Configuration.getInstance().setUserAgentValue(getPackageName());

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        mapView = findViewById(R.id.map_view);
        CampusMapBoundsConfig.applyCampusBoundaries(mapView);

        initPartDShadedRouting();
        initCoolShelters();

    }
    private void initCoolShelters() {
        shelterDbHelper = new CoolShelterDatabaseHelper(this);
        List<CoolShelter> shelters = shelterDbHelper.getAllShelters();

        shelterOverlayManager = new CoolShelterOverlayManager(this, mapView);
        shelterOverlayManager.setOnShelterMarkerClickListener(shelterId -> {
            ShelterDetailsBottomSheet bottomSheet = ShelterDetailsBottomSheet.newInstance(shelterId);
            bottomSheet.show(getSupportFragmentManager(), "ShelterDetailsBottomSheet");
        });
        shelterOverlayManager.renderShelters(shelters);
    }
    private void initPartDShadedRouting() {
        pathRepository = new CampusPathRepository(this);
        allSegments = pathRepository.getSegments();

        RouteScoreCalculator calculator = new RouteScoreCalculator();
        shadedPathfinder = new ShadedPathfinder(calculator);

        overlayManager = new ShadedMapOverlayManager();
        overlayManager.attachMap(mapView);
        overlayManager.renderShadedNetwork(allSegments);

        CampusNode origin = pathRepository.findNodeById("KK8");
        CampusNode destination = pathRepository.findNodeById("FSKTM");

        if (origin != null && destination != null) {
            bestRoute = shadedPathfinder.findOptimalShadedRoute(
                    origin, destination, allSegments, true
            );
            overlayManager.highlightActiveRoute(bestRoute);
            frameRouteInView(bestRoute);

            NavigationOverlayFragment navFragment = NavigationOverlayFragment.newInstance(bestRoute);
            navFragment.setOnNavigationActionListener(new NavigationOverlayFragment.OnNavigationActionListener() {
                @Override
                public void onNextStepClicked(int stepIndex) {
                    Log.d(TAG, "Advanced to navigation step index: " + stepIndex);
                }

                @Override
                public void onStopNavigationClicked() {
                    View container = findViewById(R.id.nav_overlay_container);
                    if (container != null) {
                        container.setVisibility(View.GONE);
                    }
                }
            });

            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.nav_overlay_container, navFragment)
                    .commit();
        }
    }

    private void frameRouteInView(ShadedRoute route) {
        if (route == null || route.getSegments() == null || route.getSegments().isEmpty()) {
            return;
        }

        List<GeoPoint> routePoints = new ArrayList<>();
        for (ShadeSegment segment : route.getSegments()) {
            if (segment.getStartNode() != null) {
                routePoints.add(new GeoPoint(
                        segment.getStartNode().getLatitude(),
                        segment.getStartNode().getLongitude()
                ));
            }
            if (segment.getEndNode() != null) {
                routePoints.add(new GeoPoint(
                        segment.getEndNode().getLatitude(),
                        segment.getEndNode().getLongitude()
                ));
            }
        }

        if (!routePoints.isEmpty()) {
            BoundingBox routeBounds = BoundingBox.fromGeoPoints(routePoints);
            mapView.post(() -> {
                mapView.zoomToBoundingBox(routeBounds, true, 140);
                // Slight southward shift so the route sits cleanly above the bottom card
                mapView.getController().scrollBy(0, 120);
            });
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mapView != null) {
            mapView.onResume();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (mapView != null) {
            mapView.onPause();
        }
    }
}