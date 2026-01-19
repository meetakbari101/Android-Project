package com.example.medimate.data.database;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.TypeConverters;
import com.example.medimate.data.converters.StringListConverter;
import com.example.medimate.data.dao.HistoryDao;
import com.example.medimate.data.dao.MedicineDao;
import com.example.medimate.data.dao.ProfileDao;
import com.example.medimate.data.entities.HistoryEntity;
import com.example.medimate.data.entities.MedicineEntity;
import com.example.medimate.data.entities.ProfileEntity;

@Database(entities = {MedicineEntity.class, HistoryEntity.class, ProfileEntity.class},
        version = 2,
        exportSchema = false)
@TypeConverters({StringListConverter.class})
public abstract class AppDatabase extends RoomDatabase {

    private static AppDatabase instance;

    public abstract MedicineDao medicineDao();
    public abstract HistoryDao historyDao();
    public abstract ProfileDao profileDao();

    public static synchronized AppDatabase getInstance(Context context) {
        if (instance == null) {
            instance = Room.databaseBuilder(
                            context.getApplicationContext(),
                            AppDatabase.class,
                            "medimate_database"
                    )
                    .fallbackToDestructiveMigration()
                    .build();
        }
        return instance;
    }
}