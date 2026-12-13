package com.um.carishade.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.um.carishade.model.HeatHazardReport;

import java.util.ArrayList;
import java.util.List;

public class HazardDatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "carishade_hazards.db";
    private static final int DATABASE_VERSION = 1;

    private static final String TABLE_HAZARDS = "heat_hazards";
    private static final String COL_ID = "id";
    private static final String COL_TITLE = "title";
    private static final String COL_CATEGORY = "category";
    private static final String COL_LOCATION = "location_name";
    private static final String COL_DESC = "description";
    private static final String COL_LAT = "latitude";
    private static final String COL_LNG = "longitude";
    private static final String COL_IMAGE = "image_path";
    private static final String COL_STATUS = "status";
    private static final String COL_TIME = "timestamp";

    public HazardDatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createTable = "CREATE TABLE " + TABLE_HAZARDS + " (" +
                COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_TITLE + " TEXT NOT NULL, " +
                COL_CATEGORY + " TEXT NOT NULL, " +
                COL_LOCATION + " TEXT NOT NULL, " +
                COL_DESC + " TEXT, " +
                COL_LAT + " REAL, " +
                COL_LNG + " REAL, " +
                COL_IMAGE + " TEXT, " +
                COL_STATUS + " TEXT DEFAULT 'Reported', " +
                COL_TIME + " TEXT NOT NULL)";
        db.execSQL(createTable);
        seedSampleData(db);
    }

    private void seedSampleData(SQLiteDatabase db) {
        insertSample(db, "Damaged Covered Walkway Roof", "Unshaded Bottleneck",
                "Pathway between KK8 & FSKTM", "Zinc roof panel missing; direct afternoon sun exposure.",
                3.1282, 101.6506, "", "In Progress", "29 Nov 2026, 02:15 PM");
        insertSample(db, "Lecture Hall Air-Cond Malfunction", "Broken Cooling System",
                "FSKTM Block A - DK1", "AC blowing warm air during 11 AM–2 PM peak heat.",
                3.1285, 101.6502, "", "Resolved", "28 Nov 2026, 11:40 AM");
    }

    private void insertSample(SQLiteDatabase db, String title, String cat, String loc,
                              String desc, double lat, double lng, String img, String status, String time) {
        ContentValues cv = new ContentValues();
        cv.put(COL_TITLE, title);
        cv.put(COL_CATEGORY, cat);
        cv.put(COL_LOCATION, loc);
        cv.put(COL_DESC, desc);
        cv.put(COL_LAT, lat);
        cv.put(COL_LNG, lng);
        cv.put(COL_IMAGE, img);
        cv.put(COL_STATUS, status);
        cv.put(COL_TIME, time);
        db.insert(TABLE_HAZARDS, null, cv);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_HAZARDS);
        onCreate(db);
    }

    public long insertHazardReport(HeatHazardReport report) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_TITLE, report.getTitle());
        values.put(COL_CATEGORY, report.getCategory());
        values.put(COL_LOCATION, report.getLocationName());
        values.put(COL_DESC, report.getDescription());
        values.put(COL_LAT, report.getLatitude());
        values.put(COL_LNG, report.getLongitude());
        values.put(COL_IMAGE, report.getImagePath());
        values.put(COL_STATUS, report.getStatus());
        values.put(COL_TIME, report.getTimestamp());
        return db.insert(TABLE_HAZARDS, null, values);
    }

    public List<HeatHazardReport> getAllHazardReports() {
        List<HeatHazardReport> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM " + TABLE_HAZARDS + " ORDER BY " + COL_ID + " DESC", null);

        if (cursor.moveToFirst()) {
            do {
                list.add(new HeatHazardReport(
                        cursor.getInt(cursor.getColumnIndexOrThrow(COL_ID)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_TITLE)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_CATEGORY)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_LOCATION)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_DESC)),
                        cursor.getDouble(cursor.getColumnIndexOrThrow(COL_LAT)),
                        cursor.getDouble(cursor.getColumnIndexOrThrow(COL_LNG)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_IMAGE)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_STATUS)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_TIME))
                ));
            } while (cursor.moveToNext());
        }
        cursor.close();
        return list;
    }

    public int updateReportStatus(int reportId, String newStatus) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_STATUS, newStatus);
        return db.update(TABLE_HAZARDS, values, COL_ID + "=?", new String[]{String.valueOf(reportId)});
    }
}