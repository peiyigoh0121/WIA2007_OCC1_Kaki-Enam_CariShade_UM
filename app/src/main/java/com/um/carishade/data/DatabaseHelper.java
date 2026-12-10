package com.um.carishade.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import com.um.carishade.model.CourseClass;
import java.util.ArrayList;
import java.util.List;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "CariShadeUM.db";
    private static final int DATABASE_VERSION = 1;

    // Course Schedule Table Names and Field Definitions
    public static final String TABLE_TIMETABLE = "student_timetable";
    public static final String COLUMN_ID = "id";
    public static final String COLUMN_SUBJECT_CODE = "subject_code";
    public static final String COLUMN_SUBJECT_NAME = "subject_name";
    public static final String COLUMN_DAY_OF_WEEK = "day_of_week";
    public static final String COLUMN_START_TIME = "start_time";
    public static final String COLUMN_END_TIME = "end_time";
    public static final String COLUMN_LOCATION_NAME = "location_name";
    public static final String COLUMN_IS_ACTIVE = "is_active";

    // Weather Data Table Definition (Part B - For Reading and Analysis)
    public static final String TABLE_WEATHER = "weather_status";
    public static final String COLUMN_WEATHER_ID = "id";
    public static final String COLUMN_TEMPERATURE = "temperature";
    public static final String COLUMN_UV_INDEX = "uv_index";
    public static final String COLUMN_WEATHER_DESC = "weather_description";
    public static final String COLUMN_LAST_UPDATED = "last_updated";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String CREATE_TIMETABLE_TABLE = "CREATE TABLE " + TABLE_TIMETABLE + "("
                + COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT,"
                + COLUMN_SUBJECT_CODE + " TEXT NOT NULL,"
                + COLUMN_SUBJECT_NAME + " TEXT NOT NULL,"
                + COLUMN_DAY_OF_WEEK + " INTEGER NOT NULL,"
                + COLUMN_START_TIME + " TEXT NOT NULL,"
                + COLUMN_END_TIME + " TEXT NOT NULL,"
                + COLUMN_LOCATION_NAME + " TEXT NOT NULL,"
                + COLUMN_IS_ACTIVE + " INTEGER DEFAULT 1" + ")";
        db.execSQL(CREATE_TIMETABLE_TABLE);

        String CREATE_WEATHER_TABLE = "CREATE TABLE " + TABLE_WEATHER + "("
                + COLUMN_WEATHER_ID + " INTEGER PRIMARY KEY,"
                + COLUMN_TEMPERATURE + " REAL NOT NULL,"
                + COLUMN_UV_INDEX + " REAL NOT NULL,"
                + COLUMN_WEATHER_DESC + " TEXT,"
                + COLUMN_LAST_UPDATED + " TEXT NOT NULL" + ")";
        db.execSQL(CREATE_WEATHER_TABLE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_TIMETABLE);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_WEATHER);
        onCreate(db);
    }

    // ================== Part F: Database Interface ==================

    // 1. Manually Add a Course to the Schedule
    public boolean insertClass(String code, String name, int day, String start, String end, String loc) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues contentValues = new ContentValues();
        contentValues.put(COLUMN_SUBJECT_CODE, code);
        contentValues.put(COLUMN_SUBJECT_NAME, name);
        contentValues.put(COLUMN_DAY_OF_WEEK, day);
        contentValues.put(COLUMN_START_TIME, start);
        contentValues.put(COLUMN_END_TIME, end);
        contentValues.put(COLUMN_LOCATION_NAME, loc);
        long result = db.insert(TABLE_TIMETABLE, null, contentValues);
        return result != -1;
    }

    // 2. Retrieve all class schedules for the current day based on the day of the week (1 = Monday, 5 = Friday)
    public List<CourseClass> getClassesForDay(int day) {
        List<CourseClass> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM " + TABLE_TIMETABLE + " WHERE " + COLUMN_DAY_OF_WEEK + "=? AND " + COLUMN_IS_ACTIVE + "=1 ORDER BY " + COLUMN_START_TIME + " ASC", new String[]{String.valueOf(day)});

        if (cursor.moveToFirst()) {
            do {
                CourseClass course = new CourseClass(
                        cursor.getInt(0),
                        cursor.getString(1),
                        cursor.getString(2),
                        cursor.getInt(3),
                        cursor.getString(4),
                        cursor.getString(5),
                        cursor.getString(6)
                );
                list.add(course);
            } while (cursor.moveToNext());
        }
        cursor.close();
        return list;
    }

    // 3. Retrieve all active courses sorted by day of week and start time
    public List<CourseClass> getAllClasses() {
        List<CourseClass> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM " + TABLE_TIMETABLE
                + " WHERE " + COLUMN_IS_ACTIVE + "=1 ORDER BY "
                + COLUMN_DAY_OF_WEEK + " ASC, " + COLUMN_START_TIME + " ASC", null);

        if (cursor.moveToFirst()) {
            do {
                CourseClass course = new CourseClass(
                        cursor.getInt(0),
                        cursor.getString(1),
                        cursor.getString(2),
                        cursor.getInt(3),
                        cursor.getString(4),
                        cursor.getString(5),
                        cursor.getString(6)
                );
                list.add(course);
            } while (cursor.moveToNext());
        }
        cursor.close();
        return list;
    }

    // 4. Delete a course by ID
    public boolean deleteClass(int id) {
        SQLiteDatabase db = this.getWritableDatabase();
        int rows = db.delete(TABLE_TIMETABLE, COLUMN_ID + "=?", new String[]{String.valueOf(id)});
        return rows > 0;
    }

    // 5. Update an existing course by ID (Completes full SQLite CRUD)
    public boolean updateClass(int id, String code, String name, int day, String start, String end, String loc) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues contentValues = new ContentValues();
        contentValues.put(COLUMN_SUBJECT_CODE, code);
        contentValues.put(COLUMN_SUBJECT_NAME, name);
        contentValues.put(COLUMN_DAY_OF_WEEK, day);
        contentValues.put(COLUMN_START_TIME, start);
        contentValues.put(COLUMN_END_TIME, end);
        contentValues.put(COLUMN_LOCATION_NAME, loc);

        int rows = db.update(TABLE_TIMETABLE, contentValues, COLUMN_ID + "=?", new String[]{String.valueOf(id)});
        return rows > 0;
    }

    // -------------------------------------------------------------
    // PART B INTEGRATION: Weather & UV Data Bridge
    // -------------------------------------------------------------

    /**
     * Reads the latest weather telemetry written by Part B.
     * If no records exist yet, returns a realistic campus default (Safe Fallback).
     */
    public WeatherData getLatestWeatherData() {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM " + TABLE_WEATHER + " ORDER BY " + COLUMN_WEATHER_ID + " DESC LIMIT 1", null);

        if (cursor != null && cursor.moveToFirst()) {
            double temp = cursor.getDouble(cursor.getColumnIndexOrThrow(COLUMN_TEMPERATURE));
            double uv = cursor.getDouble(cursor.getColumnIndexOrThrow(COLUMN_UV_INDEX));
            String desc = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_WEATHER_DESC));
            String updated = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_LAST_UPDATED));
            cursor.close();
            return new WeatherData(temp, uv, desc, updated);
        }

        if (cursor != null) {
            cursor.close();
        }

        // Realistic UM campus fallback if Part B has not populated the database yet
        return new WeatherData(33.5, 7.8, "Sunny & Hot", "Live Default");
    }

    /**
     * Helper method to simulate or save weather telemetry from Part B.
     */
    public boolean updateWeatherFromPartB(double temperature, double uvIndex, String description) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_WEATHER_ID, 1);
        values.put(COLUMN_TEMPERATURE, temperature);
        values.put(COLUMN_UV_INDEX, uvIndex);
        values.put(COLUMN_WEATHER_DESC, description);
        values.put(COLUMN_LAST_UPDATED, new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US).format(new java.util.Date()));

        long result = db.insertWithOnConflict(TABLE_WEATHER, null, values, SQLiteDatabase.CONFLICT_REPLACE);
        return result != -1;
    }

    public static class WeatherData {
        public final double temperature;
        public final double uvIndex;
        public final String description;
        public final String lastUpdated;

        public WeatherData(double temperature, double uvIndex, String description, String lastUpdated) {
            this.temperature = temperature;
            this.uvIndex = uvIndex;
            this.description = description;
            this.lastUpdated = lastUpdated;
        }
    }
}