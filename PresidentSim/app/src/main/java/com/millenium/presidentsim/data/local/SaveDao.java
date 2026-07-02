package com.millenium.presidentsim.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface SaveDao {

    @Query("SELECT * FROM saves ORDER BY updatedAt DESC")
    LiveData<List<SaveEntity>> observeAll();

    @Query("SELECT * FROM saves WHERE saveId = :id")
    SaveEntity get(String id);

    @Query("SELECT * FROM saves ORDER BY updatedAt DESC LIMIT 1")
    SaveEntity latest();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsert(SaveEntity entity);

    @Query("DELETE FROM saves WHERE saveId = :id")
    void delete(String id);
}
