package com.panamamatrix.app.database;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface CalculationDao {

    @Insert
    long insert(CalculationEntity entity);

    @Query("SELECT * FROM calculations WHERE ownerId = :ownerId ORDER BY timestampEpochMs DESC")
    LiveData<List<CalculationEntity>> getAllLive(String ownerId);

    @Query("SELECT * FROM calculations WHERE ownerId = :ownerId ORDER BY timestampEpochMs DESC LIMIT :limit")
    LiveData<List<CalculationEntity>> getRecentLive(String ownerId, int limit);

    @Query("DELETE FROM calculations WHERE id = :id")
    void deleteById(long id);

    @Query("DELETE FROM calculations WHERE ownerId = :ownerId")
    void clearAll(String ownerId);
}
