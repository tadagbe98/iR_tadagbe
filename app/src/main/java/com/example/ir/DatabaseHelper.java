package com.example.ir;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME    = "ir_data.db";
    private static final int    DB_VERSION = 3;

    // Table patient
    public static final String TABLE_PATIENT  = "patient";
    public static final String COL_P_ID       = "id";
    public static final String COL_P_NAME     = "name";
    public static final String COL_P_AGE      = "age";
    public static final String COL_P_GENDER   = "gender";

    // Table mesures
    public static final String TABLE_DATA     = "esp32_data";
    public static final String COL_D_ID       = "id";
    public static final String COL_D_DATA     = "data";      // "S:123.4|E:87.6"
    public static final String COL_D_SPECTRO  = "spectro";   // float µM
    public static final String COL_D_ELECTRO  = "electro";   // float µM
    public static final String COL_D_FUSED    = "fused";     // float µM score hybride
    public static final String COL_D_LDR_RAW  = "ldr_raw";
    public static final String COL_D_WE_RAW   = "we_raw";
    public static final String COL_D_TIMESTAMP= "timestamp"; // long ms

    private static final String CREATE_PATIENT =
            "CREATE TABLE " + TABLE_PATIENT + " (" +
                    COL_P_ID     + " INTEGER PRIMARY KEY AUTOINCREMENT," +
                    COL_P_NAME   + " TEXT," +
                    COL_P_AGE    + " TEXT," +
                    COL_P_GENDER + " TEXT);";

    private static final String CREATE_DATA =
            "CREATE TABLE " + TABLE_DATA + " (" +
                    COL_D_ID        + " INTEGER PRIMARY KEY AUTOINCREMENT," +
                    COL_D_DATA      + " TEXT," +
                    COL_D_SPECTRO   + " REAL DEFAULT 0," +
                    COL_D_ELECTRO   + " REAL DEFAULT 0," +
                    COL_D_FUSED     + " REAL DEFAULT 0," +
                    COL_D_LDR_RAW   + " INTEGER DEFAULT 0," +
                    COL_D_WE_RAW    + " INTEGER DEFAULT 0," +
                    COL_D_TIMESTAMP + " INTEGER NOT NULL);";

    private static volatile DatabaseHelper instance;

    public static synchronized DatabaseHelper getInstance(Context ctx) {
        if (instance == null) {
            instance = new DatabaseHelper(ctx.getApplicationContext());
        }
        return instance;
    }

    private DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(CREATE_PATIENT);
        db.execSQL(CREATE_DATA);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 3) {
            try { db.execSQL("ALTER TABLE " + TABLE_DATA + " ADD COLUMN " + COL_D_SPECTRO  + " REAL DEFAULT 0"); } catch (Exception ignored) {}
            try { db.execSQL("ALTER TABLE " + TABLE_DATA + " ADD COLUMN " + COL_D_ELECTRO  + " REAL DEFAULT 0"); } catch (Exception ignored) {}
            try { db.execSQL("ALTER TABLE " + TABLE_DATA + " ADD COLUMN " + COL_D_FUSED    + " REAL DEFAULT 0"); } catch (Exception ignored) {}
            try { db.execSQL("ALTER TABLE " + TABLE_DATA + " ADD COLUMN " + COL_D_LDR_RAW  + " INTEGER DEFAULT 0"); } catch (Exception ignored) {}
            try { db.execSQL("ALTER TABLE " + TABLE_DATA + " ADD COLUMN " + COL_D_WE_RAW   + " INTEGER DEFAULT 0"); } catch (Exception ignored) {}
        }
    }

    public synchronized long insertMesure(float spectro, float electro,
                                          float fused, int ldrRaw, int weRaw) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put(COL_D_DATA,      "S:" + spectro + "|E:" + electro);
        v.put(COL_D_SPECTRO,   spectro);
        v.put(COL_D_ELECTRO,   electro);
        v.put(COL_D_FUSED,     fused);
        v.put(COL_D_LDR_RAW,   ldrRaw);
        v.put(COL_D_WE_RAW,    weRaw);
        v.put(COL_D_TIMESTAMP, System.currentTimeMillis());
        return db.insert(TABLE_DATA, null, v);
    }

    public synchronized long insertPatient(String name, String age, String gender) {
        SQLiteDatabase db = getWritableDatabase();
        // Optionnel : On peut vider l'ancien patient si on n'en veut qu'un seul à la fois
        db.delete(TABLE_PATIENT, null, null);
        
        ContentValues v = new ContentValues();
        v.put(COL_P_NAME, name);
        v.put(COL_P_AGE, age);
        v.put(COL_P_GENDER, gender);
        return db.insert(TABLE_PATIENT, null, v);
    }

    public synchronized PatientRecord getPatient() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.query(TABLE_PATIENT, null, null, null, null, null, COL_P_ID + " DESC", "1");
        PatientRecord p = null;
        if (c.moveToFirst()) {
            p = new PatientRecord(
                c.getString(c.getColumnIndexOrThrow(COL_P_NAME)),
                c.getString(c.getColumnIndexOrThrow(COL_P_AGE)),
                c.getString(c.getColumnIndexOrThrow(COL_P_GENDER))
            );
        }
        c.close();
        return p;
    }

    public synchronized int deleteAll() {
        SQLiteDatabase db = getWritableDatabase();
        return db.delete(TABLE_DATA, null, null);
    }

    public List<DataRecord> getAllData() {
        List<DataRecord> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.query(TABLE_DATA, null, null, null, null, null, COL_D_TIMESTAMP + " DESC");
        if (c.moveToFirst()) {
            int iData = c.getColumnIndex(COL_D_DATA);
            int iTimestamp = c.getColumnIndex(COL_D_TIMESTAMP);
            int iSpectro = c.getColumnIndex(COL_D_SPECTRO);
            int iElectro = c.getColumnIndex(COL_D_ELECTRO);
            int iFused = c.getColumnIndex(COL_D_FUSED);
            int iLdr = c.getColumnIndex(COL_D_LDR_RAW);
            int iWe = c.getColumnIndex(COL_D_WE_RAW);
            do {
                String data = iData >= 0 ? c.getString(iData) : "";
                long ts = iTimestamp >= 0 ? c.getLong(iTimestamp) : 0L;
                float sp = iSpectro >= 0 ? c.getFloat(iSpectro) : 0f;
                float el = iElectro >= 0 ? c.getFloat(iElectro) : 0f;
                float fu = iFused >= 0 ? c.getFloat(iFused) : 0f;
                int ldr = iLdr >= 0 ? c.getInt(iLdr) : 0;
                int we = iWe >= 0 ? c.getInt(iWe) : 0;
                list.add(new DataRecord(data, ts, sp, el, fu, ldr, we));
            } while (c.moveToNext());
        }
        c.close();
        return list;
    }
}
