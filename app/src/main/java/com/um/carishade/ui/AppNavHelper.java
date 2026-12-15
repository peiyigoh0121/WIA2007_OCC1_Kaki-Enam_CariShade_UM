package com.um.carishade.ui;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NavUtils;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.um.carishade.MainActivity;

public final class AppNavHelper {

    public static final String TAB_MAP = "MAP";
    public static final String TAB_WEATHER = "WEATHER";
    public static final String TAB_HAZARDS = "HAZARDS";
    public static final String TAB_PROFILE = "PROFILE";

    private AppNavHelper() {}

    public static void attachBottomNav(Activity activity, String activeTab) {
        ViewGroup contentRoot = activity.findViewById(android.R.id.content);
        if (contentRoot == null || contentRoot.getChildCount() == 0) {
            return;
        }

        int barHeight = dp(activity, 56);
        View existingBar = contentRoot.findViewWithTag("carishade_bottom_nav");
        if (existingBar != null) {
            contentRoot.removeView(existingBar);
        }

        View screenContent = contentRoot.getChildAt(0);
        screenContent.setPadding(
                screenContent.getPaddingLeft(),
                screenContent.getPaddingTop(),
                screenContent.getPaddingRight(),
                Math.max(screenContent.getPaddingBottom(), barHeight + dp(activity, 12))
        );

        LinearLayout bar = new LinearLayout(activity);
        bar.setTag("carishade_bottom_nav");
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER);
        bar.setPadding(dp(activity, 8), dp(activity, 6), dp(activity, 8), dp(activity, 6));
        bar.setBackgroundColor(Color.parseColor("#EEF4F1"));
        bar.setElevation(dp(activity, 16));

        // Rearranged Sequence: Map -> Weather & UV -> Hazards -> Profile
        addTabButton(activity, bar, "Map", TAB_MAP, activeTab, MainActivity.class);
        addTabButton(activity, bar, "Weather & UV", TAB_WEATHER, activeTab, WeatherDashboardActivity.class);
        addTabButton(activity, bar, "Hazards", TAB_HAZARDS, activeTab, HazardFeedActivity.class);
        addTabButton(activity, bar, "Profile", TAB_PROFILE, activeTab, ProfileActivity.class);

        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                barHeight,
                Gravity.BOTTOM
        );
        params.bottomMargin = dp(activity, 8);
        contentRoot.addView(bar, params);
        bar.bringToFront();
    }

    private static void addTabButton(
            Activity activity,
            LinearLayout bar,
            String label,
            String tabKey,
            String activeTab,
            Class<? extends Activity> targetActivity
    ) {
        boolean isActive = tabKey.equals(activeTab);

        Button btn = new Button(activity);
        btn.setText(label);
        btn.setAllCaps(false);
        btn.setTextSize(11f);
        btn.setMaxLines(1);
        btn.setPadding(dp(activity, 4), 0, dp(activity, 4), 0);

        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(activity, 12));
        bg.setColor(Color.parseColor(isActive ? "#1F6E3A" : "#DCEAE3"));
        btn.setBackground(bg);
        btn.setTextColor(isActive ? Color.WHITE : Color.parseColor("#183A27"));

        btn.setOnClickListener(v -> {
            if (isActive) {
                return;
            }
            Intent intent = new Intent(activity, targetActivity);
            intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
            activity.startActivity(intent);
        });

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        lp.setMarginStart(dp(activity, 3));
        lp.setMarginEnd(dp(activity, 3));
        bar.addView(btn, lp);
    }

    public static void attachGreenTopBar(Activity activity, String titleText) {
        attachGreenTopBar(activity, titleText, true);
    }

    public static void attachGreenTopBar(Activity activity, String titleText, boolean showUpButton) {
        if (activity instanceof AppCompatActivity) {
            AppCompatActivity appCompat = (AppCompatActivity) activity;
            if (appCompat.getSupportActionBar() != null) {
                appCompat.getSupportActionBar().hide();
            }
        }

        ViewGroup contentRoot = activity.findViewById(android.R.id.content);
        if (contentRoot == null || contentRoot.getChildCount() == 0) {
            return;
        }

        View existingHeader = contentRoot.findViewWithTag("carishade_green_header");
        if (existingHeader != null) {
            contentRoot.removeView(existingHeader);
        }

        int topOffset = dp(activity, 44);
        int headerHeight = dp(activity, 58);
        View screenContent = contentRoot.getChildAt(0);
        screenContent.setPadding(
                screenContent.getPaddingLeft(),
                Math.max(screenContent.getPaddingTop(), topOffset + headerHeight + dp(activity, 8)),
                screenContent.getPaddingRight(),
                screenContent.getPaddingBottom()
        );

        LinearLayout header = new LinearLayout(activity);
        header.setTag("carishade_green_header");
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackgroundColor(Color.parseColor("#1F6E3A"));
        header.setPadding(dp(activity, 14), dp(activity, 6), dp(activity, 16), dp(activity, 6));
        header.setElevation(dp(activity, 16));

        if (showUpButton) {
            ImageButton backBtn = new ImageButton(activity);
            backBtn.setContentDescription("Navigate up");
            backBtn.setImageResource(android.R.drawable.ic_menu_revert);
            backBtn.setColorFilter(Color.WHITE);
            backBtn.setBackgroundColor(Color.TRANSPARENT);
            backBtn.setOnClickListener(v -> NavUtils.navigateUpFromSameTask(activity));

            LinearLayout.LayoutParams backLp = new LinearLayout.LayoutParams(dp(activity, 48), dp(activity, 48));
            backLp.setMarginEnd(dp(activity, 8));
            header.addView(backBtn, backLp);
        }

        TextView titleView = new TextView(activity);
        titleView.setText(titleText);
        titleView.setTextColor(Color.WHITE);
        titleView.setTextSize(20f);
        titleView.setTypeface(null, Typeface.BOLD);

        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        header.addView(titleView, titleLp);

        FrameLayout.LayoutParams headerParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                headerHeight,
                Gravity.TOP
        );
        headerParams.topMargin = topOffset;
        contentRoot.addView(header, headerParams);
        header.bringToFront();

        ViewCompat.setOnApplyWindowInsetsListener(header, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            int safeTop = Math.max(topOffset, systemBars.top + dp(activity, 8));
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) v.getLayoutParams();
            lp.topMargin = safeTop;
            v.setLayoutParams(lp);
            screenContent.setPadding(
                    screenContent.getPaddingLeft(),
                    safeTop + headerHeight + dp(activity, 8),
                    screenContent.getPaddingRight(),
                    screenContent.getPaddingBottom()
            );
            return insets;
        });
    }

    public static void enableUpButton(Activity activity) {
        if (activity instanceof AppCompatActivity) {
            AppCompatActivity appCompat = (AppCompatActivity) activity;
            if (appCompat.getSupportActionBar() != null) {
                appCompat.getSupportActionBar().setDisplayHomeAsUpEnabled(true);
                appCompat.getSupportActionBar().setDisplayShowHomeEnabled(true);
            }
        }
    }

    public static boolean handleUpSelected(Activity activity, int itemId) {
        if (itemId == android.R.id.home) {
            NavUtils.navigateUpFromSameTask(activity);
            return true;
        }
        return false;
    }

    public static int dp(Activity activity, int value) {
        float density = activity.getResources().getDisplayMetrics().density;
        return Math.round(value * density);
    }
}
