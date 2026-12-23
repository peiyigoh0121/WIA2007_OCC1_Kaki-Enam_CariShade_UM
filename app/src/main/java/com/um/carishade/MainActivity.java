package com.um.carishade;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.GradientDrawable;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.util.Base64;
import android.util.Log;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;


import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.um.carishade.data.CampusPathRepository;
import com.um.carishade.data.CoolShelterDatabaseHelper;
import com.um.carishade.data.DatabaseHelper;
import com.um.carishade.data.RoutePhotoDatabaseHelper;
import com.um.carishade.logic.CampusMapBoundsConfig;
import com.um.carishade.logic.RouteScoreCalculator;
import com.um.carishade.logic.ShadedPathfinder;
import com.um.carishade.model.CampusNode;
import com.um.carishade.model.CoolShelter;
import com.um.carishade.model.ShadeSegment;
import com.um.carishade.model.ShadedRoute;
import com.um.carishade.ui.AIChatActivity;
import com.um.carishade.ui.CoolShelterOverlayManager;
import com.um.carishade.ui.FsktmIndoor3DViewerDialog;
import com.um.carishade.ui.NavigationOverlayFragment;
import com.um.carishade.ui.ShadedMapOverlayManager;
import com.um.carishade.ui.ShelterDetailsBottomSheet;
import com.um.carishade.data.SessionManager;
import com.um.carishade.data.UserDatabaseHelper;
import com.um.carishade.ui.LoginActivity;
import com.um.carishade.ui.ProfileActivity;
import com.um.carishade.ui.TimetableActivity;
import com.um.carishade.ui.HazardFeedActivity;
import com.um.carishade.ui.WeatherDashboardActivity;


import org.osmdroid.config.Configuration;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Overlay;
import org.osmdroid.views.overlay.Polyline;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@SuppressWarnings("deprecation")
public class MainActivity extends AppCompatActivity implements SensorEventListener, LocationListener {

    private static final String TAG = "CariShade_Map";
    private static final int THEME_GREEN = Color.parseColor("#2E7D32");
    private static final int ROUTE_BLUE = Color.parseColor("#1565C0");
    private static final int WALKED_LIGHT_BLUE_GREY = Color.parseColor("#90A4AE");
    private static final int DEST_RED = Color.parseColor("#D32F2F");
    private static final int SELECTED_ROW_BG = Color.parseColor("#E8F5E9");
    private static final int NORMAL_TEXT_COLOR = Color.parseColor("#222222");
    private static final int REQ_CAMERA_PERMISSION = 1002;
    private static final int REQ_LOCATION_PERMISSION = 1003;
    private static final double METERS_PER_STEP = 0.75;
    private double desiredZoom = Double.NaN;


    private MapView mapView;
    private CampusPathRepository pathRepository;
    private ShadedPathfinder shadedPathfinder;
    private ShadedMapOverlayManager overlayManager;
    private List<ShadeSegment> allSegments;
    private ShadedRoute bestRoute;

    private List<GeoPoint> canonicalPathPoints = new ArrayList<>();
    private List<GeoPoint> activeRoutePoints = new ArrayList<>();

    private Polyline walkedPathPolyline;
    private Polyline remainingPathPolyline;
    private Marker startFingerMarker;
    private Marker destinationPinMarker;
    private CoolShelterDatabaseHelper shelterDbHelper;
    private CoolShelterOverlayManager shelterOverlayManager;
    private RoutePhotoDatabaseHelper photoDbHelper;
    private SessionManager sessionManager;
    private UserDatabaseHelper userDbHelper;

    private LocationManager locationManager;
    private GeoPoint deviceCurrentGeoPoint;
    private boolean autoOriginApplied = false;
    private long ignoreSpinnerUntilMs = 0L;

    private SensorManager sensorManager;
    private Sensor stepDetectorSensor;
    private Sensor stepCounterSensor;
    private Sensor accelerometerSensor;
    private float initialStepCounterValue = -1f;
    private long lastStepTimestampMs = 0L;
    private float gravityFiltered = 9.81f;
    private boolean stepPeakArmed = true;

    private final Map<String, CampusNode> campusLocations = new LinkedHashMap<>();
    private final List<String> locationIds = new ArrayList<>();
    private final List<String> locationLabels = new ArrayList<>();

    private Spinner spinnerOrigin;
    private Spinner spinnerDestination;
    private MaterialButton btnModeToggle;
    private MaterialButton btnStartRoute;
    private MaterialButton btnRecenter;
    private MaterialButton btnZoomIn;
    private MaterialButton btnZoomOut;
    private MaterialButton btnSimStep;
    private MaterialButton btnAddPhoto;
    private MaterialButton btnViewPhotos;
    private MaterialButton btnGpsAnd360;
    private MaterialButton btnIndoor3D;
    private TextView tvLiveTelemetry;

    private boolean preferShaded = true;
    private boolean isNavigating = false;
    private boolean isCameraFollowingUser = false;
    private boolean isReversedDirection = false;
    private boolean wazePerspectiveEnabled = true;

    private int currentStepIndex = 0;
    private double distanceWalkedInSegmentMeters = 0.0;
    private int detectedStepsCount = 0;
    private double manualStepOffsetMeters = 0.0;

    private Uri pendingCameraUri;
    private File pendingCameraFile;
    private String pendingPhotoCaption = "";

