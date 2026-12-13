package com.um.carishade.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.um.carishade.model.User;

public class UserDatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "carishade_users.db";
    private static final int DATABASE_VERSION = 2;

    private static final String TABLE_USERS = "users";
    private static final String COL_ID = "id";
    private static final String COL_FULL_NAME = "full_name";
    private static final String COL_EMAIL = "email";
    private static final String COL_MATRIC_NO = "matric_no";
    private static final String COL_FACULTY = "faculty";
    private static final String COL_PASSWORD = "password";
    private static final String COL_PROFILE_URI = "profile_uri";
    private static final String COL_COVERED_WALKWAY = "prioritize_covered";
    private static final String COL_AC_SHORTCUTS = "include_ac_shortcuts";
    private static final String COL_HEAT_SENSITIVITY = "heat_sensitivity";
    private static final String COL_HEAT_NOTIFICATIONS = "heat_notifications";

    public UserDatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createTable = "CREATE TABLE " + TABLE_USERS + " (" +
                COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_FULL_NAME + " TEXT NOT NULL, " +
                COL_EMAIL + " TEXT UNIQUE NOT NULL, " +
                COL_MATRIC_NO + " TEXT NOT NULL, " +
                COL_FACULTY + " TEXT DEFAULT 'FSKTM', " +
                COL_PASSWORD + " TEXT NOT NULL, " +
                COL_PROFILE_URI + " TEXT, " +
                COL_COVERED_WALKWAY + " INTEGER DEFAULT 1, " +
                COL_AC_SHORTCUTS + " INTEGER DEFAULT 1, " +
                COL_HEAT_SENSITIVITY + " TEXT DEFAULT 'Moderate', " +
                COL_HEAT_NOTIFICATIONS + " INTEGER DEFAULT 1)";
        db.execSQL(createTable);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_USERS);
        onCreate(db);
    }

    public boolean registerUser(String fullName, String email, String matricNo, String password) {
        if (isEmailExists(email)) {
            return false;
        }
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_FULL_NAME, fullName);
        values.put(COL_EMAIL, email);
        values.put(COL_MATRIC_NO, matricNo);
        values.put(COL_FACULTY, "FSKTM");
        values.put(COL_PASSWORD, password);
        values.put(COL_COVERED_WALKWAY, 1);
        values.put(COL_AC_SHORTCUTS, 1);
        values.put(COL_HEAT_SENSITIVITY, "Moderate");
        values.put(COL_HEAT_NOTIFICATIONS, 1);

        long result = db.insert(TABLE_USERS, null, values);
        return result != -1;
    }

    public boolean isEmailExists(String email) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_USERS, new String[]{COL_ID},
                COL_EMAIL + " = ?", new String[]{email},
                null, null, null);
        boolean exists = cursor.moveToFirst();
        cursor.close();
        return exists;
    }

    public boolean checkLogin(String email, String password) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_USERS, new String[]{COL_ID},
                COL_EMAIL + " = ? AND " + COL_PASSWORD + " = ?",
                new String[]{email, password},
                null, null, null);
        boolean valid = cursor.moveToFirst();
        cursor.close();
        return valid;
    }

    public boolean verifyEmailAndMatric(String email, String matricNo) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_USERS, new String[]{COL_ID},
                COL_EMAIL + " = ? AND " + COL_MATRIC_NO + " = ?",
                new String[]{email, matricNo},
                null, null, null);
        boolean verified = cursor.moveToFirst();
        cursor.close();
        return verified;
    }

    public boolean updatePasswordByEmail(String email, String newPassword) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_PASSWORD, newPassword);
        int rows = db.update(TABLE_USERS, values, COL_EMAIL + " = ?", new String[]{email});
        return rows > 0;
    }

    public void updateProfileUri(String email, String uriString) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_PROFILE_URI, uriString);
        db.update(TABLE_USERS, values, COL_EMAIL + " = ?", new String[]{email});
    }

    public boolean updateProfileDetails(String email, String fullName, String matricNo, String faculty) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_FULL_NAME, fullName);
        values.put(COL_MATRIC_NO, matricNo);
        values.put(COL_FACULTY, faculty);
        int rows = db.update(TABLE_USERS, values, COL_EMAIL + " = ?", new String[]{email});
        return rows > 0;
    }

    public void updateShadeAndHeatPreferences(String email, boolean prioritizeCovered,
                                              boolean includeAcShortcuts, String heatSensitivity,
                                              boolean heatNotifications) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_COVERED_WALKWAY, prioritizeCovered ? 1 : 0);
        values.put(COL_AC_SHORTCUTS, includeAcShortcuts ? 1 : 0);
        values.put(COL_HEAT_SENSITIVITY, heatSensitivity);
        values.put(COL_HEAT_NOTIFICATIONS, heatNotifications ? 1 : 0);
        db.update(TABLE_USERS, values, COL_EMAIL + " = ?", new String[]{email});
    }

    public User getUserByEmail(String email) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_USERS, null,
                COL_EMAIL + " = ?", new String[]{email},
                null, null, null);

        User user = null;
        if (cursor.moveToFirst()) {
            user = new User(
                    cursor.getInt(cursor.getColumnIndexOrThrow(COL_ID)),
                    cursor.getString(cursor.getColumnIndexOrThrow(COL_FULL_NAME)),
                    cursor.getString(cursor.getColumnIndexOrThrow(COL_EMAIL)),
                    cursor.getString(cursor.getColumnIndexOrThrow(COL_MATRIC_NO)),
                    cursor.getString(cursor.getColumnIndexOrThrow(COL_FACULTY)),
                    cursor.getString(cursor.getColumnIndexOrThrow(COL_PASSWORD)),
                    cursor.getString(cursor.getColumnIndexOrThrow(COL_PROFILE_URI)),
                    cursor.getInt(cursor.getColumnIndexOrThrow(COL_COVERED_WALKWAY)) == 1,
                    cursor.getInt(cursor.getColumnIndexOrThrow(COL_AC_SHORTCUTS)) == 1,
                    cursor.getString(cursor.getColumnIndexOrThrow(COL_HEAT_SENSITIVITY)),
                    cursor.getInt(cursor.getColumnIndexOrThrow(COL_HEAT_NOTIFICATIONS)) == 1
            );
        }
        cursor.close();
        return user;
    }
}