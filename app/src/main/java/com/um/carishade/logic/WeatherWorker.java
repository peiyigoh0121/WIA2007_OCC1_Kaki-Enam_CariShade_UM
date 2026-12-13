
package com.um.carishade.logic;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.um.carishade.data.WeatherRepository;
import com.um.carishade.model.WeatherData;

import java.util.concurrent.TimeUnit;

public class WeatherWorker extends Worker {

    private static final double UV_THRESHOLD = 3.0;

    private static final long ALERT_COOLDOWN =
            TimeUnit.HOURS.toMillis(2);

    public WeatherWorker(
            @NonNull Context context,
            @NonNull WorkerParameters workerParams) {

        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {

        try {

            WeatherRepository repository =
                    new WeatherRepository();

            WeatherData weather =
                    repository.fetchWeather();

            double uvIndex = weather.getUvIndex();

            Log.d("WeatherWorker",
                    "Current UV index: " + uvIndex);

            Context context = getApplicationContext();

            SharedPreferences preferences =
                    context.getSharedPreferences(
                            "weather_preferences",
                            Context.MODE_PRIVATE);

            long lastAlert = preferences.getLong(
                    "last_uv_alert", 0);

            long currentTime =
                    System.currentTimeMillis();

            boolean cooldownFinished =
                    currentTime - lastAlert
                            >= ALERT_COOLDOWN;

            if (uvIndex >= UV_THRESHOLD
                    && cooldownFinished) {

                boolean sent =
                        WeatherNotificationHelper
                                .sendUvNotification(
                                        context, uvIndex);

                if (sent) {
                    preferences.edit()
                            .putLong("last_uv_alert",
                                    currentTime)
                            .apply();
                }
            }

            return Result.success();

        } catch (Exception e) {

            Log.e("WeatherWorker",
                    "Weather update failed", e);

            return Result.retry();
        }
    }
}
