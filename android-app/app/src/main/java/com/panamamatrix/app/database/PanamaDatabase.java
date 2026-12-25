package com.panamamatrix.app.database;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

@Database(entities = {CalculationEntity.class}, version = 2, exportSchema = false)
public abstract class PanamaDatabase extends RoomDatabase {

    private static volatile PanamaDatabase INSTANCE;

    public static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE calculations ADD COLUMN ownerId TEXT NOT NULL DEFAULT 'GUEST'");
        }
    };

    public abstract CalculationDao calculationDao();

    public static PanamaDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (PanamaDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    PanamaDatabase.class,
                                    "panamamatrix_db")
                            .addMigrations(MIGRATION_1_2)
                            .build();
                }
            }
        }
        return INSTANCE;
    }
}