    private final ActivityResultLauncher<Uri> takePictureLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), success -> {
                if (Boolean.TRUE.equals(success) && pendingCameraFile != null && pendingCameraFile.exists()) {
                    savePhotoEntryForCurrentStep(pendingCameraFile.getAbsolutePath(), pendingPhotoCaption);
                }
                pendingCameraUri = null;
                pendingCameraFile = null;
                pendingPhotoCaption = "";
            });

    private final ActivityResultLauncher<String> pickImageLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    String savedPath = copyPickedUriToAppStorage(uri);
                    if (savedPath != null) {
                        savePhotoEntryForCurrentStep(savedPath, pendingPhotoCaption);
                    }
                }
                pendingPhotoCaption = "";
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        sessionManager = new SessionManager(this);
        if (!sessionManager.isLoggedIn()) {
            Intent intent = new Intent(MainActivity.this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
            return;
        }
        userDbHelper = new UserDatabaseHelper(this);

        Configuration.getInstance().setUserAgentValue(getPackageName());

        setContentView(R.layout.activity_main);
        View rootMain = findViewById(R.id.main);
        ViewCompat.setOnApplyWindowInsetsListener(rootMain, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        mapView = findViewById(R.id.map_view);
        applyMapSetup();

        photoDbHelper = new RoutePhotoDatabaseHelper(this);
        initLocationSystem();
        initStepSensors();
        requestPermissionsIfNeeded();
        initPartDShadedRouting();
        initLocationOptions();
        initCoolShelters();
        buildInteractiveRouteControls(rootMain);
        setupMapTouchForRecenter();

        previewRoute("KK10_BUS_STOP", "FSKTM_STUDENT_CENTRE", false, true);
        autoLocateAndSetOrigin(false);

        // ==========================================================
        // PART F: Bind Floating Action Buttons for AI Chat & Timetable
        // ==========================================================
        FloatingActionButton fabAiChat = findViewById(R.id.fab_ai_chat);
        if (fabAiChat != null) {
            if (fabAiChat.getLayoutParams() instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams lp =
                        (ViewGroup.MarginLayoutParams) fabAiChat.getLayoutParams();
                lp.bottomMargin = dp(76);
                fabAiChat.setLayoutParams(lp);
            }
            fabAiChat.setOnClickListener(v -> {
                Intent intent = new Intent(MainActivity.this, AIChatActivity.class);
                startActivity(intent);
            });
        }

        FloatingActionButton fabTimetable = findViewById(R.id.fab_timetable);
        if (fabTimetable != null) {
            fabTimetable.setOnClickListener(v -> {
                Intent intent = new Intent(MainActivity.this, TimetableActivity.class);
                startActivity(intent);
            });
        }

        com.um.carishade.ui.AppNavHelper.attachGreenTopBar(this, "CariShade UM Map", false);
        com.um.carishade.ui.AppNavHelper.attachBottomNav(this, com.um.carishade.ui.AppNavHelper.TAB_MAP);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mapView != null) {
            mapView.onResume();
            applyMapSetup();
        }
        updateRecenterButtonVisibility();
        startLocationUpdates();
        autoLocateAndSetOrigin(false);
        registerStepListeners();

        // Check if user tapped a specific class card's navigation shortcut
        if (!checkPendingTimetableNavigation()) {
            syncNextClassWithMapBanner();
        }

        com.um.carishade.ui.AppNavHelper.attachGreenTopBar(this, "CariShade UM Map", false);
        com.um.carishade.ui.AppNavHelper.attachBottomNav(this, com.um.carishade.ui.AppNavHelper.TAB_MAP);
    }


    private void applyMapSetup() {
        if (mapView == null) {
            return;
        }
        CampusMapBoundsConfig.applyCampusBoundaries(mapView);
        mapView.setClickable(true);
        mapView.setFocusable(true);
        mapView.setFocusableInTouchMode(true);
        mapView.setMultiTouchControls(true);
        mapView.setBuiltInZoomControls(false);
        mapView.setUseDataConnection(true);
    }

    private boolean areLocationsChosen() {
        if (spinnerOrigin == null || spinnerDestination == null) {
            return false;
        }
        int oIdx = spinnerOrigin.getSelectedItemPosition();
        int dIdx = spinnerDestination.getSelectedItemPosition();
        if (oIdx < 0 || oIdx >= locationIds.size() || dIdx < 0 || dIdx >= locationIds.size()) {
            return false;
        }
        return !locationIds.get(oIdx).equals(locationIds.get(dIdx));
    }

    private void updateRecenterButtonVisibility() {
        if (btnRecenter == null) {
            return;
        }
        btnRecenter.setVisibility(areLocationsChosen() ? View.VISIBLE : View.GONE);
    }

    private boolean isLeavingFsktm(String originId, String destinationId) {
        boolean fromFsktm = originId != null && originId.startsWith("FSKTM_");
        boolean toFsktm = destinationId != null && destinationId.startsWith("FSKTM_");
        return fromFsktm && !toFsktm;
    }

    private void clearRouteVisuals() {
        currentStepIndex = 0;
        distanceWalkedInSegmentMeters = 0.0;
        detectedStepsCount = 0;
        manualStepOffsetMeters = 0.0;

        if (mapView != null) {
            List<Overlay> overlays = mapView.getOverlays();
            if (walkedPathPolyline != null) {
                overlays.remove(walkedPathPolyline);
                walkedPathPolyline = null;
            }
            if (remainingPathPolyline != null) {
                overlays.remove(remainingPathPolyline);
                remainingPathPolyline = null;
            }
            if (startFingerMarker != null) {
                overlays.remove(startFingerMarker);
                startFingerMarker = null;
            }
            if (destinationPinMarker != null) {
                overlays.remove(destinationPinMarker);
                destinationPinMarker = null;
            }
            removeExtraRoutePolylines(overlays);
            mapView.invalidate();
        }
        updateRecenterButtonVisibility();
    }

    private void removeExtraRoutePolylines(List<Overlay> overlays) {
        if (overlays == null) {
            return;
        }
        Iterator<Overlay> it = overlays.iterator();
        while (it.hasNext()) {
            Overlay ov = it.next();
            if (ov instanceof Polyline && ov != walkedPathPolyline && ov != remainingPathPolyline) {
                it.remove();
            }
        }
    }

    private void hideConflictingOverlays() {
        if (mapView == null) {
            return;
        }
        removeExtraRoutePolylines(mapView.getOverlays());
        for (Overlay ov : mapView.getOverlays()) {
            if (ov instanceof Marker && ov != startFingerMarker && ov != destinationPinMarker) {
                Marker m = (Marker) ov;
                String title = m.getTitle() != null ? m.getTitle().toLowerCase(Locale.US) : "";
                if (title.contains("start") || title.contains("origin") || title.contains("finger")
                        || title.contains("destination") || title.contains("dest")) {
                    m.setEnabled(false);
                }
            }
        }
    }

    private void renderSingleRouteCleanly(ShadedRoute route, int stepIdx, boolean moveCamera) {
        if (route == null || route.isEmpty() || mapView == null) {
            return;
        }

        if (activeRoutePoints.size() < 2) {
            activeRoutePoints = buildDirectionalPointsFromCanonical(isReversedDirection);
        }
        if (activeRoutePoints.size() < 2) {
            mapView.invalidate();
            return;
        }

        List<Overlay> overlays = mapView.getOverlays();
        removeExtraRoutePolylines(overlays);

        GeoPoint startPt = activeRoutePoints.get(0);
        GeoPoint endPt = activeRoutePoints.get(activeRoutePoints.size() - 1);

        GeoPoint splitPt = isNavigating ? resolveCurrentWalkerPoint(stepIdx, activeRoutePoints) : startPt;
        int splitIdx = findClosestPointIndex(activeRoutePoints, splitPt);
        GeoPoint aheadPt = getAheadPointForCurrentPosition(splitIdx, splitPt);

        if (isNavigating && overlayManager != null) {
            overlayManager.updateLivePosition(splitPt, aheadPt, detectedStepsCount, false);
        }

        List<GeoPoint> walkedPts = new ArrayList<>();
        if (isNavigating && (stepIdx > 0 || manualStepOffsetMeters > 0.1 || detectedStepsCount > 0)) {
            for (int i = 0; i <= splitIdx; i++) {
                appendUniqueGeoPoint(walkedPts, activeRoutePoints.get(i));
            }
            appendUniqueGeoPoint(walkedPts, splitPt);
        }

        List<GeoPoint> remainingPts = new ArrayList<>();
        appendUniqueGeoPoint(remainingPts, splitPt);
        for (int i = splitIdx; i < activeRoutePoints.size(); i++) {
            appendUniqueGeoPoint(remainingPts, activeRoutePoints.get(i));
        }

        if (walkedPts.size() >= 2) {
            if (walkedPathPolyline == null) {
                walkedPathPolyline = new Polyline();
            }
            walkedPathPolyline.setPoints(walkedPts);
            walkedPathPolyline.getOutlinePaint().setColor(WALKED_LIGHT_BLUE_GREY);
            walkedPathPolyline.getOutlinePaint().setStrokeWidth(dp(7));
            walkedPathPolyline.setEnabled(true);
            overlays.remove(walkedPathPolyline);
            overlays.add(walkedPathPolyline);
        } else if (walkedPathPolyline != null) {
            walkedPathPolyline.setEnabled(false);
        }

        if (remainingPts.size() >= 2) {
            if (remainingPathPolyline == null) {
                remainingPathPolyline = new Polyline();
            }
            remainingPathPolyline.setPoints(remainingPts);
            remainingPathPolyline.getOutlinePaint().setColor(ROUTE_BLUE);
            remainingPathPolyline.getOutlinePaint().setStrokeWidth(dp(7));
            remainingPathPolyline.setEnabled(true);
            overlays.remove(remainingPathPolyline);
            overlays.add(remainingPathPolyline);
        }

        updateStartFingerAndDestinationPin(startPt, endPt);
        hideConflictingOverlays();
        updateRecenterButtonVisibility();

        if (moveCamera && isCameraFollowingUser) {
            applyWazeRecenterView(splitPt, aheadPt, true);
        }

        mapView.invalidate();
    }

    private GeoPoint getAheadPointForCurrentPosition(int currentIdx, GeoPoint currentPt) {
        if (activeRoutePoints.isEmpty()) {
            return currentPt;
        }
        int targetIdx = Math.min(activeRoutePoints.size() - 1, currentIdx + 1);
        if (targetIdx == currentIdx && currentIdx > 0) {
            return activeRoutePoints.get(currentIdx - 1);
        }
        return activeRoutePoints.get(targetIdx);
    }

    private void applyWazeRecenterView(GeoPoint userPos, GeoPoint aheadPos, boolean smoothAnimate) {
        if (mapView == null || userPos == null) {
            return;
        }
        applyMapSetup();

        float bearing = 0f;
        if (aheadPos != null && distanceMeters(userPos.getLatitude(), userPos.getLongitude(),
                aheadPos.getLatitude(), aheadPos.getLongitude()) > 0.3) {
            bearing = computeBearingDegrees(userPos, aheadPos);
        }

        GeoPoint shiftedCenter = userPos;
        if (aheadPos != null) {
            double latShift = (aheadPos.getLatitude() - userPos.getLatitude()) * 0.35;
            double lonShift = (aheadPos.getLongitude() - userPos.getLongitude()) * 0.35;
            shiftedCenter = new GeoPoint(userPos.getLatitude() + latShift, userPos.getLongitude() + lonShift);
        }

        if (wazePerspectiveEnabled) {
            mapView.setMapOrientation(-bearing);
            if (Math.abs(mapView.getZoomLevelDouble() - 18.5) > 0.15) {
                mapView.getController().setZoom(18.5);
            }
        } else {
            mapView.setMapOrientation(0f);
            if (Math.abs(mapView.getZoomLevelDouble() - 17.8) > 0.15) {
                mapView.getController().setZoom(17.8);
            }
        }

        if (smoothAnimate) {
            mapView.getController().animateTo(shiftedCenter);
        } else {
            mapView.getController().setCenter(shiftedCenter);
        }
    }

    private float computeBearingDegrees(GeoPoint from, GeoPoint to) {
        double lat1 = Math.toRadians(from.getLatitude());
        double lon1 = Math.toRadians(from.getLongitude());
        double lat2 = Math.toRadians(to.getLatitude());
        double lon2 = Math.toRadians(to.getLongitude());

        double dLon = lon2 - lon1;
        double y = Math.sin(dLon) * Math.cos(lat2);
        double x = Math.cos(lat1) * Math.sin(lat2)
                - Math.sin(lat1) * Math.cos(lat2) * Math.cos(dLon);
        double deg = Math.toDegrees(Math.atan2(y, x));
        return (float) ((deg + 360.0) % 360.0);
    }

    private void updateStartFingerAndDestinationPin(GeoPoint startPt, GeoPoint endPt) {
        if (mapView == null || startPt == null || endPt == null) {
            return;
        }
        List<Overlay> overlays = mapView.getOverlays();

        if (startFingerMarker == null) {
            startFingerMarker = new Marker(mapView);
            startFingerMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER);
            startFingerMarker.setIcon(createFingerPointerDrawable());
            startFingerMarker.setOnMarkerClickListener((marker, mv) -> {
                isCameraFollowingUser = true;
                triggerWazeAutoRecenter();
                Toast.makeText(this, "Recentered to start", Toast.LENGTH_SHORT).show();
                return true;
            });
        }
        startFingerMarker.setEnabled(true);
        startFingerMarker.setPosition(startPt);
        startFingerMarker.setTitle("Start: " + getSelectedLabel(spinnerOrigin));

        if (destinationPinMarker == null) {
            destinationPinMarker = new Marker(mapView);
            destinationPinMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            destinationPinMarker.setIcon(createDestinationLogoDrawable());
            destinationPinMarker.setOnMarkerClickListener((marker, mv) -> {
                Toast.makeText(this, "Destination: " + getSelectedLabel(spinnerDestination), Toast.LENGTH_SHORT).show();
                return true;
            });
        }
        destinationPinMarker.setEnabled(true);
        destinationPinMarker.setPosition(endPt);
        destinationPinMarker.setTitle("Destination: " + getSelectedLabel(spinnerDestination));

        overlays.remove(startFingerMarker);
        overlays.remove(destinationPinMarker);
        overlays.add(startFingerMarker);
        overlays.add(destinationPinMarker);
    }

    private BitmapDrawable createFingerPointerDrawable() {
        int size = dp(38);
        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);

        Paint circlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        circlePaint.setColor(THEME_GREEN);
        canvas.drawCircle(size / 2f, size / 2f, size * 0.44f, circlePaint);

        Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        borderPaint.setColor(Color.WHITE);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(dp(2));
        canvas.drawCircle(size / 2f, size / 2f, size * 0.44f, borderPaint);

        Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(Color.WHITE);
        textPaint.setTextSize(size * 0.48f);
        textPaint.setTextAlign(Paint.Align.CENTER);
        Paint.FontMetrics fm = textPaint.getFontMetrics();
        float y = size / 2f - (fm.ascent + fm.descent) / 2f;
        canvas.drawText("👆", size / 2f, y, textPaint);

        return new BitmapDrawable(getResources(), bmp);
    }

    private BitmapDrawable createDestinationLogoDrawable() {
        int w = dp(38);
        int h = dp(46);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);

        Paint pinPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        pinPaint.setColor(DEST_RED);

        Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        strokePaint.setColor(Color.WHITE);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(dp(2));

        float cx = w / 2f;
        float r = w * 0.36f;
        canvas.drawCircle(cx, r + dp(2), r, pinPaint);
        canvas.drawCircle(cx, r + dp(2), r, strokePaint);

        android.graphics.Path tail = new android.graphics.Path();
        tail.moveTo(cx - r * 0.72f, r + dp(6));
        tail.lineTo(cx + r * 0.72f, r + dp(6));
        tail.lineTo(cx, h - dp(2));
        tail.close();
        canvas.drawPath(tail, pinPaint);

        Paint innerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        innerPaint.setColor(Color.WHITE);
        canvas.drawCircle(cx, r + dp(2), r * 0.42f, innerPaint);

        return new BitmapDrawable(getResources(), bmp);
    }

    private String getSelectedLabel(Spinner spinner) {
        if (spinner == null) {
            return "";
        }
        int idx = spinner.getSelectedItemPosition();
        return (idx >= 0 && idx < locationLabels.size()) ? locationLabels.get(idx) : "";
    }

    private GeoPoint resolveCurrentWalkerPoint(int stepIdx, List<GeoPoint> fullPts) {
        if (fullPts == null || fullPts.isEmpty()) {
            return null;
        }
        double totalDist = 0.0;
        List<Double> segLengths = new ArrayList<>();
        for (int i = 0; i < fullPts.size() - 1; i++) {
            double d = distanceMeters(fullPts.get(i).getLatitude(), fullPts.get(i).getLongitude(),
                    fullPts.get(i + 1).getLatitude(), fullPts.get(i + 1).getLongitude());
            segLengths.add(d);
            totalDist += d;
        }
        if (totalDist <= 0.01) {
            return fullPts.get(0);
        }

        double walkedTotal = (detectedStepsCount * METERS_PER_STEP) + manualStepOffsetMeters;
        if (walkedTotal <= 0.0 && stepIdx > 0 && bestRoute != null && !bestRoute.isEmpty()) {
            int segCount = Math.max(1, bestRoute.getSegments().size());
            walkedTotal = totalDist * Math.min(1.0, (double) stepIdx / segCount);
        }
        walkedTotal = Math.max(0.0, Math.min(totalDist, walkedTotal));

        double acc = 0.0;
        for (int i = 0; i < segLengths.size(); i++) {
            double len = segLengths.get(i);
            if (walkedTotal <= acc + len || i == segLengths.size() - 1) {
                double t = len > 0.01 ? Math.max(0.0, Math.min(1.0, (walkedTotal - acc) / len)) : 0.0;
                GeoPoint a = fullPts.get(i);
                GeoPoint b = fullPts.get(i + 1);
                return new GeoPoint(
                        a.getLatitude() + (b.getLatitude() - a.getLatitude()) * t,
                        a.getLongitude() + (b.getLongitude() - a.getLongitude()) * t
                );
            }
            acc += len;
        }
        return fullPts.get(fullPts.size() - 1);
    }

    private double getDistanceToStepTargetMeters(int stepIdx) {
        if (bestRoute == null || bestRoute.isEmpty() || activeRoutePoints.size() < 2) {
            return 0.0;
        }
        int segCount = Math.max(1, bestRoute.getSegments().size());
        double frac = Math.max(0.0, Math.min(1.0, (double) (stepIdx + 1) / segCount));
        double totalDist = 0.0;
        for (int i = 0; i < activeRoutePoints.size() - 1; i++) {
            totalDist += distanceMeters(
                    activeRoutePoints.get(i).getLatitude(), activeRoutePoints.get(i).getLongitude(),
                    activeRoutePoints.get(i + 1).getLatitude(), activeRoutePoints.get(i + 1).getLongitude()
            );
        }
        return totalDist * frac;
    }

    private void advanceToNavigationStepSmoothly(int stepIdx) {
        if (bestRoute == null || bestRoute.isEmpty() || activeRoutePoints.size() < 2) {
            return;
        }

        int segmentCount = (bestRoute.getSegments() != null) ? bestRoute.getSegments().size() : 1;
        currentStepIndex = Math.max(0, Math.min(Math.max(0, segmentCount - 1), stepIdx));
        distanceWalkedInSegmentMeters = 0.0;

        // Keep camera free during step advances; only Recenter should move/frame the map
        isCameraFollowingUser = false;

        double targetMeters = getDistanceToStepTargetMeters(currentStepIndex);
        double currentMeters = (detectedStepsCount * METERS_PER_STEP) + manualStepOffsetMeters;
        if (targetMeters > currentMeters) {
            manualStepOffsetMeters += (targetMeters - currentMeters);
        }

        renderSingleRouteCleanly(bestRoute, currentStepIndex, false);
        updateLiveTelemetryText();
        refreshPhotoButtonLabel();
    }

    private int findClosestPointIndex(List<GeoPoint> pts, GeoPoint target) {
        if (pts == null || pts.isEmpty() || target == null) {
            return 0;
        }
        int bestIdx = 0;
        double bestDist = Double.MAX_VALUE;
        for (int i = 0; i < pts.size(); i++) {
            GeoPoint p = pts.get(i);
            double d = distanceMeters(p.getLatitude(), p.getLongitude(),
                    target.getLatitude(), target.getLongitude());
            if (d < bestDist) {
                bestDist = d;
                bestIdx = i;
            }
        }
        return bestIdx;
    }

    private List<GeoPoint> extractCanonicalPathPoints(ShadedRoute route) {
        List<GeoPoint> raw = new ArrayList<>();
        if (route == null || route.isEmpty()) {
            return raw;
        }

        List<ShadeSegment> segs = route.getSegments();
        for (int i = 0; i < segs.size(); i++) {
            ShadeSegment seg = segs.get(i);
            List<GeoPoint> segPts = (overlayManager != null) ? overlayManager.getSegmentPoints(seg) : null;

            if (segPts == null || segPts.size() < 2) {
                segPts = new ArrayList<>();
                if (seg.getStartNode() != null) {
                    segPts.add(new GeoPoint(seg.getStartNode().getLatitude(), seg.getStartNode().getLongitude()));
                }
                if (seg.getEndNode() != null) {
                    segPts.add(new GeoPoint(seg.getEndNode().getLatitude(), seg.getEndNode().getLongitude()));
                }
            } else {
                segPts = new ArrayList<>(segPts);
            }

            if (!raw.isEmpty() && segPts.size() >= 2) {
                GeoPoint currentTail = raw.get(raw.size() - 1);
                GeoPoint first = segPts.get(0);
                GeoPoint last = segPts.get(segPts.size() - 1);
                double dFirst = distanceMeters(currentTail.getLatitude(), currentTail.getLongitude(),
                        first.getLatitude(), first.getLongitude());
                double dLast = distanceMeters(currentTail.getLatitude(), currentTail.getLongitude(),
                        last.getLatitude(), last.getLongitude());
                if (dLast < dFirst) {
                    Collections.reverse(segPts);
                }
            }

            for (GeoPoint gp : segPts) {
                appendUniqueAndPruneBacktrack(raw, gp);
            }
        }
        return raw;
    }

    private void appendUniqueAndPruneBacktrack(List<GeoPoint> list, GeoPoint pt) {
        if (pt == null) {
            return;
        }
        for (int i = 0; i < list.size(); i++) {
            GeoPoint existing = list.get(i);
            if (distanceMeters(existing.getLatitude(), existing.getLongitude(),
                    pt.getLatitude(), pt.getLongitude()) < 2.0) {
                if (i + 1 < list.size()) {
                    list.subList(i + 1, list.size()).clear();
                }
                return;
            }
        }
        list.add(pt);
    }

    private List<GeoPoint> buildDirectionalPointsFromCanonical(boolean reversed) {
        List<GeoPoint> copy = new ArrayList<>(canonicalPathPoints);
        if (reversed) {
            Collections.reverse(copy);
        }
        return copy;
    }

    private void appendUniqueGeoPoint(List<GeoPoint> list, GeoPoint pt) {
        if (pt == null) {
            return;
        }
        if (list.isEmpty()) {
            list.add(pt);
            return;
        }
        GeoPoint prev = list.get(list.size() - 1);
        if (Math.abs(prev.getLatitude() - pt.getLatitude()) > 1e-7
                || Math.abs(prev.getLongitude() - pt.getLongitude()) > 1e-7) {
            list.add(pt);
        }
    }

    private void launchDirectGpsAnd360RouteView() {
        if (!isNavigating) {
            autoLocateAndSetOrigin(false);
            if (bestRoute == null || bestRoute.isEmpty()) {
                triggerPreviewFromSpinners(false, true);
            }
        }
        openStreetView360ForCurrentLeg();
    }

    private void openFsktm3DInterior() {
        String origId = "";
        String destId = "";

        if (spinnerOrigin != null) {
            int oIdx = spinnerOrigin.getSelectedItemPosition();
            if (oIdx >= 0 && oIdx < locationIds.size()) {
                origId = locationIds.get(oIdx);
            }
        }
        if (spinnerDestination != null) {
            int dIdx = spinnerDestination.getSelectedItemPosition();
            if (dIdx >= 0 && dIdx < locationIds.size()) {
                destId = locationIds.get(dIdx);
            }
        }

        boolean leavingFsktm = isLeavingFsktm(origId, destId);
        String targetId = "FSKTM_STUDENT_CENTRE";

        if (leavingFsktm) {
            targetId = origId;
        } else if (destId.startsWith("FSKTM_")) {
            targetId = destId;
        } else if (origId.startsWith("FSKTM_")) {
            targetId = origId;
        }

        FsktmIndoor3DViewerDialog.show(this, targetId, leavingFsktm);
    }

    private void initLocationSystem() {
        locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
    }

    private void requestPermissionsIfNeeded() {
        List<String> needed = new ArrayList<>();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                && ContextCompat.checkSelfPermission(this, Manifest.permission.ACTIVITY_RECOGNITION)
                != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.ACTIVITY_RECOGNITION);
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.ACCESS_FINE_LOCATION);
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.ACCESS_COARSE_LOCATION);
        }
        if (!needed.isEmpty()) {
            ActivityCompat.requestPermissions(this, needed.toArray(new String[0]), REQ_LOCATION_PERMISSION);
        }
    }

    @SuppressLint("MissingPermission")
    private void startLocationUpdates() {
        if (locationManager == null) {
            return;
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED
                && ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        try {
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 2500L, 2f, this);
            }
            if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 3000L, 3f, this);
            }
        } catch (Exception e) {
            Log.w(TAG, "Unable to start location updates", e);
        }
    }

    private void stopLocationUpdates() {
        if (locationManager != null) {
            try {
                locationManager.removeUpdates(this);
            } catch (Exception e) {
                Log.w(TAG, "Unable to stop location updates", e);
            }
        }
    }

    @Override
    public void onLocationChanged(Location location) {
        if (location == null) {
            return;
        }
        deviceCurrentGeoPoint = new GeoPoint(location.getLatitude(), location.getLongitude());
        if (!autoOriginApplied && !isNavigating) {
            autoLocateAndSetOrigin(false);
        }
    }

    @SuppressLint("MissingPermission")
    private void autoLocateAndSetOrigin(boolean forceApply) {
        if (!forceApply && autoOriginApplied) {
            return;
        }
        GeoPoint current = deviceCurrentGeoPoint;
        if (current == null && locationManager != null
                && (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED)) {
            Location lastGps = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            Location lastNet = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            Location best = lastGps != null ? lastGps : lastNet;
            if (best != null) {
                current = new GeoPoint(best.getLatitude(), best.getLongitude());
                deviceCurrentGeoPoint = current;
            }
        }

        if (current == null || campusLocations.isEmpty() || spinnerOrigin == null) {
            if (forceApply) {
                Toast.makeText(this, "GPS fix unavailable yet; keeping current start.", Toast.LENGTH_SHORT).show();
            }
            return;
        }

        int nearestIdx = 0;
        double bestDistMeters = Double.MAX_VALUE;
        for (int i = 0; i < locationIds.size(); i++) {
            CampusNode node = campusLocations.get(locationIds.get(i));
            if (node == null) continue;
            double d = distanceMeters(current.getLatitude(), current.getLongitude(),
                    node.getLatitude(), node.getLongitude());
            if (d < bestDistMeters) {
                bestDistMeters = d;
                nearestIdx = i;
            }
        }

        int destIdx = spinnerDestination != null ? spinnerDestination.getSelectedItemPosition() : -1;
        if (nearestIdx == destIdx && locationIds.size() > 1) {
            nearestIdx = (nearestIdx + 1) % locationIds.size();
        }

        autoOriginApplied = true;
        if (spinnerOrigin.getSelectedItemPosition() != nearestIdx) {
            ignoreSpinnerUntilMs = System.currentTimeMillis() + 300L;
            spinnerOrigin.setSelection(nearestIdx);
            refreshLocationSpinnerColors();
            triggerPreviewFromSpinners(false, true);
        }
        if (forceApply) {
            Toast.makeText(this, "From set to " + locationLabels.get(nearestIdx), Toast.LENGTH_SHORT).show();
        }
    }

    private double distanceMeters(double lat1, double lon1, double lat2, double lon2) {
        float[] results = new float[1];
        Location.distanceBetween(lat1, lon1, lat2, lon2, results);
        return results[0];
    }

    private void initLocationOptions() {
        registerLocation("KK8", "Kolej Kediaman ke-8 (KK8)", 3.1202, 101.6538, false);
        registerLocation("KK8_BUS_STOP", "KK8 Bus Stop", 3.1205, 101.6540, false, "KK8");
        registerLocation("KK10", "Kolej Kediaman ke-10 (KK10)", 3.1221, 101.6546, false);
        registerLocation("KK10_BUS_STOP", "KK10 Bus Stop", 3.1224, 101.6548, false);
        registerLocation("FSKTM_BLOCK_B_BACK", "FSKTM Block B Back Door (AC Entry)", 3.1257, 101.6557, true);
        registerLocation("FSKTM_STUDENT_CENTRE", "FSKTM Block B · Student Centre [AC]", 3.1259, 101.6559, true);
        registerLocation("FSKTM_BLOCK_B_DISCUSSION", "FSKTM Block B · Discussion Area (G/1F) [AC]", 3.1260, 101.6561, true);
        registerLocation("FSKTM_THE_CUBE", "FSKTM Block A · The CUBE Lounge [AC]", 3.1264, 101.6564, true);
        registerLocation("FSKTM_BLOCK_A_DISCUSSION", "FSKTM Block A · Discussion Room (1F) [AC]", 3.1265, 101.6566, true);
        registerLocation("FSKTM_SURAU", "FSKTM Block A · Surau (1F/2F) [AC]", 3.1266, 101.6567, true);
        registerLocation("FSKTM_MICRO_LAB", "FSKTM Block A · Micro Labs MM1/MM2 [AC]", 3.1263, 101.6568, true);
    }

    private void registerLocation(String id, String displayLabel, double lat, double lon, boolean isCoolingShelter) {
        registerLocation(id, displayLabel, lat, lon, isCoolingShelter, null);
    }

    private void registerLocation(String id, String displayLabel, double lat, double lon,
                                  boolean isCoolingShelter, String fallbackGraphNodeId) {
        CampusNode existing = pathRepository != null ? pathRepository.findNodeById(id) : null;
        if (existing == null && fallbackGraphNodeId != null && pathRepository != null) {
            existing = pathRepository.findNodeById(fallbackGraphNodeId);
        }
        if (existing != null) {
            campusLocations.put(id, existing);
        } else {
            campusLocations.put(id, new CampusNode(id, displayLabel, lat, lon, isCoolingShelter));
        }
        locationIds.add(id);
        locationLabels.add(displayLabel);
    }

    private void openStreetView360ForCurrentLeg() {
        String destParam = "3.1259,101.6559";
        String destName = "FSKTM Block B · Student Centre";

        if (spinnerDestination != null) {
            int dIdx = spinnerDestination.getSelectedItemPosition();
            if (dIdx >= 0 && dIdx < locationIds.size()) {
                CampusNode destNode = campusLocations.get(locationIds.get(dIdx));
                destName = locationLabels.get(dIdx);
                if (destNode != null) {
                    destParam = String.format(Locale.US, "%.6f,%.6f",
                            destNode.getLatitude(), destNode.getLongitude());
                }
            }
        }

        GeoPoint liveOrigin = null;
        if (overlayManager != null && overlayManager.getLastWalkerPos() != null) {
            liveOrigin = overlayManager.getLastWalkerPos();
        } else if (deviceCurrentGeoPoint != null) {
            liveOrigin = deviceCurrentGeoPoint;
        } else if (spinnerOrigin != null) {
            int oIdx = spinnerOrigin.getSelectedItemPosition();
            if (oIdx >= 0 && oIdx < locationIds.size()) {
                CampusNode origNode = campusLocations.get(locationIds.get(oIdx));
                if (origNode != null) {
                    liveOrigin = new GeoPoint(origNode.getLatitude(), origNode.getLongitude());
                }
            }
        }

        StringBuilder urlBuilder = new StringBuilder("https://www.google.com/maps/dir/?api=1");
        if (liveOrigin != null) {
            urlBuilder.append(String.format(Locale.US, "&origin=%.6f,%.6f",
                    liveOrigin.getLatitude(), liveOrigin.getLongitude()));
        }
        urlBuilder.append("&destination=").append(Uri.encode(destParam));
        urlBuilder.append("&travelmode=walking");

        String modeLabel = preferShaded ? "Shaded route" : "Shortest route";
        Toast.makeText(this, "Routing (" + modeLabel + ") → " + destName, Toast.LENGTH_SHORT).show();

        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(urlBuilder.toString()));
        intent.setPackage("com.google.android.apps.maps");
        try {
            startActivity(intent);
        } catch (Exception e) {
            Intent fallback = new Intent(Intent.ACTION_VIEW, Uri.parse(urlBuilder.toString()));
            startActivity(fallback);
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void showInApp360PanoramaDialog(String filePath, String caption) {
        Bitmap bmp = BitmapFactory.decodeFile(filePath);
        if (bmp == null) {
            Toast.makeText(this, "Cannot decode panorama image.", Toast.LENGTH_SHORT).show();
            return;
        }

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        bmp.compress(Bitmap.CompressFormat.JPEG, 75, baos);
        String base64Img = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP);
        String dataUrl = "data:image/jpeg;base64," + base64Img;

        WebView webView = new WebView(this);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setAllowContentAccess(true);

        String html = "<!DOCTYPE html><html><head><meta name='viewport' content='width=device-width, initial-scale=1.0, user-scalable=no'>"
                + "<style>html,body{margin:0;padding:0;width:100%;height:100%;overflow:hidden;background:#000;touch-action:none;}"
                + "canvas{width:100%;height:100%;display:block;}</style></head><body>"
                + "<canvas id='c'></canvas><script>"
                + "const canvas=document.getElementById('c');const ctx=canvas.getContext('2d');"
                + "const img=new Image();let yaw=0,pitch=0,dragging=false,lx=0,ly=0;"
                + "function resize(){canvas.width=canvas.clientWidth;canvas.height=canvas.clientHeight;draw();}"
                + "function draw(){if(!img.complete)return;ctx.clearRect(0,0,canvas.width,canvas.height);"
                + "const viewW=img.width*0.45;const viewH=img.height*0.45;"
                + "let sx=((yaw%img.width)+img.width)%img.width;"
                + "let sy=Math.max(0,Math.min(img.height-viewH,img.height*0.28+pitch));"
                + "const part1=Math.min(viewW,img.width-sx);const w1=(part1/viewW)*canvas.width;"
                + "ctx.drawImage(img,sx,sy,part1,viewH,0,0,w1,canvas.height);"
                + "if(part1<viewW){const part2=viewW-part1;ctx.drawImage(img,0,sy,part2,viewH,w1,0,canvas.width-w1,canvas.height);}}"
                + "img.onload=resize;img.src='" + dataUrl + "';"
                + "canvas.addEventListener('pointerdown',e=>{dragging=true;lx=e.clientX;ly=e.clientY;});"
                + "window.addEventListener('pointermove',e=>{if(!dragging)return;yaw-=(e.clientX-lx)*1.4;pitch+=(e.clientY-ly)*1.1;lx=e.clientX;ly=e.clientY;draw();});"
                + "window.addEventListener('pointerup',()=>{dragging=false;});"
                + "window.addEventListener('resize',resize);"
                + "</script></body></html>";

        webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null);
        webView.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(320)
        ));

        new AlertDialog.Builder(this)
                .setTitle("360° View · " + caption)
                .setView(webView)
                .setPositiveButton("Close", null)
                .show();
    }

    private void initStepSensors() {
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        if (sensorManager != null) {
            stepDetectorSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR);
            stepCounterSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
            accelerometerSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        }
    }

    private void registerStepListeners() {
        if (sensorManager == null) {
            return;
        }
        if (stepDetectorSensor != null) {
            sensorManager.registerListener(this, stepDetectorSensor, SensorManager.SENSOR_DELAY_UI);
        } else if (stepCounterSensor != null) {
            sensorManager.registerListener(this, stepCounterSensor, SensorManager.SENSOR_DELAY_UI);
        } else if (accelerometerSensor != null) {
            sensorManager.registerListener(this, accelerometerSensor, SensorManager.SENSOR_DELAY_GAME);
        }
    }

    private void unregisterStepListeners() {
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (!isNavigating || event == null) {
            return;
        }

        int type = event.sensor.getType();
        if (type == Sensor.TYPE_STEP_DETECTOR) {
            onUserStepDetected(1);
        } else if (type == Sensor.TYPE_STEP_COUNTER && event.values.length > 0) {
            float totalSinceBoot = event.values[0];
            if (initialStepCounterValue < 0f) {
                initialStepCounterValue = totalSinceBoot;
            } else {
                int delta = Math.round(totalSinceBoot - initialStepCounterValue);
                if (delta > detectedStepsCount) {
                    onUserStepDetected(delta - detectedStepsCount);
                }
            }
        } else if (type == Sensor.TYPE_ACCELEROMETER && event.values.length >= 3) {
            float ax = event.values[0];
            float ay = event.values[1];
            float az = event.values[2];
            double mag = Math.sqrt(ax * ax + ay * ay + az * az);

            gravityFiltered = 0.85f * gravityFiltered + 0.15f * (float) mag;
            double delta = mag - gravityFiltered;

            long now = System.currentTimeMillis();
            if (delta > 1.8 && stepPeakArmed && (now - lastStepTimestampMs) > 320L) {
                stepPeakArmed = false;
                lastStepTimestampMs = now;
                onUserStepDetected(1);
            } else if (delta < 0.7) {
                stepPeakArmed = true;
            }
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    private synchronized void onUserStepDetected(int stepsTaken) {
        if (!isNavigating || bestRoute == null || bestRoute.isEmpty() || stepsTaken <= 0) {
            return;
        }

        detectedStepsCount += stepsTaken;
        distanceWalkedInSegmentMeters += stepsTaken * METERS_PER_STEP;

        List<ShadeSegment> segments = bestRoute.getSegments();
        while (currentStepIndex < segments.size()) {
            ShadeSegment currentSeg = segments.get(currentStepIndex);
            double segLength = Math.max(1.0, currentSeg.getDistanceMeters());

            if (distanceWalkedInSegmentMeters >= segLength) {
                distanceWalkedInSegmentMeters -= segLength;
                if (currentStepIndex < segments.size() - 1) {
                    currentStepIndex++;
                    renderSingleRouteCleanly(bestRoute, currentStepIndex, isCameraFollowingUser);
                    refreshPhotoButtonLabel();
                } else {
                    distanceWalkedInSegmentMeters = segLength;
                    renderSingleRouteCleanly(bestRoute, currentStepIndex, isCameraFollowingUser);
                    updateLiveTelemetryText();
                    refreshPhotoButtonLabel();
                    return;
                }
            } else {
                break;
            }
        }

        renderSingleRouteCleanly(bestRoute, currentStepIndex, isCameraFollowingUser);
        updateLiveTelemetryText();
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
        overlayManager.set3DModeEnabled(wazePerspectiveEnabled);
    }

    private ViewGroup.LayoutParams createAdaptedParams(ViewGroup parent, int width, int height,
                                                       boolean alignBottom, boolean alignEnd,
                                                       int marginStart, int marginTop, int marginEnd, int marginBottom) {
        if (parent instanceof ConstraintLayout) {
            ConstraintLayout.LayoutParams lp = new ConstraintLayout.LayoutParams(width, height);
            lp.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
            lp.startToStart = ConstraintLayout.LayoutParams.PARENT_ID;
            lp.endToEnd = ConstraintLayout.LayoutParams.PARENT_ID;
            if (alignBottom) {
                lp.topToTop = ConstraintLayout.LayoutParams.UNSET;
                lp.bottomToBottom = ConstraintLayout.LayoutParams.PARENT_ID;
            }
            if (alignEnd) {
                lp.startToStart = ConstraintLayout.LayoutParams.UNSET;
            } else if (alignBottom) {
                lp.endToEnd = ConstraintLayout.LayoutParams.UNSET;
            }
            lp.setMargins(marginStart, marginTop, marginEnd, marginBottom);
            return lp;
        }
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(width, height);
        if (alignBottom) {
            lp.gravity = Gravity.BOTTOM | (alignEnd ? Gravity.END : Gravity.START);
        } else {
            lp.gravity = Gravity.TOP;
        }
        lp.setMargins(marginStart, marginTop, marginEnd, marginBottom);
        return lp;
    }

    private void buildInteractiveRouteControls(View rootMain) {
        if (!(rootMain instanceof ViewGroup)) {
            return;
        }
        ViewGroup rootGroup = (ViewGroup) rootMain;

        MaterialCardView topCard = new MaterialCardView(this);
        topCard.setId(View.generateViewId());
        topCard.setCardBackgroundColor(Color.WHITE);
        topCard.setRadius(dp(16));
        topCard.setCardElevation(dp(8));
        topCard.setStrokeColor(Color.parseColor("#E0E0E0"));
        topCard.setStrokeWidth(dp(1));
        topCard.setLayoutParams(createAdaptedParams(
                rootGroup,
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                false, false,
                dp(12), dp(12), dp(12), 0
        ));

        LinearLayout cardContent = new LinearLayout(this);
        cardContent.setOrientation(LinearLayout.VERTICAL);
        cardContent.setPadding(dp(14), dp(12), dp(14), dp(12));

        spinnerOrigin = createLocationSpinner(3);
        cardContent.addView(buildLabeledRow("From", spinnerOrigin));

        LinearLayout destRow = new LinearLayout(this);
        destRow.setOrientation(LinearLayout.HORIZONTAL);
        destRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams destRowParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        destRowParams.topMargin = dp(6);
        destRow.setLayoutParams(destRowParams);

        TextView lblTo = new TextView(this);
        lblTo.setText("To");
        lblTo.setTextColor(Color.parseColor("#555555"));
        lblTo.setTextSize(13f);
        lblTo.setTypeface(null, Typeface.BOLD);
        lblTo.setLayoutParams(new LinearLayout.LayoutParams(dp(44), ViewGroup.LayoutParams.WRAP_CONTENT));
        destRow.addView(lblTo);

        spinnerDestination = createLocationSpinner(5);
        spinnerDestination.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        destRow.addView(spinnerDestination);

        MaterialButton btnSwap = new MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
        btnSwap.setText("⇅");
        btnSwap.setTextColor(THEME_GREEN);
        btnSwap.setStrokeColor(ColorStateList.valueOf(THEME_GREEN));
        btnSwap.setCornerRadius(dp(10));
        btnSwap.setMinimumWidth(dp(42));
        btnSwap.setPadding(dp(8), 0, dp(8), 0);
        btnSwap.setOnClickListener(v -> {
            boolean nextReversed = !isReversedDirection;
            int origIdx = spinnerOrigin.getSelectedItemPosition();
            int destIdx = spinnerDestination.getSelectedItemPosition();
            ignoreSpinnerUntilMs = System.currentTimeMillis() + 350L;
            spinnerOrigin.setSelection(destIdx);
            spinnerDestination.setSelection(origIdx);
            refreshLocationSpinnerColors();
            updateRecenterButtonVisibility();
            applyReverseSwapOnly(nextReversed);
        });
        destRow.addView(btnSwap);
        cardContent.addView(destRow);

        LinearLayout primaryRow = new LinearLayout(this);
        primaryRow.setOrientation(LinearLayout.HORIZONTAL);
        primaryRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams primaryRowParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        primaryRowParams.topMargin = dp(10);
        primaryRow.setLayoutParams(primaryRowParams);

        btnModeToggle = new MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
        btnModeToggle.setText("🌿 Most Shaded");
        btnModeToggle.setTextSize(12f);
        btnModeToggle.setTextColor(THEME_GREEN);
        btnModeToggle.setStrokeColor(ColorStateList.valueOf(THEME_GREEN));
        btnModeToggle.setCornerRadius(dp(10));
        LinearLayout.LayoutParams modeParams = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        modeParams.setMarginEnd(dp(8));
        btnModeToggle.setLayoutParams(modeParams);
        btnModeToggle.setOnClickListener(v -> {
            preferShaded = !preferShaded;
            btnModeToggle.setText(preferShaded ? "🌿 Most Shaded" : "⚡ Shortest Path");
            triggerPreviewFromSpinners(false, true);
        });
        primaryRow.addView(btnModeToggle);

        btnStartRoute = new MaterialButton(this);
        btnStartRoute.setText("▶ Start");
        btnStartRoute.setTextSize(12f);
        btnStartRoute.setTextColor(Color.WHITE);
        btnStartRoute.setBackgroundTintList(ColorStateList.valueOf(THEME_GREEN));
        btnStartRoute.setCornerRadius(dp(10));
        btnStartRoute.setOnClickListener(v -> startLiveNavigation());
        primaryRow.addView(btnStartRoute);

        cardContent.addView(primaryRow);

        LinearLayout toolsRow = new LinearLayout(this);
        toolsRow.setOrientation(LinearLayout.HORIZONTAL);
        toolsRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams toolsRowParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        toolsRowParams.topMargin = dp(8);
        toolsRow.setLayoutParams(toolsRowParams);

        btnAddPhoto = new MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
        btnAddPhoto.setText("📷 Photo");
        btnAddPhoto.setTextSize(11f);
        btnAddPhoto.setTextColor(THEME_GREEN);
        btnAddPhoto.setStrokeColor(ColorStateList.valueOf(THEME_GREEN));
        btnAddPhoto.setCornerRadius(dp(8));
        btnAddPhoto.setMinimumHeight(dp(36));
        btnAddPhoto.setPadding(dp(6), 0, dp(6), 0);
        LinearLayout.LayoutParams addPhotoParams = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        addPhotoParams.setMarginEnd(dp(4));
        btnAddPhoto.setLayoutParams(addPhotoParams);
        btnAddPhoto.setOnClickListener(v -> showAddPhotoDialog());
        toolsRow.addView(btnAddPhoto);

        btnViewPhotos = new MaterialButton(this);
        btnViewPhotos.setText("🖼 (0)");
        btnViewPhotos.setTextSize(11f);
        btnViewPhotos.setTextColor(Color.WHITE);
        btnViewPhotos.setBackgroundTintList(ColorStateList.valueOf(THEME_GREEN));
        btnViewPhotos.setCornerRadius(dp(8));
        btnViewPhotos.setMinimumHeight(dp(36));
        btnViewPhotos.setPadding(dp(8), 0, dp(8), 0);
        LinearLayout.LayoutParams viewPhotoParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        viewPhotoParams.setMarginEnd(dp(4));
        btnViewPhotos.setLayoutParams(viewPhotoParams);
        btnViewPhotos.setOnClickListener(v -> showStepPhotosDialog());
        toolsRow.addView(btnViewPhotos);

        btnIndoor3D = new MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
        btnIndoor3D.setText("🏢 3D");
        btnIndoor3D.setTextSize(11f);
        btnIndoor3D.setTextColor(THEME_GREEN);
        btnIndoor3D.setStrokeColor(ColorStateList.valueOf(THEME_GREEN));
        btnIndoor3D.setCornerRadius(dp(8));
        btnIndoor3D.setMinimumHeight(dp(36));
        btnIndoor3D.setPadding(dp(8), 0, dp(8), 0);
        LinearLayout.LayoutParams indoorParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        indoorParams.setMarginEnd(dp(4));
        btnIndoor3D.setLayoutParams(indoorParams);
        btnIndoor3D.setOnClickListener(v -> openFsktm3DInterior());
        toolsRow.addView(btnIndoor3D);

        btnGpsAnd360 = new MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
        btnGpsAnd360.setText("📍 GPS & 360°");
        btnGpsAnd360.setTextSize(11f);
        btnGpsAnd360.setTextColor(THEME_GREEN);
        btnGpsAnd360.setStrokeColor(ColorStateList.valueOf(THEME_GREEN));
        btnGpsAnd360.setCornerRadius(dp(8));
        btnGpsAnd360.setMinimumHeight(dp(36));
        btnGpsAnd360.setPadding(dp(8), 0, dp(8), 0);
        btnGpsAnd360.setOnClickListener(v -> launchDirectGpsAnd360RouteView());
        toolsRow.addView(btnGpsAnd360);

        cardContent.addView(toolsRow);

        LinearLayout liveRow = new LinearLayout(this);
        liveRow.setOrientation(LinearLayout.HORIZONTAL);
        liveRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams liveRowParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        liveRowParams.topMargin = dp(6);
        liveRow.setLayoutParams(liveRowParams);

        // ====================================================================
        // 🌟 Part F Quality-Of-Life Upgrade: Advanced Telemetry Design as a Material Card
        // ====================================================================
        tvLiveTelemetry = new TextView(this);
        tvLiveTelemetry.setText(" Ready · Tap Start to begin live steps");
        tvLiveTelemetry.setTextColor(Color.parseColor("#1B5E20")); // Deep forest green
        tvLiveTelemetry.setTextSize(12f);
        tvLiveTelemetry.setTypeface(null, Typeface.BOLD);
        tvLiveTelemetry.setGravity(Gravity.CENTER_VERTICAL);
        tvLiveTelemetry.setPadding(dp(12), dp(10), dp(12), dp(10));

        // Rounded mint background with nice border stroke
        GradientDrawable telemetryBg = new GradientDrawable();
        telemetryBg.setShape(GradientDrawable.RECTANGLE);
        telemetryBg.setCornerRadius(dp(12));
        telemetryBg.setColor(Color.parseColor("#E8F5E9")); // Light mint green
        telemetryBg.setStroke(dp(2), Color.parseColor("#81C784")); // Grass green border
        tvLiveTelemetry.setBackground(telemetryBg);

        LinearLayout.LayoutParams telemetryParams = new LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f
        );
        telemetryParams.setMargins(0, dp(4), dp(8), dp(4));
        tvLiveTelemetry.setLayoutParams(telemetryParams);

        // Click Banner listener: instantly fetches target, switches maps nodes & opens Part D navigation
        tvLiveTelemetry.setOnClickListener(v -> {
            try {
                DatabaseHelper dbHelper = new DatabaseHelper(this);
                List<com.um.carishade.model.CourseClass> classes = dbHelper.getAllClasses();
                if (classes != null && !classes.isEmpty()) {
                    com.um.carishade.model.CourseClass next = classes.get(0);

                    int matchedDestIndex = resolveDestinationIndex(next.getLocation());
                    if (spinnerDestination != null) {
                        ignoreSpinnerUntilMs = System.currentTimeMillis() + 400L;
                        spinnerDestination.setSelection(matchedDestIndex);
                        refreshLocationSpinnerColors();
                    }

                    preferShaded = true;
                    if (btnModeToggle != null) {
                        btnModeToggle.setText("🌿 Most Shaded");
                    }

                    triggerPreviewFromSpinners(false, true);
                    startLiveNavigation();

                    Toast.makeText(this, "🧭 Heading to " + next.getSubjectCode() + " @ " + next.getLocation(), Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, "No saved courses found. Please add a class in the Timetable first!", Toast.LENGTH_SHORT).show();
                }
            } catch (Exception e) {
                Log.e(TAG, "Banner navigation click failed", e);
            }
        });
        liveRow.addView(tvLiveTelemetry);

        btnSimStep = new MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
        btnSimStep.setText("+15 Steps");
        btnSimStep.setTextSize(11f);
        btnSimStep.setTextColor(THEME_GREEN);
        btnSimStep.setStrokeColor(ColorStateList.valueOf(THEME_GREEN));
        btnSimStep.setCornerRadius(dp(8));
        btnSimStep.setMinimumHeight(dp(34));
        btnSimStep.setPadding(dp(10), 0, dp(10), 0);
        btnSimStep.setOnClickListener(v -> {
            if (!isNavigating) {
                startLiveNavigation();
            }
            isCameraFollowingUser = false;
            onUserStepDetected(15);
        });
        liveRow.addView(btnSimStep);

        cardContent.addView(liveRow);
        topCard.addView(cardContent);
        rootGroup.addView(topCard);

        btnRecenter = new MaterialButton(this);
        btnRecenter.setId(View.generateViewId());
        btnRecenter.setText("➤ Recenter");
        btnRecenter.setTextColor(THEME_GREEN);
        btnRecenter.setBackgroundTintList(ColorStateList.valueOf(Color.WHITE));
        btnRecenter.setStrokeColor(ColorStateList.valueOf(THEME_GREEN));
        btnRecenter.setStrokeWidth(dp(2));
        btnRecenter.setCornerRadius(dp(24));
        btnRecenter.setElevation(dp(10));
        btnRecenter.setVisibility(View.GONE);
        btnRecenter.setLayoutParams(createAdaptedParams(
                rootGroup,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                true, false,
                dp(16), 0, 0, dp(200)
        ));
        btnRecenter.setOnClickListener(v -> {
            isCameraFollowingUser = true;
            triggerWazeAutoRecenter();
        });
        rootGroup.addView(btnRecenter);

        LinearLayout zoomColumn = new LinearLayout(this);
        zoomColumn.setId(View.generateViewId());
        zoomColumn.setOrientation(LinearLayout.VERTICAL);
        zoomColumn.setGravity(Gravity.CENTER);
        zoomColumn.setLayoutParams(createAdaptedParams(
                rootGroup,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                true, true,
                0, 0, dp(16), dp(196)
        ));

        btnZoomIn = new MaterialButton(this);
        btnZoomIn.setText("🔍+");
        btnZoomIn.setTextSize(13f);
        btnZoomIn.setTextColor(Color.WHITE);
        btnZoomIn.setBackgroundTintList(ColorStateList.valueOf(THEME_GREEN));
        btnZoomIn.setCornerRadius(dp(18));
        btnZoomIn.setElevation(dp(8));
        btnZoomIn.setMinimumWidth(dp(54));
        btnZoomIn.setMinimumHeight(dp(42));
        btnZoomIn.setPadding(dp(8), 0, dp(8), 0);
        LinearLayout.LayoutParams zoomInParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                dp(42)
        );
        zoomInParams.bottomMargin = dp(8);
        btnZoomIn.setLayoutParams(zoomInParams);
        btnZoomIn.setOnClickListener(v -> zoomMapByStep(1.0));
        zoomColumn.addView(btnZoomIn);

        btnZoomOut = new MaterialButton(this);
        btnZoomOut.setText("🔍−");
        btnZoomOut.setTextSize(13f);
        btnZoomOut.setTextColor(Color.WHITE);
        btnZoomOut.setBackgroundTintList(ColorStateList.valueOf(THEME_GREEN));
        btnZoomOut.setCornerRadius(dp(18));
        btnZoomOut.setElevation(dp(8));
        btnZoomOut.setMinimumWidth(dp(54));
        btnZoomOut.setMinimumHeight(dp(42));
        btnZoomOut.setPadding(dp(8), 0, dp(8), 0);
        btnZoomOut.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                dp(42)
        ));
        btnZoomOut.setOnClickListener(v -> zoomMapByStep(-1.0));
        zoomColumn.addView(btnZoomOut);

        rootGroup.addView(zoomColumn);
        updateRecenterButtonVisibility();
    }

    private static final double MIN_ZOOM = 15.0;
    private static final double MAX_ZOOM = 20.5;

    private void zoomMapByStep(double deltaZoom) {
        if (mapView == null) {
            return;
        }

        // Read the actual current zoom (or last requested zoom if an animation is mid-flight)
        double currentZoom = mapView.getZoomLevelDouble();
        double targetZoom = Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, currentZoom + deltaZoom));

        // Keep MapView's own bounds in sync if you want hard clamps
        mapView.setMinZoomLevel(MIN_ZOOM);
        mapView.setMaxZoomLevel(MAX_ZOOM);

        // Cancel any running zoom/scroll animation so rapid double-taps stack cleanly
        mapView.getController().stopAnimation(false);
        mapView.getController().setZoom(targetZoom);
        mapView.invalidate();
    }

    private void applyReverseSwapOnly(boolean nextReversed) {
        if (canonicalPathPoints.size() < 2) {
            triggerPreviewFromSpinners(nextReversed, true);
            return;
        }
        isReversedDirection = nextReversed;
        activeRoutePoints = buildDirectionalPointsFromCanonical(isReversedDirection);

        currentStepIndex = 0;
        distanceWalkedInSegmentMeters = 0.0;
        detectedStepsCount = 0;
        manualStepOffsetMeters = 0.0;
        isCameraFollowingUser = false;

        if (walkedPathPolyline != null) {
            walkedPathPolyline.setEnabled(false);
        }

        renderSingleRouteCleanly(bestRoute, 0, false);
        refreshPhotoButtonLabel();

        if (tvLiveTelemetry != null && bestRoute != null) {
            String modeTag = preferShaded ? "Shaded" : "Shortest";
            tvLiveTelemetry.setText(String.format(Locale.US, "Preview (%s) · %.0f m · Tap Start",
                    modeTag, bestRoute.getTotalDistanceMeters()));
        }
    }

    private void showAddPhotoDialog() {
        String stepKey = getCurrentStepPhotoKey();
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Add Path / Entrance Photo");

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(20), dp(12), dp(20), dp(4));

        TextView hint = new TextView(this);
        hint.setText("Tag this photo for current leg (" + stepKey + ") so others recognize the walkway or entrance:");
        hint.setTextSize(13f);
        hint.setTextColor(Color.parseColor("#444444"));
        layout.addView(hint);

        EditText etCaption = new EditText(this);
        etCaption.setHint("e.g., Block B Back Door ramp or covered walkway");
        LinearLayout.LayoutParams etParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        etParams.topMargin = dp(10);
        etCaption.setLayoutParams(etParams);
        layout.addView(etCaption);

        builder.setView(layout);
        builder.setPositiveButton("Take Photo", (d, which) -> {
            pendingPhotoCaption = etCaption.getText().toString().trim();
            launchCameraCapture();
        });
        builder.setNeutralButton("Choose Gallery", (d, which) -> {
            pendingPhotoCaption = etCaption.getText().toString().trim();
            pickImageLauncher.launch("image/*");
        });
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void launchCameraCapture() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, REQ_CAMERA_PERMISSION);
            return;
        }
        try {
            File dir = getPhotoStorageDir();
            String ts = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
            pendingCameraFile = new File(dir, "route_photo_" + ts + ".jpg");
            pendingCameraUri = androidx.core.content.FileProvider.getUriForFile(
                    this,
                    getPackageName() + ".fileprovider",
                    pendingCameraFile
            );
            takePictureLauncher.launch(pendingCameraUri);
        } catch (Exception e) {
            Log.e(TAG, "Camera launch failed, falling back to gallery", e);
            Toast.makeText(this, "Camera unavailable; opening gallery instead.", Toast.LENGTH_SHORT).show();
            pickImageLauncher.launch("image/*");
        }
    }

    private String copyPickedUriToAppStorage(Uri uri) {
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            if (in == null) {
                return null;
            }
            File dir = getPhotoStorageDir();
            String ts = new SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(new Date());
            File outFile = new File(dir, "route_pick_" + ts + ".jpg");
            try (OutputStream out = new FileOutputStream(outFile)) {
                byte[] buf = new byte[4096];
                int len;
                while ((len = in.read(buf)) > 0) {
                    out.write(buf, 0, len);
                }
            }
            return outFile.getAbsolutePath();
        } catch (Exception e) {
            Log.e(TAG, "Failed saving gallery image", e);
            return null;
        }
    }

    private File getPhotoStorageDir() {
        File base = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        if (base == null) {
            base = new File(getFilesDir(), "pictures");
        }
        File target = new File(base, "CariShadeRoutePhotos");
        if (!target.exists() && !target.mkdirs()) {
            Log.w(TAG, "Could not create photo directory: " + target.getAbsolutePath());
        }
        return target;
    }

    private void savePhotoEntryForCurrentStep(String filePath, String caption) {
        String stepKey = getCurrentStepPhotoKey();
        String finalCaption = (caption == null || caption.isEmpty())
                ? getCurrentStepReadableLabel()
                : caption;
        String timestamp = new SimpleDateFormat("dd MMM, HH:mm", Locale.US).format(new Date());

        photoDbHelper.insertPhoto(stepKey, filePath, finalCaption, timestamp);
        refreshPhotoButtonLabel();
        Toast.makeText(this, "Saved path photo to SQLite for " + stepKey, Toast.LENGTH_SHORT).show();
    }

    private List<RoutePhotoDatabaseHelper.PhotoRecord> getPhotosForCurrentStep() {
        return photoDbHelper.getPhotosByStepKey(getCurrentStepPhotoKey());
    }

    private void showStepPhotosDialog() {
        List<RoutePhotoDatabaseHelper.PhotoRecord> photos = getPhotosForCurrentStep();
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Landmark & Path Photos (" + getCurrentStepReadableLabel() + ")");

        if (photos.isEmpty()) {
            builder.setMessage("No real-life photos added for this leg yet. Tap \"📷 Photo\" to add a walkway/entrance photo, or \"🏢 3D\" to inspect FSKTM Block B & Block A.");
            builder.setPositiveButton("Add Photo", (d, w) -> showAddPhotoDialog());
            builder.setNeutralButton("3D Indoor", (d, w) -> openFsktm3DInterior());
            builder.setNegativeButton("Close", null);
            builder.show();
            return;
        }

        ScrollView scrollView = new ScrollView(this);
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(dp(16), dp(12), dp(16), dp(12));

        for (RoutePhotoDatabaseHelper.PhotoRecord item : photos) {
            String path = item.filePath;
            String caption = (item.caption != null && !item.caption.isEmpty()) ? item.caption : "Campus Path / Entrance";
            String ts = item.timestamp != null ? item.timestamp : "";

            MaterialCardView card = new MaterialCardView(this);
            card.setCardBackgroundColor(Color.WHITE);
            card.setRadius(dp(12));
            card.setCardElevation(dp(3));
            LinearLayout.LayoutParams cParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            cParams.bottomMargin = dp(12);
            card.setLayoutParams(cParams);

            LinearLayout inner = new LinearLayout(this);
            inner.setOrientation(LinearLayout.VERTICAL);
            inner.setPadding(dp(10), dp(10), dp(10), dp(10));

            Bitmap bmp = BitmapFactory.decodeFile(path);
            if (bmp != null) {
                ImageView iv = new ImageView(this);
                iv.setImageBitmap(bmp);
                iv.setAdjustViewBounds(true);
                iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                iv.setLayoutParams(new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(190)
                ));
                iv.setOnClickListener(v -> {
                    if (bmp.getWidth() >= bmp.getHeight() * 1.8f) {
                        showInApp360PanoramaDialog(path, caption);
                    }
                });
                inner.addView(iv);
            }

            TextView tvCap = new TextView(this);
            tvCap.setText(caption);
            tvCap.setTextColor(Color.parseColor("#1B1B1B"));
            tvCap.setTextSize(14f);
            tvCap.setTypeface(null, Typeface.BOLD);
            LinearLayout.LayoutParams capParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            capParams.topMargin = dp(8);
            tvCap.setLayoutParams(capParams);
            inner.addView(tvCap);

            if (!ts.isEmpty()) {
                TextView tvTime = new TextView(this);
                tvTime.setText("Saved in SQLite · " + ts + (bmp != null && bmp.getWidth() >= bmp.getHeight() * 1.8f ? " · Tap image for 360° pan" : ""));
                tvTime.setTextColor(Color.parseColor("#666666"));
                tvTime.setTextSize(12f);
                inner.addView(tvTime);
            }

            card.addView(inner);
            container.addView(card);
        }

        scrollView.addView(container);
        builder.setView(scrollView);
        builder.setPositiveButton("Add Another", (d, w) -> showAddPhotoDialog());
        builder.setNegativeButton("Close", null);
        builder.show();
    }

    private String getCurrentStepPhotoKey() {
        if (bestRoute != null && !bestRoute.isEmpty()
                && currentStepIndex >= 0 && currentStepIndex < bestRoute.getSegments().size()) {
            ShadeSegment seg = bestRoute.getSegments().get(currentStepIndex);
            if (seg.getSegmentId() != null && !seg.getSegmentId().trim().isEmpty()) {
                return seg.getSegmentId().trim();
            }
        }
        String dest = spinnerDestination != null ? locationIds.get(spinnerDestination.getSelectedItemPosition()) : "FSKTM";
        return "step_" + currentStepIndex + "_" + dest;
    }

    private String getCurrentStepReadableLabel() {
        if (bestRoute != null && !bestRoute.isEmpty()
                && currentStepIndex >= 0 && currentStepIndex < bestRoute.getSegments().size()) {
            ShadeSegment seg = bestRoute.getSegments().get(currentStepIndex);
            if (seg.getEndNode() != null && seg.getEndNode().getName() != null) {
                return "Step " + (currentStepIndex + 1) + " → " + seg.getEndNode().getName();
            }
        }
        return "Step " + (currentStepIndex + 1);
    }

    private void refreshPhotoButtonLabel() {
        if (btnViewPhotos != null) {
            int count = getPhotosForCurrentStep().size();
            btnViewPhotos.setText(String.format(Locale.US, "🖼 (%d)", count));
        }
    }

    private LinearLayout buildLabeledRow(String label, View fieldView) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        TextView lbl = new TextView(this);
        lbl.setText(label);
        lbl.setTextColor(Color.parseColor("#555555"));
        lbl.setTextSize(13f);
        lbl.setTypeface(null, Typeface.BOLD);
        lbl.setLayoutParams(new LinearLayout.LayoutParams(dp(44), ViewGroup.LayoutParams.WRAP_CONTENT));
        row.addView(lbl);

        fieldView.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(fieldView);
        return row;
    }

    private Spinner createLocationSpinner(int defaultIndex) {
        Spinner spinner = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                locationLabels
        ) {
            @NonNull
            @Override
            public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
                View view = super.getView(position, convertView, parent);
                styleSpinnerItemText(view, position == spinner.getSelectedItemPosition(), false);
                return view;
            }

            @Override
            public View getDropDownView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
                View view = super.getDropDownView(position, convertView, parent);
                styleSpinnerItemText(view, position == spinner.getSelectedItemPosition(), true);
                return view;
            }
        };
        spinner.setAdapter(adapter);
        spinner.setSelection(defaultIndex);
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            private boolean initialLoad = true;

            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                adapter.notifyDataSetChanged();
                updateRecenterButtonVisibility();
                if (initialLoad) {
                    initialLoad = false;
                    return;
                }
                if (System.currentTimeMillis() > ignoreSpinnerUntilMs) {
                    triggerPreviewFromSpinners(false, true);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                adapter.notifyDataSetChanged();
                updateRecenterButtonVisibility();
            }
        });
        return spinner;
    }

    private void styleSpinnerItemText(View itemView, boolean isSelectedOption, boolean isDropDownRow) {
        if (itemView instanceof TextView) {
            TextView tv = (TextView) itemView;
            if (isSelectedOption) {
                tv.setTextColor(THEME_GREEN);
                tv.setTypeface(null, Typeface.BOLD);
                tv.setBackgroundColor(isDropDownRow ? SELECTED_ROW_BG : Color.TRANSPARENT);
            } else {
                tv.setTextColor(NORMAL_TEXT_COLOR);
                tv.setTypeface(null, Typeface.NORMAL);
                tv.setBackgroundColor(isDropDownRow ? Color.WHITE : Color.TRANSPARENT);
            }
        }
    }

    private void refreshLocationSpinnerColors() {
        if (spinnerOrigin != null && spinnerOrigin.getAdapter() instanceof ArrayAdapter) {
            ((ArrayAdapter<?>) spinnerOrigin.getAdapter()).notifyDataSetChanged();
        }
        if (spinnerDestination != null && spinnerDestination.getAdapter() instanceof ArrayAdapter) {
            ((ArrayAdapter<?>) spinnerDestination.getAdapter()).notifyDataSetChanged();
        }
    }

    private void triggerPreviewFromSpinners(boolean reversed, boolean recomputePath) {
        int origIdx = spinnerOrigin.getSelectedItemPosition();
        int destIdx = spinnerDestination.getSelectedItemPosition();
        String originId = locationIds.get(origIdx);
        String destId = locationIds.get(destIdx);

        updateRecenterButtonVisibility();

        if (originId.equals(destId)) {
            clearRouteVisuals();
            canonicalPathPoints.clear();
            activeRoutePoints.clear();
            Toast.makeText(this, "Origin and destination are the same.", Toast.LENGTH_SHORT).show();
            return;
        }
        previewRoute(originId, destId, reversed, recomputePath);
    }

    private void previewRoute(String originId, String destinationId, boolean reversed, boolean recomputePath) {
        clearRouteVisuals();
        isReversedDirection = reversed;

        if (recomputePath || canonicalPathPoints.size() < 2) {
            CampusNode forwardFrom = reversed ? campusLocations.get(destinationId) : campusLocations.get(originId);
            CampusNode forwardTo = reversed ? campusLocations.get(originId) : campusLocations.get(destinationId);

            if (forwardFrom == null || forwardTo == null) {
                Toast.makeText(this, "Campus location not found.", Toast.LENGTH_SHORT).show();
                return;
            }

            bestRoute = shadedPathfinder.findOptimalShadedRoute(
                    forwardFrom, forwardTo, allSegments, preferShaded
            );

            if (bestRoute == null || bestRoute.isEmpty()) {
                Toast.makeText(this, "No path available between " + originId + " and " + destinationId, Toast.LENGTH_SHORT).show();
                return;
            }

            canonicalPathPoints = extractCanonicalPathPoints(bestRoute);
        }

        activeRoutePoints = buildDirectionalPointsFromCanonical(isReversedDirection);

        isNavigating = false;
        currentStepIndex = 0;
        distanceWalkedInSegmentMeters = 0.0;
        detectedStepsCount = 0;
        manualStepOffsetMeters = 0.0;
        isCameraFollowingUser = false;

        if (btnStartRoute != null) {
            btnStartRoute.setText("▶ Start");
        }

        View navContainer = findViewById(R.id.nav_overlay_container);
        if (navContainer != null) {
            navContainer.setVisibility(View.GONE);
        }

        renderSingleRouteCleanly(bestRoute, 0, false);
        refreshPhotoButtonLabel();

        if (tvLiveTelemetry != null && bestRoute != null) {
            String modeTag = preferShaded ? "Shaded" : "Shortest";
            tvLiveTelemetry.setText(String.format(Locale.US, "Preview (%s) · %.0f m · Tap Start",
                    modeTag, bestRoute.getTotalDistanceMeters()));
        }
    }

    private void startLiveNavigation() {
        if (bestRoute == null || bestRoute.isEmpty() || canonicalPathPoints.size() < 2) {
            triggerPreviewFromSpinners(isReversedDirection, true);
            if (bestRoute == null || bestRoute.isEmpty()) {
                return;
            }
        }

        currentStepIndex = 0;
        distanceWalkedInSegmentMeters = 0.0;
        detectedStepsCount = 0;
        manualStepOffsetMeters = 0.0;
        isNavigating = true;
        isCameraFollowingUser = true;

        if (btnStartRoute != null) {
            btnStartRoute.setText("↻ Restart");
        }

        View container = findViewById(R.id.nav_overlay_container);
        if (container != null) {
            container.setVisibility(View.VISIBLE);
        }

        renderSingleRouteCleanly(bestRoute, 0, true);
        updateLiveTelemetryText();
        refreshPhotoButtonLabel();

        NavigationOverlayFragment navFragment = NavigationOverlayFragment.newInstance(bestRoute);
        navFragment.setOnNavigationActionListener(new NavigationOverlayFragment.OnNavigationActionListener() {
            @Override
            public void onNextStepClicked(int stepIndex) {
                Log.d(TAG, "Advanced to navigation step index: " + stepIndex);
                advanceToNavigationStepSmoothly(stepIndex);
            }

            @Override
            public void onStopNavigationClicked() {
                boolean reachedFinalStep = bestRoute != null && !bestRoute.isEmpty()
                        && currentStepIndex >= bestRoute.getSegments().size() - 1;
                stopNavigationSession();
                if (reachedFinalStep) {
                    openFsktm3DInterior();
                }
            }
        });

        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.nav_overlay_container, navFragment)
                .commit();
    }

    private void stopNavigationSession() {
        isNavigating = false;
        distanceWalkedInSegmentMeters = 0.0;
        detectedStepsCount = 0;
        manualStepOffsetMeters = 0.0;
        currentStepIndex = 0;

        View navContainer = findViewById(R.id.nav_overlay_container);
        if (navContainer != null) {
            navContainer.setVisibility(View.GONE);
        }
        if (btnStartRoute != null) {
            btnStartRoute.setText("▶ Start");
        }

        if (bestRoute != null && !bestRoute.isEmpty()) {
            isCameraFollowingUser = false;
            renderSingleRouteCleanly(bestRoute, 0, false);
        }
        if (tvLiveTelemetry != null) {
            tvLiveTelemetry.setText("Stopped · Path shown · Tap Start to resume");
        }
        refreshPhotoButtonLabel();
    }

    private void updateLiveTelemetryText() {
        if (tvLiveTelemetry == null || bestRoute == null || bestRoute.isEmpty()) {
            return;
        }
        List<ShadeSegment> segments = bestRoute.getSegments();
        double totalMeters = bestRoute.getTotalDistanceMeters();
        double walkedTotal = Math.min(totalMeters, (detectedStepsCount * METERS_PER_STEP) + manualStepOffsetMeters);
        double remainingMeters = Math.max(0.0, totalMeters - walkedTotal);
        if (remainingMeters <= 0.0 && currentStepIndex < segments.size() - 1) {
            for (int i = currentStepIndex; i < segments.size(); i++) {
                remainingMeters += segments.get(i).getDistanceMeters();
            }
        }
        int etaMin = Math.max(0, (int) Math.round(remainingMeters / 75.0));
        String modeTag = preferShaded ? "Shaded" : "Shortest";
        tvLiveTelemetry.setText(String.format(Locale.US, "%d steps · %s · %.0f m left (%d min)",
                detectedStepsCount, modeTag, remainingMeters, etaMin));
    }

    @SuppressLint("ClickableViewAccessibility")
    private void setupMapTouchForRecenter() {
        if (mapView == null) {
            return;
        }
        mapView.setOnTouchListener((v, event) -> {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE || event.getPointerCount() > 1) {
                isCameraFollowingUser = false;
                updateRecenterButtonVisibility();
            }
            return false;
        });
    }

    private void triggerWazeAutoRecenter() {
        if (mapView == null) {
            return;
        }
        applyMapSetup();
        updateRecenterButtonVisibility();

        if (activeRoutePoints.size() >= 2) {
            GeoPoint pos = isNavigating
                    ? resolveCurrentWalkerPoint(currentStepIndex, activeRoutePoints)
                    : activeRoutePoints.get(0);
            int idx = findClosestPointIndex(activeRoutePoints, pos);
            GeoPoint ahead = getAheadPointForCurrentPosition(idx, pos);

            // Recenter position/orientation first
            applyWazeRecenterView(pos, ahead, true);

            // Re-apply user's manual zoom if they zoomed in/out
            if (!Double.isNaN(desiredZoom)) {
                double clamped = Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, desiredZoom));
                mapView.getController().stopAnimation(false);
                mapView.getController().setZoom(clamped);
            }
            mapView.invalidate();
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }


    /**
     * Checks SharedPreferences for a pending navigation request from TimetableActivity,
     * selects the matching Part D destination node on the map, and starts live shaded navigation.
     */
    private boolean checkPendingTimetableNavigation() {
        SharedPreferences prefs = getSharedPreferences("CariShadePrefs", MODE_PRIVATE);
        String targetLocation = prefs.getString("pending_nav_location", null);
        String targetCourse = prefs.getString("pending_nav_course", null);

        if (targetLocation == null || targetLocation.trim().isEmpty()) {
            return false;
        }

        prefs.edit()
                .remove("pending_nav_location")
                .remove("pending_nav_course")
                .apply();

        if (spinnerDestination == null || locationIds.isEmpty()) {
            return false;
        }

        int matchedDestIndex = resolveDestinationIndex(targetLocation);

        if (spinnerOrigin != null && spinnerOrigin.getSelectedItemPosition() == matchedDestIndex && locationIds.size() > 1) {
            int fallbackOrigin = (matchedDestIndex == 3) ? 0 : 3;
            ignoreSpinnerUntilMs = System.currentTimeMillis() + 400L;
            spinnerOrigin.setSelection(fallbackOrigin);
        }

        preferShaded = true;
        if (btnModeToggle != null) {
            btnModeToggle.setText("🌿 Most Shaded");
        }

        ignoreSpinnerUntilMs = System.currentTimeMillis() + 400L;
        spinnerDestination.setSelection(matchedDestIndex);
        refreshLocationSpinnerColors();

        triggerPreviewFromSpinners(false, true);
        startLiveNavigation();

        String courseTag = (targetCourse != null && !targetCourse.isEmpty()) ? targetCourse + " @ " : "";
        Toast.makeText(this, "🧭 Shaded Navigation started for " + courseTag + locationLabels.get(matchedDestIndex), Toast.LENGTH_LONG).show();
        return true;
    }

    /**
     * Reads the student's next class from Part F SQLite database and displays a smart hint
     * on Part D's top map telemetry bar when not actively navigating.
     */
    private void syncNextClassWithMapBanner() {
        if (isNavigating || tvLiveTelemetry == null) {
            return;
        }
        try {
            DatabaseHelper dbHelper = new DatabaseHelper(this);
            SQLiteDatabase db = dbHelper.getReadableDatabase();
            Cursor cursor = db.rawQuery("SELECT " + DatabaseHelper.COLUMN_SUBJECT_CODE + ", "
                    + DatabaseHelper.COLUMN_START_TIME + " FROM " + DatabaseHelper.TABLE_TIMETABLE
                    + " WHERE " + DatabaseHelper.COLUMN_IS_ACTIVE + "=1 ORDER BY "
                    + DatabaseHelper.COLUMN_DAY_OF_WEEK + " ASC, " + DatabaseHelper.COLUMN_START_TIME + " ASC LIMIT 1", null);

            if (cursor != null && cursor.moveToFirst()) {
                String code = cursor.getString(0);
                String start = cursor.getString(1);
                double dist = (bestRoute != null) ? bestRoute.getTotalDistanceMeters() : 320.0;

                // Beautifully designed dynamic AI prefix inside the soft-green container
                tvLiveTelemetry.setText(String.format(Locale.US,
                        "Next Class %s (%s) · Shaded %.0f m · Tap to Go!",
                        code, start, dist));
            } else {
                tvLiveTelemetry.setText(" Ready · Tap Start to begin live steps");
            }
            if (cursor != null) {
                cursor.close();
            }
        } catch (Exception ignored) {
        }
    }

    /**
     * Maps any selected or custom-typed classroom string to Part D's registered campus node index.
     */
    private int resolveDestinationIndex(String rawLocation) {
        String query = rawLocation.trim().toLowerCase(Locale.US);

        for (int i = 0; i < locationIds.size(); i++) {
            String id = locationIds.get(i).toLowerCase(Locale.US);
            String label = locationLabels.get(i).toLowerCase(Locale.US);
            if (label.equals(query) || id.equals(query) || label.contains(query) || query.contains(label)) {
                return i;
            }
        }

        if (query.contains("micro") || query.contains("mm1") || query.contains("mm2") || query.contains("lab")) {
            return Math.max(0, locationIds.indexOf("FSKTM_MICRO_LAB"));
        }
        if (query.contains("surau")) {
            return Math.max(0, locationIds.indexOf("FSKTM_SURAU"));
        }
        if (query.contains("cube") || query.contains("block a") || query.contains("dk1") || query.contains("dk2")) {
            return Math.max(0, locationIds.indexOf("FSKTM_THE_CUBE"));
        }
        if (query.contains("back door")) {
            return Math.max(0, locationIds.indexOf("FSKTM_BLOCK_B_BACK"));
        }
        if (query.contains("kk8")) {
            return Math.max(0, locationIds.indexOf("KK8"));
        }
        if (query.contains("kk10")) {
            return Math.max(0, locationIds.indexOf("KK10_BUS_STOP"));
        }

        int defaultIdx = locationIds.indexOf("FSKTM_STUDENT_CENTRE");
        return defaultIdx >= 0 ? defaultIdx : 0;
    }

    @Override
    protected void onPause() {
        stopLocationUpdates();
        unregisterStepListeners();
        if (mapView != null) {
            mapView.onPause();
        }
        super.onPause();
    }
    private void buildModuleQuickBar(View rootMain) {
        if (!(rootMain instanceof ViewGroup)) {
            return;
        }
        ViewGroup rootGroup = (ViewGroup) rootMain;

        LinearLayout bottomNavBar = new LinearLayout(this);
        bottomNavBar.setId(View.generateViewId());
        bottomNavBar.setOrientation(LinearLayout.HORIZONTAL);
        bottomNavBar.setGravity(Gravity.CENTER_VERTICAL);
        bottomNavBar.setPadding(dp(8), dp(6), dp(8), dp(6));
        bottomNavBar.setBackgroundColor(Color.parseColor("#E6F2F1"));
        bottomNavBar.setElevation(dp(8));

        Button btnProfile = makeQuickBarButton("Profile");
        btnProfile.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, ProfileActivity.class)));

        Button btnWeather = makeQuickBarButton("Weather & UV");
        btnWeather.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, WeatherDashboardActivity.class)));

        Button btnHazards = makeQuickBarButton("Hazards");
        btnHazards.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, HazardFeedActivity.class)));

        LinearLayout.LayoutParams itemParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        itemParams.setMarginStart(dp(4));
        itemParams.setMarginEnd(dp(4));

        bottomNavBar.addView(btnProfile, itemParams);
        bottomNavBar.addView(btnWeather, itemParams);
        bottomNavBar.addView(btnHazards, itemParams);

        ViewGroup.LayoutParams lp = createAdaptedParams(
                rootGroup,
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                true,
                false,
                0,
                0,
                dp(76),
                0
        );
        rootGroup.addView(bottomNavBar, lp);
    }

    private Button makeQuickBarButton(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextSize(12f);
        button.setTextColor(Color.WHITE);
        button.setBackgroundColor(Color.parseColor("#1F6E68"));
        button.setMinHeight(dp(40));
        button.setMinimumHeight(dp(40));
        return button;
    }


}
