package com.um.carishade.ui;

import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.um.carishade.R;
import com.um.carishade.data.DatabaseHelper;
import com.um.carishade.data.RoutePhotoDatabaseHelper;
import com.um.carishade.logic.AIChatbot;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AIChatActivity extends AppCompatActivity {

    private LinearLayout layoutChatHistory, layoutHeatBanner;
    private EditText editTextMessage;
    private Button buttonSend, btnBackChat, btnClearChat, btnSimulateHeat;
    private TextView tvTypingIndicator, tvLiveHeatTitle, tvLiveHeatSubtitle;
    private ScrollView scrollView;
    private DatabaseHelper dbHelper;

    private TextToSpeech ttsEngine;
    private boolean isTtsReady = false;
    private int heatScenarioIndex = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ai_chat);

        dbHelper = new DatabaseHelper(this);

        // Initialize Native TextToSpeech with optimal speech rate & pitch
        ttsEngine = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                int result = ttsEngine.setLanguage(Locale.US);
                if (result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED) {
                    isTtsReady = true;
                    ttsEngine.setPitch(1.0f);
                    ttsEngine.setSpeechRate(0.95f); // Natural, clear pacing
                }
            }
        });

        btnBackChat = findViewById(R.id.btn_back_chat);
        btnClearChat = findViewById(R.id.btn_clear_chat);
        if (btnBackChat != null) {
            btnBackChat.setOnClickListener(v -> finish());
        }

        layoutHeatBanner = findViewById(R.id.layout_heat_banner);
        tvLiveHeatTitle = findViewById(R.id.tv_live_heat_title);
        tvLiveHeatSubtitle = findViewById(R.id.tv_live_heat_subtitle);
        btnSimulateHeat = findViewById(R.id.btn_simulate_heat);

        layoutChatHistory = findViewById(R.id.layout_chat_history);
        editTextMessage = findViewById(R.id.edit_text_message);
        buttonSend = findViewById(R.id.button_send);
        tvTypingIndicator = findViewById(R.id.tv_typing_indicator);
        scrollView = findViewById(R.id.scroll_view);

        double[] initialWeather = AIChatbot.getLiveHeatTelemetry(this);
        updateHeatBannerUI(initialWeather[0], initialWeather[1]);

        if (btnSimulateHeat != null) {
            btnSimulateHeat.setOnClickListener(v -> cycleHeatScenario());
        }

        if (btnClearChat != null) {
            btnClearChat.setOnClickListener(v -> {
                if (ttsEngine != null) ttsEngine.stop();
                layoutChatHistory.removeAllViews();
                showWelcomeMessage();
            });
        }

        buttonSend.setOnClickListener(v -> {
            String userText = editTextMessage.getText().toString().trim();
            if (!userText.isEmpty()) {
                editTextMessage.setText("");
                processUserQuery(userText);
            }
        });

        MaterialButton chipSchedule = findViewById(R.id.chip_schedule);
        MaterialButton chipWeather = findViewById(R.id.chip_weather);
        MaterialButton chipRoute = findViewById(R.id.chip_route);
        MaterialButton chipSunburn = findViewById(R.id.chip_sunburn);
        MaterialButton chipWater = findViewById(R.id.chip_water);
        MaterialButton chipEmergency = findViewById(R.id.chip_emergency);

        if (chipSchedule != null) {
            chipSchedule.setOnClickListener(v -> processUserQuery("Analyze my class schedule and recommend departure time"));
        }
        if (chipWeather != null) {
            chipWeather.setOnClickListener(v -> processUserQuery("What is the current UV and heat advice on campus?"));
        }
        if (chipRoute != null) {
            chipRoute.setOnClickListener(v -> processUserQuery("What is the best shaded route to FSKTM?"));
        }
        if (chipSunburn != null) {
            chipSunburn.setOnClickListener(v -> processUserQuery("How do I treat sunburn or heat exhaustion?"));
        }
        if (chipWater != null) {
            chipWater.setOnClickListener(v -> processUserQuery("Where are the water coolers located?"));
        }
        if (chipEmergency != null) {
            chipEmergency.setOnClickListener(v -> processUserQuery("What is the campus emergency hotline?"));
        }

        showWelcomeMessage();
    }

    /**
     * 🔊 UPGRADED: Loud & Crystal Clear Voice Readout (Sets system stream volume & TTS max volume)
     */
    private void speakAiMessage(String rawText) {
        if (!isTtsReady || ttsEngine == null || rawText == null) {
            Toast.makeText(this, "🔊 Initializing voice engine...", Toast.LENGTH_SHORT).show();
            return;
        }

        if (ttsEngine.isSpeaking()) {
            ttsEngine.stop();
            Toast.makeText(this, "🔇 Voice stopped", Toast.LENGTH_SHORT).show();
            return;
        }

        // 1. Boost device media stream volume to 90% so it's clearly audible
        try {
            AudioManager audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
            if (audioManager != null) {
                int maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
                int targetVol = (int) Math.round(maxVol * 0.90);
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, Math.max(targetVol, audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)), 0);
            }
        } catch (Exception ignored) {
        }

        // 2. Clean text for natural speech (strips symbols and emojis)
        String cleanSpeech = rawText
                .replaceAll("[^\\p{L}\\p{N}\\p{P}\\s]", "")
                .replace("•", ", ")
                .replace("|", ", ");

        // 3. Inject full gain volume parameter into TTS engine
        Bundle params = new Bundle();
        params.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f); // 100% full volume

        ttsEngine.speak(cleanSpeech, TextToSpeech.QUEUE_FLUSH, params, "CariShadeAI_Utterance");
        Toast.makeText(this, "🔊 Speaking at full volume... (Tap again to stop)", Toast.LENGTH_SHORT).show();
    }

    private void cycleHeatScenario() {
        heatScenarioIndex = (heatScenarioIndex + 1) % 3;

        double temp;
        double uv;
        String desc;

        if (heatScenarioIndex == 1) {
            temp = 36.8;
            uv = 10.2;
            desc = "Extreme Afternoon Heatwave";
        } else if (heatScenarioIndex == 2) {
            temp = 29.5;
            uv = 3.5;
            desc = "Breezy & Partly Cloudy";
        } else {
            temp = 33.5;
            uv = 7.5;
            desc = "Sunny & Hot";
        }

        saveWeatherToSqlite(temp, uv, desc);
        updateHeatBannerUI(temp, uv);

        String proactiveAlert = AIChatbot.buildProactiveHeatAlert(this, temp, uv, desc);
        addMessageBubble(proactiveAlert, false);

        Toast.makeText(this, "🌡️ Switched to: " + desc + " (" + temp + "°C, UV " + uv + ")", Toast.LENGTH_SHORT).show();
    }

    private void updateHeatBannerUI(double temp, double uv) {
        if (layoutHeatBanner == null || tvLiveHeatTitle == null || tvLiveHeatSubtitle == null) {
            return;
        }

        if (uv >= 9.0 || temp >= 35.5) {
            layoutHeatBanner.setBackgroundColor(Color.parseColor("#FFEBEE"));
            tvLiveHeatTitle.setTextColor(Color.parseColor("#B71C1C"));
            tvLiveHeatTitle.setText(String.format(Locale.US, "EXTREME HEATWAVE: %.1f°C · UV %.1f (DANGER)", temp, uv));
            tvLiveHeatSubtitle.setText("Hydration: 350ml / 15m · Strictly use FSKTM AC shelters & covered linkways!");
            if (btnSimulateHeat != null) {
                btnSimulateHeat.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#D32F2F")));
            }
        } else if (uv >= 6.0 || temp >= 32.0) {
            layoutHeatBanner.setBackgroundColor(Color.parseColor("#FFF3E0"));
            tvLiveHeatTitle.setTextColor(Color.parseColor("#E65100"));
            tvLiveHeatTitle.setText(String.format(Locale.US, "UM Campus Telemetry: %.1f°C · UV %.1f (HIGH)", temp, uv));
            tvLiveHeatSubtitle.setText("Hydration: 250ml / 20m · Avoid open walkways between 11AM–3PM");
            if (btnSimulateHeat != null) {
                btnSimulateHeat.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#EF6C00")));
            }
        } else {
            layoutHeatBanner.setBackgroundColor(Color.parseColor("#E8F5E9"));
            tvLiveHeatTitle.setTextColor(Color.parseColor("#1B5E20"));
            tvLiveHeatTitle.setText(String.format(Locale.US, "UM Campus Telemetry: %.1f°C · UV %.1f (SAFE)", temp, uv));
            tvLiveHeatSubtitle.setText("Hydration: 150ml / 30m · Comfortable conditions for campus walking");
            if (btnSimulateHeat != null) {
                btnSimulateHeat.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#2E7D32")));
            }
        }
    }

    private void saveWeatherToSqlite(double temp, double uv, String desc) {
        try {
            SQLiteDatabase db = dbHelper.getWritableDatabase();
            ContentValues cv = new ContentValues();
            cv.put(DatabaseHelper.COLUMN_WEATHER_ID, 1);
            cv.put(DatabaseHelper.COLUMN_TEMPERATURE, temp);
            cv.put(DatabaseHelper.COLUMN_UV_INDEX, uv);
            cv.put(DatabaseHelper.COLUMN_WEATHER_DESC, desc);
            cv.put(DatabaseHelper.COLUMN_LAST_UPDATED, new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(new Date()));
            db.insertWithOnConflict(DatabaseHelper.TABLE_WEATHER, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
        } catch (Exception ignored) {
        }
    }

    private void showWelcomeMessage() {
        String welcome = AIChatbot.getBotResponse(this, "hello");
        addMessageBubble(welcome, false);
    }

    private void processUserQuery(String query) {
        addMessageBubble(query, true);
        tvTypingIndicator.setVisibility(View.VISIBLE);
        scrollView.post(() -> scrollView.fullScroll(View.FOCUS_DOWN));

        layoutChatHistory.postDelayed(() -> {
            tvTypingIndicator.setVisibility(View.GONE);
            String botReply = AIChatbot.getBotResponse(AIChatActivity.this, query);
            addMessageBubble(botReply, false);
        }, 450);
    }

    /**
     * Renders chat bubbles with enhanced typography, contrast, and generous spacing.
     */
    private void addMessageBubble(final String message, boolean isUser) {
        LinearLayout wrapper = new LinearLayout(this);
        wrapper.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams wrapperParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        wrapperParams.setMargins(14, 10, 14, 10);
        wrapperParams.gravity = isUser ? Gravity.END : Gravity.START;
        wrapper.setLayoutParams(wrapperParams);

        // Sender Meta Header
        String timeStr = new SimpleDateFormat("HH:mm", Locale.US).format(new Date());
        TextView tvMeta = new TextView(this);
        tvMeta.setText(isUser ? "You • " + timeStr : "CariShade AI • " + timeStr + " · 🔊 Tap to Listen");
        tvMeta.setTextSize(11f);
        tvMeta.setTextColor(isUser ? Color.parseColor("#6B7280") : Color.parseColor("#1B5E20"));
        tvMeta.setTypeface(null, isUser ? Typeface.NORMAL : Typeface.BOLD);
        tvMeta.setPadding(8, 0, 8, 4);
        tvMeta.setGravity(isUser ? Gravity.END : Gravity.START);
        wrapper.addView(tvMeta);

        // Bubble Body with improved font hierarchy & line spacing
        TextView bubble = new TextView(this);
        bubble.setText(message);
        bubble.setTextSize(14f);
        bubble.setLineSpacing(8f, 1.28f);
        bubble.setPadding(36, 26, 36, 26);
        bubble.setMaxWidth((int) (getResources().getDisplayMetrics().widthPixels * 0.82));

        GradientDrawable shape = new GradientDrawable();
        shape.setCornerRadius(28f);
        if (isUser) {
            shape.setColor(Color.parseColor("#1B5E20"));
            bubble.setTextColor(Color.WHITE);
        } else if (message.startsWith("🚨")) {
            shape.setColor(Color.parseColor("#FFF8F8"));
            shape.setStroke(3, Color.parseColor("#EF9A9A"));
            bubble.setTextColor(Color.parseColor("#991B1B"));
        } else {
            shape.setColor(Color.WHITE);
            shape.setStroke(2, Color.parseColor("#C8E6C9"));
            bubble.setTextColor(Color.parseColor("#111827")); // Deep charcoal for high contrast
        }
        bubble.setBackground(shape);

        if (!isUser) {
            bubble.setOnClickListener(v -> speakAiMessage(message));
            tvMeta.setOnClickListener(v -> speakAiMessage(message));
        }

        wrapper.addView(bubble);

        // Auto-inject Landmark Card if mentioned
        if (!isUser) {
            View landmarkCard = buildLandmarkPreviewCard(message);
            if (landmarkCard != null) {
                wrapper.addView(landmarkCard);
            }
        }

        // Action Row below AI Bubble (Only useful navigation shortcuts)
        if (!isUser) {
            LinearLayout actionRow = new LinearLayout(this);
            actionRow.setOrientation(LinearLayout.HORIZONTAL);
            actionRow.setPadding(6, 8, 6, 4);

            // 1. Direct shortcut to Timetable
            TextView btnOpenTimetable = createMiniActionChip("📅 Timetable", "#E3F2FD", "#1565C0");
            btnOpenTimetable.setOnClickListener(v -> {
                Intent intent = new Intent(AIChatActivity.this, TimetableActivity.class);
                startActivity(intent);
            });
            actionRow.addView(btnOpenTimetable);

            // 2. Direct shortcut to Map
            TextView btnGoMap = createMiniActionChip("🗺️ Map", "#FFF3E0", "#E65100");
            btnGoMap.setOnClickListener(v -> finish());
            actionRow.addView(btnGoMap);

            wrapper.addView(actionRow);
        }

        layoutChatHistory.addView(wrapper);
        scrollView.post(() -> scrollView.fullScroll(View.FOCUS_DOWN));
    }

    private TextView createMiniActionChip(String label, String bgHex, String textHex) {
        TextView chip = new TextView(this);
        chip.setText(label);
        chip.setTextSize(11f);
        chip.setTypeface(null, Typeface.BOLD);
        chip.setTextColor(Color.parseColor(textHex));
        chip.setPadding(22, 10, 22, 10);

        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(24f);
        bg.setColor(Color.parseColor(bgHex));
        chip.setBackground(bg);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        lp.setMargins(0, 0, 10, 0);
        chip.setLayoutParams(lp);
        return chip;
    }

    /**
     * UPGRADED: Maps all newly added FSKTM classrooms (CCNA Lab, BK1, MM1-MM4, DK1-DK2)
     * to dedicated facility info cards & interactive 3D viewer launch buttons.
     */
    private View buildLandmarkPreviewCard(String text) {
        String lower = text.toLowerCase(Locale.US);
        final String landmarkId;
        final String title;
        final String perk;

        // 1. Block A: CCNA Lab & BK1
        if (lower.contains("ccna")) {
            landmarkId = "FSKTM_MICRO_LAB";
            title = "💻 FSKTM Block A · CCNA Networking Lab";
            perk = "❄️ AC Lab · Shaded Access via Block A Linkway · 💧 Water Point";
        } else if (lower.contains("bk1") || lower.contains("bilik kuliah 1")) {
            landmarkId = "FSKTM_MICRO_LAB";
            title = "📚 FSKTM Block A · Bilik Kuliah 1 (BK1)";
            perk = "❄️ Air-Conditioned Lecture Room · Near The CUBE Lounge";
        }
        // 2. Block A: Micro Labs MM1 & MM2
        else if (lower.contains("mm1") || lower.contains("micro lab 1")) {
            landmarkId = "FSKTM_MICRO_LAB";
            title = "💻 FSKTM Block A · Micro Lab 1 (MM1)";
            perk = "❄️ High-Performance AC Lab · Direct Ground Floor Corridor Access";
        } else if (lower.contains("mm2") || lower.contains("micro lab 2")) {
            landmarkId = "FSKTM_MICRO_LAB";
            title = "💻 FSKTM Block A · Micro Lab 2 (MM2)";
            perk = "❄️ Full Air-Conditioning · 85% UV Radiation Cut via Shaded Link";
        }
        // 3. Block B: Micro Labs MM3 & MM4
        else if (lower.contains("mm3") || lower.contains("micro lab 3")) {
            landmarkId = "FSKTM_BLOCK_B_DISCUSSION";
            title = "💻 FSKTM Block B · Micro Lab 3 (MM3)";
            perk = "❄️ AC Lab · Rapid Access via Block B Back Door · ⚡ Power Outlets";
        } else if (lower.contains("mm4") || lower.contains("micro lab 4")) {
            landmarkId = "FSKTM_BLOCK_B_DISCUSSION";
            title = "💻 FSKTM Block B · Micro Lab 4 (MM4)";
            perk = "❄️ Full Air-Conditioning · Adjacent to Student Centre AC Lounge";
        }
        // 4. Lecture Halls: DK1 & DK2
        else if (lower.contains("dk1") || lower.contains("dewan kuliah 1")) {
            landmarkId = "FSKTM_THE_CUBE";
            title = "🏛️ FSKTM · Dewan Kuliah 1 (DK1)";
            perk = "❄️ Large Tiered AC Auditorium · Shaded Foyer Entry";
        } else if (lower.contains("dk2") || lower.contains("dewan kuliah 2")) {
            landmarkId = "FSKTM_THE_CUBE";
            title = "🏛️ FSKTM · Dewan Kuliah 2 (DK2)";
            perk = "❄️ AC Auditorium · Adjacent to Student Affairs & AC Walkway";
        }
        // 5. General Hubs & Hostels
        else if (lower.contains("block b") || lower.contains("student centre")) {
            landmarkId = "FSKTM_STUDENT_CENTRE";
            title = "🏢 FSKTM Block B · Student Centre";
            perk = "❄️ Central AC Lounge · 💧 Cold Water Dispenser · Vending Machines";
        } else if (lower.contains("the cube") || lower.contains("cube") || lower.contains("block a")) {
            landmarkId = "FSKTM_THE_CUBE";
            title = "🏢 FSKTM Block A · The CUBE Lounge";
            perk = "❄️ AC Study Lounge · Shaded Linkway connecting Block A & B";
        } else if (lower.contains("kk10")) {
            landmarkId = "KK10_BUS_STOP";
            title = "🚏 Kolej Kediaman ke-10 (KK10 Bus Stop)";
            perk = "🌿 Shaded Pedestrian Departure Point toward Faculty";
        } else if (lower.contains("kk8")) {
            landmarkId = "KK8";
            title = "🚏 Kolej Kediaman ke-8 (KK8)";
            perk = "🌿 Shaded Campus Transit & Covered Walkway Connection";
        } else {
            return null; // No relevant classroom or facility found
        }

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(22, 18, 22, 18);

        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setCornerRadius(20f);
        cardBg.setColor(Color.WHITE);
        cardBg.setStroke(2, Color.parseColor("#81C784")); // Grass green border
        card.setBackground(cardBg);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        params.setMargins(4, 8, 4, 8);
        card.setLayoutParams(params);

        // Load real-life photo from Part D's database if captured
        try {
            RoutePhotoDatabaseHelper photoDb = new RoutePhotoDatabaseHelper(this);
            List<RoutePhotoDatabaseHelper.PhotoRecord> photos = photoDb.getPhotosByStepKey(landmarkId);
            if (photos != null && !photos.isEmpty()) {
                Bitmap bmp = BitmapFactory.decodeFile(photos.get(0).filePath);
                if (bmp != null) {
                    ImageView iv = new ImageView(this);
                    iv.setImageBitmap(bmp);
                    iv.setAdjustViewBounds(true);
                    iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                    LinearLayout.LayoutParams ivParams = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            180
                    );
                    ivParams.bottomMargin = 8;
                    iv.setLayoutParams(ivParams);
                    card.addView(iv);
                }
            }
        } catch (Exception ignored) {
        }

        // Classroom Title
        TextView tvTitle = new TextView(this);
        tvTitle.setText(title);
        tvTitle.setTextColor(Color.parseColor("#1B5E20"));
        tvTitle.setTextSize(13f);
        tvTitle.setTypeface(null, Typeface.BOLD);
        card.addView(tvTitle);

        // Classroom Facility & Air-Con Info
        TextView tvPerk = new TextView(this);
        tvPerk.setText(perk);
        tvPerk.setTextColor(Color.parseColor("#4B5563"));
        tvPerk.setTextSize(11.5f);
        tvPerk.setPadding(0, 3, 0, 8);
        card.addView(tvPerk);

        // 3D Interior & Shaded Layout Button
        Button btn3D = new Button(this);
        btn3D.setText("🏢 View 3D Interior & Shaded Layout");
        btn3D.setTextSize(11f);
        btn3D.setTypeface(null, Typeface.BOLD);
        btn3D.setTextColor(Color.WHITE);
        btn3D.setBackgroundColor(Color.parseColor("#2E7D32"));
        btn3D.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                88
        ));
        btn3D.setOnClickListener(v -> com.um.carishade.ui.FsktmIndoor3DViewerDialog.show(AIChatActivity.this, landmarkId, false));
        card.addView(btn3D);

        return card;
    }
}

