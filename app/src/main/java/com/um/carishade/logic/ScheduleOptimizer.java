package com.um.carishade.logic;

import android.content.Context;

import com.um.carishade.data.CampusPathRepository;
import com.um.carishade.model.CampusNode;
import com.um.carishade.model.CourseClass;
import com.um.carishade.model.ShadeSegment;
import com.um.carishade.model.ShadedRoute;

import java.util.List;
import java.util.Locale;

/**
 * ScheduleOptimizer handles the core intelligence of Part F (Task 2).
 * It cross-references the student's timetable with Part B weather telemetry
 * and binds directly with Part D navigation components to compute shaded path metrics.
 */
public class ScheduleOptimizer {

    /**
     * Backward-compatible overload without Context.
     * Uses default fallback values if the campus path graph is inaccessible.
     */
    public static String getRecommendation(CourseClass nextClass, double currentUvIndex, double currentTemp) {
        return getRecommendation(null, nextClass, currentUvIndex, currentTemp);
    }

    /**
     * Calculates the optimal shaded route metrics and departure schedules in English.
     * Binds seamlessly with Part D's Shaded Pathfinder and Part B's weather readings.
     *
     * @param context        Application Context to access SQLite and assets.
     * @param nextClass      The upcoming course class object retrieved from database.
     * @param currentUvIndex Real-time solar UV exposure index from Part B.
     * @param currentTemp    Real-time air temperature from Part B.
     * @return Formatted AI advice outlining specific route segment counts, exact steps, and departure schedules.
     */
    public static String getRecommendation(Context context, CourseClass nextClass, double currentUvIndex, double currentTemp) {
        if (nextClass == null) {
            return " You have no remaining classes scheduled for today. Keep cool indoors and stay hydrated!";
        }

        // Default fallback metrics (e.g., standard KK10 to FSKTM Block B walk)
        double routeMeters = 290.0;
        int segmentCount = 3;
        String firstWaypointName = "Covered Walkway";

        // 🔗 Deep Binding with Part D Graph & Pathfinding Engine
        if (context != null) {
            try {
                CampusPathRepository repo = new CampusPathRepository(context);
                List<ShadeSegment> allSegments = repo.getSegments();
                ShadedPathfinder pathfinder = new ShadedPathfinder(new RouteScoreCalculator());

                // Assume student commutes from hostel (KK10)
                CampusNode originNode = repo.findNodeById("KK10_BUS_STOP");
                String targetNodeId = mapLocationToGraphNodeId(nextClass.getLocation());
                CampusNode destNode = repo.findNodeById(targetNodeId);

                // FIXED: Changed getId() to getNodeId() to resolve compiling error 🟢
                if (originNode != null && destNode != null && !originNode.getNodeId().equals(destNode.getNodeId())) {
                    ShadedRoute shadedRoute = pathfinder.findOptimalShadedRoute(originNode, destNode, allSegments, true);
                    if (shadedRoute != null && !shadedRoute.isEmpty()) {
                        routeMeters = shadedRoute.getTotalDistanceMeters();
                        segmentCount = shadedRoute.getSegments().size();
                        ShadeSegment firstSeg = shadedRoute.getSegments().get(0);
                        if (firstSeg.getEndNode() != null && firstSeg.getEndNode().getName() != null) {
                            firstWaypointName = firstSeg.getEndNode().getName();
                        }
                    }
                }
            } catch (Exception ignored) {
                // Safely falls back if database fields differ during partial merges
            }
        }

        // 🚶 Compute realistic walking steps and schedules (1 step ≈ 0.75m)
        int estimatedSteps = (int) Math.round(routeMeters / 0.75);
        int baseWalkMinutes = Math.max(2, (int) Math.ceil(routeMeters / 70.0)); // standard speed: 70 meters/minute
        int safetyBufferMinutes = (currentUvIndex >= 6.0 || currentTemp >= 32.0) ? 10 : 5;
        int totalLeadMinutes = baseWalkMinutes + safetyBufferMinutes;

        // Calculate the exact HH:mm departure time
        String suggestedDeparture = calculateDepartureTime(nextClass.getStartTime(), totalLeadMinutes);

        StringBuilder advice = new StringBuilder();
        advice.append(" Next Class: ").append(nextClass.getSubjectCode())
                .append(" (").append(nextClass.getSubjectName()).append(")\n")
                .append(" Class Time: ").append(nextClass.getStartTime())
                .append("  |  📍 ").append(nextClass.getLocation()).append("\n")
                .append("Shaded Route: ").append(String.format(Locale.US, "%.0f m (~%d steps, %d shaded legs via %s)\n",
                        routeMeters, estimatedSteps, segmentCount, firstWaypointName))
                .append("⏰ Recommended Departure: ").append(suggestedDeparture)
                .append(" (").append(totalLeadMinutes).append(" mins early)\n\n");

        // 🤖 Weather-driven AI Advice Branching (Part B Telemetry Link)
        if (currentUvIndex >= 6.0) {
            advice.append(" [EXTREME UV ALERT: ").append(String.format(Locale.US, "%.1f", currentUvIndex)).append(" | ").append(currentTemp).append("°C]\n")
                    .append(" AI Optimizer: Leave by ").append(suggestedDeparture)
                    .append(" and tap 'GO' on your class card to launch the 'Most Shaded' path via FSKTM AC corridors!");
        } else if (currentTemp > 32.0) {
            advice.append("[HIGH HEAT: ").append(currentTemp).append("°C | UV: ").append(String.format(Locale.US, "%.1f", currentUvIndex)).append("]\n")
                    .append("💡 AI Optimizer: Depart around ").append(suggestedDeparture)
                    .append(" at a relaxed pace along covered walkways and keep a water bottle handy.");
        } else {
            advice.append("[COMFORTABLE WEATHER: ").append(currentTemp).append("°C | UV: ").append(String.format(Locale.US, "%.1f", currentUvIndex)).append("]\n")
                    .append("💡 AI Optimizer: Depart at ").append(suggestedDeparture).append(" for a pleasant walk to class.");
        }

        return advice.toString();
    }

