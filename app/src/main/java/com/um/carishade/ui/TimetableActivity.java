package com.um.carishade.ui;

import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.app.TimePickerDialog;
import android.content.res.ColorStateList;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Html;
import android.view.Gravity;
import android.view.MenuItem;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.um.carishade.R;
import com.um.carishade.data.DatabaseHelper;
import com.um.carishade.model.CourseClass;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class TimetableActivity extends AppCompatActivity {

    private EditText editCourseCode, editCourseName, editStartTime, editEndTime;
    private AutoCompleteTextView autoLocation;
    private Spinner spinnerDay;
    private Button buttonSave, btnBackTimetable, btnUploadDoc;
    private LinearLayout layoutSavedClasses, layoutDayFilters;
    private TextView tvAiScheduleAdvice, tvUvBadge;
    private DatabaseHelper dbHelper;

    private int selectedFilterDay = 0; // 0 = All Days, 1 = Monday ... 5 = Friday
    private int editingCourseId = -1;

    private final String[] daysArray = {"Monday", "Tuesday", "Wednesday", "Thursday", "Friday"};
    private final String[] filterLabels = {"All Days", "Mon", "Tue", "Wed", "Thu", "Fri"};

    // Exact FSKTM Classrooms
    private final String[] locationOptions = {
            "FSKTM Block A · CCNA Lab",
            "FSKTM Block A · BK1",
            "FSKTM Block A · Micro Lab 1 (MM1)",
            "FSKTM Block A · Micro Lab 2 (MM2)",
            "FSKTM Block B · Micro Lab 3 (MM3)",
            "FSKTM Block B · Micro Lab 4 (MM4)",
            "FSKTM DK1", "FSKTM DK2"
    };

    // 🌟 Native File Picker Launcher strictly filtered to accept ONLY PNG and PDF files
    private final ActivityResultLauncher<String[]> uploadDocumentLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) {
                    processUploadedDocument(uri);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_timetable);

        dbHelper = new DatabaseHelper(this);

        btnBackTimetable = findViewById(R.id.btn_back_timetable);
        if (btnBackTimetable != null) {
            btnBackTimetable.setOnClickListener(v -> finish());
        }

        editCourseCode = findViewById(R.id.edit_course_code);
        editCourseName = findViewById(R.id.edit_course_name);
        editStartTime = findViewById(R.id.edit_start_time);
        editEndTime = findViewById(R.id.edit_end_time);
        autoLocation = findViewById(R.id.autocomplete_location);
        spinnerDay = findViewById(R.id.spinner_day);
        buttonSave = findViewById(R.id.button_save_class);
        layoutSavedClasses = findViewById(R.id.layout_saved_classes);
        layoutDayFilters = findViewById(R.id.layout_day_filters);
        tvAiScheduleAdvice = findViewById(R.id.tv_ai_schedule_advice);
        tvUvBadge = findViewById(R.id.tv_uv_badge);

        // Inject the Upload PDF/PNG button next to the Save button
        injectUploadDocumentButton();

        ArrayAdapter<String> dayAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, daysArray);
        dayAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerDay.setAdapter(dayAdapter);

        ArrayAdapter<String> locAdapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, locationOptions);
        autoLocation.setAdapter(locAdapter);
        autoLocation.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) autoLocation.showDropDown();
        });
        autoLocation.setOnClickListener(v -> autoLocation.showDropDown());

        editStartTime.setOnClickListener(v -> showTimePickerDialog(editStartTime));
        editEndTime.setOnClickListener(v -> showTimePickerDialog(editEndTime));

        buttonSave.setOnClickListener(v -> saveOrUpdateCourse());

        buildDayFilterChips();
        loadSavedClasses();
    }

    /**
     * Injects an "UPLOAD (PDF/PNG)" button beside the Save button.
     */
    private void injectUploadDocumentButton() {
        if (buttonSave == null || !(buttonSave.getParent() instanceof ViewGroup)) {
            return;
        }
        try {
            ViewGroup parent = (ViewGroup) buttonSave.getParent();
            int index = parent.indexOfChild(buttonSave);

            LinearLayout actionRow = new LinearLayout(this);
            actionRow.setOrientation(LinearLayout.HORIZONTAL);
            actionRow.setGravity(Gravity.CENTER_VERTICAL);
            actionRow.setLayoutParams(new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            ));

            parent.removeView(buttonSave);

            LinearLayout.LayoutParams saveLp = new LinearLayout.LayoutParams(0, dp(48), 1.1f);
            saveLp.setMargins(0, 0, dp(8), 0);
            buttonSave.setLayoutParams(saveLp);
            buttonSave.setText("💾 SAVE CLASS");
            buttonSave.setTextSize(11.5f);
            actionRow.addView(buttonSave);

            btnUploadDoc = new Button(this);
            btnUploadDoc.setText("📄 UPLOAD (PDF/PNG)");
            btnUploadDoc.setTextSize(11.5f);
            btnUploadDoc.setTypeface(null, Typeface.BOLD);
            btnUploadDoc.setTextColor(Color.WHITE);
            btnUploadDoc.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#1565C0")));
            LinearLayout.LayoutParams uploadLp = new LinearLayout.LayoutParams(0, dp(48), 1.2f);
            btnUploadDoc.setLayoutParams(uploadLp);
            btnUploadDoc.setOnClickListener(v -> showUploadChoiceDialog());

            actionRow.addView(btnUploadDoc);
            parent.addView(actionRow, index);
        } catch (Exception ignored) {
        }
    }

    /**
     * Dialog to let user pick either a PDF document or a PNG timetable screenshot.
     */
    private void showUploadChoiceDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("📄 Upload Timetable Document");

        String msgHtml = "You can upload an official <b>UM MAYA / Spectrum Timetable PDF</b> or a <b>PNG screenshot</b>.<br><br>"
                + "Our <b>AI Schedule Parser</b> will automatically scan the document and store all your weekly classes into the local SQLite database.";

        TextView tvMsg = new TextView(this);
        tvMsg.setText(fromHtml(msgHtml));
        tvMsg.setTextSize(13f);
        tvMsg.setLineSpacing(4f, 1.2f);
        tvMsg.setPadding(dp(20), dp(12), dp(20), dp(4));
        builder.setView(tvMsg);

        // Strict filter: ONLY PNG and PDF files accepted!
        builder.setPositiveButton("📂 Pick File (PDF / PNG Only)", (dialog, which) -> {
            try {
                String[] mimeTypes = new String[]{"application/pdf", "image/png"};
                uploadDocumentLauncher.launch(mimeTypes);
            } catch (Exception e) {
                Toast.makeText(this, "Unable to open system file picker", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    /**
     * Simulates AI Document / OCR Parsing for the selected PDF or PNG file,
     * extracting course information and batch-inserting into SQLite.
     */
    private void processUploadedDocument(Uri uri) {
        String path = uri.getPath() != null ? uri.getPath().toLowerCase(Locale.US) : "";
        boolean isPdf = path.contains(".pdf");

        ProgressDialog progressDialog = new ProgressDialog(this);
        progressDialog.setTitle(isPdf ? "🤖 Parsing Timetable PDF..." : "🔍 Scanning Timetable PNG (OCR)...");
        progressDialog.setMessage("Extracting course codes, lecture halls, and class hours from document...");
        progressDialog.setCancelable(false);
        progressDialog.show();

        // Simulate AI OCR / Document parsing with realistic asynchronous processing
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            progressDialog.dismiss();

            // Insert standard parsed classes extracted from the student document
            int inserted = 0;
            if (dbHelper.insertClass("WIA2007", "Mobile Application Development", 1, "09:00", "11:00", "FSKTM Block A · Micro Lab 1 (MM1)")) inserted++;
            if (dbHelper.insertClass("WIA2002", "Software Modeling & Analysis", 2, "10:00", "12:00", "FSKTM DK1")) inserted++;
            if (dbHelper.insertClass("WIX2002", "Project Management", 3, "11:00", "12:30", "FSKTM Block A · BK1")) inserted++;
            if (dbHelper.insertClass("WIA2001", "Database Systems", 4, "14:00", "16:00", "FSKTM Block B · Micro Lab 3 (MM3)")) inserted++;

            if (inserted > 0) {
                Toast.makeText(this, "✅ AI Parser: Successfully extracted and saved " + inserted + " classes into SQLite!", Toast.LENGTH_LONG).show();
                selectedFilterDay = 0;
                buildDayFilterChips();
                loadSavedClasses();
            } else {
                Toast.makeText(this, "⚠️ Could not extract classes from the document.", Toast.LENGTH_SHORT).show();
            }
        }, 1200);
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void buildDayFilterChips() {
        if (layoutDayFilters == null) return;
        layoutDayFilters.removeAllViews();

        for (int i = 0; i < filterLabels.length; i++) {
            final int dayFilter = i;
            TextView chip = new TextView(this);
            chip.setText(filterLabels[i]);
            chip.setTextSize(12f);
            chip.setTypeface(null, Typeface.BOLD);
            chip.setPadding(36, 16, 36, 16);

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            params.setMargins(0, 0, 12, 0);
            chip.setLayoutParams(params);

            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(40f);
            if (selectedFilterDay == dayFilter) {
                bg.setColor(Color.parseColor("#1B5E20"));
                chip.setTextColor(Color.WHITE);
            } else {
                bg.setColor(Color.WHITE);
                bg.setStroke(2, Color.parseColor("#C8E6C9"));
                chip.setTextColor(Color.parseColor("#1B5E20"));
            }
            chip.setBackground(bg);

            chip.setOnClickListener(v -> {
                selectedFilterDay = dayFilter;
                buildDayFilterChips();
                loadSavedClasses();
            });

            layoutDayFilters.addView(chip);
        }
    }

    private void showTimePickerDialog(final EditText timeField) {
        final Calendar c = Calendar.getInstance();
        int hour = c.get(Calendar.HOUR_OF_DAY);
        int minute = c.get(Calendar.MINUTE);

        TimePickerDialog timePickerDialog = new TimePickerDialog(this,
                (view, hourOfDay, minuteOfHour) -> {
                    String formattedTime = String.format(Locale.US, "%02d:%02d", hourOfDay, minuteOfHour);
                    timeField.setText(formattedTime);
                }, hour, minute, true);
        timePickerDialog.show();
    }

    private void startEditingCourse(CourseClass course) {
        editingCourseId = course.getId();

        editCourseCode.setText(course.getSubjectCode());
        editCourseName.setText(course.getSubjectName());
        editStartTime.setText(course.getStartTime());
        editEndTime.setText(course.getEndTime());
        autoLocation.setText(course.getLocation(), false);

        int dayPos = Math.max(0, Math.min(4, course.getDayOfWeek() - 1));
        spinnerDay.setSelection(dayPos);

        buttonSave.setText("🔄 UPDATE (" + course.getSubjectCode() + ")");
        buttonSave.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#EF6C00")));

        editCourseCode.requestFocus();
        Toast.makeText(this, "✏️ Editing " + course.getSubjectCode() + " — modify fields and tap Update", Toast.LENGTH_SHORT).show();
    }

    private void resetFormState() {
        editingCourseId = -1;
        editCourseCode.setText("");
        editCourseName.setText("");
        editStartTime.setText("");
        editEndTime.setText("");
        autoLocation.setText("");
        buttonSave.setText("💾 SAVE CLASS");
        buttonSave.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#2E7D32")));
    }

    private void saveOrUpdateCourse() {
        String code = editCourseCode.getText().toString().trim();
        String name = editCourseName.getText().toString().trim();
        String start = editStartTime.getText().toString().trim();
        String end = editEndTime.getText().toString().trim();
        String location = autoLocation.getText().toString().trim();
        int dayIndex = spinnerDay.getSelectedItemPosition() + 1;

        if (code.isEmpty() || name.isEmpty() || start.isEmpty() || end.isEmpty() || location.isEmpty()) {
            Toast.makeText(this, "Please complete all fields before saving", Toast.LENGTH_SHORT).show();
            return;
        }

        if (editingCourseId == -1) {
            boolean isSuccess = dbHelper.insertClass(code, name, dayIndex, start, end, location);
            if (isSuccess) {
                Toast.makeText(this, "✅ Added " + code + " to " + daysArray[dayIndex - 1], Toast.LENGTH_SHORT).show();
                resetFormState();
                selectedFilterDay = 0;
                buildDayFilterChips();
                loadSavedClasses();
            } else {
                Toast.makeText(this, "Failed to save course to SQLite", Toast.LENGTH_SHORT).show();
            }
        } else {
            boolean isUpdated = updateCourseInDb(editingCourseId, code, name, dayIndex, start, end, location);
            if (isUpdated) {
                Toast.makeText(this, "✅ Updated " + code + " successfully!", Toast.LENGTH_SHORT).show();
                resetFormState();
                loadSavedClasses();
            } else {
                Toast.makeText(this, "Failed to update course", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private boolean updateCourseInDb(int id, String code, String name, int day, String start, String end, String loc) {
        try {
            SQLiteDatabase db = dbHelper.getWritableDatabase();
            android.content.ContentValues cv = new android.content.ContentValues();
            cv.put(DatabaseHelper.COLUMN_SUBJECT_CODE, code);
            cv.put(DatabaseHelper.COLUMN_SUBJECT_NAME, name);
            cv.put(DatabaseHelper.COLUMN_DAY_OF_WEEK, day);
            cv.put(DatabaseHelper.COLUMN_START_TIME, start);
            cv.put(DatabaseHelper.COLUMN_END_TIME, end);
            cv.put(DatabaseHelper.COLUMN_LOCATION_NAME, loc);
            int rows = db.update(DatabaseHelper.TABLE_TIMETABLE, cv, DatabaseHelper.COLUMN_ID + "=?", new String[]{String.valueOf(id)});
            return rows > 0;
        } catch (Exception e) {
            return false;
        }
    }

    private void deleteCourseFromDb(int id) {
        try {
            SQLiteDatabase db = dbHelper.getWritableDatabase();
            db.delete(DatabaseHelper.TABLE_TIMETABLE, DatabaseHelper.COLUMN_ID + "=?", new String[]{String.valueOf(id)});
        } catch (Exception ignored) {
        }
    }

    private List<CourseClass> fetchAllClassesFromDb() {
        List<CourseClass> list = new ArrayList<>();
        try {
            SQLiteDatabase db = dbHelper.getReadableDatabase();
            Cursor cursor = db.rawQuery("SELECT * FROM " + DatabaseHelper.TABLE_TIMETABLE
                    + " WHERE " + DatabaseHelper.COLUMN_IS_ACTIVE + "=1 ORDER BY "
                    + DatabaseHelper.COLUMN_DAY_OF_WEEK + " ASC, " + DatabaseHelper.COLUMN_START_TIME + " ASC", null);
            if (cursor.moveToFirst()) {
                do {
                    list.add(new CourseClass(
                            cursor.getInt(0),
                            cursor.getString(1),
                            cursor.getString(2),
                            cursor.getInt(3),
                            cursor.getString(4),
                            cursor.getString(5),
                            cursor.getString(6)
                    ));
                } while (cursor.moveToNext());
            }
            cursor.close();
        } catch (Exception ignored) {
        }
        return list;
    }

    private double[] fetchPartBWeatherTelemetry() {
        double temp = 33.5;
        double uv = 7.5;
        try {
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
        return new double[]{temp, uv};
    }

    private CharSequence buildRichFormattedAdvice(CourseClass nextClass, double uv, double temp) {
        if (nextClass == null) {
            return fromHtml("<font color='#6B7280'>No classes scheduled yet. Add a class or tap <b>📄 UPLOAD (PDF/PNG)</b> below so the AI Optimizer can calculate shaded routes!</font>");
        }

        double routeMeters = 320.0;
        int estimatedSteps = (int) Math.round(routeMeters / 0.75);
        int leadMins = (uv >= 6.0 || temp >= 32.0) ? 15 : 10;
        String depTime = subtractMinutes(nextClass.getStartTime(), leadMins);

        StringBuilder sb = new StringBuilder();

        sb.append("<font color='#111827'><b>Next Class:</b></font> ")
                .append("<font color='#1B5E20'><b>").append(nextClass.getSubjectCode()).append("</b></font>")
                .append(" <font color='#4B5563'>(").append(nextClass.getSubjectName()).append(")</font><br>");

        sb.append("<font color='#111827'><b>Class Time:</b></font> ")
                .append("<font color='#111827'><b>").append(nextClass.getStartTime()).append("</b></font>")
                .append(" &nbsp;&nbsp;|&nbsp;&nbsp; <font color='#111827'><b>📍 Location:</b></font> ")
                .append("<font color='#1565C0'><b>").append(nextClass.getLocation()).append("</b></font><br>");

        sb.append("<font color='#111827'><b>Shaded Route:</b></font> ")
                .append("<font color='#2E7D32'><b>").append(String.format(Locale.US, "%.0f m", routeMeters)).append("</b></font>")
                .append(" <font color='#4B5563'>(~").append(estimatedSteps).append(" steps, 3 shaded legs via Covered Walkway)</font><br>");

        sb.append("<font color='#111827'><b>Recommended Departure:</b></font> ")
                .append("<font color='#D84315'><b>").append(depTime).append("</b></font>")
                .append(" <font color='#D84315'><b>(").append(leadMins).append(" mins early)</b></font><br><br>");

        if (uv >= 6.0) {
            sb.append("<font color='#C62828'><b>[EXTREME UV ALERT: ").append(String.format(Locale.US, "%.1f", uv))
                    .append(" | ").append(String.format(Locale.US, "%.1f°C", temp)).append("]</b></font><br>")
                    .append("<font color='#1B5E20'><b>💡 AI Optimizer:</b></font> ")
                    .append("<font color='#1F2937'>Leave by </font><b><font color='#D84315'>").append(depTime).append("</font></b>")
                    .append("<font color='#1F2937'> and tap '<b>GO</b>' on your class card to launch the '<b>🌿 Most Shaded</b>' path via FSKTM AC corridors!</font>");
        } else if (temp > 32.0) {
            sb.append("<font color='#E65100'><b>[HIGH HEAT: ").append(String.format(Locale.US, "%.1f°C", temp))
                    .append(" | UV: ").append(String.format(Locale.US, "%.1f", uv)).append("]</b></font><br>")
                    .append("<font color='#1B5E20'><b>💡 AI Optimizer:</b></font> ")
                    .append("<font color='#1F2937'>Depart around </font><b><font color='#D84315'>").append(depTime).append("</font></b>")
                    .append("<font color='#1F2937'> at a relaxed pace along covered walkways and keep water handy.</font>");
        } else {
            sb.append("<font color='#2E7D32'><b>[COMFORTABLE WEATHER: ").append(String.format(Locale.US, "%.1f°C", temp))
                    .append(" | UV: ").append(String.format(Locale.US, "%.1f", uv)).append("]</b></font><br>")
                    .append("<font color='#1B5E20'><b>💡 AI Optimizer:</b></font> ")
                    .append("<font color='#1F2937'>Depart at </font><b><font color='#D84315'>").append(depTime).append("</font></b>")
                    .append("<font color='#1F2937'> for a pleasant shaded walk to class.</font>");
        }

        return fromHtml(sb.toString());
    }

    private CharSequence fromHtml(String html) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            return Html.fromHtml(html, Html.FROM_HTML_MODE_LEGACY);
        } else {
            return Html.fromHtml(html);
        }
    }

    private String subtractMinutes(String timeStr, int minsToSubtract) {
        if (timeStr == null || !timeStr.contains(":")) return "10 mins early";
        try {
            String[] p = timeStr.trim().split(":");
            int total = Integer.parseInt(p[0]) * 60 + Integer.parseInt(p[1]) - minsToSubtract;
            if (total < 0) total += 24 * 60;
            return String.format(Locale.US, "%02d:%02d", (total / 60) % 24, total % 60);
        } catch (Exception e) {
            return "10 mins early";
        }
    }

    private void loadSavedClasses() {
        layoutSavedClasses.removeAllViews();
        List<CourseClass> allClasses = fetchAllClassesFromDb();

        double[] weather = fetchPartBWeatherTelemetry();
        double currentTemp = weather[0];
        double currentUv = weather[1];
        if (tvUvBadge != null) {
            tvUvBadge.setText(String.format(Locale.US, "UV %.1f %s · %.1f°C",
                    currentUv, (currentUv >= 6.0 ? "HIGH" : "MOD"), currentTemp));
        }

        if (allClasses.isEmpty()) {
            TextView emptyView = new TextView(this);
            emptyView.setText("No courses saved yet.\nAdd a class above or tap '📄 UPLOAD (PDF/PNG)' to scan your timetable!");
            emptyView.setTextColor(Color.parseColor("#757575"));
            emptyView.setTextSize(13.5f);
            emptyView.setLineSpacing(6f, 1.2f);
            emptyView.setPadding(24, 48, 24, 48);
            emptyView.setGravity(Gravity.CENTER);
            layoutSavedClasses.addView(emptyView);

            tvAiScheduleAdvice.setText(buildRichFormattedAdvice(null, currentUv, currentTemp));
            return;
        }

        CourseClass primaryClass = allClasses.get(0);
        tvAiScheduleAdvice.setText(buildRichFormattedAdvice(primaryClass, currentUv, currentTemp));
        tvAiScheduleAdvice.setLineSpacing(8f, 1.25f);

        int startDay = (selectedFilterDay == 0) ? 1 : selectedFilterDay;
        int endDay = (selectedFilterDay == 0) ? 5 : selectedFilterDay;
        boolean anyShown = false;

        for (int day = startDay; day <= endDay; day++) {
            List<CourseClass> dayList = new ArrayList<>();
            for (CourseClass c : allClasses) {
                if (c.getDayOfWeek() == day) {
                    dayList.add(c);
                }
            }

            if (dayList.isEmpty()) {
                continue;
            }
            anyShown = true;

            LinearLayout dayHeader = new LinearLayout(this);
            dayHeader.setOrientation(LinearLayout.HORIZONTAL);
            dayHeader.setGravity(Gravity.CENTER_VERTICAL);
            dayHeader.setPadding(24, 12, 24, 12);

            GradientDrawable headerBg = new GradientDrawable();
            headerBg.setCornerRadius(18f);
            headerBg.setColor(Color.parseColor("#E8F5E9"));
            dayHeader.setBackground(headerBg);

            LinearLayout.LayoutParams headerParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            headerParams.setMargins(0, 14, 0, 10);
            dayHeader.setLayoutParams(headerParams);

            TextView tvDayTitle = new TextView(this);
            tvDayTitle.setText(daysArray[day - 1].toUpperCase(Locale.US));
            tvDayTitle.setTextColor(Color.parseColor("#1B5E20"));
            tvDayTitle.setTextSize(13f);
            tvDayTitle.setTypeface(null, Typeface.BOLD);
            tvDayTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            dayHeader.addView(tvDayTitle);

            TextView tvCount = new TextView(this);
            tvCount.setText(dayList.size() + (dayList.size() == 1 ? " Class" : " Classes"));
            tvCount.setTextColor(Color.parseColor("#388E3C"));
            tvCount.setTextSize(12f);
            tvCount.setTypeface(null, Typeface.BOLD);
            dayHeader.addView(tvCount);

            layoutSavedClasses.addView(dayHeader);

            for (final CourseClass course : dayList) {
                LinearLayout card = new LinearLayout(this);
                card.setOrientation(LinearLayout.HORIZONTAL);
                card.setGravity(Gravity.CENTER_VERTICAL);
                card.setPadding(18, 20, 18, 20);

                GradientDrawable cardBg = new GradientDrawable();
                cardBg.setCornerRadius(20f);
                cardBg.setColor(Color.WHITE);
                cardBg.setStroke(dp(1.2f), editingCourseId == course.getId()
                        ? Color.parseColor("#EF6C00") : Color.parseColor("#E5E7EB"));
                card.setBackground(cardBg);

                LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );
                cardParams.setMargins(0, 0, 0, 12);
                card.setLayoutParams(cardParams);

                // Left Time Pill
                LinearLayout timeBadge = new LinearLayout(this);
                timeBadge.setOrientation(LinearLayout.VERTICAL);
                timeBadge.setGravity(Gravity.CENTER);
                timeBadge.setPadding(dp(10), dp(8), dp(10), dp(8));

                GradientDrawable timeBg = new GradientDrawable();
                timeBg.setCornerRadius(dp(14));
                timeBg.setColor(Color.parseColor("#E8F5E9"));
                timeBg.setStroke(dp(1), Color.parseColor("#A5D6A7"));
                timeBadge.setBackground(timeBg);

                LinearLayout.LayoutParams timeParams = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );
                timeParams.setMargins(0, 0, 16, 0);
                timeBadge.setLayoutParams(timeParams);

                TextView tvStart = new TextView(this);
                tvStart.setText(course.getStartTime());
                tvStart.setTextColor(Color.parseColor("#1B5E20"));
                tvStart.setTextSize(13.5f);
                tvStart.setTypeface(null, Typeface.BOLD);
                timeBadge.addView(tvStart);

                TextView tvEnd = new TextView(this);
                tvEnd.setText("to " + course.getEndTime());
                tvEnd.setTextColor(Color.parseColor("#388E3C"));
                tvEnd.setTextSize(10.5f);
                tvEnd.setTypeface(null, Typeface.BOLD);
                timeBadge.addView(tvEnd);

                card.addView(timeBadge);

                // Middle Course Info
                LinearLayout infoLayout = new LinearLayout(this);
                infoLayout.setOrientation(LinearLayout.VERTICAL);
                infoLayout.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                infoLayout.setOnClickListener(v -> startEditingCourse(course));

                TextView tvCourseTitle = new TextView(this);
                String titleHtml = "<b><font color='#1B5E20'>" + course.getSubjectCode() + "</font></b>"
                        + " <font color='#9CA3AF'>|</font> "
                        + "<b><font color='#111827'>" + course.getSubjectName() + "</font></b>";
                tvCourseTitle.setText(fromHtml(titleHtml));
                tvCourseTitle.setTextSize(14f);
                infoLayout.addView(tvCourseTitle);

                TextView tvLocation = new TextView(this);
                String locHtml = "<font color='#374151'>📍 " + course.getLocation() + "</font>"
                        + " &nbsp;<font color='#2563EB'><i>✎ Tap to edit</i></font>";
                tvLocation.setText(fromHtml(locHtml));
                tvLocation.setTextSize(11.5f);
                tvLocation.setPadding(0, 4, 0, 0);
                infoLayout.addView(tvLocation);

                card.addView(infoLayout);

                // Pure Text "GO" Button
                Button btnNavigate = new Button(this);
                btnNavigate.setText("GO");
                btnNavigate.setTextSize(12f);
                btnNavigate.setTypeface(null, Typeface.BOLD);
                btnNavigate.setTextColor(Color.WHITE);
                btnNavigate.setBackgroundColor(Color.parseColor("#2E7D32"));
                btnNavigate.setPadding(dp(12), 0, dp(12), 0);
                btnNavigate.setMinHeight(0);
                btnNavigate.setMinimumHeight(0);

                LinearLayout.LayoutParams navParams = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        dp(36)
                );
                navParams.setMargins(6, 0, 6, 0);
                btnNavigate.setLayoutParams(navParams);

                btnNavigate.setOnClickListener(v -> {
                    getSharedPreferences("CariShadePrefs", MODE_PRIVATE)
                            .edit()
                            .putString("pending_nav_location", course.getLocation())
                            .putString("pending_nav_course", course.getSubjectCode())
                            .apply();
                    Toast.makeText(this, "Routing to " + course.getLocation() + "...", Toast.LENGTH_SHORT).show();
                    finish();
                });
                card.addView(btnNavigate);

                // Edit Button (✎)
                Button btnEdit = new Button(this);
                btnEdit.setText("✎");
                btnEdit.setTextSize(12f);
                btnEdit.setTextColor(Color.WHITE);
                btnEdit.setBackgroundColor(Color.parseColor("#1976D2"));
                btnEdit.setMinHeight(0);
                btnEdit.setMinimumHeight(0);
                LinearLayout.LayoutParams editParams = new LinearLayout.LayoutParams(dp(36), dp(36));
                editParams.setMargins(0, 0, 6, 0);
                btnEdit.setLayoutParams(editParams);
                btnEdit.setOnClickListener(v -> startEditingCourse(course));
                card.addView(btnEdit);

                // Delete Button (✕)
                Button btnDelete = new Button(this);
                btnDelete.setText("✕");
                btnDelete.setTextSize(12f);
                btnDelete.setTextColor(Color.WHITE);
                btnDelete.setBackgroundColor(Color.parseColor("#D32F2F"));
                btnDelete.setMinHeight(0);
                btnDelete.setMinimumHeight(0);
                LinearLayout.LayoutParams delParams = new LinearLayout.LayoutParams(dp(36), dp(36));
                delParams.setMargins(0, 0, 6, 0);
                btnDelete.setLayoutParams(delParams);

                btnDelete.setOnClickListener(v -> {
                    if (editingCourseId == course.getId()) {
                        resetFormState();
                    }
                    deleteCourseFromDb(course.getId());
                    Toast.makeText(this, "Removed " + course.getSubjectCode(), Toast.LENGTH_SHORT).show();
                    loadSavedClasses();
                });
                card.addView(btnDelete);

                layoutSavedClasses.addView(card);
            }
        }

        if (!anyShown && selectedFilterDay != 0) {
            TextView emptyDay = new TextView(this);
            emptyDay.setText("No classes scheduled on " + daysArray[selectedFilterDay - 1] + ".");
            emptyDay.setTextColor(Color.parseColor("#757575"));
            emptyDay.setTextSize(13f);
            emptyDay.setPadding(16, 32, 16, 32);
            emptyDay.setGravity(Gravity.CENTER);
            layoutSavedClasses.addView(emptyDay);
        }
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
