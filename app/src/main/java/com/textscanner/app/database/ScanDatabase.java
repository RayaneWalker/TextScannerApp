package com.textscanner.app.database;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

@Database(entities = {ScanEntity.class}, version = 1, exportSchema = false)
public abstract class ScanDatabase extends RoomDatabase {

    private static volatile ScanDatabase INSTANCE;
    private static final String DATABASE_NAME = "scan_database";

    public abstract ScanDao scanDao();

    public static ScanDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (ScanDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    ScanDatabase.class,
                                    DATABASE_NAME)
                            .fallbackToDestructiveMigration()
                            .build();
                }
            }
        }
        return INSTANCE;
    }
}
