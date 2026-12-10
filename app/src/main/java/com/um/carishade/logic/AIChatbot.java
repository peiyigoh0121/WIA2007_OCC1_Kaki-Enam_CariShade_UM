package com.um.carishade.logic;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.um.carishade.data.DatabaseHelper;
import com.um.carishade.model.CourseClass;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AIChatbot {

    private static final String[] DAYS = {"Monday", "Tuesday", "Wednesday", "Thursday", "Friday"};

    public static String getBotResponse(String userMessage) {
        return getBotResponse(null, userMessage);
    }

    /**
     * Reads live weather telemetry (Temperature & UV) from SQLite weather_status table.
     */
    public static double[] getLiveHeatTelemetry(Context context) {
        double temp = 33.5;
        double uv = 7.5;
        if (context != null) {
            try {
                DatabaseHelper dbHelper = new DatabaseHelper(context);
                SQLiteDatabase db = dbHelper.getReadableDatabase();
                Cursor cursor = db.rawQuery("SELECT " + DatabaseHelper.COLUMN_TEMPERATURE + ", "
                        + DatabaseHelper.COLUMN_UV_INDEX + " FROM " + DatabaseHelper.TABLE_WEATHER
                        + " ORDER BY " + DatabaseHelper.COLUMN_WEATHER_ID + " DESC LIMIT 1", null);
                if (cursor != null && cursor.moveToFirst()) {
                    temp = cursor.getDouble(0);
                    uv = cursor.getDouble(1);
                }
                if (cursor != null) cursor.close();
            } catch (Exception ignored) {
            }
        }
        return new double[]{temp, uv};
    }

    /**
     * Generates a proactive AI alert message whenever the campus temperature/UV changes.
     */
    public static String buildProactiveHeatAlert(Context context, double temp, double uv, String conditionLabel) {
        List<CourseClass> classes = null;
        if (context != null) {
            try {
                classes = new DatabaseHelper(context).getAllClasses();
            } catch (Exception ignored) {
            }
        }

        String classHint = "";
        if (classes != null && !classes.isEmpty()) {
            CourseClass next = classes.get(0);
            int leadMins = (uv >= 8.0 || temp >= 35.0) ? 15 : (uv >= 6.0 ? 10 : 5);
            classHint = "\n\n [Auto-Adjusted Schedule for " + next.getSubjectCode() + " @ " + next.getStartTime() + "]\n"
                    + "• Destination: " + next.getLocation() + "\n"
                    + "• Recommended Action: Depart " + leadMins + " mins early and use the FSKTM AC corridor linkway.";
        }

        if (uv >= 9.0 || temp >= 35.5) {
            return " [EXTREME HEATWAVE ALERT · " + String.format(Locale.US, "%.1f°C | UV %.1f", temp, uv) + "]\n"
                    + "Condition: " + conditionLabel + "\n"
                    + "• Heat Index feels like 39°C! Direct sun exposure can trigger heat exhaustion within 15 minutes.\n"
                    + "• Drink 300ml of water immediately and strictly use indoor AC shelters (FSKTM Block B Student Centre / The CUBE)."
                    + classHint;
        } else if (uv >= 6.0 || temp >= 32.0) {
            return " [HIGH HEAT & UV ADVISORY · " + String.format(Locale.US, "%.1f°C | UV %.1f", temp, uv) + "]\n"
                    + "Condition: " + conditionLabel + "\n"
                    + "• High UV radiation detected on campus. Use covered walkways and bring an umbrella.\n"
                    + "• Hydrate with 250ml of water every 20 minutes."
                    + classHint;
        } else {
            return " [PLEASANT CAMPUS WEATHER · " + String.format(Locale.US, "%.1f°C | UV %.1f", temp, uv) + "]\n"
                    + "Condition: " + conditionLabel + "\n"
                    + "• Outdoor walking conditions are comfortable and safe! Standard shaded paths are recommended."
                    + classHint;
        }
    }

    /**
     * Context-aware AI response engine that dynamically adapts to live SQLite timetable and heat telemetry.
     */
    public static String getBotResponse(Context context, String userMessage) {
        if (userMessage == null || userMessage.trim().isEmpty()) {
            return " Please type or select a question so I can assist you!";
        }

        String raw = userMessage.trim();
        String msg = raw.toLowerCase(Locale.US);

        double[] weather = getLiveHeatTelemetry(context);
        double currentTemp = weather[0];
        double currentUv = weather[1];
        String riskLevel = (currentUv >= 9.0 || currentTemp >= 35.5) ? "EXTREME RISK"
                : (currentUv >= 6.0 || currentTemp >= 32.0) ? "HIGH RISK" : "MODERATE / SAFE";

        List<CourseClass> savedClasses = null;
        if (context != null) {
            try {
                DatabaseHelper db = new DatabaseHelper(context);
                savedClasses = db.getAllClasses();
            } catch (Exception ignored) {
            }
        }

        // 1. Timetable / Class / Schedule queries
        if (msg.contains("class") || msg.contains("timetable") || msg.contains("schedule")
                || msg.contains("course") || msg.contains("next") || msg.contains("monday")
                || msg.contains("tuesday") || msg.contains("wednesday") || msg.contains("thursday")
                || msg.contains("friday")) {

            if (savedClasses == null || savedClasses.isEmpty()) {
                return "📅 [Your Timetable Analysis]\n"
                        + "You haven't saved any classes in your SQLite timetable yet!\n\n"
                        + "💡 Tip: Tap the blue Calendar button on the main map to add your weekly courses (e.g., WIA2007).";
            }

            StringBuilder sb = new StringBuilder();
            sb.append(String.format(Locale.US, "📅 [AI Schedule & Heat Analysis · %.1f°C | UV %.1f]\n", currentTemp, currentUv));
            sb.append("You have ").append(savedClasses.size()).append(" course(s) stored in SQLite:\n\n");

            for (CourseClass c : savedClasses) {
                String dayName = (c.getDayOfWeek() >= 1 && c.getDayOfWeek() <= 5)
                        ? DAYS[c.getDayOfWeek() - 1] : "Day " + c.getDayOfWeek();
                sb.append("• ").append(dayName).append(" (").append(c.getStartTime()).append(" - ").append(c.getEndTime()).append(")\n")
                        .append("  ").append(c.getSubjectCode()).append(" - ").append(c.getSubjectName())
                        .append(" @ ").append(c.getLocation()).append("\n");
            }

            CourseClass first = savedClasses.get(0);
            sb.append("\n").append(ScheduleOptimizer.getRecommendation(context, first, currentUv, currentTemp));
            return sb.toString();
        }

        // 2. Weather / UV / Temperature / Heat queries
        if (msg.contains("weather") || msg.contains("uv") || msg.contains("temp")
                || msg.contains("hot") || msg.contains("heat") || msg.contains("sunny") || msg.contains("forecast")) {
            int waterMl = (currentTemp >= 35.0) ? 350 : (currentTemp >= 32.0 ? 250 : 150);
            return String.format(Locale.US,
                    "🌡️ [Live UM Campus Heat & UV Telemetry]\n"
                            + "• Current Temperature: %.1f°C (Feels like %.1f°C)\n"
                            + "• Solar UV Index: %.1f (%s)\n"
                            + "• Hydration Target: %dml of water every 20 mins\n\n"
                            + "💡 Dynamic AI Advice: %s\n"
                            + "(Tap '🌡️ Test Heat' at the top bar to simulate different campus weather scenarios!)",
                    currentTemp, (currentTemp + 2.5), currentUv, riskLevel, waterMl,
                    (currentUv >= 8.0 ? "Extreme UV! Stay inside FSKTM AC lounges until 15 mins before class."
                            : currentUv >= 6.0 ? "High UV! Use the covered walkway from KK10 and enter via Block B Back Door."
                            : "Weather is mild! Enjoy a comfortable walk along shaded campus paths."));
        }

        // 3. Route / Shade / Navigation queries
        if (msg.contains("route") || msg.contains("shade") || msg.contains("shaded")
                || msg.contains("walk") || msg.contains("path") || msg.contains("navigate")
                || msg.contains("fsktm") || msg.contains("kk8") || msg.contains("kk10")) {
            return String.format(Locale.US,
                    "[Optimal Shaded Routing · Current Temp: %.1f°C]\n"
                            + "• KK10 / KK8 → FSKTM: Follow the covered walkway band, then enter FSKTM Block B Back Door [AC].\n"
                            + "• Block B ↔ Block A: Use the Level 1 covered linkway or The CUBE Lounge to block 85%% of UV rays.\n"
                            + "• Heat Reduction: Taking shaded corridors reduces body surface heat stress by ~4.2°C!",
                    currentTemp);
        }

        // 4. Sunburn / Heatstroke / Medical symptoms
        if (msg.contains("sunburn") || msg.contains("heat stroke") || msg.contains("heatstroke")
                || msg.contains("burn") || msg.contains("dizzy") || msg.contains("headache") || msg.contains("sweat")) {
            return "[First-Aid: Sunburn & Heat Exhaustion]\n"
                    + "1. Move immediately into an air-conditioned shelter (FSKTM Block B Student Centre, Micro Labs, or The CUBE).\n"
                    + "2. Cool skin with a damp cloth or cold water—avoid heavy ointments on fresh sunburns.\n"
                    + "3. Sip electrolyte drinks or cold water slowly every 15 minutes.\n"
                    + "4. If dizziness persists over 20 mins, call UM Security (+603-7967 7070).";
        }

        // 5. Hydration / Water Dispensers / Coolers
        if (msg.contains("water") || msg.contains("drink") || msg.contains("hydrate")
                || msg.contains("hydration") || msg.contains("cooler") || msg.contains("dispenser") || msg.contains("thirsty")) {
            return String.format(Locale.US,
                    "[Campus Water Dispensers · Live Temp %.1f°C]\n"
                            + "• FSKTM Block A & B Link Lobby (Ground Floor) – Hot & Cold filtered water.\n"
                            + "• FSKTM Student Centre (Block B) – Next to the vending machines.\n"
                            + "• UM Central Library (Levels 1 & 2) – Near restroom corridors.\n\n"
                            + "💡 At %.1f°C, your body loses moisture rapidly. Drink at least 250ml before walking to class!",
                    currentTemp, currentTemp);
        }

        // 6. Emergency / SOS / Contacts
        if (msg.contains("emergency") || msg.contains("faint") || msg.contains("collapse")
                || msg.contains("call") || msg.contains("help") || msg.contains("sos") || msg.contains("clinic")) {
            return "🚨 [UM Emergency & Medical Protocol]\n"
                    + "• UM Security & 24/7 Emergency Hotline: +603-7967 7070\n"
                    + "• Student Health Clinic (Klinik Kesihatan Pelajar): +603-7967 6445\n"
                    + "• National Emergency Line: 999\n\n"
                    + "⚡ Immediate Action: Move the person to an AC room, loosen tight clothing, fan them continuously, and call the hotline.";
        }

        // 7. Greetings / Who are you
        if (msg.contains("hi") || msg.contains("hello") || msg.contains("hey")
                || msg.contains("who are you") || msg.contains("what can you do")) {
            int count = (savedClasses != null) ? savedClasses.size() : 0;
            return String.format(Locale.US,
                    "Hello! I am your CariShade UM AI Companion.\n"
                            + "Live Campus Status: %.1f°C · UV %.1f (%s)\n"
                            + "Connected Timetable: %d course(s) in SQLite.\n\n"
                            + "You can tap '🌡️ Test Heat' above to simulate temperature changes, tap any quick chip below, or ask me anything!",
                    currentTemp, currentUv, riskLevel, count);
        }

        // 8. Intelligent Universal Conversational Response (Adapts to current heat!)
        String currentTime = new SimpleDateFormat("HH:mm", Locale.US).format(new Date());
        String scheduleContext = "";
        if (savedClasses != null && !savedClasses.isEmpty()) {
            CourseClass next = savedClasses.get(0);
            scheduleContext = "\n\n Timetable Reminder: Your registered class "
                    + next.getSubjectCode() + " (" + next.getSubjectName() + ") is at "
                    + next.getStartTime() + " in " + next.getLocation() + ".";
        }

        return String.format(Locale.US,
                "🤖 [CariShade AI Insight • %s | %.1f°C · UV %.1f]\n"
                        + "Regarding \"%s\":\n\n"
                        + "1. Current campus heat risk is %s (%.1f°C). If you are heading out for \"%s\", prioritize covered walkways and FSKTM AC lounges.\n"
                        + "2. Use the map's '🌿 Most Shaded' mode to cut direct UV exposure by up to 40%%.%s",
                currentTime, currentTemp, currentUv, raw, riskLevel, currentTemp, raw, scheduleContext);
    }
}
