package com.um.carishade.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.um.carishade.model.CoolShelter;
import com.um.carishade.model.CoolShelter.BusynessLevel;

import java.util.ArrayList;
import java.util.List;

public class CoolShelterDatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "carishade_cool_shelters.db";
    private static final int DATABASE_VERSION = 2;

    public static final String TABLE_SHELTERS = "cool_shelters";
    public static final String COL_ID = "shelter_id";
    public static final String COL_NAME = "name";
    public static final String COL_ZONE = "building_zone";
    public static final String COL_CATEGORY = "category";
    public static final String COL_LAT = "latitude";
    public static final String COL_LNG = "longitude";
    public static final String COL_HOURS = "operating_hours";
    public static final String COL_AMENITIES = "amenities";
    public static final String COL_OCCUPANCY = "current_occupancy";
    public static final String COL_CAPACITY = "max_capacity";
    public static final String COL_BUSYNESS = "busyness_level";

    public CoolShelterDatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createTable = "CREATE TABLE " + TABLE_SHELTERS + " (" +
                COL_ID + " TEXT PRIMARY KEY, " +
                COL_NAME + " TEXT NOT NULL, " +
                COL_ZONE + " TEXT NOT NULL, " +
                COL_CATEGORY + " TEXT NOT NULL, " +
                COL_LAT + " REAL NOT NULL, " +
                COL_LNG + " REAL NOT NULL, " +
                COL_HOURS + " TEXT NOT NULL, " +
                COL_AMENITIES + " TEXT NOT NULL, " +
                COL_OCCUPANCY + " INTEGER NOT NULL, " +
                COL_CAPACITY + " INTEGER NOT NULL, " +
                COL_BUSYNESS + " TEXT NOT NULL" +
                ")";
        db.execSQL(createTable);

        seedDefaultShelters(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_SHELTERS);
        onCreate(db);
    }

    private void seedDefaultShelters(SQLiteDatabase db) {
        List<CoolShelter> defaults = new ArrayList<>();

        defaults.add(new CoolShelter(
                "SHELTER_FSKTM_LIB",
                "FSKTM Computer Science Library",
                "FSKTM",
                "Library",
                3.1281, 101.6506,
                "8:00 AM – 10:00 PM (Mon–Fri)",
                "Central AC, Quiet Study Zones, Power Sockets, UM-WiFi",
                18, 60,
                BusynessLevel.LOW
        ));

        defaults.add(new CoolShelter(
                "SHELTER_FSKTM_HUB",
                "FSKTM Block A Student Lounge",
                "FSKTM",
                "Faculty Hub",
                3.1285, 101.6502,
                "8:00 AM – 8:00 PM (Mon–Fri)",
                "Air-Conditioned, Group Tables, Charging Ports, Water Dispenser",
                26, 40,
                BusynessLevel.MODERATE
        ));

        defaults.add(new CoolShelter(
                "SHELTER_FSKTM_DISC",
                "FSKTM Block B Discussion Room 2",
                "FSKTM",
                "Discussion Room",
                3.1278, 101.6510,
                "8:30 AM – 6:00 PM (Mon–Fri)",
                "Split AC, Whiteboard, Projector Screen, Power Outlets",
                14, 16,
                BusynessLevel.CROWDED
        ));

        defaults.add(new CoolShelter(
                "SHELTER_KK8_HUB",
                "KK8 Bilik Gerakan & Study Hub",
                "KK8",
                "Faculty Hub",
                3.1304, 101.6522,
                "8:00 AM – 11:30 PM (Daily)",
                "Strong AC, Sofa Seating, Vending Machine, UM-WiFi",
                12, 45,
                BusynessLevel.LOW
        ));

        defaults.add(new CoolShelter(
                "SHELTER_KK8_DISC",
                "KK8 Academic Discussion Room",
                "KK8",
                "Discussion Room",
                3.1308, 101.6518,
                "9:00 AM – 11:00 PM (Daily)",
                "Air-Conditioned, Study Desks, Power Extension Points",
                15, 25,
                BusynessLevel.MODERATE
        ));

        defaults.add(new CoolShelter(
                "SHELTER_KK10_LIB",
                "KK10 Reading & Resource Room",
                "KK10",
                "Library",
                3.1319, 101.6538,
                "8:00 AM – 11:00 PM (Daily)",
                "Central AC, Silent Reading Area, Charging Stations, Wi-Fi",
                10, 35,
                BusynessLevel.LOW
        ));

        defaults.add(new CoolShelter(
                "SHELTER_KK10_HUB",
                "KK10 Admin Block Indoor Foyer",
                "KK10",
                "Faculty Hub",
                3.1315, 101.6542,
                "7:30 AM – 10:30 PM (Daily)",
                "Air-Conditioned, Benches, Water Refill Station",
                28, 30,
                BusynessLevel.CROWDED
        ));

        for (CoolShelter shelter : defaults) {
            ContentValues values = new ContentValues();
            values.put(COL_ID, shelter.getShelterId());
            values.put(COL_NAME, shelter.getName());
            values.put(COL_ZONE, shelter.getBuildingZone());
            values.put(COL_CATEGORY, shelter.getCategory());
            values.put(COL_LAT, shelter.getLatitude());
            values.put(COL_LNG, shelter.getLongitude());
            values.put(COL_HOURS, shelter.getOperatingHours());
            values.put(COL_AMENITIES, shelter.getAmenities());
            values.put(COL_OCCUPANCY, shelter.getCurrentOccupancy());
            values.put(COL_CAPACITY, shelter.getMaxCapacity());
            values.put(COL_BUSYNESS, shelter.getBusynessLevel().name());
            db.insert(TABLE_SHELTERS, null, values);
        }
    }

    public List<CoolShelter> getAllShelters() {
        List<CoolShelter> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE_SHELTERS, null, null, null, null, null, COL_ZONE + " ASC");

        if (cursor != null) {
            while (cursor.moveToNext()) {
                list.add(cursorToShelter(cursor));
            }
            cursor.close();
        }
        return list;
    }

    public CoolShelter getShelterById(String shelterId) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(
                TABLE_SHELTERS,
                null,
                COL_ID + " = ?",
                new String[]{shelterId},
                null, null, null
        );

        CoolShelter shelter = null;
        if (cursor != null) {
            if (cursor.moveToFirst()) {
                shelter = cursorToShelter(cursor);
            }
            cursor.close();
        }
        return shelter;
    }

    private CoolShelter cursorToShelter(Cursor cursor) {
        String id = cursor.getString(cursor.getColumnIndexOrThrow(COL_ID));
        String name = cursor.getString(cursor.getColumnIndexOrThrow(COL_NAME));
        String zone = cursor.getString(cursor.getColumnIndexOrThrow(COL_ZONE));
        String category = cursor.getString(cursor.getColumnIndexOrThrow(COL_CATEGORY));
        double lat = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_LAT));
        double lng = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_LNG));
        String hours = cursor.getString(cursor.getColumnIndexOrThrow(COL_HOURS));
        String amenities = cursor.getString(cursor.getColumnIndexOrThrow(COL_AMENITIES));
        int occupancy = cursor.getInt(cursor.getColumnIndexOrThrow(COL_OCCUPANCY));
        int capacity = cursor.getInt(cursor.getColumnIndexOrThrow(COL_CAPACITY));
        String busynessStr = cursor.getString(cursor.getColumnIndexOrThrow(COL_BUSYNESS));

        BusynessLevel level;
        try {
            level = BusynessLevel.valueOf(busynessStr);
        } catch (IllegalArgumentException e) {
            level = BusynessLevel.LOW;
        }

        return new CoolShelter(id, name, zone, category, lat, lng, hours, amenities, occupancy, capacity, level);
    }
}