package com.um.carishade.ui;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.button.MaterialButton;
import com.um.carishade.R;
import com.um.carishade.data.CoolShelterDatabaseHelper;
import com.um.carishade.model.CoolShelter;

public class ShelterDetailsBottomSheet extends BottomSheetDialogFragment {

    private static final String ARG_SHELTER_ID = "arg_shelter_id";

    public static ShelterDetailsBottomSheet newInstance(String shelterId) {
        ShelterDetailsBottomSheet fragment = new ShelterDetailsBottomSheet();
        Bundle args = new Bundle();
        args.putString(ARG_SHELTER_ID, shelterId);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.bottom_sheet_shelter_details, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        String shelterId = getArguments() != null ? getArguments().getString(ARG_SHELTER_ID) : null;
        if (shelterId == null) {
            dismiss();
            return;
        }

        // Fetch latest details directly from SQLite
        CoolShelterDatabaseHelper dbHelper = new CoolShelterDatabaseHelper(requireContext());
        CoolShelter shelter = dbHelper.getShelterById(shelterId);

        if (shelter == null) {
            dismiss();
            return;
        }

        TextView tvZoneCategory = view.findViewById(R.id.tv_shelter_zone_category);
        TextView tvName = view.findViewById(R.id.tv_shelter_name);
        TextView tvCapacity = view.findViewById(R.id.tv_shelter_capacity);
        TextView tvHours = view.findViewById(R.id.tv_shelter_hours);
        TextView tvAmenities = view.findViewById(R.id.tv_shelter_amenities);
        MaterialButton btnClose = view.findViewById(R.id.btn_close_sheet);

        tvZoneCategory.setText(shelter.getBuildingZone() + " • " + shelter.getCategory());
        tvName.setText(shelter.getName());
        tvCapacity.setText("Current Capacity: " + shelter.getFormattedCapacity());
        tvHours.setText(shelter.getOperatingHours());
        tvAmenities.setText(shelter.getAmenities());

        // Color-code capacity text by busyness level
        switch (shelter.getBusynessLevel()) {
            case CROWDED:
                tvCapacity.setTextColor(Color.parseColor("#DC2626"));
                break;
            case MODERATE:
                tvCapacity.setTextColor(Color.parseColor("#D97706"));
                break;
            case LOW:
            default:
                tvCapacity.setTextColor(Color.parseColor("#0D9488"));
                break;
        }

        btnClose.setOnClickListener(v -> dismiss());
    }
}