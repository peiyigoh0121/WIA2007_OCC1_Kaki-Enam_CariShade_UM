package com.um.carishade.ui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.Drawable;

import androidx.core.content.ContextCompat;
import androidx.core.graphics.drawable.DrawableCompat;

import com.um.carishade.R;
import com.um.carishade.model.CoolShelter;
import com.um.carishade.model.CoolShelter.BusynessLevel;

import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

import java.util.ArrayList;
import java.util.List;

public class CoolShelterOverlayManager {

    public interface OnShelterMarkerClickListener {
        void onShelterClicked(String shelterId);
    }

    private final Context context;
    private final MapView mapView;
    private final List<Marker> shelterMarkers = new ArrayList<>();
    private OnShelterMarkerClickListener clickListener;

    public CoolShelterOverlayManager(Context context, MapView mapView) {
        this.context = context;
        this.mapView = mapView;
    }

    public void setOnShelterMarkerClickListener(OnShelterMarkerClickListener listener) {
        this.clickListener = listener;
    }

    public void renderShelters(List<CoolShelter> shelters) {
        if (mapView == null || shelters == null) return;

        // Clear any old shelter markers before re-rendering
        for (Marker existing : shelterMarkers) {
            mapView.getOverlays().remove(existing);
        }
        shelterMarkers.clear();

        for (CoolShelter shelter : shelters) {
            Marker marker = new Marker(mapView);
            marker.setPosition(new GeoPoint(shelter.getLatitude(), shelter.getLongitude()));
            marker.setTitle(shelter.getName());
            marker.setSubDescription(shelter.getCategory() + " • " + shelter.getFormattedCapacity());
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            marker.setRelatedObject(shelter.getShelterId());

            Drawable pinIcon = createTintedPinIcon(shelter.getBusynessLevel());
            if (pinIcon != null) {
                marker.setIcon(pinIcon);
            }

            marker.setOnMarkerClickListener((clickedMarker, map) -> {
                Object tag = clickedMarker.getRelatedObject();
                if (tag instanceof String && clickListener != null) {
                    clickListener.onShelterClicked((String) tag);
                }
                return true; // Suppress default bubble so our Task 3 bottom sheet handles it cleanly
            });

            mapView.getOverlays().add(marker);
            shelterMarkers.add(marker);
        }

        mapView.invalidate();
    }

    private Drawable createTintedPinIcon(BusynessLevel level) {
        Drawable base = ContextCompat.getDrawable(context, R.drawable.ic_cool_shelter_pin);
        if (base == null) return null;

        Drawable wrapped = DrawableCompat.wrap(base.mutate());
        int tintColor;
        switch (level) {
            case CROWDED:
                tintColor = Color.parseColor("#DC2626"); // Red when near full
                break;
            case MODERATE:
                tintColor = Color.parseColor("#D97706"); // Amber when moderately busy
                break;
            case LOW:
            default:
                tintColor = Color.parseColor("#0D9488"); // Cool teal when plenty of AC seats
                break;
        }
        DrawableCompat.setTint(wrapped, tintColor);
        return wrapped;
    }
}