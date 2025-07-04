package com.example.ir;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "ir_data.db";
    private static final int DATABASE_VERSION = 2;  // Incrémenter car on modifie la structure

    public static final String TABLE_PATIENT = "patient";
    public static final String COLUMN_PATIENT_ID = "id";
    public static final String COLUMN_PATIENT_NAME = "name";
    public static final String COLUMN_PATIENT_AGE = "age";
    public static final String COLUMN_PATIENT_GENDER = "gender";

    public static final String TABLE_DATA = "esp32_data";
    public static final String COLUMN_DATA_ID = "id";
    public static final String COLUMN_DATA = "data";
    public static final String COLUMN_TIMESTAMP = "timestamp";  // Nouvelle colonne

    private static final String CREATE_TABLE_PATIENT =
            "CREATE TABLE " + TABLE_PATIENT + " (" +
                    COLUMN_PATIENT_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COLUMN_PATIENT_NAME + " TEXT, " +
                    COLUMN_PATIENT_AGE + " TEXT, " +
                    COLUMN_PATIENT_GENDER + " TEXT);";

    private static final String CREATE_TABLE_DATA =
            "CREATE TABLE " + TABLE_DATA + " (" +
                    COLUMN_DATA_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COLUMN_DATA + " TEXT, " +
                    COLUMN_TIMESTAMP + " INTEGER);";  // Ajout du timestamp

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(CREATE_TABLE_PATIENT);
        db.execSQL(CREATE_TABLE_DATA);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Simple upgrade : on détruit et recrée, tu peux faire plus propre si besoin
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_PATIENT);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_DATA);
        onCreate(db);
    }

    public long insertPatient(ContentValues values) {
        SQLiteDatabase db = this.getWritableDatabase();
        long id = db.insert(TABLE_PATIENT, null, values);
        db.close();
        return id;
    }

    public long insertData(ContentValues values) {
        SQLiteDatabase db = this.getWritableDatabase();
        long id = db.insert(TABLE_DATA, null, values);
        db.close();
        return id;
    }

    // Méthode pour récupérer toutes les données avec timestamp, triées par date décroissante
    public List<DataRecord> getAllData() {
        List<DataRecord> dataList = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        String orderBy = COLUMN_TIMESTAMP + " DESC";
        Cursor cursor = db.query(TABLE_DATA, null, null, null, null, null, orderBy);

        if (cursor.moveToFirst()) {
            int idxData = cursor.getColumnIndex(COLUMN_DATA);
            int idxTimestamp = cursor.getColumnIndex(COLUMN_TIMESTAMP);

            do {
                String data = cursor.getString(idxData);
                long timestamp = cursor.getLong(idxTimestamp);
                dataList.add(new DataRecord(data, timestamp));
            } while (cursor.moveToNext());
        }
        cursor.close();
        db.close();

        return dataList;
    }
}
