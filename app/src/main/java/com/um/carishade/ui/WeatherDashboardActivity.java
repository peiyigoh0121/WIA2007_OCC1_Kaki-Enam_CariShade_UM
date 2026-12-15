package com.um.carishade.ui;

import android.Manifest;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import com.um.carishade.R;
import com.um.carishade.data.WeatherRepository;
import com.um.carishade.logic.UvRiskCalculator;
import com.um.carishade.logic.WeatherNotificationHelper;
import com.um.carishade.logic.WeatherWorker;
import com.um.carishade.model.WeatherData;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

public class WeatherDashboardActivity
        extends AppCompatActivity {

    private TextView tvTemperature;
    private TextView tvHumidity;
    private TextView tvUvIndex;
    private TextView tvRiskLevel;
    private TextView tvSafetyAdvice;
    private TextView tvLastUpdated;

    private ProgressBar uvRiskMeter;
    private Button btnRefresh;

    private final WeatherRepository repository =
            new WeatherRepository();

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_weather_dashboard);

        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.weatherRoot),
                (view, insets) -> {
                    androidx.core.graphics.Insets bars =
                            insets.getInsets(
                                    WindowInsetsCompat.Type.systemBars());

                    view.setPadding(
                            bars.left,
                            bars.top,
                            bars.right,
                            bars.bottom);

                    return insets;
                });

        tvTemperature = findViewById(R.id.tvTemperature);
        tvHumidity = findViewById(R.id.tvHumidity);
        tvUvIndex = findViewById(R.id.tvUvIndex);
        tvRiskLevel = findViewById(R.id.tvRiskLevel);
        tvSafetyAdvice = findViewById(R.id.tvSafetyAdvice);
        tvLastUpdated = findViewById(R.id.tvLastUpdated);

        uvRiskMeter = findViewById(R.id.uvRiskMeter);
        btnRefresh = findViewById(R.id.btnRefresh);

        btnRefresh.setOnClickListener(v -> loadWeather());

        WeatherNotificationHelper.createNotificationChannel(this);

        requestNotificationPermission();

        scheduleWeatherChecks();

        AppNavHelper.attachGreenTopBar(this, "Weather Dashboard");
        AppNavHelper.attachBottomNav(this, AppNavHelper.TAB_WEATHER);

        loadWeather();

    }

    @Override
    protected void onResume() {
        super.onResume();
        AppNavHelper.attachGreenTopBar(this, "Weather Dashboard");
        AppNavHelper.attachBottomNav(this, AppNavHelper.TAB_WEATHER);
    }

    private void loadWeather() {

        btnRefresh.setEnabled(false);
        tvRiskLevel.setText("Loading...");
        tvLastUpdated.setText("Fetching weather data...");

        new Thread(() -> {

            try {

                WeatherData weather =
                        repository.fetchWeather();

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    displayWeather(weather);
                    btnRefresh.setEnabled(true);

                });

            } catch (Exception e) {

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    tvTemperature.setText("-- °C");
                    tvHumidity.setText("Humidity: -- %");
                    tvUvIndex.setText("--");
                    uvRiskMeter.setProgress(0);

                    tvRiskLevel.setText("Unavailable");

                    tvSafetyAdvice.setText(
                            "Unable to retrieve weather data. "
                                    + "Please check your internet connection.");

                    tvLastUpdated.setText(
                            "Weather update failed");

                    btnRefresh.setEnabled(true);

                });
            }

        }).start();
    }

    private void displayWeather(WeatherData weather) {

        double uvIndex = weather.getUvIndex();

        String riskLevel =
                UvRiskCalculator.getRiskLevel(uvIndex);

        tvTemperature.setText(
                String.format(Locale.US,
                        "%.1f °C",
                        weather.getTemperature()));

        tvHumidity.setText(
                "Humidity: " + weather.getHumidity() + "%");

        tvUvIndex.setText(
                String.format(Locale.US, "%.1f", uvIndex));

        tvRiskLevel.setText(riskLevel + " Risk");

        uvRiskMeter.setProgress(
                (int) (Math.min(uvIndex, 12) * 10));

        int riskColor = getRiskColor(uvIndex);

        tvUvIndex.setTextColor(riskColor);
        tvRiskLevel.setTextColor(riskColor);

        uvRiskMeter.setProgressTintList(
                ColorStateList.valueOf(riskColor));

        tvSafetyAdvice.setText(getSafetyAdvice(uvIndex));

        String updatedTime =
                new SimpleDateFormat(
                        "hh:mm a", Locale.getDefault())
                        .format(new Date());

        tvLastUpdated.setText(
                "Last fetched: " + updatedTime);
    }

    private int getRiskColor(double uvIndex) {

        if (uvIndex < 3) {
            return Color.parseColor("#1F7A3E");
        } else if (uvIndex < 6) {
            return Color.parseColor("#856404");
        } else if (uvIndex < 8) {
            return Color.parseColor("#C46A00");
        } else if (uvIndex < 11) {
            return Color.parseColor("#C74436");
        } else {
            return Color.parseColor("#803DA5");
        }
    }

    private String getSafetyAdvice(double uvIndex) {

        if (uvIndex < 3) {
            return "UV exposure is low. Stay hydrated "
                    + "and take breaks when needed.";

        } else if (uvIndex < 6) {
            return "Apply sunscreen and seek shade "
                    + "when spending time outdoors.";

        } else if (uvIndex < 8) {
            return "Wear sunscreen, carry an umbrella "
                    + "and choose shaded walking routes.";

        } else if (uvIndex < 11) {
            return "Avoid prolonged direct sunlight. "
                    + "Use shaded routes and cooling shelters.";

        } else {
            return "UV exposure is extreme. Avoid direct "
                    + "sunlight and stay indoors when possible.";
        }
    }

    private void requestNotificationPermission() {

        if (Build.VERSION.SDK_INT >= 33) {

            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {

                ActivityCompat.requestPermissions(
                        this,
                        new String[]{
                                Manifest.permission.POST_NOTIFICATIONS
                        },
                        101
                );
            }
        }
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (AppNavHelper.handleUpSelected(this, item.getItemId())) {
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void scheduleWeatherChecks() {

        Constraints constraints =
                new Constraints.Builder()
                        .setRequiredNetworkType(
                                NetworkType.CONNECTED)
                        .build();

        PeriodicWorkRequest weatherRequest =
                new PeriodicWorkRequest.Builder(
                        WeatherWorker.class,
                        15,
                        TimeUnit.MINUTES)

                        .setConstraints(constraints)
                        .build();

        WorkManager.getInstance(this)
                .enqueueUniquePeriodicWork(
                        "uv_weather_monitoring",
                        ExistingPeriodicWorkPolicy.KEEP,
                        weatherRequest
                );

    }

}
