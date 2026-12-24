package com.panamamatrix.app.database;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

@Database(entities = {CalculationEntity.class}, version = 1, exportSchema = false)
public abstract class PanamaDatabase extends RoomDatabase {

    private static volatile PanamaDatabase INSTANCE;

    public abstract CalculationDao calculationDao();

    public static PanamaDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (PanamaDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    PanamaDatabase.class,
                                    "panamamatrix_db")
                            .build();
                }
            }
        }
        return INSTANCE;
    }
}
