package com.millenium.presidentsim.data.local;

import androidx.room.Database;
import androidx.room.RoomDatabase;

@Database(entities = {SaveEntity.class}, version = 1, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {
    public abstract SaveDao saveDao();
}