    public static String mapLocationToGraphNodeId(String rawLocation) {
        if (rawLocation == null) return "FSKTM_STUDENT_CENTRE";
        String q = rawLocation.trim().toLowerCase(Locale.US);

        // 1. Block A classrooms mapped to Block A Micro Lab or adjacent nodes
        if (q.contains("ccna") || q.contains("bk1")
                || q.contains("micro lab 1") || q.contains("mm1")
                || q.contains("micro lab 2") || q.contains("mm2")) {
            return "FSKTM_MICRO_LAB";
        }

        // 2. Block B classrooms mapped to Block B Discussion node
        if (q.contains("micro lab 3") || q.contains("mm3")
                || q.contains("micro lab 4") || q.contains("mm4")) {
            return "FSKTM_BLOCK_B_DISCUSSION";
        }

        // 3. Lecture Halls DK1 and DK2 mapped to FSKTM The CUBE (closest adjacent node)
        if (q.contains("dk1") || q.contains("dk2")) {
            return "FSKTM_THE_CUBE";
        }

        // 4. Hostels/Transit fallbacks
        if (q.contains("kk8")) {
            return "KK8";
        }
        if (q.contains("kk10")) {
            return "KK10_BUS_STOP";
        }

        return "FSKTM_STUDENT_CENTRE";
    }


    /**
     * Helper logic to subtract leadMinutes from an "HH:mm" start time string.
     */
    private static String calculateDepartureTime(String startTimeStr, int leadMinutes) {
        if (startTimeStr == null || !startTimeStr.contains(":")) {
            return "10 mins before class";
        }
        try {
            String[] parts = startTimeStr.trim().split(":");
            int hour = Integer.parseInt(parts[0]);
            int minute = Integer.parseInt(parts[1]);
            int totalMinutes = hour * 60 + minute - leadMinutes;

            if (totalMinutes < 0) {
                totalMinutes += 24 * 60; // Rollback over midnight
            }
            int depHour = (totalMinutes / 60) % 24;
            int depMin = totalMinutes % 60;
            return String.format(Locale.US, "%02d:%02d", depHour, depMin);
        } catch (Exception e) {
            return "10 mins before class";
        }
    }
}
