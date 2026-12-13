
package com.um.carishade.logic;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.um.carishade.ui.WeatherDashboardActivity;

import java.util.Locale;

public class WeatherNotificationHelper {

    private static final String CHANNEL_ID =
            "uv_safety_channel";

    private static final int NOTIFICATION_ID = 1001;

    public static void createNotificationChannel(
            Context context) {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            NotificationChannel channel =
                    new NotificationChannel(
                            CHANNEL_ID,
                            "UV Safety Alerts",
                            NotificationManager.IMPORTANCE_HIGH
                    );

            channel.setDescription(
                    "Weather and UV protection reminders");

            NotificationManager manager =
                    context.getSystemService(
                            NotificationManager.class);

            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    public static boolean sendUvNotification(
            Context context, double uvIndex) {

        if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {

            return false;
        }

        createNotificationChannel(context);

        if (!NotificationManagerCompat.from(context)
                .areNotificationsEnabled()) {
            return false;
        }

        String riskLevel =
                UvRiskCalculator.getRiskLevel(uvIndex);

        String message = String.format(
                Locale.US,
                "UM UV index is %.1f (%s). "
                        + "Apply sunscreen, carry an umbrella "
                        + "and seek shaded routes.",
                uvIndex,
                riskLevel
        );

        Intent intent = new Intent(
                context,
                WeatherDashboardActivity.class);

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TOP);

        PendingIntent pendingIntent =
                PendingIntent.getActivity(
                        context,
                        0,
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT |
                                PendingIntent.FLAG_IMMUTABLE
                );

        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(
                        context, CHANNEL_ID)

                        .setSmallIcon(
                                android.R.drawable.ic_dialog_info)

                        .setContentTitle(
                                "CariShade UM - UV Safety Alert")

                        .setContentText(message)

                        .setStyle(
                                new NotificationCompat.BigTextStyle()
                                        .bigText(message))

                        .setPriority(
                                NotificationCompat.PRIORITY_HIGH)

                        .setContentIntent(pendingIntent)
                        .setAutoCancel(true);

        NotificationManagerCompat.from(context)
                .notify(NOTIFICATION_ID, builder.build());

        return true;
    }
}
