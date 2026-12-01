package com.um.carishade.ui;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.um.carishade.R;
import com.um.carishade.model.ShadeSegment;
import com.um.carishade.model.ShadedRoute;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class NavigationOverlayFragment extends Fragment {

    public interface OnNavigationActionListener {
        void onNextStepClicked(int stepIndex);
        void onStopNavigationClicked();
    }

    private OnNavigationActionListener actionListener;
    private ShadedRoute currentRoute;
    private final List<String> steps = new ArrayList<>();
    private int currentStepIndex = 0;

    private TextView tvRouteSummary;
    private TextView tvShadePercentage;
    private TextView tvStepProgress;
    private TextView tvInstruction;
    private MaterialButton btnStop;
    private MaterialButton btnNextStep;

    public static NavigationOverlayFragment newInstance(ShadedRoute route) {
        NavigationOverlayFragment fragment = new NavigationOverlayFragment();
        fragment.setRoute(route);
        return fragment;
    }

    public void setRoute(ShadedRoute route) {
        this.currentRoute = route;
        this.currentStepIndex = 0;
        rebuildStepsList(route);
        if (isAdded() && getView() != null) {
            bindRouteData();
        }
    }

    public void setOnNavigationActionListener(OnNavigationActionListener listener) {
        this.actionListener = listener;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_navigation_overlay, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvRouteSummary = view.findViewById(R.id.tv_route_summary);
        tvShadePercentage = view.findViewById(R.id.tv_shade_percentage);
        tvStepProgress = view.findViewById(R.id.tv_step_progress);
        tvInstruction = view.findViewById(R.id.tv_instruction);
        btnStop = view.findViewById(R.id.btn_stop);
        btnNextStep = view.findViewById(R.id.btn_next_step);

        if (steps.isEmpty() && currentRoute != null) {
            rebuildStepsList(currentRoute);
        }

        bindRouteData();

        btnNextStep.setOnClickListener(v -> {
            if (steps.isEmpty()) {
                return;
            }
            if (currentStepIndex < steps.size() - 1) {
                currentStepIndex++;
                bindStepData();
                if (actionListener != null) {
                    actionListener.onNextStepClicked(currentStepIndex);
                }
            } else {
                if (actionListener != null) {
                    actionListener.onStopNavigationClicked();
                }
            }
        });

        btnStop.setOnClickListener(v -> {
            if (actionListener != null) {
                actionListener.onStopNavigationClicked();
            }
        });
    }

    private void rebuildStepsList(ShadedRoute route) {
        steps.clear();
        if (route == null) {
            return;
        }
        List<String> instructions = route.getTurnByTurnInstructions();
        if (instructions != null && !instructions.isEmpty()) {
            steps.addAll(instructions);
        } else if (route.getSegments() != null) {
            for (ShadeSegment seg : route.getSegments()) {
                if (seg.getInstructionText() != null && !seg.getInstructionText().trim().isEmpty()) {
                    steps.add(seg.getInstructionText());
                }
            }
        }
        if (steps.isEmpty() && route.getDestination() != null) {
            steps.add("Arrive at " + route.getDestination().getName());
        }
    }

    private void bindRouteData() {
        if (tvRouteSummary == null || tvShadePercentage == null) {
            return;
        }

        if (currentRoute == null || currentRoute.isEmpty()) {
            tvRouteSummary.setText("0 min · 0 m total");
            tvShadePercentage.setText("0% Shaded");
            bindStepData();
            return;
        }

        int minutes = currentRoute.getEstimatedWalkingMinutes();
        int meters = (int) Math.round(currentRoute.getTotalDistanceMeters());
        int shadePct = (int) Math.round(currentRoute.getShadePercentage());

        tvRouteSummary.setText(String.format(Locale.US, "%d min · %d m total", minutes, meters));
        tvShadePercentage.setText(String.format(Locale.US, "%d%% Shaded", shadePct));

        if (shadePct >= 75) {
            tvShadePercentage.setBackgroundColor(Color.parseColor("#E8F5E9"));
            tvShadePercentage.setTextColor(Color.parseColor("#2E7D32"));
        } else if (shadePct >= 40) {
            tvShadePercentage.setBackgroundColor(Color.parseColor("#FFF8E1"));
            tvShadePercentage.setTextColor(Color.parseColor("#F57F17"));
        } else {
            tvShadePercentage.setBackgroundColor(Color.parseColor("#FFF3E0"));
            tvShadePercentage.setTextColor(Color.parseColor("#EF6C00"));
        }

        bindStepData();
    }

    private void bindStepData() {
        if (tvStepProgress == null || tvInstruction == null || btnNextStep == null) {
            return;
        }

        if (steps.isEmpty()) {
            tvStepProgress.setText("No steps available");
            tvInstruction.setText("No shaded route found.");
            btnNextStep.setText("Next Step");
            return;
        }

        tvStepProgress.setText(String.format(Locale.US, "Step %d of %d",
                currentStepIndex + 1, steps.size()));
        tvInstruction.setText(steps.get(currentStepIndex));

        boolean isLastStep = (currentStepIndex >= steps.size() - 1);
        btnNextStep.setText(isLastStep ? "Finish" : "Next Step");
    }
}