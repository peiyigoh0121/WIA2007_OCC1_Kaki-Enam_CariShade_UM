package com.um.carishade.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class RoutePhotoDatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "carishade_route_photos.db";
    private static final int DB_VERSION = 1;

    public static final String TABLE_PHOTOS = "route_photos";
    public static final String COL_ID = "_id";
    public static final String COL_STEP_KEY = "step_key";
    public static final String COL_FILE_PATH = "file_path";
    public static final String COL_CAPTION = "caption";
    public static final String COL_TIMESTAMP = "timestamp";

    public static class PhotoRecord {
        public final long id;
        public final String stepKey;
        public final String filePath;
        public final String caption;
        public final String timestamp;

        public PhotoRecord(long id, String stepKey, String filePath, String caption, String timestamp) {
            this.id = id;
            this.stepKey = stepKey;
            this.filePath = filePath;
            this.caption = caption;
            this.timestamp = timestamp;
        }
    }

    public RoutePhotoDatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_PHOTOS + " ("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_STEP_KEY + " TEXT NOT NULL, "
                + COL_FILE_PATH + " TEXT NOT NULL, "
                + COL_CAPTION + " TEXT, "
                + COL_TIMESTAMP + " TEXT)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_PHOTOS);
        onCreate(db);
    }

    public long insertPhoto(String stepKey, String filePath, String caption, String timestamp) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_STEP_KEY, stepKey);
        values.put(COL_FILE_PATH, filePath);
        values.put(COL_CAPTION, caption);
        values.put(COL_TIMESTAMP, timestamp);
        return db.insert(TABLE_PHOTOS, null, values);
    }

    public List<PhotoRecord> getPhotosByStepKey(String stepKey) {
        List<PhotoRecord> results = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.query(
                TABLE_PHOTOS,
                null,
                COL_STEP_KEY + " = ?",
                new String[]{stepKey},
                null,
                null,
                COL_ID + " DESC"
        )) {
            while (cursor.moveToNext()) {
                long id = cursor.getLong(cursor.getColumnIndexOrThrow(COL_ID));
                String key = cursor.getString(cursor.getColumnIndexOrThrow(COL_STEP_KEY));
                String path = cursor.getString(cursor.getColumnIndexOrThrow(COL_FILE_PATH));
                String caption = cursor.getString(cursor.getColumnIndexOrThrow(COL_CAPTION));
                String ts = cursor.getString(cursor.getColumnIndexOrThrow(COL_TIMESTAMP));
                if (path != null && new File(path).exists()) {
                    results.add(new PhotoRecord(id, key, path, caption, ts));
                }
            }
        }
        return results;
    }
}